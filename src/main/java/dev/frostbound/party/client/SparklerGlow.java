package dev.frostbound.party.client;

import dev.frostbound.registry.ModParticles;
import dev.frostbound.village.SparklerItem;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Sparks and a small moving light round everyone who holds a burning sparkler. All of it happens on this computer only: the light is a block
 * the server never hears of, and it goes out again as soon as its bearer has moved on.
 */
final class SparklerGlow {
    private static final int LEVEL = 11;
    private static final double SEEN = 48.0;
    private static final Set<BlockPos> LIGHTS = new HashSet<>();
    private static ClientLevel world;

    static void init() { NeoForge.EVENT_BUS.addListener(SparklerGlow::tick); }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != world) { LIGHTS.clear(); world = level; }
        if (level == null || minecraft.player == null || minecraft.isPaused()) return;
        Set<BlockPos> wanted = new HashSet<>();
        for (Player player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(minecraft.player) > SEEN * SEEN) continue;
            for (InteractionHand hand : InteractionHand.values()) {
                if (!SparklerItem.burning(player.getItemInHand(hand))) continue;
                sparks(level, player, hand, player == minecraft.player && minecraft.options.getCameraType() == CameraType.FIRST_PERSON);
                BlockPos head = BlockPos.containing(player.getEyePosition());
                if (level.getBlockState(head).isAir() || LIGHTS.contains(head)) wanted.add(head);
            }
        }
        LIGHTS.removeIf(pos -> {
            if (wanted.contains(pos)) return false;
            if (level.getBlockState(pos).is(Blocks.LIGHT)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return true;
        });
        for (BlockPos pos : wanted) {
            if (LIGHTS.add(pos)) level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LEVEL), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void sparks(ClientLevel level, Player player, InteractionHand hand, boolean own) {
        boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        Vec3 tip;
        if (own) {
            Vec3 look = player.getLookAngle(), side = Entity.calculateViewVector(0.0F, player.getYRot() + (right ? 90.0F : -90.0F)), up = side.cross(look);
            tip = player.getEyePosition().add(look.scale(0.72)).add(side.scale(0.70)).add(up.scale(-0.03));
        } else {
            float turn = player.yBodyRot;
            Vec3 ahead = Entity.calculateViewVector(0.0F, turn), side = Entity.calculateViewVector(0.0F, turn + (right ? 90.0F : -90.0F));
            double low = player.isCrouching() ? 0.75 : 1.05;
            tip = player.position().add(ahead.scale(0.95)).add(side.scale(0.38)).add(0.0, low + 0.25, 0.0);
        }
        RandomSource random = level.getRandom();
        Vec3 drift = player.getDeltaMovement().scale(0.3);
        for (int i = 0; i < 5; i++) {
            double a = random.nextDouble() * Math.PI * 2, b = Math.acos(2 * random.nextDouble() - 1), speed = 0.05 + random.nextDouble() * 0.13;
            level.addParticle(ModParticles.GOLDEN_SPARK.get(), tip.x, tip.y, tip.z,
                drift.x + Math.sin(b) * Math.cos(a) * speed, drift.y + Math.cos(b) * speed + 0.03, drift.z + Math.sin(b) * Math.sin(a) * speed);
        }
    }

    private SparklerGlow() {}
}
