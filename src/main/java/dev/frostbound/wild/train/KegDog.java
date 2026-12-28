package dev.frostbound.wild.train;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModItems;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildAnimal;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The dog of the pass. It smells when somebody is freezing, a long way off. Then it comes, whatever is in between, lies down against them and stays until they are warm again; and in the keg there is cocoa, and it is hot.
 *
 * <p>When nobody is freezing it looks for what else has been lost here: nine hats, one ski and half a sandwich. It digs until it has it, sneezes, and brings it to whoever is there.
 */
public class KegDog extends WildAnimal {
    static final Act SNIFF = Act.still("misc.sniff", 32), DIG = Act.still("misc.dig", 60), FIND = Act.still("misc.find", 40), SNEEZE = Act.still("misc.sneeze", 28), PUT = Act.still("misc.put", 24),
        PROUD = Act.looping("misc.proud", 80, true), LIE = Act.still("misc.lie", 24), WARM = Act.looping("misc.warm", 60, true), GIVE = Act.still("misc.give", 40), UP = Act.still("misc.up", 20),
        TRACK = Act.looping("misc.track", 32, false), WIND = Act.still("misc.wind", 40), RISE = Act.still("misc.rise", 14);
    private static final RawAnimation CARRY = RawAnimation.begin().thenLoop("misc.carry");
    static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/keg_dog_finds"));
    static final int MUGS = 3;
    /** How far it smells somebody, and how near it has to be to warm them. */
    private static final double SMELLS = 22, CLOSE = 2.3;
    private static final int LONGEST = 600;

    private int mugs = MUGS;
    private long filled = -1;
    /** Whom it has done with, and until when. */
    private final Map<UUID, Long> done = new HashMap<>();
    private @Nullable Player charge;
    private boolean given;
    private int lying;
    /** The snow it has its nose in. */
    private @Nullable BlockPos dug;
    /** Made while the object is: it must not get a value here. */
    private Scent scent;

