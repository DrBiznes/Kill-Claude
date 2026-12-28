package com.killclaude.meta.unlock;

import com.killclaude.items.Passive;
import java.util.Locale;
import java.util.UUID;

/**
 * Something that is counted for each player, over all their runs. All of it is counted from the start, also what no item asks for
 * yet, so that a new item knows what somebody has already done. The hint is {@code killclaude.deed.<id>}, with the number in it,
 * and {@code killclaude.deed.<id>.one} for once.
 */
public enum Deed {
    /** Won or lost. */
    RUNS,
    WINS,
    BRANCHES,
    BOSSES,
    /** Went down. */
    DOWNS,
    /** Won a fight with next to no health. */
    CLOSE_CALLS,
    AIR_KILLS,
    /** With a wand or a book in hand. */
    SPELL_KILLS,
    /** With a gun in hand. */
    GUN_KILLS,
    /** With a melee weapon in hand. */
    MELEE_KILLS,
    /** From {@link DeedWatch#FAR} or more. */
    FAR_KILLS,
    GOLDEN_CHESTS,
    /** Won the fight at a combat shrine. */
    SHRINES,
    CRITS,
    /** Hit for {@link DeedWatch#BIG} or more. */
    BIG_HITS,
    BLEED_KILLS,
    /** Defeated while they were on fire. */
    BURN_KILLS,
    /** Defeated while they were slowed. */
    COLD_KILLS,
    /** The most at one time. */
    WEAPONS_CARRIED(true),
    /** Different ones. */
    ITEMS_CARRIED(true),
    /** The most defeated within {@link DeedWatch#CROWD_TICKS}. */
    CROWD(true);

    /** Not a sum: the highest number ever reached. */
    final boolean best;

    Deed() {
        this(false);
    }

    Deed(boolean best) {
        this.best = best;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What it is called for one branch. */
    static String branch(String wing) {
        return "branch_" + wing;
    }

    /** What it is called to carry copies of one item. The most at one time. */
    static String copies(Passive passive) {
        return COPIES + passive.id;
    }

    static final String COPIES = "copies_";

    /** On the server. Also for somebody whose connection dropped. */
    public void done(UUID player, int times) {
        Unlocked.count(player, id(), times, best);
    }
}
