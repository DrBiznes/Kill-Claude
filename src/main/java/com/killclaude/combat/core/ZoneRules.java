package com.killclaude.combat.core;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.Stat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Game-bus wiring for the combat core: combat-zone rules (only pipeline damage, custom max HP, no
 * regen, no hunger), the hit-stop tick gate, and cleanup of per-entity state. All handlers act on
 * the logical server only.
 */
public final class ZoneRules {
    /** Transient modifier that makes vanilla max health equal Stat.MAX_HEALTH while in a combat zone. */
    public static final ResourceLocation MAX_HEALTH_MODIFIER = KcIds.id("combat_max_health");
    /** Below the natural-regen threshold (18), above the sprint threshold (6). */
    private static final int PINNED_FOOD = 17;
    private static final int SWEEP_INTERVAL = 200;

    private final CombatCore core;
    private int sweepTimer;

    private ZoneRules(CombatCore core) {
        this.core = core;
    }

    public static void register(IEventBus gameBus, CombatCore core) {
        ZoneRules rules = new ZoneRules(core);
        gameBus.addListener(rules::onIncomingDamage);
        gameBus.addListener(rules::onHeal);
        gameBus.addListener(rules::onPlayerTick);
        gameBus.addListener(rules::onLogin);
        gameBus.addListener(rules::onChangedDimension);
        gameBus.addListener(rules::onRespawn);
        gameBus.addListener(EventPriority.LOWEST, rules::onLogout);
        gameBus.addListener(rules::onEntityTick);
        gameBus.addListener(rules::onEntityLeave);
        gameBus.addListener(rules::onServerTick);
        gameBus.addListener(rules::onServerStopped);
    }

    // --- Damage and healing -------------------------------------------------------------------

    private void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !CombatZones.isCombatZone(entity)) return;
        DamageSource source = event.getSource();
        if (source.is(KcIds.COMBAT_DAMAGE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        event.setCanceled(true);
    }

    private void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || core.isApiHeal() || !CombatZones.isCombatZone(entity)) return;
        event.setCanceled(true);
    }

    // --- Players: max health and hunger --------------------------------------------------------

    private void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (CombatZones.isCombatZone(player)) {
            // Also the safety net for any entry route the events below do not cover.
            syncMaxHealth(player);
            FoodData food = player.getFoodData();
            if (food.getFoodLevel() != PINNED_FOOD) food.setFoodLevel(PINNED_FOOD);
            if (food.getSaturationLevel() != 0.0F) food.setSaturation(0.0F);
            if (food.getExhaustionLevel() != 0.0F) food.setExhaustion(0.0F);
        } else {
            leave(player);
        }
    }

    private void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CombatZones.isCombatZone(player)) syncMaxHealth(player);
    }

    private void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CombatZones.isCombatZone(player)) syncMaxHealth(player);
    }

    private void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (CombatZones.isCombatZone(player)) syncMaxHealth(player);
        else leave(player);
    }

    private void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) core.sheets.dropPlayer(player.getUUID());
    }

    /**
     * Makes max health equal Stat.MAX_HEALTH. When the modifier was absent the player has just
     * entered the zone, so they are also set to full health.
     */
    private void syncMaxHealth(ServerPlayer player) {
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;
        double wanted = core.sheets.get(player).get(Stat.MAX_HEALTH) - attribute.getBaseValue();
        AttributeModifier current = attribute.getModifier(MAX_HEALTH_MODIFIER);
        if (current != null && current.amount() == wanted) return;
        attribute.addOrUpdateTransientModifier(new AttributeModifier(MAX_HEALTH_MODIFIER, wanted, AttributeModifier.Operation.ADD_VALUE));
        if (current == null) {
            if (player.isAlive()) player.setHealth(player.getMaxHealth());
        } else if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void leave(ServerPlayer player) {
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null || !attribute.removeModifier(MAX_HEALTH_MODIFIER)) return;
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    // --- Hit-stop and cleanup ------------------------------------------------------------------

    private void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        // Client entities tick on another thread in singleplayer; never touch the map for them.
        if (entity.level().isClientSide) return;
        if (core.hitStop.consumeTick(entity)) event.setCanceled(true);
    }

    private void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        core.hitStop.drop(entity);
        if (!(entity instanceof Player)) core.sheets.dropEntity(entity);
    }

    private void onServerTick(ServerTickEvent.Post event) {
        core.hitStop.sweep();
        if (++sweepTimer >= SWEEP_INTERVAL) {
            sweepTimer = 0;
            core.sheets.sweep();
        }
    }

    private void onServerStopped(ServerStoppedEvent event) {
        core.clear();
    }
}
