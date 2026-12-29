package com.killclaude.combat.gun;

/** Numbers for our own guns and modifiers. Mirrored in docs/m1b/arsenal.md §2a and §2b; change both together. */
public final class OwnTuning {
    private OwnTuning() {}

    // --- Token Stream ---------------------------------------------------------------------------------

    public static final double TOKEN_STREAM_DAMAGE = 3.0;
    /** Degrees. Wide on purpose: it is a close-range gun, whatever the size of the map. */
    public static final double TOKEN_STREAM_SPREAD = 4.0;
    public static final int TOKEN_STREAM_FIRE_DELAY = 2;
    public static final int TOKEN_STREAM_MAGAZINE = 30;
    public static final int TOKEN_STREAM_RELOAD_TICKS = 30;
    public static final int TOKEN_STREAM_SLOTS = 6;
    public static final double TOKEN_STREAM_KNOCKBACK = 0.08;

    // --- Rubber Duck Launcher -------------------------------------------------------------------------

    /** Everybody within DUCK_RADIUS of the burst takes all of it. */
    public static final double DUCK_DAMAGE = 18;
    public static final double DUCK_RADIUS = 2.5;
    public static final int DUCK_FIRE_DELAY = 10;
    public static final int DUCK_MAGAZINE = 6;
    public static final int DUCK_RELOAD_TICKS = 36;
    public static final double DUCK_SPREAD = 1;
    /** Blocks a tick, and what it loses to gravity in each. */
    public static final double DUCK_SPEED = 1.15;
    public static final double DUCK_GRAVITY = 0.05;
    /** How often it bounces before it bursts, how much speed a bounce gives back, and how high it hops off a floor at least. */
    public static final int DUCK_BOUNCES = 2;
    public static final double DUCK_BOUNCE = 0.65;
    public static final double DUCK_HOP = 0.28;
    public static final int DUCK_LIFE = 80;
    public static final double DUCK_PUSH = 0.35;

    // --- Pop-Up Blocker -------------------------------------------------------------------------------

    public static final double WINDOW_DAMAGE = 5;
    /** The window that makes it this many closes them all: this many times a window's damage, to everybody within WINDOW_RADIUS. */
    public static final int WINDOWS = 5;
    public static final double WINDOW_BANG = 4;
    public static final double WINDOW_RADIUS = 3;
    public static final int WINDOW_FIRE_DELAY = 4;
    public static final int WINDOW_MAGAZINE = 20;
    public static final int WINDOW_RELOAD_TICKS = 34;
    public static final double WINDOW_SPREAD = 1.5;
    public static final double WINDOW_SPEED = 2;
    /** Half its width in flight, so it hits a little beside the crosshair too. */
    public static final double WINDOW_HALF = 0.2;
    public static final int WINDOW_LIFE = 40;
    /** Ticks it sticks after the last one landed. */
    public static final int WINDOW_STAYS = 120;
    public static final double WINDOW_PUSH = 0.05;

    // --- 404 ------------------------------------------------------------------------------------------

    public static final double LOST_DAMAGE = 35;
    public static final int LOST_FIRE_DELAY = 12;
    public static final int LOST_MAGAZINE = 8;
    public static final int LOST_RELOAD_TICKS = 30;
    public static final double LOST_SPEED = 2;
    /** Ticks until it vanishes, how long it is gone, and how long it shows itself behind them before it hits. */
    public static final int LOST_AFTER = 2;
    public static final int LOST_GONE = 4;
    public static final int LOST_SHOWS = 3;
    /** How far from where it vanished it finds somebody, and how far behind their back and over their head it turns up. */
    public static final double LOST_RANGE = 24;
    public static final double LOST_BEHIND = 0.9;
    public static final double LOST_ABOVE = 0.35;
    public static final double LOST_PUSH = 0.4;

    // --- Kernel Panic ---------------------------------------------------------------------------------

    /** The first blast, to everybody within PANIC_RADIUS. The second comes PANIC_GAP ticks later, PANIC_AGAIN times as strong and over PANIC_AGAIN_RADIUS. */
    public static final double PANIC_DAMAGE = 14;
    public static final double PANIC_RADIUS = 3;
    public static final double PANIC_AGAIN = 1.6;
    public static final double PANIC_AGAIN_RADIUS = 4.5;
    public static final int PANIC_GAP = 12;
    public static final int PANIC_FIRE_DELAY = 14;
    public static final int PANIC_MAGAZINE = 4;
    public static final int PANIC_RELOAD_TICKS = 40;
    public static final double PANIC_SPREAD = 1;
    public static final double PANIC_SPEED = 1.3;
    public static final double PANIC_GRAVITY = 0.045;
    public static final int PANIC_LIFE = 80;
    /** How hard the first blast throws up, and the second away. */
    public static final double PANIC_LIFT = 0.55;
    public static final double PANIC_PUSH = 0.6;

    // --- Beam Search ----------------------------------------------------------------------------------

    /** One pulse of the beam. It forks to BEAM_FORKS others within BEAM_FORK_RANGE of whom it hits, each for BEAM_FORK of it. */
    public static final double BEAM_DAMAGE = 10;
    public static final int BEAM_FORKS = 3;
    public static final double BEAM_FORK = 0.5;
    public static final double BEAM_FORK_RANGE = 7;
    public static final double BEAM_RANGE = 40;
    public static final double BEAM_WIDE = 0.15;
    public static final int BEAM_FIRE_DELAY = 4;
    public static final int BEAM_MAGAZINE = 24;
    public static final int BEAM_RELOAD_TICKS = 32;
    /** Ticks the light stays after the last pulse. */
    public static final int BEAM_LINGER = 6;

