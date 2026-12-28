package dev.frostbound.wild.parish;

import dev.frostbound.citadel.Advances;
import dev.frostbound.keeper.HeadstoneBlock;
import dev.frostbound.keeper.KeeperBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * There is no sexton anymore, so somebody has to do it. It digs in the snow until it has found something: a button, a berry, half a cookie. That it carries to a grave, puts it down, puts it straight, steps back in its mind, and
 * bows, for a long time and very low. While it does, the snow slides off the stone onto its head. It does not let that disturb it. Only when it is done it looks round whether anybody has seen it.
 *
 * <p>Whoever bows too, that is: sneaks, gets a nod. It gives something away once a day; the other times it only comes to look after things. Where there is no grave it keeps what it has found for later.
 */
public class SextonCrow extends WildAnimal {
    static final Act DIG = Act.still("misc.dig", 64), LAY = Act.still("misc.lay", 40), TIDY = Act.still("misc.tidy", 60), BOW = Act.still("misc.bow", 88), SHAKE = Act.still("misc.shake", 52), NOD = Act.still("misc.nod", 28),
        BURY = Act.still("misc.bury", 100);
    private static final List<Item> FINDS = List.of(Items.OAK_BUTTON, Items.SWEET_BERRIES, Items.COOKIE, Items.IRON_NUGGET, Items.WHEAT_SEEDS, Items.FEATHER, Items.GLOW_BERRIES, Items.STONE_BUTTON);
    /** How far it goes for a grave, and how far from the middle of the stone it stands. */
    private static final int REACH = 14;
    static final double BEFORE = 1.32;
    /** How high the top of its head is while it bows. */
    private static final double CROWN = 0.5;
    private static final int FOUND = 45, DROPS = 22, SNOW = 44, DAY = 24000;

    /** The stone it has in mind, and the thing that lies there now. */
    private @Nullable BlockPos grave;
    private @Nullable ItemEntity gift;
    /** Whom it nods to. */
    private @Nullable ServerPlayer mourner;
    private long lastGift = -1;
    private final Set<UUID> bowed = new HashSet<>();

