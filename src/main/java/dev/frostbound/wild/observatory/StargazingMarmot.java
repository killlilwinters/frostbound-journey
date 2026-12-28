package dev.frostbound.wild.observatory;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * They live under the observatory and have picked up a habit there. On a clear night they come out, sit down in a row, and follow one star across the sky, all of them the same one. It has gone out on them once before.
 * So when it does it again one of them whistles, and there is nobody left but the one who has been looking the longest.
 */
public class StargazingMarmot extends WildAnimal {
    static final Act SIT = Act.still("misc.sit", 20), WAIT = Act.looping("misc.wait", 300, true), GAZE = Act.still("misc.gaze", 170), HOLD = Act.looping("misc.hold", 200, true), WHERE = Act.still("misc.where", 52),
        ALONE = Act.still("misc.alone", 44), WHISTLE = Act.still("misc.whistle", 26), STARTLE = Act.still("misc.startle", 14), DIVE = Act.still("misc.dive", 16), UNDER = Act.looping("misc.under", 90, true), UP = Act.still("misc.up", 52);
    private static final int MOST = 5, LATE = 12;
    private static final double APART = 0.85, TOO_CLOSE = 3.4;

    private @Nullable Row row;
    private Vec3 seat = Vec3.ZERO, hole = Vec3.ZERO, entrance = Vec3.ZERO;
    private int startles = -1, stays;

