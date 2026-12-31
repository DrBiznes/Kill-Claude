package com.killclaude.combat.spell;

/** Numbers for spell items. Mirrored in docs/MAGIC.md; change both together. Ticks, blocks, HP. */
public final class SpellTuning {
    private SpellTuning() {}

    public static final double BOLT_SPEED = 1.1;
    /** The three wands in the pool fire faster than the old bolts. */
    public static final double WAND_BOLT_SPEED = 1.7;
    /** Ticks a bolt flies: 66 blocks, so a wand can answer anything that can see you (enemies notice at 48). */
    public static final int BOLT_LIFE = 60;
    public static final int WAND_BOLT_LIFE = 40;
    public static final double BOLT_HIT_INFLATE = 0.3;

    // Spark Wand (Shock)
    public static final int SPARK_COOLDOWN = 7;
    public static final double SPARK_DAMAGE = 7;
    public static final double SPARK_SEEK_RANGE = 12;
    /** How hard a spark turns toward its target each tick (0..1). */
    public static final double SPARK_TURN = 0.22;
    public static final double SPARK_CHAIN_CHANCE = 0.15;
    public static final double SPARK_CHAIN_DAMAGE = 4;
    public static final double SPARK_CHAIN_RANGE = 6;

    // Ember Wand (Ignite)
    public static final int EMBER_COOLDOWN = 16;
    public static final double EMBER_DAMAGE = 20;
    public static final double EMBER_SPLASH = 8;
    public static final double EMBER_SPLASH_RADIUS = 2.5;
    public static final int EMBER_BURN_TICKS = 3;
    public static final double EMBER_BURN_DAMAGE = 1;

    // Frost Wand (Frost)
    public static final int FROST_COOLDOWN = 18;
    public static final int FROST_SHARDS = 5;
    public static final double FROST_SPREAD_DEGREES = 28;
    public static final double FROST_DAMAGE = 5;
    public static final int FROST_SLOW_TICKS = 40;
    public static final int FROST_LIFE = 14;

    // The big spells on RMB. Each wand recharges its own, also while you hold something else.
    /** Something this healthy is a boss: it is slowed instead of frozen, and black holes don't drag it. */
    public static final double HEAVY_HP = 100;
    public static final double AIM_RANGE = 48;

    // Thunderstrike (Spark Wand)
    public static final int STRIKE_RECHARGE = 120;
    public static final int STRIKE_DELAY = 7;
    public static final double STRIKE_RADIUS = 3.5;
    public static final double STRIKE_DAMAGE = 24;
    public static final int STRIKE_CHAINS = 5;
    public static final double STRIKE_CHAIN_RANGE = 9;
    public static final double STRIKE_CHAIN_DAMAGE = 9;

    // Meteor (Ember Wand)
    public static final int METEOR_RECHARGE = 200;
    public static final int METEOR_FALL = 16;
    public static final double METEOR_HEIGHT = 22;
    public static final double METEOR_RADIUS = 5;
    /** At the middle; half as much at the edge. */
    public static final double METEOR_DAMAGE = 44;

    // Ice Wave (Frost Wand)
    public static final int WAVE_RECHARGE = 150;
    public static final int WAVE_LENGTH = 16;
    public static final double WAVE_HALF_WIDTH = 1.9;
    public static final double WAVE_DAMAGE = 15;
    public static final int WAVE_FREEZE = 35;

    // Heavy Load: rocks out of the floor
    public static final int ROCK_COOLDOWN = 14;
    public static final double ROCK_DAMAGE = 19;
    /** How long one rises before it flies, and how fast. */
    public static final int ROCK_RISES = 6;
    public static final double ROCK_RISE = 0.24;
    public static final double ROCK_SPEED = 1.9;

    // Its big spell: a piece of the ground
    public static final int LOAD_RECHARGE = 180;
    public static final int LOAD_LIFT = 14;
    public static final int LOAD_FLY = 9;
    public static final double LOAD_HEIGHT = 3.8;
    public static final double LOAD_RADIUS = 4.5;
    public static final double LOAD_DAMAGE = 44;

