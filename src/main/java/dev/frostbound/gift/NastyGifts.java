package dev.frostbound.gift;

import static dev.frostbound.gift.LuckyGifts.add;
import static dev.frostbound.gift.Unwrapping.text;

import dev.frostbound.citadel.IceFissure;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.projectile.PackedSnowball;
import dev.frostbound.entity.vehicle.Sled;
import dev.frostbound.gift.LuckyGifts.Kind;
import dev.frostbound.haunt.Haunts;
import dev.frostbound.keeper.KeeperModule;
import dev.frostbound.nether.NetherMobs;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.jspecify.annotations.Nullable;

/** What somebody else has put into the parcel. Whatever happens, nothing that was built breaks. */
final class NastyGifts {
    /** How long the ice and the powder snow of a present lie about, and how long a statue stays that came out of one. */
    static final int THAW = 1200, VISIT = 6000;
    /** On a parcel that ticks. */
    static final String TICKING = "frostbound_ticking_parcel";

    private NastyGifts() {}

    /** A parcel whose hour has passed while its place was asleep does not go off any more: all that is left in it is ordinary gunpowder, and that would tear down walls. */
    static void wake(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(TICKING)) event.setCanceled(true);
    }

    static void load() {
        add("goblins", Kind.HOSTILE, 16, NastyGifts::goblins);
        add("blizzard", Kind.HOSTILE, 11, u -> u.draw("blizzard", "pocket", "cloud").equals("cloud") ? cloud(u) : pocket(u));
        add("mimic", Kind.HOSTILE, 14, u -> {
            GiftMimic mimic = u.spawn(GiftModule.GIFT_MIMIC.get(), Vec3.atBottomCenterOf(u.pos), m -> m.wrap(u.tier));
            if (mimic == null) return null;
            mimic.wake();
            if (!u.player.isCreative()) mimic.setTarget(u.player);
            return text("mimic");
        });
        add("trap", Kind.HOSTILE, 10, NastyGifts::trap);
        add("buried", Kind.HOSTILE, 7, u -> u.player instanceof ServerPlayer p && Haunts.visit(p) ? text("buried") : null);
        add("ticking", Kind.HOSTILE, 9, NastyGifts::ticking);
        add("postman", Kind.HOSTILE, 7, u -> {
            Mob postman = u.foe(ModEntities.UNDEAD_ICEMAN.get(), 2.5, m -> {
                m.setCustomName(text("postman.name"));
                carry(m, EquipmentSlot.MAINHAND, new ItemStack(u.tier.block()));
                carry(m, EquipmentSlot.OFFHAND, u.treasure("gifts/treasure"));
            });
            return postman == null ? null : text("postman");
        });
        add("slimes", Kind.HOSTILE, 6, u -> {
            for (int size : new int[]{2, 2, 1, 1}) u.foe(NetherMobs.CRYO_SLIME.get(), 2, s -> s.setSize(size, true));
            return text("slimes");
        });
        add("sugar", Kind.HOSTILE, 6, u -> {
            u.bless(u.player, MobEffects.SPEED, 25, 2);
            u.bless(u.player, MobEffects.NAUSEA, 12, 0);
            u.later(500, () -> {
                if (!u.player.isAlive()) return;
                u.bless(u.player, MobEffects.SLOWNESS, 12, 1);
                u.bless(u.player, MobEffects.HUNGER, 12, 0);
            });
            for (String sweet : List.of("marshmallow", "peppermint_bark", "gingerbread_cookie")) u.pop(Unwrapping.item(sweet, u.between(2, 5)));
            u.sound(SoundEvents.PLAYER_BURP, 1, 0.8F);
            return text("sugar");
        });
        add("band", Kind.HOSTILE, 5, u -> {
            if (!(u.player instanceof ServerPlayer p) || u.level.dimension() != Level.OVERWORLD || LegionSpawns.patrol(u.level, p) == 0) return null;
            u.sound(dev.frostbound.entity.MobSounds.FAR_HORN, 1.4F, 1);
            return text("band");
        });
        add("wraith", Kind.HOSTILE, 6, u -> {
            if (!u.level.isDarkOutside()) return null;
            int n = u.tier == GiftTier.BLUE ? 2 : 1;
            for (int i = 0; i < n; i++) u.foe(ModEntities.FROST_WRAITH.get(), u.middle().add(u.between(-3, 3), 3, u.between(-3, 3)));
            return text("wraith");
        });
        add("statue", Kind.HOSTILE, 4, u -> {
            Vec3 back = u.player.position().subtract(Vec3.directionFromRotation(0, u.player.getYRot()).scale(6));
            Vec3 at = u.ground(BlockPos.containing(back), 3);
            if (at == null || u.spawn(KeeperModule.STATUE.get(), at, s -> s.visit(VISIT)) == null) return null;
            return text("statue");
        });
        add("dark", Kind.HOSTILE, 5, u -> {
            u.bless(u.player, MobEffects.DARKNESS, 14, 0);
            for (int k = 0; k < 7; k++) u.later(10 + k * 34, () -> u.level.playSound(null, u.player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.2F, 0.9F));
            u.later(70, () -> { for (int i = 0; i < 2; i++) u.foe(ModEntities.ICE_WALKER.get(), 7, m -> {}); });
            return text("dark");
        });
        add("brute", Kind.HOSTILE, 4, EnumSet.of(GiftTier.BLUE, GiftTier.GOLD), u -> {
            if (!u.open(3) || u.foe(ModEntities.FROST_BRUTE.get(), 4, m -> carry(m, EquipmentSlot.OFFHAND, u.treasure("gifts/treasure_rare"))) == null) return null;
            return text("brute");
        });
        add("barrage", Kind.HOSTILE, 6, u -> {
            for (int k = 0; k < 34; k++) u.later(10 + k * 3, () -> snowball(u));
            u.sound(dev.frostbound.entity.MobSounds.FOREMAN_WHISTLE, 1, 1.2F);
            return text("barrage");
        });
    }

    /** It keeps this to the end, and then it is yours. */
    private static void carry(Mob mob, EquipmentSlot slot, ItemStack what) {
        if (what.isEmpty()) return;
        mob.setItemSlot(slot, what);
        mob.setGuaranteedDrop(slot);
    }

    // ------------------------------------------------------------------------------------------------- goblins
    private static @Nullable Component goblins(Unwrapping u) {
        String how = u.draw("goblins", "ring", "line", "sled", "foreman", "thief");
        u.sound(SoundEvents.EVOKER_PREPARE_SUMMON, 0.8F, 1.6F);
        int more = u.tier == GiftTier.BLUE ? 2 : 0;
        switch (how) {
            case "line" -> {                                                                                       // shoulder to shoulder, a throw away
                Vec3 away = u.middle().subtract(u.player.position()).multiply(1, 0, 1).normalize(), along = new Vec3(-away.z, 0, away.x);
                for (int i = 0; i < 4 + more; i++) {
                    Vec3 at = u.ground(BlockPos.containing(u.middle().add(away.scale(7)).add(along.scale((i - 1.5 - more / 2.0) * 1.6))), 4);
                    if (at != null) u.foe(ModEntities.SNOWBALL_GOBLIN.get(), at);
                }
            }
            case "sled" -> {
                for (int i = 0; i < 1 + more / 2; i++) {
                    Sled sled = u.spawn(ModEntities.SLED.get(), 5, s -> {});
                    if (sled == null) continue;
                    for (int k = 0; k < 2; k++) {
                        SnowballGoblin rider = u.foe(ModEntities.SNOWBALL_GOBLIN.get(), sled.position());
                        if (rider != null) rider.startRiding(sled, true, true);
                    }
                }
                u.foe(ModEntities.SNOWBALL_GOBLIN.get(), 4, g -> {});
            }
            case "foreman" -> {
                u.foe(ModEntities.GOBLIN_FOREMAN.get(), 5, g -> {});
                for (int i = 0; i < 2 + more; i++) u.foe(ModEntities.SNOWBALL_GOBLIN.get(), 4, g -> {});
            }
            case "thief" -> u.spawn(ModEntities.SNOWBALL_GOBLIN.get(), 2, g -> carry(g, EquipmentSlot.OFFHAND, u.treasure("gifts/treasure_rare")));      // it was yours
            default -> { for (int i = 0; i < 3 + u.random.nextInt(2) + more; i++) u.foe(ModEntities.SNOWBALL_GOBLIN.get(), 3.5, g -> {}); }
        }
        return text("goblins." + how);
    }

    // ------------------------------------------------------------------------------------------------- weather
    private static Component pocket(Unwrapping u) {
        Player p = u.player;
        u.bless(p, MobEffects.SLOWNESS, 10, 1);
        p.setTicksFrozen(Math.max(p.getTicksFrozen(), 240));
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-2, 0, -2), p.blockPosition().offset(2, 0, 2))) {
            int far = Math.abs(at.getX() - p.blockPosition().getX()) + Math.abs(at.getZ() - p.blockPosition().getZ());
            if (far > 1 && u.random.nextInt(3) > 0 && u.level.getBlockState(at.below()).isFaceSturdy(u.level, at.below(), Direction.UP)) u.lend(at.immutable(), Blocks.POWDER_SNOW.defaultBlockState(), THAW);
        }
        for (int i = 0; i < 8; i++) u.later(1 + i * 5, () -> u.puff(ParticleTypes.SNOWFLAKE, p.position().add(0, 1.5, 0), 80, 2.2, 0.15));
        u.laid(Blocks.POWDER_SNOW, 0.6F);
        return text("blizzard.pocket");
    }

    /** A cloud of one's own, for half a minute. It cannot see through roofs. */
    private static @Nullable Component cloud(Unwrapping u) {
        Player p = u.player;
        if (!u.level.canSeeSky(p.blockPosition().above())) return null;
        for (int k = 0; k < 120; k++) u.later(5 + k * 5, () -> {
            if (!p.isAlive() || p.level() != u.level || !u.level.canSeeSky(p.blockPosition().above())) return;
            Vec3 above = p.position().add(0, 4.2, 0);
            u.level.sendParticles(ParticleTypes.CLOUD, above.x, above.y, above.z, 7, 0.8, 0.12, 0.8, 0.005);
            u.level.sendParticles(ParticleTypes.SNOWFLAKE, above.x, above.y - 0.4, above.z, 12, 0.7, 0.1, 0.7, 0.02);
            p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + 9));
            if (p.onGround() && u.level.getBlockState(p.blockPosition()).isAir()) u.set(p.blockPosition(), Blocks.SNOW.defaultBlockState());
        });
        return text("blizzard.cloud");
    }

    // ------------------------------------------------------------------------------------------------- traps
    private static @Nullable Component trap(Unwrapping u) {
        String kind = u.draw("trap", "ice", "powder", "icicles");
        BlockPos feet = u.player.blockPosition();
        if (kind.equals("icicles")) {                                                                              // three cracks run toward you: step aside
            for (int k = 0; k < 3; k++) {
                double a = Math.PI * 2 * (k + u.random.nextDouble() * 0.6) / 3;
                Vec3 from = u.player.position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7);
                for (int s = 0; s < 6; s++) {
                    Vec3 at = u.ground(BlockPos.containing(from.lerp(u.player.position(), s / 5.0)), 2);
                    if (at != null) u.later(4 + k * 14 + s * 4, () -> IceFissure.crack(u.level, at, (float) Math.toDegrees(a), 5));
                }
            }
            return text("trap.icicles");
        }
        boolean powder = kind.equals("powder");
        BlockState what = (powder ? Blocks.POWDER_SNOW : Blocks.PACKED_ICE).defaultBlockState();
        for (BlockPos at : BlockPos.betweenClosed(feet.offset(-1, powder ? 0 : -1, -1), feet.offset(1, 2, 1))) {
            boolean shell = at.getX() != feet.getX() || at.getZ() != feet.getZ() || at.getY() != feet.getY() && at.getY() != feet.getY() + 1;
            if (powder || shell) u.lend(at.immutable(), what, THAW);
        }
        if (powder) u.laid(Blocks.POWDER_SNOW, 0.6F);
        else u.laid(Blocks.PACKED_ICE, 0.5F);
        return text("trap." + kind);
    }

    /** A parcel that ticks. One in three has something else in it. */
    private static Component ticking(Unwrapping u) {
        boolean dud = u.draw("ticking", "bang", "bang again", "dud").equals("dud");
        PrimedTnt parcel = new PrimedTnt(u.level, u.pos.getX() + 0.5, u.pos.getY(), u.pos.getZ() + 0.5, null);
        parcel.setBlockState(u.tier.block().defaultBlockState());
        parcel.setFuse(400);
        parcel.addTag(TICKING);
        u.level.addFreshEntity(parcel);
        for (int k = 0; k < 12; k++) {
            float pitch = 1 + k * 0.05F;
            u.later(1 + k * 6 - k * k / 6, () -> { if (parcel.isAlive()) u.level.playSound(null, parcel, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 1.2F, pitch); });
        }
        u.later(62, () -> {
            if (!parcel.isAlive()) return;
            Vec3 at = parcel.position();
            parcel.discard();
            if (dud) {
                u.confetti(at.add(0, 1, 0));
                u.level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.BLOCKS, 1.4F, 1);
                u.loot(u.tier.lootTable("good"), 2);
                u.player.sendOverlayMessage(text("ticking.dud"));
            } else {
                u.level.explode(null, at.x, at.y + 0.5, at.z, 2.6F, Level.ExplosionInteraction.NONE);
                u.level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.6, at.z, 60, 0.6, 0.5, 0.6, 0.25);
            }
        });
        return text("ticking");
    }

    /** From somewhere all around, and nobody to be seen. */
    private static void snowball(Unwrapping u) {
        Player p = u.player;
        if (!p.isAlive() || p.level() != u.level) return;
        double a = u.random.nextDouble() * Math.PI * 2;
        Vec3 from = p.position().add(Math.cos(a) * 9, 2.5 + u.random.nextDouble() * 2, Math.sin(a) * 9), way = p.getEyePosition().subtract(from);
        if (!u.level.getBlockState(BlockPos.containing(from)).isAir()) return;
        PackedSnowball ball = new PackedSnowball(ModEntities.PACKED_SNOWBALL.get(), u.level).strength(1, 0.5F, 20);
        ball.setItem(new ItemStack(Items.SNOWBALL));
        ball.snapTo(from.x, from.y, from.z);
        ball.shoot(way.x, way.y + 1.1, way.z, 1.1F, 6);
        u.level.addFreshEntity(ball);
        u.level.playSound(null, from.x, from.y, from.z, SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.6F, 0.8F);
    }
}
