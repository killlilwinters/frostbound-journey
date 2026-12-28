package dev.frostbound.wild.caramel;

import dev.frostbound.citadel.Advances;
import dev.frostbound.sweet.GlassPipeBlock;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.PipeNet;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It used to be sent through the pipes with a cord on its harness. It opens a hatch, gets in as far as its hips, and there it sticks. Another one takes it by the tail and pulls, three times, and then they both lie on their backs
 * behind it, one behind the other, all legs in the air. The second time it takes a run, and it is gone; one can see it in the glass; and somewhere else a hatch flies open, and there it is, with everything on it that was in the pipe.
 *
 * <p>It only goes where the pipes really hang together, from one opening it has walked to, to another one it could have walked to as well ({@link PipeWays}). While it is in there the server moves it from block to block. If the pipe
 * is broken before its nose it turns round. In a save it always stands before the hatch by which it went in, never in a block.
 */
public class PipeFerret extends WildAnimal {
    static final Act SNIFF = Act.still("pipe.sniff", 40), SQUEEZE = Act.still("pipe.squeeze", 50), STUCK = Act.looping("pipe.stuck", 40, true), TUGGED = Act.still("pipe.tugged", 54), PULL = Act.still("pipe.pull", 54), TUMBLE = Act.still("pipe.tumble", 46),
        OVER = Act.still("pipe.tumble_over", 52), SHAKE = Act.still("pipe.shake", 40), DIVE = Act.still("pipe.dive", 16), RUN = Act.looping("pipe.run", 600, true), OUT = Act.still("pipe.out", 28), WAIT = Act.looping("misc.idle", 200, true),
        LICK = Act.still("pipe.lick", 60), LICKED = Act.still("pipe.licked", 60), EXHALE = Act.still("pipe.exhale", 40);
    /** What is on it, times two, and one more if there is still all of it. 0 is nothing. */
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(PipeFerret.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLASS = SynchedEntityData.defineId(PipeFerret.class, EntityDataSerializers.BOOLEAN);
    static final String[] STUFF = {"caramel", "chocolate", "berry", "nectar", "rime"};
    private static final int[] COLORS = {0xCB8D3F, 0x674531, 0x9C4467, 0xC3B562, 0xE9EEEA};
    private static final int FAR = 12, OTHERS = 14, HOPE = 4, DRIES = 260;
    /** Blocks in a tick; and how far below the middle of a pipe its feet are while it runs. */
    private static final double FAST = 0.4, LOW = 0.26;

    private PipeWays.@Nullable Way way;
    private @Nullable PipeFerret other;
    private boolean helper, turned;
    /** While it is part of a scene the server says where it is. */
    private @Nullable Vec3 held, from;
    private double gone;
    private int hoped, drying;
    /** Pipes that everybody around has been told are empty, because there is a ferret in them. */
    private final Set<BlockPos> told = new HashSet<>();

    public PipeFerret(EntityType<? extends PipeFerret> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 6); }