    public StargazingMarmot(EntityType<? extends StargazingMarmot> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 6); }

    @Override protected Act[] repertoire() { return new Act[] {SIT, WAIT, GAZE, HOLD, WHERE, ALONE, WHISTLE, STARTLE, DIVE, UNDER, UP}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.CARROT) || stack.is(Items.DANDELION) || stack.is(Items.WHEAT); }

    /** They are many, and each of them would like to. */
    @Override protected int urge() { return 300; }

    @Override protected boolean inTheMood() { return super.inTheMood() && level().isDarkOutside() && !level().isRaining() && row == null; }

    @Nullable Row row() { return row; }

    // ------------------------------------------------------------------------- the row
    @Override
    public boolean perform(ServerLevel level) {
        if (!free()) return false;
        List<StargazingMarmot> all = new ArrayList<>(level.getEntitiesOfClass(StargazingMarmot.class, getBoundingBox().inflate(14, 5, 14), m -> m != this && m.free()));
        all.sort(Comparator.comparingDouble(this::distanceToSqr));
        all.addFirst(this);
        int paths = 0;
        for (int go = 0; go < 30 && all.size() > 1 && paths < 3; go++) {
            Vec3 middle = ground(level, getX() + (random.nextDouble() - 0.5) * 9, getZ() + (random.nextDouble() - 0.5) * 9, getY());
            if (middle == null) continue;
            int count = Math.min(all.size(), MOST);
            float yaw = random.nextFloat() * 360;
            List<Vec3> seats = seats(level, middle, yaw, count);
            if (seats.size() < 2) continue;
            paths++;
            Row it = new Row(level, yaw);
            for (StargazingMarmot one : all) {
                if (it.all.size() == seats.size()) break;
                Vec3 to = seats.get(it.all.size());
                if (!one.errand().begin(to, to.add(Vec3.directionFromRotation(0, yaw).scale(10)), 0.3, 1.0, 240, () -> one.acts().start(SIT), one::letItBe)) continue;      // no way: then it is not in the row
                one.row = it;
                one.seat = to;
                it.all.add(one);
            }
            if (it.all.size() > 1) return true;
            it.end();
        }
        return false;
    }

    private boolean free() { return isAlive() && row == null && !acts().busy() && !errand().busy() && !isInLove() && !isLeashed() && !isPassenger() && onGround(); }

    /** So many side by side, from the middle outward, that nobody has to sit far from the others if there are fewer in the end. */
    private List<Vec3> seats(ServerLevel level, Vec3 middle, float yaw, int count) {
        List<Vec3> found = new ArrayList<>();
        Vec3 aside = Vec3.directionFromRotation(0, yaw + 90);
        boolean[] ends = new boolean[2];
        double[] high = {middle.y, middle.y};
        for (int k = 0; found.size() < count && !(ends[0] && ends[1]) && k < 2 * count; k++) {
            int side = k % 2, n = (k + 1) / 2;
            if (ends[side]) continue;
            Vec3 at = ground(level, middle.x + aside.x * APART * (side == 0 ? n : -n), middle.z + aside.z * APART * (side == 0 ? n : -n), high[side]);
            if (at == null || Math.abs(at.y - high[side]) > 0.55 || !view(level, at, yaw)) {
                if (k == 0) return List.of();
                ends[side] = true;
                continue;
            }
            high[side] = at.y;
            if (k == 0) high[1] = at.y;
            found.add(at);
        }
        return found;
    }

    /** The sky above it, and nothing in front of its nose. */
    private boolean view(ServerLevel level, Vec3 at, float yaw) {
        if (!level.canSeeSky(BlockPos.containing(at.add(0, 0.5, 0)))) return false;
        Vec3 eye = at.add(0, 0.9, 0);
        for (int turn = -45; turn <= 45; turn += 45) {
            Vec3 way = Vec3.directionFromRotation(-34, yaw + turn).scale(0.7);
            for (int k = 1; k <= 20; k++) {
                BlockState there = level.getBlockState(BlockPos.containing(eye.add(way.scale(k))));
                if (there.canOcclude() || there.is(BlockTags.LEAVES)) return false;                                 // glass does not matter to anybody who only looks
            }
        }
        return true;
    }

    private @Nullable Vec3 ground(ServerLevel level, double x, double z, double y) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos p = BlockPos.containing(x, y + dy - 0.5, z);
            if (!level.hasChunkAt(p)) return null;
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            Vec3 at = new Vec3(x, p.getY() + shape.max(Direction.Axis.Y), z);
            return level.getFluidState(p.above()).isEmpty() && level.noCollision(this, getDimensions(getPose()).makeBoundingBox(at)) ? at : null;
        }
        return null;
    }

    /** What one can disappear into. */
    private boolean soft(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.add(0, 0.01, 0));
        return level.getBlockState(p).getBlock() instanceof SnowLayerBlock || level.getBlockState(p.below()).is(BlockTags.SNOW);
    }

    private boolean reaches(Vec3 spot) {
        PathNavigation legs = getNavigation();
        Path way = legs.createPath(BlockPos.containing(spot.add(0, 0.01, 0)), 0, 24);
        return way != null && way.canReach();
    }

    /** From when all of them set out until the last one is gone. */
    static final class Row {
        final List<StargazingMarmot> all = new ArrayList<>();
        private final float yaw;
        private boolean watching, warned, hurt;
        /** As it was when they sat down: a row by day is only there because somebody has asked for it. */
        private final boolean night, dry;
        private int clock;
        private @Nullable WatchedStar star;
        private @Nullable StargazingMarmot late, first;

        Row(ServerLevel level, float yaw) {
            this.yaw = yaw;
            night = level.isDarkOutside();
            dry = !level.isRaining();
        }

        boolean watching() { return watching; }
        boolean warned() { return warned; }
        @Nullable StargazingMarmot late() { return late; }
        @Nullable WatchedStar star() { return star; }

        void tick(ServerLevel level, StargazingMarmot asks) {
            all.removeIf(m -> m.row != this || !m.isAlive() || m.isRemoved());
            if (all.size() < 2 && !warned) {
                end();
                return;
            }
            if (all.isEmpty() || asks != all.getFirst()) return;
            clock++;
            for (StargazingMarmot m : all) {
                if (!m.acts().busy()) continue;
                m.setYRot(m.yBodyRot = m.yHeadRot = yaw);
                Vec3 off = m.seat.subtract(m.position()).multiply(1, 0, 1);
                if (!warned && off.lengthSqr() > 0.0004) m.move(MoverType.SELF, off.scale(Math.min(1, 0.05 / off.length())));
            }
            if (warned) return;
            if (clock % 5 == 0) {
                for (StargazingMarmot m : all) {
                    Player near = level.getNearestPlayer(m.getX(), m.getY(), m.getZ(), TOO_CLOSE, p -> !p.isSpectator() && !p.isCrouching());
                    if (near == null || !m.acts().busy()) continue;
                    warn(level, m);
                    return;
                }
            }
            if (!watching) {
                boolean there = all.stream().allMatch(m -> m.acts().is(WAIT));
                if (!there && clock < 280) return;
                for (StargazingMarmot m : List.copyOf(all)) if (!m.acts().is(WAIT)) m.leave();
                all.removeIf(m -> m.row != this);
                if (all.size() < 2) {
                    end();
                    return;
                }
                look(level);
                return;
            }
            if (clock == LATE && late != null && late.row == this) late.acts().start(GAZE);
            if (clock == WatchedStar.SET && star != null) {
                star.goOut();
                star.playSound(ObservatoryLife.OUT.get(), 1.2F, 1);
                for (ServerPlayer one : level.players()) if (one.distanceToSqr(star) < 26 * 26 && !one.isSpectator()) Advances.grant(List.of(one), "lights_out");
            }
        }

        /** Is the sky still one with a star in it? */
        boolean clear(ServerLevel level) { return (!night || level.isDarkOutside()) && (!dry || !level.isRaining()); }

        /** One has gone. Alone nobody sits there, and no star stands in the sky for nobody. */
        void without(StargazingMarmot who) {
            all.remove(who);
            if (all.size() < 2 && !warned) end();
        }

        /** Everybody is there. One of them is always a little late. */
        private void look(ServerLevel level) {
            watching = true;
            clock = 0;
            int at = all.getFirst().random.nextInt(all.size());
            late = all.get(at);
            first = all.get((at + 1) % all.size());
            for (StargazingMarmot m : all) if (m != late) m.acts().start(GAZE);
            star = ObservatoryLife.WATCHED_STAR.get().create(level, EntitySpawnReason.TRIGGERED);
            if (star == null) return;
            Vec3 middle = Vec3.ZERO;
            for (StargazingMarmot m : all) middle = middle.add(m.position().scale(1.0 / all.size()));
            star.begin(middle.add(0, 1, 0), yaw);
            level.addFreshEntity(star);
        }

        /** The whistle. All of them, one after the other, as fast as they can. */
        void warn(ServerLevel level, StargazingMarmot who) {
            if (warned) return;
            if (!watching && all.stream().noneMatch(m -> m.acts().busy())) {
                end();
                return;
            }
            warned = true;
            if (star != null) star.goOut();
            for (StargazingMarmot m : all) if (m.errand().busy()) m.leave();
            if (who.row == this) who.acts().start(WHISTLE);
            else who.playSound(ObservatoryLife.WHISTLE.get(), 1.6F, 1);
            hurt = who.row != this;                                                                                // then nobody waits for a whistle, not even the one who is late
            int n = hurt ? 0 : 9;
            for (StargazingMarmot m : all) {
                if (m == who || m.row != this) continue;
                m.startles = m == late && !hurt ? n + 14 : n;
                if (hurt) n++;
                else if (m != late) n += 3;
            }
        }

        void end() {
            for (StargazingMarmot m : List.copyOf(all)) m.leave();
            all.clear();
            if (star != null) star.goOut();
        }
    }

    private void leave() {
        row = null;
        startles = -1;
        if (errand().busy()) {
            errand().forget();
            getNavigation().stop();
        }
        if (acts().busy()) acts().stop();
    }

    @Override protected void letItBe() { row = null; }

    /** Whoever looks at the sky needs one to look at, and whoever is in the snow needs snow. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == DIVE || act == UNDER || act == UP) return soft(level, position());
        boolean looks = act == SIT || act == WAIT || act == GAZE || act == HOLD || act == WHERE;
        return !looks || row == null || row.warned || row.clear(level) && view(level, seat, row.yaw);
    }

    @Override
    public void brokenOff(ServerLevel level, Act act) {
        Row was = row;
        leave();
        if (was != null) was.without(this);
    }

    // ------------------------------------------------------------------------- what each of them does
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == WHISTLE && (gone == 7 || gone == 16)) playSound(ObservatoryLife.WHISTLE.get(), gone == 7 ? 1.6F : 1.2F, gone == 7 ? 1 : 1.12F);
        else if (act == WHERE && gone == 10 && random.nextInt(2) == 0) playSound(ObservatoryLife.HM.get(), 0.5F, 1);
        else if (act == DIVE) {
            if (gone == 9) {
                spray(level, position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.4)), 18);
                playSound(ObservatoryLife.DIVE.get(), 0.9F, 0.9F + random.nextFloat() * 0.3F);
            }
        } else if (act == UNDER) {
            double t = Math.min(1, gone / (stays - 6.0));
            if (gone % 2 == 0 && t < 1) {                                                                           // one sees where it is going, if one looks closely
                Vec3 at = entrance.lerp(hole, t);
                Vec3 top = ground(level, at.x, at.z, at.y);
                if (top != null && soft(level, top)) level.sendParticles(ParticleTypes.SNOWFLAKE, top.x, top.y + 0.05, top.z, 2, 0.15, 0.02, 0.15, 0.01);
            }
            if (gone == stays / 2 && level.noCollision(this, getDimensions(getPose()).makeBoundingBox(hole)) && soft(level, hole)) {      // else somebody has built something there, and it comes up where it went in
                float yaw = random.nextFloat() * 360;
                snapTo(hole.x, hole.y, hole.z, yaw, 0);
                yBodyRot = yHeadRot = yaw;
            }
            if (gone >= stays) acts().start(UP);
        } else if (act == UP && (gone == 2 || gone == 38)) {
            spray(level, position(), gone == 2 ? 10 : 16);
            playSound(ObservatoryLife.UP.get(), 0.6F, 1);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == DIVE) {
            acts().start(UNDER);
            return;
        }
        if (row == null) return;
        if (act == SIT || act == WAIT) acts().start(WAIT);
        else if (act == GAZE) acts().start(row.late == this ? HOLD : WHERE);
        else if (act == WHERE) {
            if (row.first != null && row.first.row == row && row.first != this) acts().start(WAIT);
            else row.warn(level, this);
        } else if (act == HOLD) acts().start(HOLD);
        else if (act == ALONE || act == WHISTLE || act == STARTLE) away(level);
    }

    /** Into the snow, head first; it comes up again somewhere else, where it could have walked as well. Without snow it runs. */
    private void away(ServerLevel level) {
        row = null;
        entrance = hole = position();
        for (int go = 0; go < 14; go++) {
            double a = random.nextDouble() * Math.PI * 2, far = 5 + random.nextDouble() * 4;
            Vec3 to = ground(level, getX() + Math.cos(a) * far, getZ() + Math.sin(a) * far, getY());
            if (to == null || !soft(level, to) || !reaches(to)) continue;
            hole = to;
            break;
        }
        stays = 45 + random.nextInt(35);
        if (soft(level, position())) acts().start(DIVE);
        else if (hole != entrance) getNavigation().moveTo(hole.x, hole.y, hole.z, 1.6);
    }

    private void spray(ServerLevel level, Vec3 at, int count) {
        BlockState snow = level.getBlockState(BlockPos.containing(at.add(0, -0.4, 0)));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, snow.isAir() ? Blocks.SNOW_BLOCK.defaultBlockState() : snow), at.x, at.y + 0.1, at.z, count, 0.2, 0.05, 0.2, 0.08);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Row mine = row;
        if (mine != null) mine.tick(level, this);
        if (startles >= 0 && --startles < 0 && row != null) acts().start(row.late == this && row.watching && !row.hurt ? ALONE : STARTLE);
    }

    /** One is hurt: the others need no whistle to know what that means. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        Row was = row;
        if (hurt && was != null) {
            leave();
            was.warn(level, this);
        }
        return hurt;
    }

    /** Also when it is only unloaded: remove is not called for that. */
    @Override
    public void onRemoval(RemovalReason reason) {
        Row was = row;
        if (was != null && !level().isClientSide()) {
            leave();
            was.without(this);
        }
        super.onRemoval(reason);
    }

    private boolean under() { return acts().is(UNDER); }

    @Override public boolean isPickable() { return !under() && super.isPickable(); }
    @Override public boolean isPushable() { return !under() && row == null && super.isPushable(); }
    @Override protected void doPush(Entity other) { if (!under()) super.doPush(other); }
}
