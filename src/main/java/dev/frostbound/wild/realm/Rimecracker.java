package dev.frostbound.wild.realm;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.patchwork.Falls;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * He was sent for to crack one nut, at eight minutes to twelve, and then it got cold. The nut is still between his teeth.
 *
 * <p>The lever on his back goes up, creaking, and with it his jaw. He comes with his mouth wide open, and what he wants is the blade. Whoever strikes at him now has it between his teeth ({@link Bitten}: it never leaves its
 * owner); whoever waits until he has bitten on nothing strikes shut teeth, and a piece of the ice comes off. If nobody frees the blade he strikes with it himself, badly, and spits it out. It is free at once when a friend pulls
 * the lever, when there is a walnut for him, when it hurts enough, or when its owner simply lets it fall.
 */
public class Rimecracker extends WildMonster {
    static final Act RAISE = Act.still("attack.raise", 24), GAPE = Act.looping("attack.gape", 44, false), SNAP = Act.still("attack.snap", 10), SHUT = Act.still("attack.shut", 38), CRACK = Act.still("attack.crack", 14),
        CATCH = Act.still("attack.catch", 16), CHOP = Act.still("attack.chop", 30), SPIT = Act.still("attack.spit", 16), JAM = Act.still("attack.jam", 60), PULLED = Act.still("misc.pulled", 44),
        BUTT = Act.moving("attack.butt", 16);
    private static final RawAnimation HOLD = RawAnimation.begin().thenLoop("misc.hold");
    private static final EntityDataAccessor<ItemStack> SHOWN = SynchedEntityData.defineId(Rimecracker.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> WHOSE = SynchedEntityData.defineId(Rimecracker.class, EntityDataSerializers.INT), CRACKS = SynchedEntityData.defineId(Rimecracker.class, EntityDataSerializers.INT);
    /** In which tick his teeth meet, his forehead arrives, the blade comes down, and it falls out of his mouth. */
    static final int BITE = 3, KNOCK = 7, DOWN = 19, OUT = 6;
    /** How far his mouth reaches, and how far the owner of a blade can get before he has lost it. */
    private static final double REACH = 2.5;
    static final int TETHER = 14;
    /** For how long he keeps a blade at most, how often he strikes with it, and how much has to hurt him for his mouth to open. */
    static final int KEEPS = 200, CHOPS = 2;
    private static final float ENOUGH = 7;
    /** So many pieces come off him. */
    static final int PIECES = 3;

    private @Nullable UUID owner;
    /** The very stack that lies in its owner's inventory, not a copy. Never saved, never dropped, never given to anybody. */
    private @Nullable ItemStack blade;
    private int held, chops, oiled;
    private float felt;
    private boolean nut, struck;

    public Rimecracker(EntityType<? extends Rimecracker> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, -1);
        xpReward = 10;
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 20)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {RAISE, GAPE, SNAP, SHUT, CRACK, CATCH, CHOP, SPIT, JAM, PULLED, BUTT}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SHOWN, ItemStack.EMPTY);
        data.define(WHOSE, -1);
        data.define(CRACKS, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
    }

    @Override protected RawAnimation loop() { return shown().isEmpty() ? IDLE : HOLD; }

    @Override protected int rest() { return 90 + random.nextInt(50); }

    /** What everybody sees between his teeth: a picture. */
    public ItemStack shown() { return entityData.get(SHOWN); }

    /** The number of the one it belongs to, or -1. */
    public int whose() { return entityData.get(WHOSE); }

    /** How many pieces of ice are off. */
    public int cracks() { return entityData.get(CRACKS); }

    @Nullable ItemStack blade() { return blade; }

    Vec3 mouth() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.75)).add(0, 1.75, 0); }

    // ------------------------------------------------------------------------- his mouth opens
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 4 && far < 90 && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (getTarget() == null || blade != null || !onGround()) return false;
        errand().forget();
        acts().start(RAISE);
        return true;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (acts().is(GAPE)) acts().start(SNAP);
        else if (!acts().busy()) acts().start(blade == null ? BUTT : CHOP);
        return true;
    }

    /** He opens his mouth for somebody. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (act != RAISE && act != GAPE || getTarget() != null && getTarget().isAlive());
    }

    @Override public void brokenOff(ServerLevel level, Act act) { dropNut(level); }

    /** A walnut he has not got round to cracking falls out as it was. */
    private void dropNut(ServerLevel level) {
        if (!nut) return;
        nut = false;
        spawnAtLocation(level, new ItemStack(RealmLife.WALNUT.get()));
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == RAISE) {
            if (getTarget() != null) face(getTarget());
            if (gone % 6 == 0) playSound(RealmLife.CREAK.get(), 1.2F, 0.6F + gone * 0.02F);
        } else if (act == GAPE) {
            struck = false;
            if (gone % 20 == 10) playSound(RealmLife.CREAK.get(), 0.8F, 1.1F);
            if (gone > 4 && getTarget() != null && within(getTarget(), 1.9)) acts().start(SNAP);
        } else if (act == SNAP && gone == BITE) bite(level);
        else if (act == BUTT && gone == KNOCK) blow(level, 1, 2.2);
        else if (act == CHOP) {
            if (gone < 12 && getTarget() != null) face(getTarget());
            if (gone == 8) playSound(RealmLife.CREAK.get(), 1, 0.8F);
            if (gone == DOWN) {
                playSound(RealmLife.CHOP.get(), 1, 0.7F);
                blow(level, 1.35, 2.9);                                                                               // the blade itself does not suffer from it
            }
        } else if (act == SPIT && gone == OUT) {
            letGo();
            playSound(RealmLife.SPIT.get(), 1, 0.9F);
        } else if (act == JAM && gone > 16 && gone < 40 && gone % 5 == 0) {
            playSound(RealmLife.GRIND.get(), 0.9F, 0.7F + random.nextFloat() * 0.2F);
            ice(level, 2, 1.8);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == RAISE) {
            acts().start(GAPE);
            playSound(RealmLife.LEVER.get(), 1, 0.7F);
        } else if (act == GAPE) acts().start(SNAP);
        else if (act == SNAP) acts().start(SHUT);
        else if (act == CHOP && ++chops >= CHOPS) acts().start(SPIT);
        else if (act == JAM && nut) {                                                                                 // it was a hard one. But that is his trade
            nut = false;
            playSound(RealmLife.CRACK.get(), 1, 1.3F);
            spawnAtLocation(level, new ItemStack(RealmLife.WALNUT_HALVES.get()));
        }
    }

    private boolean within(LivingEntity one, double far) { return one.distanceToSqr(this) < Mth.square(far + one.getBbWidth() / 2) && hasLineOfSight(one); }

    /** Nobody is thrown off anything by him: he does not push. */
    private void blow(ServerLevel level, double times, double reach) {
        for (LivingEntity one : Blows.before(this, reach, 80)) if (hasLineOfSight(one)) Falls.hurt(level, this, one, times);
    }

    private void bite(ServerLevel level) {
        playSound(RealmLife.SNAP.get(), 1.3F, 0.8F);
        List<LivingEntity> near = Blows.before(this, REACH, 90).stream().filter(this::hasLineOfSight).toList();
        LivingEntity one = near.contains(getTarget()) ? getTarget() : near.isEmpty() ? null : near.getFirst();
        if (one == null) return;
        ItemStack with = one.getMainHandItem();
        if (one.isBlocking() && facedBy(one)) jam(level);                                                             // a shield is a very hard nut
        else if (with.is(RealmLife.WALNUT.get()) && one instanceof Player player) crackThis(level, player, with);
        else if (with.is(RealmLife.HARD)) jam(level);
        else if (one instanceof ServerPlayer player && wants(player, with)) seize(level, player, with);
        else Falls.hurt(level, this, one, 1);
    }

    private boolean facedBy(LivingEntity one) { return position().subtract(one.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, one.getYRot())) > 0; }

    // ------------------------------------------------------------------------- and has something between his teeth
    /** Anything one fights or digs with. From whom it costs nothing he does not want it, and nobody loses the use of two. */
    private boolean wants(ServerPlayer player, ItemStack with) {
        return blade == null && !player.isCreative() && !player.isSpectator() && Bitten.by(player) == null && !with.isEmpty() && (with.isDamageableItem() || with.has(DataComponents.WEAPON) || with.has(DataComponents.TOOL));
    }

    private void seize(ServerLevel level, ServerPlayer player, ItemStack with) {
        blade = with;
        owner = player.getUUID();
        held = chops = 0;
        felt = 0;
        entityData.set(SHOWN, with.copy());
        entityData.set(WHOSE, player.getId());
        Bitten.hold(player, this);
        player.stopUsingItem();
        player.getCooldowns().addCooldown(with, KEEPS + CHOP.ticks() + SPIT.ticks());                                 // so that one sees in the hotbar which one it is
        player.sendOverlayMessage(Component.translatable("message.frostbound.blade_bitten"));
        setTarget(player);
        acts().start(CATCH);
        playSound(RealmLife.SEIZE.get(), 1.3F, 0.8F);
    }

    /** His mouth is empty again, whatever the reason. Nothing is given back, for nothing was taken. */
    void letGo() {
        if (blade == null) return;
        ItemStack was = shown();
        UUID who = owner;
        blade = null;
        owner = null;
        entityData.set(SHOWN, ItemStack.EMPTY);
        entityData.set(WHOSE, -1);
        if (who == null) return;
        Bitten.forget(who, this);
        if (level() instanceof ServerLevel level && level.getServer().getPlayerList().getPlayer(who) instanceof ServerPlayer player) {
            player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(was));
        }
    }

    /** Is it still where it was: with somebody who lives, in this world, not far away? */
    private boolean stillHas(ServerLevel level) {
        return blade != null && !blade.isEmpty() && owner != null && level.getPlayerByUUID(owner) instanceof ServerPlayer player && player.isAlive() && !player.isRemoved() && !player.isCreative() && !player.isSpectator()
            && player.distanceToSqr(this) < TETHER * TETHER && carries(player, blade);
    }

    private static boolean carries(Player player, ItemStack what) {
        for (int k = 0; k < player.getInventory().getContainerSize(); k++) if (player.getInventory().getItem(k) == what) return true;
        return player.containerMenu.getCarried() == what;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (oiled > 0) oiled--;
        if (blade == null) return;
        if (!stillHas(level)) {
            letGo();
            acts().start(SHUT);
            struck = false;
        } else if (++held > KEEPS && !acts().busy()) acts().start(SPIT);
    }

    // ------------------------------------------------------------------------- a hard one
    private void jam(ServerLevel level) {
        letGo();
        errand().forget();
        acts().start(JAM);
        playSound(RealmLife.CRACK.get(), 1.2F, 0.6F);
        ice(level, 6, 1.8);
    }

    /** He has waited so long for one. */
    private void crackThis(ServerLevel level, Player from, ItemStack walnut) {
        walnut.consume(1, from);
        nut = true;
        jam(level);
    }

    private void pull(ServerLevel level) {
        letGo();
        errand().forget();
        oiled = 160;
        acts().start(PULLED);
        playSound(RealmLife.LEVER.get(), 1.4F, 0.9F);
        ice(level, 8, 1.2);
    }

    /** From behind one gets at the lever. A walnut he takes from any side, and whatever he has in his mouth falls out. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack with = player.getItemInHand(hand);
        boolean gift = with.is(RealmLife.WALNUT.get()) && !acts().is(JAM), lever = hand == InteractionHand.MAIN_HAND && behind(player.position()) && !acts().is(PULLED) && !acts().is(JAM);
        if (!gift && !lever) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            if (gift) crackThis(level, player, with);
            else if (oiled <= 0) pull(level);
            else playSound(RealmLife.CREAK.get(), 0.8F, 1.4F);                                                        // so soon it does not move
        }
        return InteractionResult.SUCCESS;
    }

    private boolean behind(Vec3 from) { return from.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) < -0.3; }

    private boolean before(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        return from != null && from.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.2;
    }

    // ------------------------------------------------------------------------- what it is to strike him
    /**
     * What a strike is, as long as his mouth is open: with a blade, he has it, and it has not hurt him. With the bare hand it hurts, and he has bitten one's fingers. An arrow or anything thrown flies in and he shuts his mouth on
     * it; a trident is too big, and he chokes on it (it falls down beside him as ever). A stone or a walnut in the hand makes his jaw jam. Whatever comes from behind only hurts.
     */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity what = source.getDirectEntity();
        if (acts().is(GAPE) && what != null && before(source)) {
            if (what instanceof ServerPlayer player && what == source.getEntity()) {
                ItemStack with = player.getMainHandItem();
                if (with.is(RealmLife.WALNUT.get())) {
                    crackThis(level, player, with);
                    return false;
                }
                if (with.is(RealmLife.HARD)) jam(level);
                else if (wants(player, with)) {
                    seize(level, player, with);
                    return false;
                } else {
                    playSound(RealmLife.SNAP.get(), 1.3F, 0.9F);
                    if (with.isEmpty() && Blows.victim(this, player)) Falls.hurt(level, this, player, 0.5);
                    acts().start(SHUT);
                    return super.hurtServer(level, source, amount);
                }
            } else if (what instanceof ThrownTrident) jam(level);
            else if (what instanceof Projectile) {
                playSound(RealmLife.SNAP.get(), 1.3F, 0.9F);
                acts().start(SHUT);
                return super.hurtServer(level, source, amount);
            }
        }
        boolean teeth = acts().is(SHUT) && !struck && amount > 0 && what != null;
        boolean hurt = super.hurtServer(level, source, teeth ? amount * 1.5F + 2 : acts().is(JAM) || acts().is(PULLED) ? amount * 1.5F : amount);
        if (!hurt) return false;
        if (teeth) {
            struck = true;
            entityData.set(CRACKS, Math.min(PIECES, cracks() + 1));
            playSound(RealmLife.CRACK.get(), 1.3F, 0.9F);
            ice(level, 24, 1.6);
            if (isAlive()) acts().start(CRACK);
        }
        if (blade != null && isAlive() && (felt += amount) >= ENOUGH) {
            letGo();
            acts().start(CRACK);
            playSound(RealmLife.SPIT.get(), 1, 0.8F);
        }
        return true;
    }

    private void ice(ServerLevel level, int count, double high) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), getX(), getY() + high, getZ(), count, 0.3, 0.4, 0.3, 0.08);
    }

    private void face(LivingEntity one) {
        float yaw = (float) (Mth.atan2(one.getZ() - getZ(), one.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 14));
        yBodyRot = yHeadRot = getYRot();
    }

    // ------------------------------------------------------------------------- the ice falls
    @Override
    public void die(DamageSource source) {
        letGo();
        boolean first = !dead;
        super.die(source);
        if (!first || !dead || !(level() instanceof ServerLevel level) || getY() < level.getMinY()) return;
        dropNut(level);
        ice(level, 70, 1.4);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.4, getZ(), 24, 0.4, 0.7, 0.4, 0.05);
        playSound(RealmLife.THAW.get(), 1.4F, 0.8F);
        ThawedGuard one = RealmLife.THAWED_GUARD.get().create(level, EntitySpawnReason.CONVERSION);
        if (one == null) return;
        one.snapTo(getX(), getY(), getZ(), yBodyRot, 0);
        one.freedBy(source.getEntity() instanceof Player player ? player : getLastHurtByPlayer());
        level.addFreshEntity(one);
    }

    /** What falls over is ice, and it has fallen already. Somebody else stands there. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel && !isRemoved()) remove(RemovalReason.KILLED);
    }

    @Override
    public void remove(RemovalReason reason) {
        letGo();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("cracks", cracks());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(CRACKS, Math.clamp(input.getIntOr("cracks", 0), 0, PIECES));
    }
}