    @Override protected Act[] repertoire() { return new Act[] {SNIFF, SQUEEZE, STUCK, TUGGED, PULL, TUMBLE, OVER, SHAKE, DIVE, RUN, OUT, WAIT, LICK, LICKED, EXHALE}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COAT, 0);
        data.define(GLASS, false);
    }

    /** What a ferret takes when nobody is looking. */
    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.EGG) || stack.is(Items.CHICKEN) || stack.is(Items.RABBIT); }

    /** 0 to 4, or -1: which of {@link #STUFF} it is covered with. */
    int stuff() { return entityData.get(COAT) / 2 - 1; }
    /** 2 all of it, 1 some, 0 nothing. */
    int coat() { return entityData.get(COAT) == 0 ? 0 : entityData.get(COAT) % 2 + 1; }
    private void cover(int stuff, int much) { entityData.set(COAT, much == 0 ? 0 : (stuff + 1) * 2 + much - 1); }
    /** Does it go in by a pipe of glass? Then one sees the front half of it as well. */
    boolean byGlass() { return entityData.get(GLASS); }
    /** The last step to its place, already in the act: for that it still needs its legs. */
    boolean shuffles() { return (acts().is(SNIFF) || acts().is(PULL) || acts().is(DIVE)) && acts().gone() < 7; }
    public boolean inPipe() { return acts().is(RUN); }
    PipeWays.@Nullable Way way() { return way; }
    @Nullable PipeFerret other() { return other; }
    Set<BlockPos> told() { return told; }

    // ------------------------------------------------------------------------- how it begins
    @Override
    public boolean perform(ServerLevel level) {
        if (way != null || other != null || held != null || acts().busy()) return false;
        int tried = 0;
        for (PipeWays.Hatch one : PipeWays.hatches(level, blockPosition(), FAR, 200)) {
            if (taken(level, one)) continue;
            PipeWays.Way through = through(level, one);
            if (through != null && goThen(one.spot(), one.mouth(), () -> begin(level))) {
                way = through;
                helper = turned = false;
                hoped = 0;
                return true;
            }
            if (++tried >= 6) break;
        }
        return false;
    }

    /** To an opening from which it could also walk back: it never gets lost. */
    private PipeWays.@Nullable Way through(ServerLevel level, PipeWays.Hatch in) {
        List<PipeWays.Way> all = PipeWays.ways(level, in);
        if (all.isEmpty()) return null;
        List<PipeWays.Way> some = new ArrayList<>();
        for (int k = 0; k < Math.min(4, all.size()); k++) some.add(all.get(k == 0 ? 0 : random.nextInt(all.size())));
        for (PipeWays.Way one : some) {
            getNavigation().setMaxVisitedNodesMultiplier(2);
            var path = getNavigation().createPath(one.out().before(), 0, 32);
            getNavigation().resetMaxVisitedNodesMultiplier();
            if (path != null && path.canReach()) return one;
        }
        return null;
    }

    private boolean taken(ServerLevel level, PipeWays.Hatch one) {
        return !level.getEntitiesOfClass(PipeFerret.class, getBoundingBox().inflate(FAR + 4, 6, FAR + 4), f -> f != this && f.way != null && (f.way.in().before().closerThan(one.before(), 3) || f.way.out().before().closerThan(one.before(), 3))).isEmpty();
    }

    private void begin(ServerLevel level) {
        if (way == null || !way.in().opens(level)) {
            end();
            return;
        }
        entityData.set(GLASS, way.in().isGlass(level));
        from = position();
        held = position();
        acts().start(SNIFF);
    }

    /** How far back the other one stands to get hold of the tail: it is nearly two blocks long itself. */
    private static final double GRIP = 1.2;

    /** From the ground before the hatch so many steps straight back. */
    private static Vec3 behind(PipeWays.Hatch in, double steps) { return in.spot().add(in.side().getStepX() * steps, 0, in.side().getStepZ() * steps); }

    /** With room for it the one from the pipe lands a step back and the other one two more, so that neither lies on the other; on a narrow ledge both of them a step nearer. */
    private double lands(ServerLevel level, PipeWays.Hatch in, boolean puller) {
        boolean wide = PipeWays.firm(level, in.back(1)) && PipeWays.firm(level, in.back(2)) && PipeWays.firm(level, in.back(3));
        return (wide ? 1 : 0) + (puller ? 2 : 0);
    }

    /** Two steps back from the hatch there has to be ground too, for two of them to fall on. */
    private boolean roomBehind(ServerLevel level) { return way != null && PipeWays.firm(level, way.in().back(1)) && PipeWays.firm(level, way.in().back(2)); }

    private boolean call(ServerLevel level) {
        if (way == null || !roomBehind(level)) return false;
        List<PipeFerret> all = level.getEntitiesOfClass(PipeFerret.class, getBoundingBox().inflate(OTHERS, 5, OTHERS),
            f -> f != this && !f.isBaby() && f.way == null && f.other == null && !f.acts().busy() && !f.errand().busy() && f.getLastHurtByMob() == null && !f.isLeashed() && !f.isPassenger());
        all.sort(Comparator.comparingDouble(this::distanceToSqr));
        for (PipeFerret one : all.subList(0, Math.min(3, all.size()))) {
            if (!one.goThen(Vec3.atBottomCenterOf(way.in().back(1)), way.in().mouth(), () -> one.takeHold())) continue;
            one.other = this;
            one.helper = true;
            other = one;
            return true;
        }
        return false;
    }

    private void takeHold() {
        PipeFerret lead = other;
        if (lead == null || !lead.acts().is(STUCK) || lead.way == null) {
            letItBe();
            return;
        }
        from = position();
        held = position();
        acts().start(PULL);
        lead.acts().start(TUGGED);
    }

    // ------------------------------------------------------------------------- how it goes on
    /** The other one, for what takes two; the hatch it is coming out of; and the ground, for while it is held it does not fall by itself. The first steps to its place may lead over anything. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int t) {
        if (!super.goesOn(level, act, t)) return false;
        if ((act == TUGGED || act == WAIT || act == LICKED) && other == null) return false;
        if (act == OUT && way != null && !way.out().opens(level)) return false;
        return act == RUN || held == null || shuffles() || PipeWays.firm(level, BlockPos.containing(held));
    }

    @Override
    public void onAct(ServerLevel level, Act act, int t) {
        if (act == PULL) {
            if (other == null || other.way == null) return;
            Direction side = other.way.in().side();
            look(side.getOpposite());
            slide(from, behind(other.way.in(), GRIP), t / 6F);
            if (t == 7 || t == 21 || t == 36) playSound(CaramelLife.TUG.get(), 0.7F, 0.9F + t * 0.008F);
            return;
        }
        if (act == OVER) {
            if (other != null && other.way != null) fly(from, behind(other.way.in(), lands(level, other.way.in(), true)), t / 18F);
            if (t == 18) {
                playSound(CaramelLife.THUMP.get(), 0.7F, 0.85F);
                level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 6, 0.3, 0.05, 0.3, 0.02);
            }
            return;
        }
        if (act == LICK || act == LICKED) {
            if (act == LICK && t % 8 == 5 && t < 54) playSound(CaramelLife.LICK.get(), 0.6F, 0.9F + random.nextFloat() * 0.2F);
            if (act == LICKED && t == 40 && coat() == 2) cover(stuff(), 1);
            return;
        }
        if (way == null) return;
        PipeWays.Hatch in = way.in();
        if (act != RUN && act != OUT && act != WAIT && act != SHAKE && t % 5 == 0 && !in.opens(level)) {                    // somebody has taken the pipe away
            acts().stop();
            end();
            return;
        }
        if (act == SNIFF) {
            look(in.side().getOpposite());
            slide(from, in.spot(), t / 6F);
            if (t == 6) playSound(CaramelLife.SNIFF.get(), 0.8F, 1);
            if (t == 23) playSound(CaramelLife.HATCH.get(), 0.8F, 1);
        } else if (act == SQUEEZE) {
            if (t == 12 || t == 26) playSound(CaramelLife.SQUEEZE.get(), 0.8F, t == 12 ? 1 : 1.15F);
            if (t > 18 && t % 4 == 0) playSound(CaramelLife.KICK.get(), 0.4F, 0.9F + random.nextFloat() * 0.2F);
        } else if (act == STUCK) {
            if (t == 4) playSound(CaramelLife.STUCK.get(), 0.6F, 0.9F + random.nextFloat() * 0.2F);
            if (t > 24 && t < 36 && t % 3 == 0) playSound(CaramelLife.KICK.get(), 0.4F, 1);
        } else if (act == TUGGED && t == 47) playSound(CaramelLife.POP.get(), 1, 1);
        else if (act == TUMBLE) {
            fly(from, behind(in, lands(level, in, false)), t / 13F);
            if (t == 13) {
                playSound(CaramelLife.THUMP.get(), 0.8F, 1);
                level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 6, 0.3, 0.05, 0.3, 0.02);
            }
        } else if (act == SHAKE && t == 4) {
            playSound(CaramelLife.SHAKE.get(), 0.7F, 1);
            if (coat() > 0) crumbs(level, 12);
        } else if (act == EXHALE && t == 10) playSound(CaramelLife.SIGH.get(), 0.7F, 1);
        else if (act == DIVE) {
            look(in.side().getOpposite());
            slide(from, in.spot(), t / 4F);
            if (t == 9) playSound(CaramelLife.POP.get(), 0.8F, 1.3F);
        } else if (act == RUN) run(level, t);
        else if (act == OUT) {
            look(way.out().side());
            if (t == 3) {
                playSound(CaramelLife.OUT.get(), 1, 1);
                playSound(CaramelLife.HATCH.get(), 0.8F, 1.1F);
                crumbs(level, 16);
            }
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == PULL) {
            from = position();
            acts().start(OVER);
        } else if (act == OVER) acts().start(SHAKE);
        else if (act == LICK) letItBe();
        else if (way == null) {
            held = null;                                                                                               // the helper has shaken itself
            if (!helper) end();
        } else if (act == SNIFF) acts().start(SQUEEZE);
        else if (act == SQUEEZE) {
            hoped = call(level) ? 0 : 1;
            acts().start(STUCK);
        } else if (act == STUCK) {
            if (other == null) hoped++;
            acts().start(other == null && hoped > HOPE ? EXHALE : STUCK);
        } else if (act == TUGGED) {
            from = position();
            acts().start(TUMBLE);
        } else if (act == TUMBLE) acts().start(SHAKE);
        else if (act == EXHALE || act == SHAKE && coat() == 0) again(level);
        else if (act == DIVE) {
            gone = 0;
            acts().start(RUN);
        } else if (act == RUN) rescue(level);                                                                           // half a minute in there: something is wrong
        else if (act == OUT) {
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "tight_fit");
            acts().start(greet(level) ? WAIT : SHAKE);
        } else if (act == WAIT) acts().start(SHAKE);
        else end();
    }

    /** The second time, with a run-up. */
    private void again(ServerLevel level) {
        PipeWays.Way mine = way;
        if (mine == null) return;
        held = null;
        PipeWays.Way still = mine.in().opens(level) && mine.out().opens(level) && whole(level, mine) ? mine : mine.in().opens(level) ? through(level, mine.in()) : null;
        if (still == null || !goThen(mine.in().spot(), mine.in().mouth(), () -> {
            from = position();
            held = position();
            acts().start(DIVE);
        })) {
            end();
            return;
        }
        way = still;
    }

    /** The other one comes to have a look at it, and stays for the taste. */
    private boolean greet(ServerLevel level) {
        PipeFerret mate = other;
        if (mate == null || way == null || mate.acts().busy() && !mate.acts().is(SHAKE)) return false;
        BlockPos at = way.out().back(1);
        if (!PipeWays.firm(level, at)) return false;
        mate.acts().stop();
        mate.held = null;
        Vec3 spot = way.out().spot().add(way.out().side().getStepX() * 1.35, 0, way.out().side().getStepZ() * 1.35);
        return mate.goThen(spot, way.out().spot(), () -> {
            if (mate.other == null || !mate.other.acts().is(WAIT)) {
                mate.letItBe();
                return;
            }
            mate.acts().start(LICK);
            mate.other.acts().start(LICKED);
        });
    }

    // ------------------------------------------------------------------------- in the pipe
    private static boolean whole(ServerLevel level, PipeWays.Way one) {
        for (int k = 0; k + 1 < one.blocks().size(); k++) if (!passes(level, one.blocks(), k)) return false;
        return true;
    }

    private static boolean passes(ServerLevel level, List<BlockPos> blocks, int k) {
        BlockPos a = blocks.get(k), b = blocks.get(k + 1);
        Direction way = Direction.getNearest(b.getX() - a.getX(), b.getY() - a.getY(), b.getZ() - a.getZ(), Direction.NORTH);
        return PipeWays.open(level, a, way);
    }

    private void run(ServerLevel level, int t) {
        PipeWays.Way now = way;
        if (now == null) return;
        List<BlockPos> blocks = now.blocks();
        int last = blocks.size() - 1, here = Math.min((int) gone, last);
        if (!level.isLoaded(blocks.get(here)) || !PipeNet.joins(level.getBlockState(blocks.get(here)))) {                      // it has been broken round it
            rescue(level);
            return;
        }
        if (here < last ? !passes(level, blocks, here) : !now.out().opens(level)) {                                         // no farther. Back, once; and if that is no way either, it waits for somebody to do something about it
            if (!turned) {
                turned = true;
                List<BlockPos> been = new ArrayList<>(blocks.subList(0, here + 1));
                way = new PipeWays.Way(now.in(), now.out(), been).back();
                gone = 0;
            } else rescue(level);
            return;
        }
        gone += FAST;
        if (gone >= last + 0.5) {
            come(level, now);
            return;
        }
        int k = Math.min((int) gone, last);
        BlockPos a = blocks.get(k), b = blocks.get(Math.min(k + 1, last));
        Vec3 way = b.equals(a) ? Vec3.atLowerCornerOf(now.out().side().getUnitVec3i()) : Vec3.atLowerCornerOf(b.subtract(a));
        held = Vec3.atCenterOf(a).add(way.scale(gone - k)).add(0, -LOW, 0);
        setPos(held);
        if (way.horizontalDistanceSqr() > 0.1) {
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
        setXRot((float) way.y * -90);
        if (t % 3 == 0) playSound(CaramelLife.RUN.get(), 0.5F, 0.9F + random.nextFloat() * 0.3F);
        tell(level, blocks, k);
    }

    /** Where it is there is nothing else in the pipe. That is only told to those who are near enough to see it; the pipes themselves stay as they are. */
    private void tell(ServerLevel level, List<BlockPos> blocks, int at) {
        Set<BlockPos> now = new HashSet<>();
        for (int k = Math.max(0, at - 1); k <= Math.min(blocks.size() - 1, at + 1); k++) if (PipeNet.contents(level.getBlockState(blocks.get(k))) != PipeContents.EMPTY) now.add(blocks.get(k));
        for (BlockPos p : Set.copyOf(told)) if (!now.contains(p)) {
            send(level, p, level.getBlockState(p));
            told.remove(p);
        }
        for (BlockPos p : now) if (told.add(p)) send(level, p, level.getBlockState(p).setValue(GlassPipeBlock.CONTENTS, PipeContents.EMPTY));
    }

    private void untell() {
        if (level() instanceof ServerLevel level) for (BlockPos p : told) if (level.isLoaded(p)) send(level, p, level.getBlockState(p));
        told.clear();
    }

    private static void send(ServerLevel level, BlockPos at, BlockState what) {
        for (ServerPlayer one : level.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(at), false)) one.connection.send(new ClientboundBlockUpdatePacket(at, what));
    }

    private void come(ServerLevel level, PipeWays.Way now) {
        untell();
        PipeContents what = now.stuff(level);
        cover(switch (what) {
            case CARAMEL -> 0;
            case CHOCOLATE -> 1;
            case BERRY_SYRUP -> 2;
            case RAINBOW_NECTAR -> 3;
            default -> 4;
        }, 2);
        drying = 0;
        setXRot(0);
        held = now.out().spot();
        setPos(held);
        look(now.out().side());
        entityData.set(GLASS, now.out().isGlass(level));
        acts().start(OUT);
    }

    /** There is no way out of there any more, neither forward nor back. Then it is where it went in, or as near to that as there is room for it. */
    private void rescue(ServerLevel level) {
        Vec3 to = haven(level);
        if (to == null) return;                                                                                            // nowhere at all: it stays in there, and looks again in the next tick
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.3, getZ(), 6, 0.2, 0.2, 0.2, 0.02);
        setXRot(0);
        setPos(to);
        acts().stop();
        end();
    }

    private @Nullable Vec3 haven(ServerLevel level) {
        if (way == null) return position();
        for (BlockPos round : List.of(turned ? way.out().before() : way.in().before(), turned ? way.in().before() : way.out().before(), blockPosition())) {
            if (!level.isLoaded(round)) continue;
            BlockPos best = null;
            for (BlockPos p : BlockPos.betweenClosed(round.offset(-3, -2, -3), round.offset(3, 2, 3))) if (level.isLoaded(p) && PipeWays.firm(level, p) && (best == null || p.distSqr(round) < best.distSqr(round))) best = p.immutable();
            if (best != null) return Vec3.atBottomCenterOf(best);
        }
        BlockPos here = way.blocks().get(Math.min((int) gone, way.blocks().size() - 1));
        return !level.isLoaded(here) || PipeNet.joins(level.getBlockState(here)) ? null : Vec3.atBottomCenterOf(here);              // no pipe round it any more and no ground anywhere: then it falls
    }

    /** Where it is safe to be found again: before the hatch, and not in it. */
    @Nullable Vec3 safe() { return acts().is(RUN) && way != null ? (turned ? way.out() : way.in()).spot() : null; }

    @Override
    public void saveWithoutId(ValueOutput output) {
        super.saveWithoutId(output);
        Vec3 safe = safe();
        if (safe != null) output.store("Pos", Vec3.CODEC, safe);
    }

    // ------------------------------------------------------------------------- small things
    private void look(Direction way) {
        float yaw = way.toYRot();
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private void slide(@Nullable Vec3 a, Vec3 b, float t) {
        held = a == null || t >= 1 ? b : a.lerp(b, Mth.smoothstep(Math.max(0, t)));
        setPos(held);
    }

    /** Through the air: fast at first, and with what is left it slides a little. */
    private void fly(@Nullable Vec3 a, Vec3 b, float t) {
        held = a == null || t >= 1 ? b : a.lerp(b, 1 - (1 - Math.max(0, t)) * (1 - Math.max(0, t) * 0.6));
        setPos(held);
    }

    private void crumbs(ServerLevel level, int how) {
        int color = stuff() < 0 ? 0xE9EEEA : COLORS[stuff()];
        level.sendParticles(new DustParticleOptions(color, 1), getX(), getY() + 0.3, getZ(), how, 0.3, 0.2, 0.3, 0);
    }

    /** Somebody with hands. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!acts().is(STUCK) || other != null || !player.getItemInHand(hand).isEmpty()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel) {
            playSound(CaramelLife.POP.get(), 1, 1);
            from = position();
            acts().start(TUMBLE);
        }
        return InteractionResult.SUCCESS;
    }

    /** The end of it, whichever. */
    private void end() {
        PipeFerret was = other;
        untell();
        way = null;
        other = null;
        held = null;
        from = null;
        helper = turned = false;
        if (was != null && was.other == this) was.leftAlone();
    }

    private void leftAlone() {
        other = null;
        if (!helper) return;                                                                                                   // the one in the pipe gets out by itself
        errand().forget();
        if (acts().busy() && !acts().is(SHAKE) && !acts().is(OVER)) acts().stop();
        if (!acts().busy()) end();
        helper = false;
    }

    /** Somebody has struck the other one: it is over for both. Only whoever is in the pipe has to get out of there first. */
    private void frightened() {
        if (inPipe()) return;
        errand().forget();
        if (acts().busy()) acts().stop();
        end();
    }

    /** It has not got there, or it has had enough of it. */
    @Override
    protected void letItBe() {
        if (helper && other != null && other.acts().is(WAIT)) other.acts().start(SHAKE);
        end();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (other != null && (!other.isAlive() || other.isRemoved() || other.other != this)) leftAlone();
        if (helper && other != null && other.acts().is(EXHALE)) letItBe();
        if (!acts().busy() && !errand().busy()) {
            if (held != null || way != null) end();
            if (coat() > 0 && ++drying > DRIES) {
                drying = 0;
                crumbs(level, 6);
                cover(stuff(), coat() - 1);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (inPipe() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;                   // nobody gets at it in there
        Vec3 safe = safe();                                                                                                      // the blow ends the act, and then nobody knows any more
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            if (safe != null) setPos(safe);
            PipeFerret with = other != null && other.other == this ? other : null;
            end();
            if (with != null) with.frightened();
        }
        return hurt;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide()) end();
        super.remove(reason);
    }

    @Override
    public void travel(Vec3 input) {
        if (held == null) {
            super.travel(input);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        setPos(held);
        resetFallDistance();
    }

    @Override public boolean isPushable() { return held == null && super.isPushable(); }
    @Override public boolean isInWall() { return held == null && super.isInWall(); }
    /** In there nobody gets at it, and nobody sees a shadow of it either. */
    @Override public boolean isPickable() { return !inPipe() && super.isPickable(); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("coat", entityData.get(COAT));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(COAT, Math.clamp(input.getIntOr("coat", 0), 0, STUFF.length * 2 + 1));
    }
}