    public KegDog(EntityType<? extends KegDog> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.STEP_HEIGHT, 1).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
            .add(Attributes.SAFE_FALL_DISTANCE, 6);
    }

    @Override protected Act[] repertoire() { return new Act[] {SNIFF, DIG, FIND, SNEEZE, PUT, PROUD, LIE, WARM, GIVE, UP, TRACK, WIND, RISE}; }

    /** With something in its mouth it goes with its head up, and does not pant. */
    @Override protected RawAnimation loop() { return getMainHandItem().isEmpty() ? super.loop() : CARRY; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new Rescue(this));
        goalSelector.addGoal(2, scent = new Scent(this));
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ItemTags.WOLF_FOOD); }

    // ------------------------------------------------------------------------- somebody is freezing
    /** So cold that one's hands do not obey any more, or badly hurt. */
    static boolean needs(Player p) { return p.isAlive() && !p.isSpectator() && !p.isCreative() && (WarmthManager.get(p) < WarmthManager.COLD || p.getHealth() <= Math.min(8, p.getMaxHealth() * 0.4F)); }

    private static boolean well(Player p) { return WarmthManager.get(p) >= 65 && p.getHealth() > Math.min(10, p.getMaxHealth() * 0.5F); }

    private @Nullable Player lost(ServerLevel level) {
        long now = level.getGameTime();
        done.values().removeIf(until -> until < now);
        Player best = null;
        for (ServerPlayer p : level.players()) {
            if (distanceToSqr(p) > SMELLS * SMELLS || !needs(p) || done.containsKey(p.getUUID())) continue;
            if (best == null || distanceToSqr(p) < distanceToSqr(best)) best = p;
        }
        if (best == null || distanceToSqr(best) < 6) return best;
        var way = getNavigation().createPath(best.blockPosition(), 1, 32);                                        // through a wall it cannot come. It asks again a little later
        if (way != null && way.canReach()) return best;
        done.put(best.getUUID(), now + 60);
        return null;
    }

    @Nullable Player charge() { return charge; }

    int mugs() { return mugs; }

    /** Somebody lies in the snow, and here it comes. As long as it is on its way nothing else counts. */
    private static final class Rescue extends Goal {
        private final KegDog dog;
        private int patience, look;

        Rescue(KegDog dog) {
            this.dog = dog;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (dog.isBaby() || dog.isLeashed() || dog.acts().busy() && !dog.acts().is(TRACK) || !(dog.level() instanceof ServerLevel level)) return false;
            if (dog.charge == null && --look <= 0) {
                look = 10;
                dog.charge = dog.lost(level);
                if (dog.charge != null) {
                    if (dog.distanceToSqr(dog.charge) > 25) dog.playSound(TrainLife.BARK.get(), 1.4F, 1);
                    dog.errand().forget();
                    dog.scent.lose();
                    dog.given = false;
                    dog.lying = 0;
                }
            }
            return dog.charge != null;
        }

        @Override public boolean canContinueToUse() { return dog.charge != null && !dog.acts().busy(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() { patience = 400; }

        @Override public void stop() { dog.getNavigation().stop(); }

        @Override
        public void tick() {
            Player p = dog.charge;
            if (p == null) return;
            if (--patience <= 0 || !p.isAlive() || p.level() != dog.level() || dog.distanceToSqr(p) > 900 || !dog.given && !needs(p) || dog.given && well(p)) {
                dog.enough(p, patience <= 0 ? 400 : 1200);
                return;
            }
            Vec3 place = dog.beside(p);
            double far = dog.position().distanceToSqr(place);
            if (far < 0.36 || dog.distanceToSqr(p) < 2.4 && dog.getNavigation().isDone()) {
                dog.getNavigation().stop();
                dog.lieDown(p);
                return;
            }
            dog.getLookControl().setLookAt(p, 30, 30);
            if (patience % 10 == 0 || dog.getNavigation().isDone()) {
                boolean way = far > 2.2 && dog.getNavigation().moveTo(place.x, place.y, place.z, 1.5);
                if (!way) dog.getMoveControl().setWantedPosition(place.x, place.y, place.z, 1.2);
            }
        }
    }

    /** Where one lies against somebody: the side of them on which there is ground, and the nearest of those. */
    private Vec3 beside(Player p) {
        Vec3 best = p.position();
        double near = Double.MAX_VALUE;
        for (int k = 0; k < 8; k++) {
            Vec3 at = p.position().add(Vec3.directionFromRotation(0, k * 45).scale(1.05));
            BlockPos under = BlockPos.containing(at.x, at.y - 0.4, at.z);
            if (!level().noBlockCollision(this, getDimensions(getPose()).makeBoundingBox(at).deflate(0.1, 0, 0.1).move(0, 0.55, 0)) || level().getBlockState(under).getCollisionShape(level(), under).isEmpty()) continue;
            double d = distanceToSqr(at);
            if (d < near) {
                near = d;
                best = at;
            }
        }
        return best;
    }

    /** Along them, not across, with the head where the hands are. First it turns, and then it lies down. */
    private void lieDown(Player p) {
        Vec3 to = p.position().subtract(position());
        float yaw = (float) (net.minecraft.util.Mth.atan2(to.z, to.x) * net.minecraft.util.Mth.RAD_TO_DEG);                 // they are on its left, or on its right, whichever is less of a turn
        float other = yaw + 180;
        if (net.minecraft.util.Mth.degreesDifferenceAbs(getYRot(), other) < net.minecraft.util.Mth.degreesDifferenceAbs(getYRot(), yaw)) yaw = other;
        if (Errand.turn(this, position().add(Vec3.directionFromRotation(0, yaw)))) acts().start(LIE);
    }

    private void enough(@Nullable Player p, int rest) {
        if (p != null) done.put(p.getUUID(), level().getGameTime() + rest);
        charge = null;
    }

    private void warm(ServerLevel level) {
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(CLOSE - 0.6, 1, CLOSE - 0.6))) {
            WarmthManager.add(p, 3);
            if (p.getHealth() < p.getMaxHealth() * 0.6F && lying % 60 == 0) p.heal(1);
        }
    }

    /** One for each, and the keg is not a well: three a day. */
    boolean pour(ServerLevel level, Player p) {
        refill(level);
        if (mugs <= 0) return false;
        mugs--;
        Vec3 from = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.95)).add(0, 0.5, 0), way = p.position().add(0, 0.6, 0).subtract(from);
        ItemEntity mug = new ItemEntity(level, from.x, from.y, from.z, new ItemStack(ModItems.HOT_COCOA_MUG.get()));
        mug.setDeltaMovement(way.scale(0.1).add(0, 0.15, 0));
        mug.setPickUpDelay(5);
        level.addFreshEntity(mug);
        playSound(TrainLife.POUR.get(), 0.9F, 1);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, from.x, from.y + 0.1, from.z, 4, 0.1, 0.1, 0.1, 0.01);
        return true;
    }

    private void refill(ServerLevel level) {
        long day = level.getGameTime() / 24000;
        if (day != filled) {
            if (filled >= 0) mugs = MUGS;
            filled = day;
        }
    }

    // ------------------------------------------------------------------------- what else has been lost
    private void sniff(BlockPos where) {
        dug = where;
        acts().start(SNIFF);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (acts().busy() || errand().busy() || scent.on() || isBaby() || !onGround()) return false;
        if (charge != null) return true;                                                                          // it is on its way to somebody: that is its scene
        if (!getMainHandItem().isEmpty()) return bring(level);
        for (int k = 0; k < 24; k++) {
            BlockPos p = blockPosition().offset(random.nextInt(15) - 7, 2, random.nextInt(15) - 7);
            for (int down = 0; down < 5; down++, p = p.below()) {
                if (!snow(level, p)) continue;
                BlockPos here = p;
                Vec3 place = Vec3.atBottomCenterOf(p), ahead = place.subtract(position()).multiply(1, 0, 1);
                if (scent.follow(level, place, () -> sniff(here))) return true;
                if (k > 15 && goThen(place, place.add(ahead.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : ahead.normalize()), () -> sniff(here))) {               // no room to wind: then straight there
                    acts().start(TRACK);
                    return true;
                }
                break;
            }
        }
        return false;
    }

    /** Snow under its feet, and nothing else: room for a dog, and nothing it would run its head into. */
    static boolean snow(ServerLevel level, BlockPos feet) {
        BlockState at = level.getBlockState(feet), ground = level.getBlockState(feet.below());
        if (!at.isAir() && !at.is(Blocks.SNOW) || !ground.isFaceSturdy(level, feet.below(), Direction.UP) || !level.getBlockState(feet.above()).isAir()) return false;
        return at.is(Blocks.SNOW) && at.getCollisionShape(level, feet).isEmpty() || ground.is(BlockTags.SNOW) && at.isAir();
    }

    private void find(ServerLevel level) {
        List<ItemStack> all = level.getServer().reloadableRegistries().getLootTable(FINDS).getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
            .withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT));
        setItemSlot(EquipmentSlot.MAINHAND, all.isEmpty() ? ItemStack.EMPTY : all.getFirst());
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
    }

    /** To whoever is nearest, but not onto their feet. If there is nobody it keeps it a while and puts it down. */
    private boolean bring(ServerLevel level) {
        Player p = level.getNearestPlayer(this, AUDIENCE);
        if (p == null || p.isSpectator()) {
            acts().start(PUT);
            return true;
        }
        Vec3 way = position().subtract(p.position()).multiply(1, 0, 1), spot = p.position().add(way.lengthSqr() < 0.01 ? new Vec3(1.7, 0, 0) : way.normalize().scale(1.7));
        if (distanceToSqr(p) < 6 || !goThen(new Vec3(spot.x, p.getY(), spot.z), p.position(), () -> acts().start(PUT))) {
            if (!errand().begin(position(), distanceToSqr(p) < 6 ? p.position() : null, 0.7, 1, 60, () -> acts().start(PUT), this::letItBe)) acts().start(PUT);
        }
        return true;
    }

    /** The nose comes up again. */
    @Override
    protected void letItBe() { if (acts().is(TRACK)) acts().stop(); }

    Scent scent() { return scent; }

    private void putDown(ServerLevel level) {
        ItemStack what = getMainHandItem();
        if (what.isEmpty()) return;
        Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.1)).add(0, 0.2, 0);
        ItemEntity one = new ItemEntity(level, at.x, at.y, at.z, what.copy());
        one.setDeltaMovement(Vec3.ZERO);
        one.setPickUpDelay(12);
        level.addFreshEntity(one);
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------------- how it is done
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        Vec3 nose = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.2));
        if (act == TRACK) {
            if (gone == 6 || gone == 20) playSound(TrainLife.SNIFF.get(), 0.5F, 1.1F);
        } else if (act == WIND) {
            if (gone == 13 || gone == 25) playSound(TrainLife.SNIFF.get(), 0.7F, 1.25F);
        } else if (act == SNIFF) {
            if (gone == 8 || gone == 19) playSound(TrainLife.SNIFF.get(), 0.8F, 1);
        } else if (act == DIG) {
            boolean digs = gone < 16 || gone >= 20 && gone < 36 || gone >= 40 && gone < 55;
            int each = gone < 16 ? 4 : gone < 36 ? 3 : 2;
            if (digs && gone % each == 0) {
                if (gone % 4 == 0) playSound(TrainLife.DIG.get(), 0.7F, 0.8F + gone * 0.008F);
                Vec3 back = Vec3.directionFromRotation(0, yBodyRot).scale(-1);
                for (int k = 0; k < 5; k++) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), nose.x, nose.y + 0.15, nose.z, 0, back.x + random.nextGaussian() * 0.25, 0.6, back.z + random.nextGaussian() * 0.25, 0.5);
            }
        } else if (act == FIND) {
            if (gone == 17 || gone == 24) level.sendParticles(ParticleTypes.POOF, nose.x, nose.y + 0.1, nose.z, 3, 0.2, 0.05, 0.2, 0.01);
            if (gone == 27) {
                find(level);
                playSound(TrainLife.FIND.get(), 1, 1);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), nose.x, nose.y + 0.2, nose.z, 24, 0.3, 0.1, 0.3, 0.15);
            }
        } else if (act == SNEEZE && gone == 11) {
            playSound(TrainLife.SNEEZE.get(), 1, 1);
            level.sendParticles(ParticleTypes.SNOWFLAKE, nose.x, nose.y + 0.8, nose.z, 12, 0.15, 0.1, 0.15, 0.06);
        } else if (act == PUT && gone == 9) {
            boolean had = !getMainHandItem().isEmpty();
            putDown(level);
            if (had) Advances.grant(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(8)), "lost_and_found");
        } else if (act == PROUD) {
            if (gone % 8 == 2) playSound(TrainLife.PROUD.get(), 0.4F, 1);
            if (gone % 30 == 5) level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.6, getZ(), 1, 0.3, 0.1, 0.3, 0);
        } else if (act == LIE && gone == 15) playSound(TrainLife.LIE.get(), 0.8F, 1);
        else if (act == WARM || act == GIVE) {
            lying++;
            if (lying % 20 == 0) warm(level);
            if (act == GIVE && gone == 15 && charge != null) {
                pour(level, charge);
                if (charge instanceof ServerPlayer p) Advances.grant(List.of(p), "found_by_the_keg");
            }
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == TRACK) {
            if (scent.on() || errand().busy()) acts().start(TRACK);
        } else if (act == SNIFF) acts().start(DIG);
        else if (act == DIG) acts().start(FIND);
        else if (act == FIND) acts().start(SNEEZE);
        else if (act == SNEEZE) bring(level);
        else if (act == PUT) acts().start(PROUD);
        else if (act == PROUD) acts().start(RISE);
        else if (act == LIE) {
            refill(level);
            acts().start(given || mugs <= 0 || charge == null ? WARM : GIVE);
            given = true;
        } else if (act == GIVE) acts().start(WARM);
        else if (act == WARM) {
            if (charge == null || well(charge) || lying > LONGEST) {
                enough(charge, 1200);
                acts().start(UP);
            } else acts().start(WARM);
        }
    }

    /** It digs where there is snow, and lies beside somebody who is there. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == SNIFF || act == DIG || act == FIND) return dug == null || snow(level, dug);
        return act != LIE && act != WARM && act != GIVE || charge != null && charge.isAlive() && charge.level() == level && (act != WARM || distanceToSqr(charge) <= 9);
    }

    /** They have got up and gone on. So does it. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        super.brokenOff(level, act);
        if ((act == WARM || act == GIVE) && onGround()) acts().start(UP);
    }

    /** Whoever strikes it does not want it there, and it leaves them alone for a minute. If it was somebody else it comes back to them, but not at once. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (!hurt) return false;
        scent.lose();
        if (charge != null) enough(charge, source.getEntity() == charge ? 1200 : 200);
        return true;
    }

    /** Hurt, or called away: what it carried lies there. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 20 == 0) refill(level);
        if (charge != null && (charge.isRemoved() || !charge.isAlive())) charge = null;
        if (!getMainHandItem().isEmpty() && !acts().busy() && !errand().busy()) putDown(level);
    }

    /** An empty hand held out to it: one more from the keg, if there is one. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).isEmpty() && hand == InteractionHand.MAIN_HAND && !isBaby() && WarmthManager.get(player) < WarmthManager.CHILLY) {
            if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            if (pour(level, player)) return InteractionResult.SUCCESS_SERVER;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected boolean inTheMood() { return super.inTheMood() && charge == null && !scent.on(); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Mugs", mugs);
        output.putLong("Filled", filled);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        mugs = input.getIntOr("Mugs", MUGS);
        filled = input.getLongOr("Filled", -1L);
    }
}