    // Dark Mode: splinters of night
    public static final int NIGHT_COOLDOWN = 15;
    public static final int NIGHT_SPLINTERS = 3;
    public static final double NIGHT_DAMAGE = 8;
    public static final double NIGHT_SPEED = 1.8;
    public static final double NIGHT_TURN = 0.14;

    // Its big spell: a dark moon
    public static final int MOON_RECHARGE = 240;
    /** At most; it bursts where you looked when you cast it. */
    public static final int MOON_LIFE = 70;
    public static final double MOON_SPEED = 0.42;
    public static final double MOON_SIZE = 1.5;
    /** Whoever is this near its middle is hurt every so many ticks, and their shots are gone. */
    public static final double MOON_REACH = 3;
    public static final int MOON_EVERY = 8;
    public static final double MOON_DAMAGE = 7;
    public static final double MOON_BURST_RADIUS = 5;
    public static final double MOON_BURST_DAMAGE = 46;

    // Hop Count (Common): a marble of light that bounces off floors and walls, and hits harder for every bounce
    public static final int HOP_COOLDOWN = 9;
    public static final double HOP_DAMAGE = 10;
    public static final double HOP_SPEED = 1.3;
    /** Blocks per tick it falls faster every tick, and the little lift it is thrown with. */
    public static final double HOP_GRAVITY = 0.04, HOP_LIFT = 0.08;
    public static final int HOP_LIFE = 50;
    /** Bounces it has; the next thing it touches after these ends it. */
    public static final int HOP_MOST = 3;
    /** More damage for each bounce behind it. */
    public static final double HOP_BONUS = 0.25;
    /** How much speed a bounce keeps, and the least it comes up off a floor with. */
    public static final double HOP_KEEPS = 0.85, HOP_RISE = 0.28;

    // Its big spell, Flood: a handful of marbles, one right after the other
    public static final int FLOOD_RECHARGE = 120;
    public static final int FLOOD_EVERY = 2;
    /** Degrees off the look for each marble of the handful, in the order they go. */
    public static final double[] FLOOD_FAN = {0, -8, 8, -4, 4, 0};

    // Stack Overflow: every cast in a row sends one spark more
    public static final int STACK_COOLDOWN = 10;
    public static final double STACK_DAMAGE = 3;
    public static final int STACK_MOST = 5;
    /** The row ends when nothing was cast for this long. */
    public static final int STACK_GAP = 30;
    /** Degrees between two sparks of one cast. */
    public static final double STACK_FAN = 7;
    /** So many hits a second would set every item off at once: each spark counts for this much of a hit. */
    public static final double STACK_PROC = 0.6;

    // Its big spell, Overflow: lightning on everyone near
    public static final int OVERFLOW_RECHARGE = 240;
    public static final int OVERFLOW_DELAY = 7;
    public static final double OVERFLOW_RADIUS = 16;
    public static final int OVERFLOW_MOST = 8;
    public static final double OVERFLOW_DAMAGE = 30;
    /** With nobody near it comes down where you aim, on whoever stands this close. */
    public static final double OVERFLOW_LONE_RADIUS = 3.5;

    // Floating Point (Legendary): a ball of weight that throws whom it hits into the air
    public static final int FLOAT_COOLDOWN = 10;
    public static final double FLOAT_DAMAGE = 19;
    public static final double FLOAT_SPEED = 1.5;
    /** Blocks per tick upward for whoever it hits, unless they are heavy. */
    public static final double FLOAT_TOSS = 0.45;

    // Its big spell, Rounding Error: everyone in a circle floats up, and is thrown at the floor
    public static final int ROUND_RECHARGE = 200;
    public static final int ROUND_HOLD = 24;
    public static final double ROUND_RADIUS = 6;
    /** How high they are held over the floor. */
    public static final double ROUND_HEIGHT = 3;
    public static final double ROUND_DAMAGE = 70;

    // Overclock (Legendary): a stream of fire for as long as you hold it
    public static final int BREATH_COOLDOWN = 4;
    public static final double BREATH_DAMAGE = 6;
    public static final double BREATH_RANGE = 7.5;
    /** Half the stream's width at your hand, and how much wider it gets with every block. */
    public static final double BREATH_NARROW = 0.6, BREATH_WIDENS = 0.3;
    /** Five hits a second: each counts for this much of a hit for items. */
    public static final double BREATH_PROC = 0.5;

