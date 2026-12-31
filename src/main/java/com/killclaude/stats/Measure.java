package com.killclaude.stats;

import java.util.Locale;

/**
 * What is counted. Each has names under it, such as the weapon or the source, and is kept for each player and place.
 * The id is in the files, so don't rename one: old files would lose it.
 */
public enum Measure {
    /**
     * Seconds: {@code all}, of those in a {@code fight}, as a {@code ghost}, and {@code short_health}, {@code short_food}, {@code short_bullets}
     * ({@link Short}). {@code full_health} and {@code many_bullets} are the other end. {@code gun}: had one at all.
     */
    TIME,
    /** Health taken off enemies, by weapon. More than they had left doesn't count. */
    DEALT,
    /** Shots, blows, throws and casts, by weapon. */
    USES,
    /** Seconds in the pack, by weapon. */
    CARRIED,
    /** Health lost, by enemy and attack ({@code hall_monitor/hall_monitor_sweep}), or by what else it was ({@code pit}). */
    TAKEN,
    /** Enemies, by kind. */
    KILLS,
    /** The same ones by {@code DamageEvent.Kind}, and {@code air} for those killed while off the ground. */
    KILLS_BY,
    /** Ghosts, by what did it. */
    DOWNS,
    /** Second chances used, by what did it. */
    SPARED,
    /** Health that came back, by source. */
    HEALED,
    /** {@code health} healed over the top, {@code food} points eaten over the top. */
    WASTED,
    /** Things eaten or drunk, by item. */
    EATEN,
    /** Supplies, as {@code bullets/shop}: which, and where from. Counted when given, also if they are left lying. */
    FOUND,
    /** Supplies thrown to this player out of a chest or over a counter, and picked up. The rest of those was left lying. */
    PICKED,
    /** Supplies used up: {@code bullets}, {@code healing} in charges of the Hotfix, {@code food}. */
    USED,
    /** Supplies that fell out of enemies for whoever comes first. Only counted for the party. */
    FELL,
    /** Utilities used up, by id. Those found are in {@link #GOT}. */
    UTILITIES,
    /** Weapons and items given, by id. */
    GOT,
    /** And thrown away. */
    DROPPED,
    /** Chests opened, by size. */
    OPENED,
    /** Chests in play that this player never opened, by size, once the run is over. */
    LEFT_SHUT,
    /** From the shop and the canteen, by id. */
    BOUGHT,
    /** What was on the shelves and not bought, by id, once the run is over. */
    NOT_BOUGHT,
    /** Tokens, by source. */
    EARNED,
    /** Tokens, by what they went into. */
    SPENT;

    public final String id = name().toLowerCase(Locale.ROOT);
}
