package com.killclaude.combat.core;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Game-bus wiring for the combat core: combat-zone rules (only pipeline damage plus starving and
 * drowning, custom max HP, worn armour as DAMAGE_REDUCTION, only buildable blocks break; vanilla
 * hunger and natural regen stay on), the hit-stop tick gate, and cleanup of per-entity state. All
 * handlers act on the logical server only.
 */
public final class ZoneRules {
    /** Transient modifier that makes vanilla max health equal Stat.MAX_HEALTH while in a combat zone. */
    public static final ResourceLocation MAX_HEALTH_MODIFIER = KcIds.id("combat_max_health");
    /** StatSheet source for worn armour (TECH §4, COMBAT §2.9). */
    public static final ResourceLocation ARMOR_SOURCE = KcIds.id("armor");
    /** First guess (COMBAT §2.9): 2% per armour point, so full diamond is 40%. The pipeline caps the total. */
    public static final double REDUCTION_PER_ARMOR_POINT = 0.02;
    /** The only blocks anything may break in a combat zone (Build Kit, ROOMS §5). Guns included. */
    public static final TagKey<Block> BUILDABLE = TagKey.create(Registries.BLOCK, KcIds.id("buildable"));
    private static final int SWEEP_INTERVAL = 200;

    private final CombatCore core;
    /** Last armour value applied per player in a zone; absent means no armour modifier is set. */
    private final java.util.HashMap<java.util.UUID, Integer> armorPoints = new java.util.HashMap<>();
    private int sweepTimer;

    private ZoneRules(CombatCore core) {
        this.core = core;
    }

    public static void register(IEventBus gameBus, CombatCore core) {
        ZoneRules rules = new ZoneRules(core);
        gameBus.addListener(rules::onIncomingDamage);
        gameBus.addListener(rules::onPlayerTick);
        gameBus.addListener(rules::onLogin);
        gameBus.addListener(rules::onChangedDimension);
        gameBus.addListener(rules::onRespawn);
        gameBus.addListener(EventPriority.LOWEST, rules::onLogout);
        gameBus.addListener(rules::onEntityTick);
        gameBus.addListener(rules::onEntityLeave);
        gameBus.addListener(rules::onServerTick);
        gameBus.addListener(rules::onServerStopped);
        gameBus.addListener(rules::onBlockBreak);
    }

    /**
     * Rooms are authored; nothing but the Build Kit's blocks may be broken in a zone. This is what
     * stops Iron's Arms bullets shattering glass (its {@code always_break} tag), since it posts a
     * BreakEvent for player-owned bullets. Adventure mode already covers hand mining.
     */
    private void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
        // The playground is a dev sandbox: a creative player may rearrange it.
        if (level.dimension() == KcIds.PLAYGROUND && event.getPlayer() != null && event.getPlayer().isCreative()) return;
        if (CombatZones.isCombatZone(level) && !event.getState().is(BUILDABLE)) event.setCanceled(true);
    }

    // --- Damage and healing -------------------------------------------------------------------

    private void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !CombatZones.isCombatZone(entity)) return;
        DamageSource source = event.getSource();
        if (source.is(KcIds.COMBAT_DAMAGE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        // Hunger and air are live survival pressure in runs (COMBAT_AND_ITEMS §2.9).
        if (source.is(DamageTypes.STARVE) || source.is(DamageTypes.DROWN)) return;
        event.setCanceled(true);
    }

    // --- Players: max health -------------------------------------------------------------------

    private void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (CombatZones.isCombatZone(player)) {
            // Also the safety net for any entry route the events below do not cover.
            syncMaxHealth(player);
            syncArmor(player);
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
        if (!player.level().isClientSide) {
            core.sheets.dropPlayer(player.getUUID());
            armorPoints.remove(player.getUUID());
        }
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

    /** Worn armour points become DAMAGE_REDUCTION; our damage type bypasses vanilla armour maths. */
    private void syncArmor(ServerPlayer player) {
        int points = player.getArmorValue();
        Integer last = armorPoints.put(player.getUUID(), points);
        if (last != null && last == points) return;
        StatSheet sheet = core.sheets.get(player);
        if (points > 0) sheet.setModifier(ARMOR_SOURCE, Stat.DAMAGE_REDUCTION, StatSheet.Op.ADD, points * REDUCTION_PER_ARMOR_POINT);
        else sheet.removeModifiers(ARMOR_SOURCE);
    }

    private void leave(ServerPlayer player) {
        if (armorPoints.remove(player.getUUID()) != null) core.sheets.get(player).removeModifiers(ARMOR_SOURCE);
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
        armorPoints.clear();
    }
}
