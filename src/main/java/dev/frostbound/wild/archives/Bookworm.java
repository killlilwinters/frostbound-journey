package dev.frostbound.wild.archives;

import dev.frostbound.citadel.Advances;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It has read a great deal, in its way. It gets up before a shelf and looks for something suitable, takes it out, opens it, and begins at the beginning. The covers go back to where they were, and nobody has seen anything. Then it
 * gets the hiccups. It is astonished every time at what comes up.
 *
 * <p>The book is its own affair: the shelf is as full afterward as it was before.
 */
public class Bookworm extends WildAnimal {
    static final Act BROWSE = Act.still("misc.browse", 48), TAKE = Act.still("misc.take", 48), EAT = Act.still("misc.eat", 72), PUT_BACK = Act.still("misc.put_back", 52), HICCUP = Act.still("misc.hiccup", 64), READ = Act.still("misc.read", 60);
    static final int WORDS = 6, PAGES = 6;
    private static final int REACH = 9;
    /** How far from the middle of the shelf it stands, so that there is room for the book between them. The animation counts on it: the hole that the book leaves is as far away as that. */
    private static final double OFF = 1.8;

    private @Nullable BlockPos shelf;
    /** Where exactly it stands for that. */
    private Vec3 spot = Vec3.ZERO;
    private @Nullable WrittenWord word;

    public Bookworm(EntityType<? extends Bookworm> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.18).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {BROWSE, TAKE, EAT, PUT_BACK, HICCUP, READ}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.PAPER) || stack.is(Items.BOOK); }

    @Nullable WrittenWord word() { return word; }

    // ------------------------------------------------------------------------- where to
    /** Full shelves only. On a lectern one would see that the book is still lying there while it eats it. */
    static boolean hasBooks(BlockState state) { return state.is(ArchiveBlocks.FROSTED_BOOKSHELF.get()) || state.is(ArchiveBlocks.MOSSY_ARCHIVE_BOOKSHELF.get()) || state.is(Blocks.BOOKSHELF); }

    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround()) return false;
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 1, REACH)) {
            if (!hasBooks(level.getBlockState(p))) continue;
            BlockPos it = p.immutable();
            for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
                if (!Footing.stands(level, it.relative(d), 2) || !Footing.stands(level, it.relative(d, 2), 2)) continue;
                Vec3 middle = Vec3.atBottomCenterOf(it), at = middle.add(d.getStepX() * OFF, 0, d.getStepZ() * OFF);
                if (errand().begin(at, middle, 0.4, 1.1, 200, () -> begin(it, at), this::letItBe)) return true;
                if (++tried == 4) return false;
            }
        }
        return false;
    }

    private void begin(BlockPos it, Vec3 at) {
        shelf = it;
        spot = at;
        acts().start(BROWSE);
    }

    // ------------------------------------------------------------------------- the play
    /** Without a floor before the shelf it does not reach the books. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (shelf == null || Footing.stands(level, BlockPos.containing(spot), 1)); }

    private Vec3 mouth() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.95)).add(0, 0.25, 0); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (shelf != null && gone == 0 && act != READ && act != BROWSE) {
            Vec3 to = Vec3.atBottomCenterOf(shelf);
            float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
        if ((act == BROWSE || act == TAKE || act == PUT_BACK && gone < 29) && (shelf == null || !hasBooks(level.getBlockState(shelf)))) {
            acts().stop();                                                                                         // somebody has taken the whole shelf away
            return;
        }
        if (act == BROWSE) {
            if (gone < 14 && shelf != null) {
                Vec3 off = spot.subtract(position()).multiply(1, 0, 1);                                       // the last few steps, exactly to where it has to stand
                if (off.lengthSqr() > 1.0E-6) move(MoverType.SELF, off.scale(Math.min(1, 0.04 / off.length())));
                Errand.turn(this, Vec3.atBottomCenterOf(shelf));
            }
            if (gone == 16 || gone == 30) playSound(ArchivesLife.HUM.get(), 0.5F, gone == 16 ? 0.95F : 1.05F);
            if (gone == 40) playSound(ArchivesLife.ADJUST.get(), 0.5F, 1);
        } else if (act == TAKE) {
            if (gone == 13) playSound(ArchivesLife.PULL.get(), 0.9F, 1);
            if (gone == 30) playSound(ArchivesLife.PUT.get(), 0.6F, 0.7F);
            if (gone == 36) playSound(ArchivesLife.OPEN.get(), 0.9F, 1);
        } else if (act == EAT) {
            if (gone >= 7 && (gone - 7) * 10 % 76 < 10 && gone < 62) {
                playSound(ArchivesLife.BITE.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
                Vec3 at = mouth();
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.PAPER), at.x, at.y, at.z, 4, 0.12, 0.06, 0.12, 0.03);
            }
        } else if (act == PUT_BACK) {
            if (gone == 6) playSound(ArchivesLife.OPEN.get(), 0.7F, 0.8F);
            if (gone == 28) playSound(ArchivesLife.PUT.get(), 0.9F, 1);
        } else if (act == HICCUP) {
            int which = gone == 11 ? 1 : gone == 29 ? 2 : gone == 49 ? 3 : 0;
            if (which > 0) hiccup(level, which);
        } else if (act == READ) {
            if (gone == 11) playSound(ArchivesLife.ADJUST.get(), 0.5F, 1.1F);
            if (gone == 47) playSound(ArchivesLife.HUM.get(), 0.6F, 1.2F);
            if (gone == 50) seen(level);
        }
    }

    private void hiccup(ServerLevel level, int which) {
        playSound(ArchivesLife.HICCUP.get(), 0.5F + 0.2F * which, 1.15F - 0.08F * which);
        if (word == null || word.isRemoved()) {
            word = new WrittenWord(level, this, "wild.frostbound.bookworm.word." + (1 + random.nextInt(WORDS)), 0xE9DDB8, 0.36F, 1.05F, mouth().add(0, 1.1, 0));
            level.addFreshEntity(word);
        }
        word.write(which == 3 ? 100 : which * 33);
        playSound(ArchivesLife.LETTER.get(), 0.7F, 0.8F + 0.2F * which);
    }

    private void seen(ServerLevel level) {
        if (word != null) word.go(WrittenWord.FLOATS);
        word = null;
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "loose_letters");
        if (random.nextInt(4) == 0) spawnAtLocation(level, page(1 + random.nextInt(PAGES)));
    }

    /** It has left a corner of it. One can still read a line. */
    static ItemStack page(int which) {
        ItemStack page = new ItemStack(Items.PAPER);
        page.set(DataComponents.ITEM_NAME, Component.translatable("item.frostbound.nibbled_page"));
        page.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.frostbound.nibbled_page." + which).withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(true)))));
        return page;
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == BROWSE) acts().start(TAKE);
        else if (act == TAKE) acts().start(EAT);
        else if (act == EAT) acts().start(PUT_BACK);
        else if (act == PUT_BACK) acts().start(HICCUP);
        else if (act == HICCUP) acts().start(READ);
        else shelf = null;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (word == null || acts().is(HICCUP) || acts().is(READ)) return;
        word.go(WrittenWord.FLOATS);                                                                             // it has been frightened. The letters do not mind
        word = null;
    }
}
