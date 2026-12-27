package dev.frostbound.wild.archives;

import dev.frostbound.wild.Blows;
import java.util.Arrays;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A word that stands in the air, turned toward everybody who looks at it. The server knows only which word it is and how much of it is there already, in hundredths: how many letters that are is different in every language, and each
 * client works it out for itself. {@link TheOverdue} writes with it, and a {@link Bookworm} has to let it out.
 */
public class WrittenWord extends Entity {
    /** It is being written; it stands; it is no longer needed; somebody has struck it and the ink runs down; it floats away. */
    static final int COMES = 0, STANDS = 1, FADES = 2, RUNS = 3, FLOATS = 4;
    static final int FADING = 12, RUNNING = 26, FLOATING = 90;
    private static final EntityDataAccessor<String> WORD = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.INT), COLOR = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.INT),
        THERE = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.INT), LEFT = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.INT), STRUCK = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TALL = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.FLOAT), LOW = SynchedEntityData.defineId(WrittenWord.class, EntityDataSerializers.FLOAT);

    private @Nullable Mob writer;
    private int gone, age;
    // for the one who watches: since when each letter has been there
    private int seen = -1;
    private int[] born = {};

    public WrittenWord(EntityType<? extends WrittenWord> type, Level level) { super(type, level); }

    /** @param tall how high a line of it is, in blocks
     *  @param low how far below the word its letters come from */
    WrittenWord(ServerLevel level, Mob writer, String word, int color, float tall, float low, Vec3 at) {
        this(ArchivesLife.WRITTEN_WORD.get(), level);
        this.writer = writer;
        entityData.set(WORD, word);
        entityData.set(COLOR, color);
        entityData.set(TALL, tall);
        entityData.set(LOW, low);
        setPos(at);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(WORD, "");
        data.define(STATE, COMES);
        data.define(COLOR, 0xFFFFFF);
        data.define(THERE, 0);
        data.define(LEFT, 0);
        data.define(STRUCK, -1);
        data.define(TALL, 1F);
        data.define(LOW, 0F);
    }

    String key() { return entityData.get(WORD); }
    String text() { return Component.translatable(key()).getString(); }
    int state() { return entityData.get(STATE); }
    int color() { return entityData.get(COLOR); }
    float tall() { return entityData.get(TALL); }
    float low() { return entityData.get(LOW); }
    /** How much of the time is left, in hundredths. */
    int left() { return entityData.get(LEFT); }
    /** Where it has been struck, in hundredths of its length, or -1. */
    int struck() { return entityData.get(STRUCK); }
    int there() { return entityData.get(THERE); }
    /** Ticks since it began to do what it does, on both sides. */
    int gone() { return gone; }
    /** Ticks since this letter came, or -1. Only on a client. */
    int since(int letter) { return letter < born.length && born[letter] >= 0 ? age - born[letter] : -1; }

    static int letters(int hundredths, int all) { return Math.min(all, (hundredths * all + 99) / 100); }

    // ------------------------------------------------------------------------- what its writer does with it
    void write(int hundredths) { entityData.set(THERE, Math.clamp(hundredths, 0, 100)); }

    void left(int hundredths) { entityData.set(LEFT, Math.clamp(hundredths, 0, 100)); }

    void go(int state) {
        if (state() == state || state() > STANDS) return;
        entityData.set(STATE, state);
        gone = 0;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (!(level() instanceof ServerLevel)) {
            if (seen != state()) {
                seen = state();
                gone = 0;
            } else gone++;
            count();
            return;
        }
        gone++;
        if (state() <= STANDS && (writer == null || !writer.isAlive() || writer.isRemoved() || age > 400)) go(FADES);
        if (state() == FADES && gone > FADING || state() == RUNS && gone > RUNNING || state() == FLOATS && gone > FLOATING) discard();
    }

    private void count() {
        String text = text();
        if (born.length != text.length()) {
            born = new int[text.length()];
            Arrays.fill(born, -1);
        }
        for (int k = 0; k < letters(there(), born.length); k++) if (born[k] < 0) born[k] = age;
    }

    // ------------------------------------------------------------------------- and what somebody else does
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!isPickable() || !(writer instanceof TheOverdue clerk) || source.getEntity() instanceof LivingEntity one && Blows.ownSide(one)) return false;
        entityData.set(STRUCK, where(source));
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 14, 0.7, 0.25, 0.7, 0.05);
        playSound(ArchivesLife.BURST.get(), 1.2F, 1);
        go(RUNS);
        clerk.struck();
        return true;
    }

    /** Which letter is that? The one they were looking at. */
    private int where(DamageSource source) {
        Entity by = source.getEntity();
        if (by == null) return random.nextInt(100);
        Vec3 middle = position().add(0, tall() / 2, 0), eye = by.getEyePosition(), front = middle.subtract(eye).multiply(1, 0, 1).normalize();
        Entity thing = source.getDirectEntity();
        Vec3 hit = thing != null && thing != by ? thing.position() : eye.add(by.getLookAngle().scale(middle.subtract(eye).dot(front) / Math.max(0.2, by.getLookAngle().dot(front))));
        double aside = hit.subtract(middle).dot(new Vec3(-front.z, 0, front.x));
        return (int) Math.clamp(50 + aside / getBbWidth() * 100, 0, 99);
    }

    @Override public boolean isPickable() { return state() <= STANDS && tall() > 0.6F; }
    @Override public boolean isAttackable() { return isPickable(); }

    // it is never saved
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}