    public SextonCrow(EntityType<? extends SextonCrow> type, Level level) {
        super(type, level);
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {DIG, LAY, TIDY, BOW, SHAKE, NOD, BURY}; }
    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.BREAD) || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.WHEAT_SEEDS); }
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    @Nullable BlockPos grave() { return grave; }
    @Nullable ItemEntity gift() { return gift; }

    // ------------------------------------------------------------------------- where it goes
    @Override
    public boolean perform(ServerLevel level) {
        if (acts().busy() || errand().busy() || !onGround()) return false;
        bowed.clear();
        mourner = null;
        gift = null;
        if (lastGift < 0 || level.getGameTime() - lastGift >= DAY || lastGift > level.getGameTime()) {
            acts().start(DIG);
            return true;
        }
        return visit(level, false);                                                                               // today it has already brought something
    }

    /** The next grave it can get to. It has to be one of the old ones: nobody lies under the others. */
    private boolean visit(ServerLevel level, boolean brings) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos from = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-REACH, -3, -REACH), from.offset(REACH, 3, REACH))) if (old(level.getBlockState(p))) all.add(p.immutable());
        all.sort(Comparator.comparingDouble(p -> p.distSqr(from)));
        int tried = 0;
        for (BlockPos stone : all) {
            Direction front = level.getBlockState(stone).getValue(HeadstoneBlock.FACING);
            BlockPos p = stone.relative(front);
            double y = Room.ground(level, p.getX() + 0.5, stone.getY(), p.getZ() + 0.5);
            if (!Double.isFinite(y) || Math.abs(y - stone.getY()) > 0.6 || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
            boolean slab = !level.getBlockState(p).getCollisionShape(level, p).isEmpty() && y > stone.getY() + 0.3;
            Vec3 spot = Vec3.atBottomCenterOf(stone).add(Vec3.atLowerCornerOf(front.getUnitVec3i()).scale(BEFORE)).with(Direction.Axis.Y, slab ? Math.ceil(y) : y);
            if (errand().begin(spot, Vec3.atCenterOf(stone), 0.3, 1.1, 200, () -> {                               // on its own feet to where it is going to stand, and not pushed there afterward
                if (!old(level.getBlockState(stone))) {                                                           // somebody has taken it away in the meantime
                    letItBe();
                    return;
                }
                grave = stone;
                acts().start(brings ? LAY : TIDY);
            }, this::letItBe)) return true;
            if (++tried >= 8) break;
        }
        return false;
    }

    static boolean old(BlockState state) { return state.is(KeeperBlocks.WEATHERED_HEADSTONE) && state.getValue(HeadstoneBlock.CARVED); }

    /** The stone, the thing it straightens, and whoever it nods to have to be there. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if ((act == LAY || act == TIDY || act == BOW) && (grave == null || !old(level.getBlockState(grave)))) return false;
        if (act == TIDY && gone < 35 && gift != null && !gift.isAlive() && level.getEntitiesOfClass(ItemEntity.class, gift.getBoundingBox().inflate(0.6)).isEmpty()) return false;      // two of the same become one
        return act != NOD || mourner != null && mourner.isAlive() && !mourner.isRemoved() && mourner.level() == level && mourner.distanceToSqr(this) < 14 * 14;
    }

    /** Something has come between. What it has in its beak falls into the snow. */
    @Override
    protected void letItBe() {
        grave = null;
        mourner = null;
        ItemStack held = getMainHandItem();
        if (held.isEmpty()) return;
        setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (level() instanceof ServerLevel level) give(level, held, position().add(getForward().multiply(0.4, 0, 0.4)).add(0, 0.3, 0));
    }

    private void give(ServerLevel level, ItemStack what, Vec3 at) {
        gift = new ItemEntity(level, at.x, at.y, at.z, what.copyWithCount(1), 0, 0, 0);
        gift.setPickUpDelay(60);
        level.addFreshEntity(gift);
        lastGift = level.getGameTime();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            errand().forget();
            getNavigation().stop();
            letItBe();
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!acts().busy() && !errand().busy() && !getMainHandItem().isEmpty()) letItBe();                         // it was saved in the middle of it
    }

    // ------------------------------------------------------------------------- what it does there
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (grave != null && (act == LAY || act == TIDY || act == BOW) && old(level.getBlockState(grave))) stand(level);
        if (act == DIG) {
            if (gone == 21 || gone == 26 || gone == 32 || gone == 40) {
                playSound(ParishLife.PECK.get(), 0.7F, 0.9F + gone * 0.008F);
                snow(level, beak(0.1), 7);
            }
            if (gone == FOUND) {
                setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(FINDS.get(random.nextInt(FINDS.size()))));
                playSound(ParishLife.FIND.get(), 0.9F, 1);
                snow(level, beak(0.3), 14);
            }
        } else if (act == LAY && gone == DROPS) {
            ItemStack held = getMainHandItem();
            setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (!held.isEmpty()) give(level, held, beak(0.12));
            playSound(ParishLife.LAY.get(), 0.6F, 1);
        } else if (act == TIDY) {
            if (gone == 30) playSound(ParishLife.PUSH.get(), 0.6F, 1);
            if (gone >= 31 && gone < 35 && gift != null && gift.isAlive()) gift.setPos(gift.position().add(Vec3.directionFromRotation(0, getYRot() + 90).scale(0.03)));
        } else if (act == BOW) bows(level, gone);
        else if (act == SHAKE) {
            if (gone == 34) playSound(ParishLife.SHAKE.get(), 0.8F, 1);
            if (gone >= 34 && gone < 42 && gone % 2 == 0) snow(level, position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.3)).add(0, 0.95, 0), 7);       // where the cap of snow is
        } else if (act == BURY) {
            if (gone == 16) {
                ItemStack held = getMainHandItem();
                if (!held.isEmpty()) level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, held.getItem()), beak(0.1).x, beak(0.1).y, beak(0.1).z, 5, 0.05, 0.02, 0.05, 0.02);
                setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                playSound(ParishLife.LAY.get(), 0.6F, 1);
            }
            if (gone == 27 || gone == 34) playSound(ParishLife.PUSH.get(), 0.5F, 1.1F);
            if (gone == 53 || gone == 59) {
                playSound(ParishLife.PAT.get(), 0.8F, 1);
                snow(level, position(), 6);
            }
        }
    }

    private void bows(ServerLevel level, int gone) {
        if (gone == 14) playSound(ParishLife.BOW.get(), 0.6F, 1);
        if (gone >= 24) for (ServerPlayer one : level.players()) if (one.isShiftKeyDown() && !one.isSpectator() && one.distanceToSqr(this) < 8 * 8) bowed.add(one.getUUID());
        if (gone >= SNOW - 6 && gone < SNOW && grave != null) {
            double t = (gone - SNOW + 6) / 6.0;
            Vec3 top = Vec3.atBottomCenterOf(grave).add(0, 1, 0), head = beak(CROWN), at = top.lerp(head, t);
            snow(level, at, 5);
        }
        if (gone == SNOW) {
            playSound(ParishLife.PLOP.get(), 1.2F, 1);
            snow(level, beak(CROWN), 16);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "with_all_respect");
        }
    }

    /** Its beak is where the thing is to lie: a little before the stone, in the middle. */
    private void stand(ServerLevel level) {
        Direction front = level.getBlockState(grave).getValue(HeadstoneBlock.FACING);
        Vec3 want = Vec3.atBottomCenterOf(grave).add(Vec3.atLowerCornerOf(front.getUnitVec3i()).scale(BEFORE)), off = want.subtract(position()).multiply(1, 0, 1);
        if (off.lengthSqr() > 1.0E-4) move(MoverType.SELF, off.scale(Math.min(1, 0.07 / off.length())));
        setYRot(front.getOpposite().toYRot());
        setXRot(0);
        yBodyRot = yHeadRot = getYRot();
    }

    private Vec3 beak(double high) { return position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.55)).add(0, high, 0); }

    private static void snow(ServerLevel level, Vec3 at, int how) { level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), at.x, at.y, at.z, how, 0.1, 0.05, 0.1, 0.05); }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == DIG) {
            if (!visit(level, true)) acts().start(BURY);
        } else if (act == LAY) acts().start(TIDY);
        else if (act == TIDY) acts().start(BOW);
        else if (act == BOW) acts().start(SHAKE);
        else if (act == SHAKE) {
            grave = null;
            for (ServerPlayer one : level.players()) {
                if (!bowed.contains(one.getUUID()) || one.distanceToSqr(this) > 10 * 10) continue;
                mourner = one;
                errand().begin(position(), one.position(), 0.7, 1, 60, () -> acts().start(NOD), this::letItBe);           // it turns round to them first, in its own time
                break;
            }
            bowed.clear();
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("last_gift", lastGift);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        lastGift = input.getLongOr("last_gift", -1);
    }
}
