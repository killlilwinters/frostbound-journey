package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import dev.frostbound.gear.WinterGear;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** What the skills do to the body, and what the four paths share. The rest is in the class of each path. */
final class SkillEffects {
    private static final Identifier HEARTS = Frostbound.id("stout_heart"), LANDING = Frostbound.id("soft_landing"), BREATH = Frostbound.id("ice_bather");

    /** What a thrown snowball leaves in the air. */
    static final ItemParticleOption SNOW = new ItemParticleOption(ParticleTypes.ITEM, new ItemStackTemplate(Items.SNOWBALL));

    private SkillEffects() {}

    static void install(IEventBus bus) {
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> { if (event.getEntity() instanceof ServerPlayer player) refresh(player); });
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            refresh(player);
            if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
        });
        Tricks.install(bus);
        ColdSkills.install(bus);
        TrailSkills.install(bus);
        CraftSkills.install(bus);
        CourageSkills.install(bus);
    }

    static void refresh(ServerPlayer player) {
        lasting(player, Attributes.MAX_HEALTH, HEARTS, 2.0 * WinterSkill.STOUT_HEART.worth * Skills.rank(player, WinterSkill.STOUT_HEART));
        lasting(player, Attributes.SAFE_FALL_DISTANCE, LANDING, WinterSkill.SOFT_LANDING.worth * Skills.rank(player, WinterSkill.SOFT_LANDING));
        lasting(player, Attributes.OXYGEN_BONUS, BREATH, WinterSkill.ICE_BATHER.worth * Skills.rank(player, WinterSkill.ICE_BATHER));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Saved with the player: hearts above ten would otherwise be cut off at every login. */
    private static void lasting(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
        var instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0.0) { instance.removeModifier(id); return; }
        var now = instance.getModifier(id);
        if (now == null || now.amount() != amount) instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    /** For as long as something lasts; asked again and again, and it only stirs when the amount changes. */
    static void passing(LivingEntity one, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation how) {
        var instance = one.getAttribute(attribute);
        if (instance == null) return;
        var now = instance.getModifier(id);
        if (amount == 0.0 ? now == null : now != null && now.amount() == amount) return;
        if (amount == 0.0) instance.removeModifier(id);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
    }

    static boolean wintry(BlockState state) {
        return state.is(BlockTags.SNOW) || state.is(BlockTags.ICE) || state.is(WinterGear.SNOWSHOE_SURFACES);
    }

    static boolean onSnow(Player player) {
        return player.onGround() && (wintry(player.level().getBlockState(player.blockPosition())) || wintry(player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement())));
    }
}
