package com.killclaude.combat;

import com.killclaude.items.ProcFeed;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What {@link Stat#LUCK} does, in one place for everyone who rolls for a player (docs/TIERS.md §3a). 0 is normal, and a first
 * Lucky Seed is worth 1. Each point is half another try, and the best try counts: with 2 points a 10% chance has two tries.
 *
 * <p>Luck changes what you find and what your items set off. It never changes prices, what enemies pay, or the shop's shelves.
 */
public final class Luck {
    private Luck() {}

    private static final double TRIES_PER_POINT = 0.5, FEWEST_TRIES = 0.25;

    /** One player's luck; 0 for nobody in particular. */
    public static double of(@Nullable LivingEntity who) {
        return who == null || who.level().isClientSide ? 0 : Combat.api().stats(who).get(Stat.LUCK);
    }

    /** A party's luck: the average, so that it is worth the same whoever carries it and however many they are. */
    public static double party(Collection<ServerPlayer> players) {
        return players.stream().mapToDouble(Luck::of).average().orElse(0);
    }

    /** A chance from 0 to 1, with this much luck. What never or always happens stays that way. */
    public static double chance(double chance, double luck) {
        if (chance <= 0) return 0;
        return chance >= 1 ? 1 : 1 - Math.pow(1 - chance, tries(luck));
    }

    /** Whether something with this chance happens to them. */
    public static boolean roll(LivingEntity who, double chance) {
        double roll = who.getRandom().nextDouble();
        if (roll >= chance(chance, of(who))) return false;
        if (who instanceof ServerPlayer player) ProcFeed.lucky(player, roll, chance);
        return true;
    }

    /**
     * From 0 to 1 where more is better, as the best of their tries. It takes one number from {@code random} whatever the luck
     * is, so a seeded roll stays the same roll, and more luck never makes it worse.
     */
    public static double best(RandomSource random, double luck) {
        return Math.pow(random.nextDouble(), 1 / tries(luck));
    }

    private static double tries(double luck) {
        return Math.max(FEWEST_TRIES, 1 + luck * TRIES_PER_POINT);
    }
}
