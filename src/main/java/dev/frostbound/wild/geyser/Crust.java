package dev.frostbound.wild.geyser;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModTags;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.wild.Blows;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The rock candy on somebody's back. It weighs: with every step of it one gets slower and jumps less high. If it reaches the fifth it crackles for two seconds and bursts, and that hurts whoever wears it, and those who stand next to
 * them, and the Encruster most of all.
 *
 * <p>It comes off in warm water, at a fire, or if a friend knocks it off with whatever they have in their hand. By itself it goes too, a step in ten seconds. It never kills. It is not saved: whoever leaves the game or dies is rid of it.
 *
 * @param stage 0 to {@link #MOST}
 * @param since when it last changed, by the clock of the world
 * @param bursting it crackles, and cannot be waited out any more
 */
@EventBusSubscriber(modid = Frostbound.MODID)
public record Crust(int stage, long since, boolean bursting) {
    public static final Crust NONE = new Crust(0, 0, false);
    public static final int MOST = 5;
    /** Ticks: until it goes off, and until one step of it falls off. */
    static final int FUSE = 40, FALLS = 200;
    static final double REACH = 2.5;
    static final float HURTS = 4, OTHERS = 2, ITSELF = 10;
    private static final double SLOW = 0.07, LOW = 0.03;
    /** From the fourth step on nobody gets up a whole block any more. */
    private static final double LOWER = 0.09;
    private static final int KNOCKED = 2, HEARTH = 3;
    private static final Identifier WEIGHT = Frostbound.id("rock_candy_crust");
    private static final StreamCodec<ByteBuf, Crust> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Crust::stage, ByteBufCodecs.VAR_LONG, Crust::since, ByteBufCodecs.BOOL, Crust::bursting, Crust::new);
    private static final AttachmentType<Crust> TYPE = AttachmentType.builder(() -> NONE).sync(CODEC).build();

    @SubscribeEvent
    static void register(RegisterEvent event) { event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.id("rock_candy_crust"), () -> TYPE); }

    public static Crust of(LivingEntity one) { return one.getExistingData(TYPE).orElse(NONE); }

    // ------------------------------------------------------------------------- more of it, less of it
    /** It grows on players only: they are the ones who have friends to knock it off. Nothing grows on somebody who stands in warm water. */
    static void grow(ServerLevel level, LivingEntity on, int steps) {
        if (!(on instanceof ServerPlayer player) || !player.isAlive() || player.isCreative() || player.isSpectator() || inWarmWater(player)) return;
        Crust now = of(player);
        if (now.bursting) return;
        int stage = Math.min(MOST, now.stage + steps);
        set(player, new Crust(stage, level.getGameTime(), stage == MOST));
        sound(player, GeyserLife.GROW.get(), 1, 0.9F + stage * 0.08F);
        crumbs(level, player, 6 + stage * 3);
        if (stage == MOST) sound(player, GeyserLife.CRACKLE.get(), 1.2F, 1);
    }

    private static void less(ServerLevel level, ServerPlayer player, int steps, Supplier<SoundEvent> how) {
        int stage = Math.max(0, of(player).stage - steps);
        set(player, stage == 0 ? NONE : new Crust(stage, level.getGameTime(), false));
        sound(player, how.get(), 0.9F, 1);
        crumbs(level, player, 10);
    }

    static void set(ServerPlayer player, Crust crust) {
        if (crust.stage == 0) player.removeData(TYPE);
        else player.setData(TYPE, crust);
        weigh(player, Attributes.MOVEMENT_SPEED, -SLOW * crust.stage);
        weigh(player, Attributes.JUMP_STRENGTH, -(crust.stage < 4 ? LOW : LOWER) * crust.stage);
    }

    private static void weigh(ServerPlayer player, Holder<Attribute> what, double much) {
        AttributeInstance one = player.getAttribute(what);
        if (one == null) return;
        if (much == 0) one.removeModifier(WEIGHT);
        else one.addOrUpdateTransientModifier(new AttributeModifier(WEIGHT, much, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    // ------------------------------------------------------------------------- every tick
    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Crust now = of(player);
        if (now.stage == 0) return;
        ServerLevel level = player.level();
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            set(player, NONE);
            return;
        }
        long age = level.getGameTime() - now.since;
        if (age < 0) set(player, new Crust(now.stage, level.getGameTime(), now.bursting));                          // another world, another clock
        else if (age % 5 == 4 && inWarmWater(player)) less(level, player, 1, GeyserLife.MELT);
        else if (age % 10 == 9 && atFire(level, player)) less(level, player, 1, GeyserLife.MELT);
        else if (now.bursting) {
            if (age % 7 == 0) {
                sound(player, GeyserLife.CRACKLE.get(), 1.1F, 1 + age * 0.015F);
                crumbs(level, player, 5);
                Blows.ring(level, player.position(), REACH, ParticleTypes.SNOWFLAKE, 24);
            }
            if (age >= FUSE) burst(level, player);
        } else if (age >= FALLS) less(level, player, 1, GeyserLife.OFF);
    }

    static void burst(ServerLevel level, ServerPlayer player) {
        set(player, NONE);
        sound(player, GeyserLife.BURST.get(), 1.4F, 1);
        crumbs(level, player, 90);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH, 1.5, REACH), e -> e.isAlive() && (e instanceof Player || e instanceof Enemy) && e.distanceTo(player) <= REACH + e.getBbWidth() / 2)) {
            if (one != player && !player.hasLineOfSight(one)) continue;
            if (one instanceof Encruster it) it.cracked(level, player, ITSELF);
            else {
                float much = Math.min(one == player ? HURTS : OTHERS, one.getHealth() + one.getAbsorptionAmount() - 1);                 // it never is what kills
                if (much > 0) one.hurtServer(level, level.damageSources().magic(), much);
            }
        }
    }

    // ------------------------------------------------------------------------- what helps
    static boolean inWarmWater(LivingEntity one) {
        for (double up : new double[] {0.1, 0.9}) {
            BlockState in = one.level().getBlockState(BlockPos.containing(one.getX(), one.getY() + up, one.getZ()));
            if (in.is(TaleBlocks.THERMAL_SPRING_WATER) || in.is(SweetBlocks.PEPPERMINT_SPRING_WATER)) return true;
        }
        return false;
    }

    private static boolean atFire(ServerLevel level, ServerPlayer player) {
        BlockPos at = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-HEARTH, -1, -HEARTH), at.offset(HEARTH, 2, HEARTH))) {
            BlockState state = level.getBlockState(p);
            if (state.is(ModTags.Blocks.WARMTH_SOURCES) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true)) return true;
        }
        return false;
    }

    /** A blow from another player does not reach them as long as there is candy in the way. */
    @SubscribeEvent
    static void knock(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof Player victim) || victim == event.getEntity() || of(victim).stage == 0) return;
        event.setCanceled(true);
        if (!(victim instanceof ServerPlayer player)) return;
        ServerLevel level = player.level();
        less(level, player, KNOCKED, GeyserLife.OFF);
        if (level.getRandom().nextInt(3) == 0) player.spawnAtLocation(level, new ItemStack(net.minecraft.world.item.Items.SUGAR));
    }

    private static void sound(ServerPlayer at, SoundEvent what, float loud, float pitch) { at.level().playSound(null, at.getX(), at.getY() + 1, at.getZ(), what, SoundSource.HOSTILE, loud, pitch); }

    private static void crumbs(ServerLevel level, ServerPlayer player, int how) {
        for (String tone : List.of("mint", "white")) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.ROCK_CANDY.get(tone).get().defaultBlockState()), player.getX(), player.getY() + 1.2, player.getZ(), how / 2 + 1, 0.3, 0.35, 0.3, 0.12);
        }
    }
}