    // Its big spell, Thermal Runaway: rings of fire pillars round you, each further out than the last
    public static final int RUNAWAY_RECHARGE = 200;
    public static final int RUNAWAY_WINDUP = 6;
    public static final int RUNAWAY_RINGS = 3;
    /** Blocks from one ring to the next, and ticks. */
    public static final double RUNAWAY_STEP = 2.6;
    public static final int RUNAWAY_EVERY = 5;
    public static final double RUNAWAY_HEIGHT = 5;
    public static final double RUNAWAY_DAMAGE = 56;

    // Cutting Edge (Legendary): a wide crescent of light that goes through everyone
    public static final int CRESCENT_COOLDOWN = 12;
    public static final double CRESCENT_DAMAGE = 22;
    public static final double CRESCENT_SPEED = 1.6;
    public static final int CRESCENT_LIFE = 16;
    public static final double CRESCENT_HALF_WIDTH = 1.3;

    // Its big spell, Bleeding Edge: a sword of light as long as a room, swung from right to left
    public static final int SWORD_RECHARGE = 200;
    public static final int SWORD_WINDUP = 8;
    public static final int SWORD_SWING = 6;
    public static final double SWORD_LENGTH = 10;
    /** Degrees, half to either side of where you look. */
    public static final double SWORD_ARC = 160;
    /** Whoever is no further above or below you than this is in its way. */
    public static final double SWORD_TALL = 3;
    public static final double SWORD_DAMAGE = 80;

    // Callback (Common): a ring of light that flies out and comes back, through everyone, both ways
    public static final int DISC_COOLDOWN = 14;
    public static final double DISC_DAMAGE = 8;
    public static final double DISC_SPEED = 1.3;
    /** Ticks before it turns round; a wall turns it sooner. */
    public static final int DISC_OUT = 12;
    public static final double DISC_HALF_WIDTH = 0.6;

    // Its big spell, Promise: three big rings in a fan, and each comes back
    public static final int PROMISE_RECHARGE = 120;
    public static final double PROMISE_DAMAGE = 14;
    public static final double PROMISE_FAN = 14;
    public static final double PROMISE_HALF_WIDTH = 1.1;

    // Bubble Sort (Uncommon): slow bubbles that burst on whatever they touch
    public static final int BUBBLE_COOLDOWN = 8;
    public static final double BUBBLE_DAMAGE = 9;
    public static final double BUBBLE_SPEED = 0.6;
    public static final int BUBBLE_LIFE = 45;
    public static final double BUBBLE_RADIUS = 2.2;

    // Its big spell, Big O: one huge bubble that takes light enemies along and bursts where you aimed
    public static final int BIGO_RECHARGE = 240;
    public static final int BIGO_LIFE = 70;
    public static final double BIGO_SPEED = 0.35;
    public static final double BIGO_SIZE = 1.8;
    public static final double BIGO_REACH = 3.5;
    public static final double BIGO_RADIUS = 5;
    public static final double BIGO_DAMAGE = 50;

    // Extended Thinking (Common): hold to draw an arrow of light, let go to loose it
    /** Ticks to a full draw. A full one goes through everyone. */
    public static final int THINK_FULL = 30;
    public static final int THINK_COOLDOWN = 6;
    public static final double THINK_LEAST = 7;
    public static final double THINK_DAMAGE = 46;
    public static final double THINK_SPEED = 2.6;
    public static final double THINK_HALF_WIDTH = 0.5;

    // Its big spell, Conclusion: three full arrows at once, without the wait
    public static final int CONCLUSION_RECHARGE = 200;
    public static final double CONCLUSION_DAMAGE = 27;
    public static final double CONCLUSION_FAN = 12;

    // Spin Lock (Rare): blades of wind at short range that shove
    public static final int GUST_COOLDOWN = 8;
    public static final double GUST_DAMAGE = 13;
    public static final double GUST_SPEED = 1.5;
    public static final int GUST_LIFE = 5;
    public static final double GUST_PUSH = 0.45;

