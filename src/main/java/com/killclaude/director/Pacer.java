package com.killclaude.director;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.items.Hotfix;
import com.killclaude.rooms.level.Site;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Pacer v0 (AI_DIRECTOR §2): how hard the party is being pressed, and what falls from enemies because
 * of it. {@link Battle} reads {@link #intensity} to time its waves.
 */
public final class Pacer {
    private static final int HEAL_PITY = 14, AMMO_PITY = 6;
    /** How often an elite leaves a utility behind (docs/UTILITIES.md §3). */
    public static final double ELITE_UTILITY = 0.25;
    /** With this many rounds, loaded and carried, a gun user is well stocked and sees no ammo drops. */
    public static final int WELL_STOCKED = 96;
    /** Enemy drops hold this many bullets. */
    private static final int AMMO_DROP = 16;
    /** A gun user this low is resupplied without a kill: a sealed room must never need bullets nobody has. */
    public static final int NEARLY_OUT = 6;
    private static final int RESUPPLY = 24, RESUPPLY_AFTER = 40, RESUPPLY_COOLDOWN = 300;
    /** Kills feed the gun user nearest to running dry within this many blocks, whoever made the kill. */
    private static final double SHARE_RANGE = 48;

    private final Map<UUID, Double> pressed = new HashMap<>();
    private final Map<UUID, Integer> dryTicks = new HashMap<>();
    private final Random random;
    private Collection<ServerPlayer> party = java.util.List.of();
    private int sinceHeal, sinceAmmo;
    private double intensity;

    public Pacer(long seed) {
        this.random = new Random(seed ^ 0xACE);
    }

    public void hurt(ServerPlayer player, double amount) {
        pressed.merge(player.getUUID(), amount / Math.max(1, player.getMaxHealth()) * 1.5, (a, b) -> Math.min(1.2, a + b));
    }

    public void tick(Collection<ServerPlayer> party) {
        this.party = party;
        double max = 0, sum = 0;
        for (ServerPlayer player : party) {
            double now = pressed.merge(player.getUUID(), 0.0, (a, b) -> a * 0.992);
            double low = player.isSpectator() ? 1 : 1 - player.getHealth() / player.getMaxHealth();
            double felt = Math.min(1, now + low * 0.6);
            max = Math.max(max, felt);
            sum += felt;
            resupply(player);
        }
        intensity = party.isEmpty() ? 0 : max * 0.7 + sum / party.size() * 0.3;
    }

    private void resupply(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive() || !GunKit.hasGun(player) || GunKit.rounds(player) >= NEARLY_OUT) {
            // A cooldown still running carries on; a wait that had started does not.
            dryTicks.computeIfPresent(player.getUUID(), (id, t) -> t < 0 ? t + 1 : null);
            return;
        }
        if (dryTicks.merge(player.getUUID(), 1, Integer::sum) < RESUPPLY_AFTER) return;
        dryTicks.put(player.getUUID(), -RESUPPLY_COOLDOWN);
        for (ItemStack bullets : GunKit.bullets(RESUPPLY)) drop(player, bullets);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 0.7f);
        player.displayClientMessage(Component.translatable("killclaude.pacer.resupply"), true);
    }

    /** 0 stocked or no gun, 1 empty. */
    public static double ammoNeed(ServerPlayer player) {
        return GunKit.hasGun(player) ? Math.max(0, 1 - GunKit.rounds(player) / (double) WELL_STOCKED) : 0;
    }

    /** 0 calm, 1 about to go down. */
    public double intensity() {
        return intensity;
    }

    /** One enemy died: maybe healing, food or ammo, by what the killer is short of. */
    public void killed(ServerPlayer killer, Entity enemy) {
        boolean elite = enemy.getTags().contains(Modifiers.STRONG);
        // An empty Hotfix counts like missing health: it is what the next hit will cost.
        int room = Hotfix.capacity(killer);
        double spent = room == 0 ? 0 : 1 - Hotfix.charges(killer) / (double) room;
        double hurt = Math.max(1 - killer.getHealth() / killer.getMaxHealth(), spent), hungry = 1 - killer.getFoodData().getFoodLevel() / 20.0;
        sinceHeal++;
        sinceAmmo++;
        if (elite || random.nextDouble() < 0.02 + hurt * 0.16 + hungry * 0.10 || (sinceHeal >= HEAL_PITY && hurt + hungry > 0.2)) {
            sinceHeal = 0;
            drop(killer, enemy, hurt > hungry ? LootRolls.Kind.HEALING : LootRolls.Kind.FOOD);
        }
        if (elite && random.nextDouble() < ELITE_UTILITY) {
            ItemStack utility = LootRolls.one(killer, LootRolls.Kind.UTILITY, LootRolls.utilityGrade(LootOdds.layer()), random.nextLong());
            if (!utility.isEmpty()) drop(enemy, utility);
        }
        double need = ammoNeed(killer);
        for (ServerPlayer mate : party) {
            if (!mate.isSpectator() && mate.level() == killer.level() && mate.distanceToSqr(killer) < SHARE_RANGE * SHARE_RANGE) need = Math.max(need, ammoNeed(mate));
        }
        if (random.nextDouble() < need * 0.5 || (sinceAmmo >= AMMO_PITY && need > 0.3)) {
            sinceAmmo = 0;
            drop(killer, enemy, LootRolls.Kind.AMMO);
        }
    }

    private void drop(ServerPlayer killer, Entity enemy, LootRolls.Kind kind) {
        ItemStack stack = LootRolls.one(killer, kind, 1, random.nextLong());
        if (stack.isEmpty()) return;
        if (kind == LootRolls.Kind.AMMO) stack.setCount(Math.min(stack.getCount(), AMMO_DROP));
        if (kind == LootRolls.Kind.FOOD || kind == LootRolls.Kind.HEALING) stack.setCount(1);
        drop(enemy, stack);
    }

    private static void drop(Entity at, ItemStack stack) {
        ItemEntity item = new ItemEntity(at.level(), at.getX(), at.getY() + 0.4, at.getZ(), stack);
        item.addTag(Site.RUN_TAG);
        item.setGlowingTag(true);
        at.level().addFreshEntity(item);
    }
}
