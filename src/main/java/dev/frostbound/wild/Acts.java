package dev.frostbound.wild;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** Which act a creature is in and how far it has got. The number of the act is sent to the clients; both sides count its ticks. */
public final class Acts {
    /** So often it looks whether everything an act takes is still there. */
    public static final int ASKED = 4;

    private final Mob mob;
    private final Performer performer;
    private final EntityDataAccessor<Integer> data;
    private final List<Act> all;
    private int seen, gone, begun, shown;
    private Supplier<RawAnimation> loop = RawAnimation::begin;

    /** @param data an INT of the creature's own class, defined as 0 */
    public <T extends Mob & Performer> Acts(T mob, EntityDataAccessor<Integer> data, Act... all) {
        this.mob = mob;
        this.performer = mob;
        this.data = data;
        this.all = List.of(all);
    }

    public List<Act> all() { return all; }

    public @Nullable Act now() {
        int k = mob.getEntityData().get(data) & 0xFF;
        return k == 0 || k > all.size() ? null : all.get(k - 1);
    }

    public boolean busy() { return now() != null; }

    public boolean is(Act act) { return now() == act; }

    /** Is it standing still for it? */
    public boolean still() {
        Act now = now();
        return now != null && now.still();
    }

    /** Ticks since the act began, on both sides. */
    public int gone() { return gone; }

    /** Begins an act, whatever it was doing before. */
    public void start(Act act) {
        int k = all.indexOf(act) + 1;
        if (k == 0) throw new IllegalArgumentException(act.animation() + " is not in the repertoire of " + mob.getType());
        begun = begun + 1 & 0x3FFFFF;
        seen = k | begun << 8;                                                                                     // the same act twice in a row has to look like something new, or no client hears of it
        mob.getEntityData().set(data, seen);
        gone = -1;
    }

    /** Breaks it off. {@link Performer#onActEnd} is not called. */
    public void stop() {
        mob.getEntityData().set(data, 0);
        seen = 0;
        gone = 0;
    }

    /** Once per tick: on the server from {@code customServerAiStep}, on the client from {@code tick}. */
    public void tick() {
        int k = mob.getEntityData().get(data);
        if (k != seen) {
            seen = k;
            gone = -1;
        }
        Act act = now();
        if (act == null) return;
        gone++;
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (gone > 0 && gone % ASKED == 0 && !performer.goesOn(level, act, gone)) {
            stop();
            performer.brokenOff(level, act);
            return;
        }
        if (gone < act.ticks()) performer.onAct(level, act, gone);
        if (now() != act || gone < act.ticks() - 1) return;
        stop();
        performer.onActEnd(level, act);
    }

    /** Another number for every act that is begun; for one that loops the same again, because that one simply goes on. */
    public int run() {
        Act act = now();
        return act == null || act.loops() ? 0 : mob.getEntityData().get(data) >> 8;
    }

    /** What one sees of it now: its act, or else its loop. */
    public RawAnimation played() {
        Act act = now();
        return act == null ? loop.get() : act.played();
    }

    /**
     * The one controller such a creature needs: its act, or else whatever {@code loop} says. Walking is added by the renderer, and so is the way from one animation into the next: for GeckoLib
     * there is none, so that what one sees is always as far as {@link #gone} says.
     */
    public <T extends Mob & GeoEntity> void controller(AnimatableManager.ControllerRegistrar controllers, Supplier<RawAnimation> loop) {
        this.loop = loop;
        controllers.add(new AnimationController<T>("acts", 0, test -> {
            RawAnimation plays = played();
            if (run() != shown) {
                shown = run();
                if (test.isCurrentAnimation(plays)) test.controller().setTimelineTime(0);
            }
            return test.setAndContinue(plays);
        }));
    }
}