    // Its big spell, Cyclone: a whirlwind that walks ahead of you and takes light enemies round with it
    public static final int CYCLONE_RECHARGE = 200;
    public static final int CYCLONE_TICKS = 60;
    public static final double CYCLONE_SPEED = 0.3;
    public static final double CYCLONE_RADIUS = 4.5;
    public static final double CYCLONE_TALL = 7;
    public static final int CYCLONE_EVERY = 6;
    public static final double CYCLONE_DAMAGE = 5;

    // Echo Wand (Echo)
    public static final int ECHO_COOLDOWN = 30;
    public static final double ECHO_DAMAGE = 7;
    public static final int ECHO_DELAY = 20;

    // Static Wand (Shock, channel)
    public static final int STATIC_INTERVAL = 5;
    public static final int STATIC_TARGETS = 3;
    public static final double STATIC_RANGE = 10;
    public static final double STATIC_DAMAGE = 2;
    /** Move speed while channelling, as a multiplier. */
    public static final double STATIC_MOVE = 0.6;

    // Books
    public static final int COLD_STORAGE_CHARGES = 1;
    public static final double COLD_STORAGE_RANGE = 24;
    public static final int COLD_STORAGE_TICKS = 40;

    public static final int FORK_BOMB_CHARGES = 2;
    public static final int FORK_BOMB_WINDUP = 10;
    public static final int FORK_BOMB_STAGES = 4; // 1, 2, 4, 8
    public static final int FORK_BOMB_STAGE_DELAY = 6;
    public static final double FORK_BOMB_DAMAGE = 4;
    public static final double FORK_BOMB_RADIUS = 2;
    public static final double FORK_BOMB_SPREAD = 1.6;

    public static final int FIREWALL_CHARGES = 3;
    public static final int FIREWALL_WINDUP = 8;
    public static final int FIREWALL_WIDTH = 7;
    public static final double FIREWALL_DISTANCE = 4;
    public static final int FIREWALL_TICKS = 100;
    public static final double FIREWALL_DAMAGE = 2;
    public static final int FIREWALL_DAMAGE_EVERY = 10;
    public static final double FIREWALL_HEIGHT = 3;

    // Book of Garbage Collection: a black hole
    public static final int HOLE_CHARGES = 2;
    public static final int HOLE_WINDUP = 8;
    public static final int HOLE_TICKS = 60;
    public static final double HOLE_RANGE = 24;
    public static final double HOLE_RADIUS = 8;
    /** Blocks per tick at the rim; stronger closer in. */
    public static final double HOLE_PULL = 0.32;
    /** Enemy shots this close are swallowed. */
    public static final double HOLE_EATS = 3.5;
    public static final int HOLE_DAMAGE_EVERY = 10;
    public static final double HOLE_DAMAGE = 2;
    public static final double HOLE_BURST_RADIUS = 5;
    public static final double HOLE_BURST_DAMAGE = 20;

    // Book of Full Attention: a beam
    public static final int BEAM_CHARGES = 1;
    public static final int BEAM_WINDUP = 14;
    public static final int BEAM_TICKS = 60;
    public static final double BEAM_RANGE = 48;
    public static final double BEAM_HALF_WIDTH = 0.8;
    public static final int BEAM_DAMAGE_EVERY = 3;
    public static final double BEAM_DAMAGE = 5;
    public static final double BEAM_MOVE = 0.5;

    /** Books are used once per press; this stops a held button from spending two charges. */
    public static final int BOOK_COOLDOWN = 20;

    // Scrolls
    public static final double INTERRUPT_RANGE = 32;
    public static final double INTERRUPT_PUSH_RANGE = 6;
    public static final int SCROLL_STACK = 16;
    public static final int SCROLL_COOLDOWN = 10;

    /** Scroll of Undo: how far back it goes. */
    public static final int UNDO_TICKS = 60;

    /** Scroll of Firewall. */
    public static final int WALL_TICKS = 160;
    public static final int WALL_WIDTH = 9;
    public static final double WALL_DAMAGE = 5;

    /** Scroll of Meteor Shower: one rock every so many ticks, each somewhere near where you look just then. */
    public static final int SHOWER_ROCKS = 10;
    public static final int SHOWER_EVERY = 5;
    public static final double SHOWER_SPREAD = 5;
    public static final double SHOWER_RADIUS = 3;
    public static final double SHOWER_DAMAGE = 20;
}
