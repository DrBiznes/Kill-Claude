package com.killclaude.combat.gun.own.packetstorm;

/** The numbers of Packet Storm. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class PacketStormTuning {
    private PacketStormTuning() {}

    public static final int MAGAZINE = 2;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 4;
    public static final int RELOAD_TICKS = 30;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 22.0;
    /** Degrees. */
    public static final double SPREAD = 7.0;
    public static final double BLOWBACK = 0.75;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 1;
    public static final int PELLETS = 8;
    /** Every so many blasts one goes express and does so many times the damage. The rest pays for it ({@code power()}). */
    public static final int EXPRESS_EVERY = 4;
    public static final double EXPRESS_DAMAGE = 1.5;
}
