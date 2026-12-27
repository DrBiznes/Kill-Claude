package com.killclaude.items;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.StatSheet.Op;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Every item that works by being carried (COMBAT_AND_ITEMS §2.9, §3). {@link ItemServer} counts the
 * copies in the inventory; what only changes numbers is applied here, what reacts to a trigger is in
 * {@link PassiveTriggers}. Passives stack in full; accessories give 70% of the previous copy.
 */
public enum Passive {
    // Passives
    HEADROOM("headroom", Tier.COMMON, false),
    LOW_LATENCY("low_latency", Tier.COMMON, false),
    AUTOCOMPLETE("autocomplete", Tier.UNCOMMON, false),
    STACK_TRACE("stack_trace", Tier.COMMON, false),
    WARM_CACHE("warm_cache", Tier.COMMON, false),
    LAZY_LOADING("lazy_loading", Tier.COMMON, false),
    FINE_TUNE("fine_tune", Tier.UNCOMMON, false),
    AIR_GAP("air_gap", Tier.UNCOMMON, false),
    GRADIENT_DESCENT("gradient_descent", Tier.UNCOMMON, false),
    RETRY("retry", Tier.COMMON, false),
    ZERO_SHOT("zero_shot", Tier.RARE, false),
    /** Works on the player's own client: {@code combat/Momentum}. */
    TAIL_CALL("tail_call", Tier.RARE, false),
    // Accessories
    CHECKSUM_RING("checksum_ring", Tier.COMMON, true),
    RATE_LIMIT_BRACELET("rate_limit_bracelet", Tier.COMMON, true),
    HEARTBEAT_PENDANT("heartbeat_pendant", Tier.UNCOMMON, true);

    public final String id;
    public final Tier tier;
    public final boolean accessory;
    /** StatSheet and attribute modifier source, and the attack id of the item's own damage. */
    public final ResourceLocation source;

    Passive(String id, Tier tier, boolean accessory) {
        this.id = id;
        this.tier = tier;
        this.accessory = accessory;
        this.source = KcIds.id("item/" + id);
    }

    /** Whether it does anything for what this player carries: some only help a gun or a wand (docs/TIERS.md §3). */
    boolean useful(ServerPlayer player) {
        return switch (this) {
            case LAZY_LOADING, RETRY -> player.getInventory().contains(GunKit::isGun);
            case WARM_CACHE -> player.getInventory().contains(stack -> stack.getItem() instanceof SpellItems.WandItem);
            default -> true;
        };
    }

    /** How many full-strength copies {@code count} copies are worth. */
    public double strength(int count) {
        if (count <= 0) return 0;
        return accessory ? (1 - Math.pow(ItemTuning.ACCESSORY_FALLOFF, count)) / (1 - ItemTuning.ACCESSORY_FALLOFF) : count;
    }

    /** Sets (or, at 0 copies, removes) everything this item changes just by being carried. */
    void apply(ServerPlayer player, int count) {
        StatSheet sheet = Combat.api().stats(player);
        double n = strength(count);
        switch (this) {
            case HEADROOM -> stat(sheet, Stat.MAX_HEALTH, Op.ADD, n * ItemTuning.HEADROOM_HP, n);
            case LOW_LATENCY -> {
                stat(sheet, Stat.ATTACK_SPEED, Op.ADD, n * ItemTuning.LOW_LATENCY_SPEED, n);
                gun(player, "fire_rate", n * ItemTuning.LOW_LATENCY_SPEED);
            }
            case LAZY_LOADING -> gun(player, "reload_speed_multiplier", n * ItemTuning.LAZY_LOADING_SPEED);
            case RETRY -> gun(player, "ammo_consume_chance", Math.pow(1 - ItemTuning.RETRY_CHANCE, n) - 1);
            case CHECKSUM_RING -> stat(sheet, Stat.DAMAGE_REDUCTION, Op.ADD, n * ItemTuning.CHECKSUM_REDUCTION, n);
            // Applied and removed as the player leaves and touches the ground.
            case AIR_GAP -> sheet.removeModifiers(source);
            default -> {}
        }
    }

    void setAirborne(ServerPlayer player, int count) {
        StatSheet sheet = Combat.api().stats(player);
        sheet.setModifier(source, Stat.DAMAGE, Op.ADD, count * ItemTuning.AIR_GAP_DAMAGE);
        sheet.setModifier(source, Stat.DAMAGE_REDUCTION, Op.ADD, count * ItemTuning.AIR_GAP_REDUCTION);
    }

    private void stat(StatSheet sheet, Stat stat, Op op, double value, double n) {
        if (n > 0) sheet.setModifier(source, stat, op, value);
        else sheet.removeModifiers(source);
    }

    /**
     * Iron's Arms reads its gun attributes off the shooter when it composes a shot or a reload, so a
     * plain attribute modifier reaches every gun. Named by id: only the bridge imports Iron's Arms.
     * Transient, so it is never saved with the player.
     */
    private void gun(ServerPlayer player, String attribute, double amount) {
        AttributeInstance instance = BuiltInRegistries.ATTRIBUTE
                .getHolder(ResourceLocation.fromNamespaceAndPath("irons_artifice", attribute))
                .map(player::getAttribute).orElse(null);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(source);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(source, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
