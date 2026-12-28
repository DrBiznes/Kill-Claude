package com.killclaude.items;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.director.Economy;
import com.killclaude.director.FightRules;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.net.KcNetwork;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.stats.Stats;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Tokens, the run's only currency. Each player has a purse (a saved attachment, cleared by
 * {@link RunItems#reset}). Enemies drop coins that fly to whoever is near; a collected coin pays
 * every player in the zone, so nobody races a teammate for them. A coin stack taken from a chest
 * goes into that player's purse. Server thread only.
 */
public final class Tokens {
    private Tokens() {}

    /** On an enemy of a planned fight: its part of the fight's coins ({@link Economy#coins}). */
    public static final String COINS = "killclaude_coins";

    public static int balance(ServerPlayer player) {
        return player.hasData(ItemModule.TOKENS.get()) ? player.getData(ItemModule.TOKENS.get()) : 0;
    }

    public static void add(ServerPlayer player, int amount) {
        if (amount > 0) set(player, balance(player) + amount);
    }

    /** @param source what paid it, as an id. For what a run doesn't announce itself */
    public static void add(ServerPlayer player, int amount, String source) {
        add(player, amount);
        if (amount > 0) Stats.earned(player, amount, source);
    }

    /** @return false, with nothing taken, if the player can't afford it */
    public static boolean spend(ServerPlayer player, int amount) {
        int have = balance(player);
        if (amount < 0 || have < amount) return false;
        set(player, have - amount);
        return true;
    }

    static void clear(ServerPlayer player) {
        player.removeData(ItemModule.TOKENS.get());
        sync(player);
    }

    static void sync(ServerPlayer player) {
        KcNetwork.sendToPlayer(player, new TokensPayload(balance(player)));
    }

    private static void set(ServerPlayer player, int amount) {
        player.setData(ItemModule.TOKENS.get(), amount);
        sync(player);
    }

    /** What an enemy is worth: what its fight gave it to drop, or by its health if nobody planned it. */
    public static int worth(LivingEntity enemy) {
        int twice = enemy.getTags().contains(FightRules.DOUBLE) ? 2 : 1;
        if (enemy.getPersistentData().contains(COINS)) return enemy.getPersistentData().getInt(COINS) * twice;
        int party = enemy.level() instanceof ServerLevel level ? paid(level).size() : 1;
        Run run = RunManager.current();
        return Economy.worth(enemy.getMaxHealth(), party, run == null ? 1 : run.layer()) * twice;
    }

    /** For an enemy that brings a second one the fight didn't plan: that one gets this part of its coins. */
    public static void share(LivingEntity from, LivingEntity to, double part) {
        if (!from.getPersistentData().contains(COINS)) return;
        int all = from.getPersistentData().getInt(COINS), given = (int) (all * part);
        from.getPersistentData().putInt(COINS, all - given);
        to.getPersistentData().putInt(COINS, given);
    }

    /** Everyone a collected coin pays. */
    private static List<ServerPlayer> paid(ServerLevel level) {
        return level.players().stream().filter(p -> CombatZones.isCombatZone(p) && !p.isSpectator()).toList();
    }

    static void dropFrom(LivingEntity enemy) {
        if (!(enemy instanceof KcEnemy) || !(enemy.level() instanceof ServerLevel level)) return;
        int worth = worth(enemy);
        int coins = Math.min(worth, ItemTuning.MAX_COINS_PER_KILL);
        RandomSource random = enemy.getRandom();
        for (int i = 0; i < coins; i++) {
            int value = worth / coins + (i < worth % coins ? 1 : 0);
            ItemEntity coin = new ItemEntity(level, enemy.getX(), enemy.getY() + enemy.getBbHeight() * 0.5, enemy.getZ(),
                    new ItemStack(ItemModule.TOKEN_COIN.get(), value),
                    (random.nextDouble() - 0.5) * 0.3, 0.25, (random.nextDouble() - 0.5) * 0.3);
            // Collected by collectNear, never into the inventory.
            coin.setNeverPickUp();
            level.addFreshEntity(coin);
        }
    }

    /** Pulls coins toward this player and banks the ones that arrive. */
    static void collectNear(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 chest = player.position().add(0, 0.8, 0);
        for (ItemEntity coin : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(ItemTuning.COIN_MAGNET_RANGE),
                e -> e.isAlive() && e.getItem().is(ItemModule.TOKEN_COIN.get()) && e.tickCount >= ItemTuning.COIN_FREE_TICKS)) {
            Vec3 to = chest.subtract(coin.position());
            double distance = to.length();
            if (distance > ItemTuning.COIN_MAGNET_RANGE) continue;
            if (distance <= ItemTuning.COIN_COLLECT_RANGE) {
                int value = coin.getItem().getCount();
                coin.discard();
                for (ServerPlayer member : paid(level)) add(member, value, "coins");
                KitFx.sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3f, 1.5f + player.getRandom().nextFloat() * 0.3f);
                continue;
            }
            coin.setDeltaMovement(to.scale(Math.min(0.6, 0.2 + 0.4 / distance) / distance).add(0, 0.04, 0));
            coin.hasImpulse = true;
        }
    }
}
