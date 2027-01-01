package com.killclaude.items;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.director.Economy;
import com.killclaude.director.FightRules;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.food.Meals;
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
import org.jetbrains.annotations.Nullable;

/**
 * Tokens, the run's only currency. Each player has a purse (a saved attachment, cleared by
 * {@link RunItems#reset}). An enemy drops its coins once for every player, and each of them sees and collects only
 * their own ({@link CoinEntity}), so nobody races a teammate for them and nobody's purse moves because a friend
 * walked over a coin. Until 2026-12-29 there was one set of coins and a collected one paid everybody; a coin that
 * is nobody's still does, and {@link ItemTuning#OWN_COINS} switches all of it back. A coin stack taken from a chest
 * goes into that player's purse. Server thread only.
 */
public final class Tokens {
    private Tokens() {}

    /** On an enemy of a planned fight: its part of the fight's coins ({@link Economy#coins}). */
    public static final String COINS = "killclaude_coins";

    public static int balance(ServerPlayer player) {
        return player.hasData(ItemModule.TOKENS.get()) ? player.getData(ItemModule.TOKENS.get()) : 0;
    }

    /** Whoever had Carrot Cake at the ranch gets a tenth more ({@code ranch/food/Meals}). */
    public static void add(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        int more = Meals.more(player, amount);
        set(player, balance(player) + amount + more);
        if (more > 0) Stats.earned(player, more, "meal");
    }

    /** What they had already, for somebody who comes back into a run. */
    static void giveBack(ServerPlayer player, int amount) {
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

    /** What an enemy is worth: what its fight gave it to drop, or next to nothing if nobody planned it. */
    public static int worth(LivingEntity enemy) {
        int twice = enemy.getTags().contains(FightRules.DOUBLE) ? 2 : 1;
        if (enemy.getPersistentData().contains(COINS)) return enemy.getPersistentData().getInt(COINS) * twice;
        Run run = RunManager.current();
        return Economy.pay(Economy.STRAY_PAY, run == null ? 1 : run.layer()) * twice;
    }

    /** For an enemy that brings a second one the fight didn't plan: that one gets this part of its coins. */
    public static void share(LivingEntity from, LivingEntity to, double part) {
        if (!from.getPersistentData().contains(COINS)) return;
        int all = from.getPersistentData().getInt(COINS), given = (int) (all * part);
        from.getPersistentData().putInt(COINS, all - given);
        to.getPersistentData().putInt(COINS, given);
    }

    /** Everyone a kill pays, and a collected coin that is nobody's. */
    private static List<ServerPlayer> paid(ServerLevel level) {
        return level.players().stream().filter(p -> CombatZones.isCombatZone(p) && !p.isSpectator()).toList();
    }

    static void dropFrom(LivingEntity enemy) {
        if (!(enemy instanceof KcEnemy) || !(enemy.level() instanceof ServerLevel level)) return;
        int worth = worth(enemy);
        List<ServerPlayer> paid = ItemTuning.OWN_COINS ? paid(level) : List.of();
        // With nobody to pay, they lie there for whoever comes.
        if (paid.isEmpty()) drop(level, enemy, worth, null);
        for (ServerPlayer member : paid) {
            // Too far off to ever find them: their part comes as it is.
            if (member.distanceToSqr(enemy) > ItemTuning.COIN_OWN_RANGE * ItemTuning.COIN_OWN_RANGE) add(member, worth, "coins");
            else drop(level, enemy, worth, member);
        }
    }

    /** @param whose the only one who sees and collects them, or null for coins that pay everybody */
    private static void drop(ServerLevel level, LivingEntity enemy, int worth, @Nullable ServerPlayer whose) {
        int coins = Math.min(worth, ItemTuning.MAX_COINS_PER_KILL);
        RandomSource random = enemy.getRandom();
        for (int i = 0; i < coins; i++) {
            ItemStack stack = new ItemStack(ItemModule.TOKEN_COIN.get(), worth / coins + (i < worth % coins ? 1 : 0));
            double x = enemy.getX(), y = enemy.getY() + enemy.getBbHeight() * 0.5, z = enemy.getZ(), dx = (random.nextDouble() - 0.5) * 0.3, dz = (random.nextDouble() - 0.5) * 0.3;
            ItemEntity coin = whose == null ? new ItemEntity(level, x, y, z, stack, dx, 0.25, dz) : new CoinEntity(level, x, y, z, stack, dx, 0.25, dz, whose.getUUID());
            // Collected by collectNear, never into the inventory.
            coin.setNeverPickUp();
            level.addFreshEntity(coin);
        }
    }

    /** Whether this player can have this coin: it is theirs, or nobody's. */
    public static boolean mine(ItemEntity coin, ServerPlayer player) {
        return !(coin instanceof CoinEntity own) || own.whose.equals(player.getUUID());
    }

    /** Pulls coins toward this player and banks the ones that arrive. */
    static void collectNear(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 chest = player.position().add(0, 0.8, 0);
        for (ItemEntity coin : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(ItemTuning.COIN_MAGNET_RANGE),
                e -> e.isAlive() && e.getItem().is(ItemModule.TOKEN_COIN.get()) && e.tickCount >= ItemTuning.COIN_FREE_TICKS && mine(e, player))) {
            Vec3 to = chest.subtract(coin.position());
            double distance = to.length();
            if (distance > ItemTuning.COIN_MAGNET_RANGE) continue;
            if (distance <= ItemTuning.COIN_COLLECT_RANGE) {
                int value = coin.getItem().getCount();
                coin.discard();
                if (coin instanceof CoinEntity) add(player, value, "coins");
                else for (ServerPlayer member : paid(level)) add(member, value, "coins");
                KitFx.sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3f, 1.5f + player.getRandom().nextFloat() * 0.3f);
                continue;
            }
            coin.setDeltaMovement(to.scale(Math.min(0.6, 0.2 + 0.4 / distance) / distance).add(0, 0.04, 0));
            coin.hasImpulse = true;
        }
    }
}
