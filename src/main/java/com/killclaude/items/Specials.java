package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.StatSheet.Op;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import net.minecraft.server.level.ServerPlayer;

/**
 * The five items of the worlds' own shops (docs/LOCALS.md §4), and Swap Space. What each is worth depends on something outside of itself: branches,
 * the biggest stack, hearts, Tokens, how many different items. So it is worked out twice a second and not only when the pack changes.
 */
final class Specials {
    private Specials() {}

    private static final int EVERY = 10;

    static void tick(ServerPlayer player, ItemServer.State s) {
        if (player.tickCount % EVERY != 0) return;
        for (Passive passive : Passive.values()) {
            int count = passive != Passive.QUICK_DRAW && (passive.shopOnly() || passive == Passive.SWAP_SPACE) ? s.counts[passive.ordinal()] : 0;
            if (count > 0) apply(player, passive, passive.strength(count));
        }
    }

    /** What the worth of these depends on, outside of themselves. */
    interface Facts {
        int branches();

        int biggest();

        double maxHealth();

        int different();

        int tokens();
    }

    /** @param n how many full copies it counts as; 0 takes it away */
    static void apply(ServerPlayer player, Passive passive, double n) {
        put(Combat.api().stats(player), passive, n, new Facts() {
            @Override
            public int branches() {
                return Specials.branches();
            }

            @Override
            public int biggest() {
                return Specials.biggest(player);
            }

            @Override
            public double maxHealth() {
                return player.getMaxHealth();
            }

            @Override
            public int different() {
                return Specials.different(player);
            }

            @Override
            public int tokens() {
                return Tokens.balance(player);
            }
        });
    }

    /** Puts what {@code n} copies are worth on this sheet. */
    static void put(StatSheet sheet, Passive passive, double n, Facts facts) {
        double worth = (passive == Passive.SWAP_SPACE ? Math.min(1, n) : n) * switch (passive) {
            case PRETRAINING -> ItemTuning.PRETRAINING_DAMAGE * facts.branches();
            case OVERFITTING -> ItemTuning.OVERFITTING_DAMAGE * Math.min(ItemTuning.OVERFITTING_MOST, facts.biggest());
            case FROZEN_WEIGHTS -> ItemTuning.FROZEN_DAMAGE * facts.maxHealth() / 2;
            case SWAP_SPACE -> ItemTuning.SWAP_DAMAGE * facts.different();
            case TOKEN_LIMIT -> limitCrit(facts.tokens(), 1);
            case REGULARIZATION -> ItemTuning.REGULARIZATION_DAMAGE * facts.different();
            default -> throw new IllegalArgumentException(passive.id);
        };
        if (worth <= 0) sheet.removeModifiers(passive.source);
        else if (passive == Passive.TOKEN_LIMIT) sheet.setModifier(passive.source, Stat.CRIT_CHANCE, Op.ADD, Math.min(ItemTuning.LIMIT_MOST, worth));
        else sheet.setModifier(passive.source, Stat.DAMAGE, Op.ADD, passive == Passive.REGULARIZATION ? Math.min(ItemTuning.REGULARIZATION_MOST, worth) : worth);
    }

    /** The crit chance their purse gives with {@code n} full copies of the Token Limit. */
    static double limitCrit(ServerPlayer player, double n) {
        return limitCrit(Tokens.balance(player), n);
    }

    private static double limitCrit(int tokens, double n) {
        return n <= 0 ? 0 : Math.min(ItemTuning.LIMIT_MOST, n * ItemTuning.LIMIT_CRIT * (tokens / ItemTuning.LIMIT_TOKENS));
    }

    private static int branches() {
        Run run = RunManager.current();
        return run == null ? 0 : run.branchesDone();
    }

    /** How many different passives and accessories, itself among them. */
    private static int different(ServerPlayer player) {
        int n = 0;
        for (Passive passive : Passive.values()) if (player.getInventory().countItem(ItemModule.item(passive)) > 0) n++;
        return n;
    }

    /** The most copies of any one passive, but never of the specials themselves. */
    private static int biggest(ServerPlayer player) {
        int most = 0;
        for (Passive passive : Passive.values()) if (!passive.shopOnly()) most = Math.max(most, player.getInventory().countItem(ItemModule.item(passive)));
        return most;
    }
}