    // --- Ship It --------------------------------------------------------------------------------------

    /** The rocket: all of it within SHIP_FULL blocks, falling to SHIP_EDGE of it at SHIP_RADIUS. */
    public static final double SHIP_DAMAGE = 57;
    public static final double SHIP_RADIUS = 4.5;
    public static final double SHIP_FULL = 2;
    public static final double SHIP_EDGE = 0.5;
    /** What comes out of the blast: so many, each for this much of the rocket, at enemies within SHIP_HOTFIX_RANGE. */
    public static final int SHIP_HOTFIXES = 4;
    public static final double SHIP_HOTFIX = 0.1;
    public static final double SHIP_HOTFIX_RANGE = 14;
    public static final int SHIP_FIRE_DELAY = 20;
    public static final int SHIP_MAGAZINE = 2;
    public static final int SHIP_RELOAD_TICKS = 50;
    /** Blocks a tick as it leaves, what that is multiplied by each tick, and where it stops growing. */
    public static final double SHIP_SPEED = 0.7;
    public static final double SHIP_FASTER = 1.12;
    public static final double SHIP_TOP_SPEED = 2.6;
    public static final int SHIP_LIFE = 70;
    public static final double SHIP_PUSH = 0.8;
    public static final double HOTFIX_SPEED = 0.85;
    public static final int HOTFIX_LIFE = 50;

    // --- Uplink ---------------------------------------------------------------------------------------

    /** One pulse, to everybody within UPLINK_RADIUS of the pillar. It comes down UPLINK_LOCK ticks after the first shot, which is a pulse too, and follows the aim at UPLINK_SPEED blocks a tick. */
    public static final double UPLINK_DAMAGE = 12;
    public static final double UPLINK_RADIUS = 2.5;
    public static final int UPLINK_LOCK = 10;
    public static final double UPLINK_SPEED = 0.7;
    public static final double UPLINK_RANGE = 48;
    public static final int UPLINK_FIRE_DELAY = 4;
    public static final int UPLINK_MAGAZINE = 20;
    public static final int UPLINK_RELOAD_TICKS = 40;
    /** Ticks it stays after the last shot. */
    public static final int UPLINK_LINGER = 8;

    // --- Modifiers ------------------------------------------------------------------------------------

    /** High Temperature: each trigger pull multiplies its damage by a random number in this range. */
    public static final double TEMPERATURE_MIN = 0.5;
    public static final double TEMPERATURE_MAX = 2.0;

    /** First Token: damage multiplier of the first shot of a full magazine. */
    public static final double FIRST_TOKEN_MULTIPLIER = 2.0;
    /** Stop Sequence: damage multiplier of the last shot in the magazine. */
    public static final double STOP_SEQUENCE_MULTIPLIER = 3.0;

    /** Far Lookup: no bonus up to this many blocks from the shooter... */
    public static final double FAR_LOOKUP_START = 12.0;
    /** ...then this much per block (0.025 = +2.5%)... */
    public static final double FAR_LOOKUP_PER_BLOCK = 0.025;
    /** ...up to this much in total (1.0 = double damage, reached at 52 blocks). */
    public static final double FAR_LOOKUP_MAX = 1.0;

    /** Cache Hit: rounds a kill puts back in the magazine. */
    public static final int CACHE_HIT_ROUNDS = 3;

    // --- Signatures: one per gun of the playtest pool ----------------------------------------------------

    /** Token Stream: damage added by each hit in a row, how many count, and the pause that ends the row. */
    public static final double STREAM_PER_HIT = 0.03;
    public static final int STREAM_MAX_HITS = 25;
    public static final int STREAM_GAP_TICKS = 25;

    /** Hot Path: burn damage every BURN_EVERY ticks for BURN_TICKS after the last hit, and the burst when a burning enemy dies. */
    public static final double BURN_DAMAGE = 1.5;
    public static final int BURN_EVERY = 10;
    public static final int BURN_TICKS = 60;
    public static final double FLARE_DAMAGE = 8;
    public static final double FLARE_RADIUS = 4;

    /** Breaking Change: speed given in the air (or by a shot at the floor), on the ground, and the most sideways speed it can build. */
    public static final double KICK_AIR = 0.95;
    public static final double KICK_GROUND = 0.2;
    public static final double KICK_MAX_SPEED = 1.3;

    /** Full Stop: damage and fire rate over the plain Arquebus, how many hits in a row end in the big one, its multiplier, and its shockwave. */
    public static final int PUNCTUATION_ROW = 4;
    public static final double PUNCTUATION_DAMAGE = 1.4;
    public static final double PUNCTUATION_FIRE_RATE = 1.4;
    public static final double PUNCTUATION_LAST = 3.0;
    public static final double PUNCTUATION_WAVE = 12;
    public static final double PUNCTUATION_RADIUS = 3.5;

    /** Edge Case: damage added per bounce up to the maximum, how far a bounce looks for an enemy, and reload speed. */
    public static final double BANK_PER_BOUNCE = 0.5;
    public static final double BANK_MAX = 1.5;
    public static final double BANK_RANGE = 24;
    public static final double BANK_RELOAD = 1.5;

    /** Long Context: damage and reload speed over the plain Musket, and damage added per enemy already hit, up to the maximum. */
    public static final double LINE_DAMAGE = 2.5;
    public static final double LINE_RELOAD = 1.6;
    public static final double LINE_PER_ENEMY = 0.4;
    public static final double LINE_MAX = 2.0;
}
