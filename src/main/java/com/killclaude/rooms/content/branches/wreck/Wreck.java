package com.killclaude.rooms.content.branches.wreck;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.FigureheadEntity;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.content.branches.wreck.Hull.Hold;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Wreck (docs/layers/cache/README.md §7a): the ship that hangs on chains in The Cache. In every hold are winches that roll it onto its red
 * side, its keel or its green side, and a bulkhead's only tunnel is at floor height on just one of them. The ship stands three times side by
 * side ({@link Side}), and a roll takes everybody across ({@link Ship}).
 */
public final class Wreck {
    private Wreck() {}

    public static final String ID = "wreck";
    public static final BlockPos ORIGIN = new BlockPos(1024, 112, -1152);
    public static final Wings.Wing WING = new Wings.Wing(ID, Wreck::build, EnemyEntities.FIGUREHEAD.id(), Blocks.LIME_WOOL, 0x80C71F,
            "A shipwreck you can roll. Winches turn the whole ship onto its red side, its keel or its green side, and the floor becomes a wall. Loose cannons run across after every roll and hit whoever is in their lane. A brass ball in a glass maze has to be rolled to a hole that opens the door. Boss: The Figurehead, who stands through any roll while her anchor is dug in. Roll while it is out.");

    /** Ticks a winch of the last hold needs before it works again. */
    private static final int REWINDS = 150;
    private static final int MAST = Hold.MAIN.middle();
    private static final List<Integer> GUN_LANES = List.of(47, 55, 63, 70), LONG_LANES = List.of(113, 129);

    private static final Look TIMBER = new Look() {
        {
            base = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            body = Mix.of(Blocks.SPRUCE_PLANKS);
            course = frieze = Mix.of(Blocks.DARK_OAK_PLANKS);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.OAK_PLANKS).defaultBlockState();
            border = Mix.of(Blocks.DARK_OAK_PLANKS);
            dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            ceiling = Mix.of(Blocks.SPRUCE_PLANKS);
            roof = Mix.of(Blocks.DARK_OAK_PLANKS);
            cover = Mix.of(Blocks.BARREL);
            pier = under = fill = Mix.of(Blocks.DARK_OAK_PLANKS);
            rock = Mix.of(Blocks.SMOOTH_SANDSTONE);
            trim = BuildingBlocks.CACHE;
            rim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            deck = Mix.of(Blocks.OAK_PLANKS);
            deckRim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = stand = BuildingBlocks.PANEL_BRASS.get().defaultBlockState();
            frame = BuildingBlocks.TRIM_CACHE_CORNER.get().defaultBlockState();
            step = stair = Blocks.DARK_OAK_STAIRS;
            slab = Blocks.DARK_OAK_SLAB;
        }
    };

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x57AECCL);
        site.mapInside = true;
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        s.look = TIMBER;
        int feet = Side.KEEL.feet();
        Halls.lobby(site, s, 0, 0, feet, Direction.SOUTH, null);
        Halls.woolRoom(site, s, ID, 0, 224, feet, Direction.NORTH);
        Halls.corridor(s, 0, 9, 0, 15, feet);
        Halls.corridor(s, 0, 208, 0, 216, feet);
        s.set(0, feet + 5, 13, TIMBER.light);
        s.set(0, feet + 5, 211, TIMBER.light);

        Hull hull = new Hull(s);
        hull.build();
        List<Integer> lanes = java.util.stream.Stream.concat(GUN_LANES.stream(), LONG_LANES.stream()).toList();
        for (Hold hold : Hold.values()) for (int z = hold.from + 1; z < hold.to; z++) {
            int at = z;
            boolean clear = lanes.stream().noneMatch(lane -> Math.abs(lane - at) <= 3);
            if (z % 12 == 9 && clear && z >= hold.from + 2 && z <= hold.to - 2) hull.porthole(z);
            if (z % 12 == 3 && clear && z >= hold.from + 2 && z <= hold.to - 2) hull.hatch(z);
            // The mast has its own timbers.
            if (z % 6 == 0 && clear && Math.abs(z - MAST) > 3) hull.knees(z);
        }
        hull.tunnel(Side.KEEL, Hull.STERN, Hold.CABIN.from - 1);
        hull.tunnel(Side.PORT, Hold.CABIN.to + 1, Hold.GUNS.from - 1);
        hull.tunnel(Side.KEEL, Hold.GUNS.to + 1, Hold.GALLEY.from - 1);
        hull.tunnel(Side.STARBOARD, Hold.GALLEY.to + 1, Hold.LONG.from - 1);
        hull.tunnel(Side.PORT, Hold.LONG.to + 1, Hold.FORE.from - 1);
        hull.tunnel(Side.KEEL, Hold.FORE.to + 1, Hold.MAIN.from - 1);
        hull.tunnel(Side.KEEL, Hold.MAIN.to + 1, Hull.BOW);
        // Only the ship on its keel has a way in and out.
        for (Side side : List.of(Side.PORT, Side.STARBOARD)) for (int z : new int[] {Hull.STERN, Hull.BOW}) {
            for (int u = -2; u <= 2; u++) for (int v = -Hull.HIGH; v <= -Hull.HIGH + 3; v++) s.set(side.x(u, v), side.y(u, v), z, Blocks.DARK_OAK_PLANKS);
        }
        hull.door(site, "cabin_out", Side.PORT, Cabin.DOOR_Z, true);
        hull.door(site, "guns_in", Side.PORT, Hold.GUNS.from - 2, false);
        hull.door(site, "guns_out", Side.KEEL, Hold.GUNS.to + 2, true);
        hull.door(site, "galley_out", Side.STARBOARD, Hold.GALLEY.to + 3, true);
        hull.door(site, "long_in", Side.STARBOARD, Hold.LONG.from - 2, false);
        hull.door(site, "long_out", Side.PORT, Hold.LONG.to + 2, true);
        hull.door(site, "boss_in", Side.KEEL, Hold.MAIN.from - 2, false);
        hull.door(site, "boss_out", Side.KEEL, Hold.MAIN.to + 2, true);

        cabin(hull);
        guns(site, hull);
        galley(site, hull);
        hold(site, hull);
        forecastle(site, hull);
        main(site, hull);

        winches(site, s, Hold.CABIN.middle());
        winches(site, s, Hold.GUNS.from + 1);
        winches(site, s, Hold.GUNS.middle());
        winches(site, s, Hold.GALLEY.from + 4);
        winches(site, s, Hold.LONG.from + 4);
        winches(site, s, Hold.LONG.to - 4);
        winches(site, s, Hold.FORE.middle());
        winches(site, s, MAST - 10);
        winches(site, s, MAST + 10);
        // For whoever counts what can be reached: every hold leads to itself in the next copy.
        for (Hold hold : Hold.values()) for (Side side : List.of(Side.PORT, Side.STARBOARD)) {
            int z = hold.middle() + 3, x = (int) Math.floor(side.axis(0).x);
            site.route(0, feet, z, x, side.feet(), z);
            site.route(x, side.feet(), z, 0, feet, z);
        }
        site.arrival("boss", 0.5, feet, Hold.FORE.to - 1, 0);
        site.onSetup.add(live -> live.memory().put(ID, new Rooms(live).ship));
        cameras(site);
        return site;
    }

    private static void cameras(Site site) {
        for (Hold hold : Hold.values()) for (Side side : Side.values()) {
            double x = side.axis(0).x, y = side.feet();
            site.camera(hold.name().toLowerCase(java.util.Locale.ROOT) + "_" + side.name().toLowerCase(java.util.Locale.ROOT), x - side.half() + 2, y + 8, hold.from + 1.5, x + 2, y + 2, hold.to);
        }
        site.camera("lobby", -6, 9, -4, 2, 6, 8);
    }

    // ---- The holds, in the ship's own numbers ----------------------------------------------------------

    private static void cabin(Hull hull) {
        Cabin.build(hull);
        int z0 = Hold.CABIN.from, z1 = Hold.CABIN.to;
        // Bunk, chart table and shelves. All of it is nailed down, so all of it is somewhere to stand later.
        hull.box(8, -Hull.HIGH, z0 + 1, Hull.WIDE, -Hull.HIGH, z0 + 4, Blocks.RED_WOOL);
        hull.box(8, -Hull.HIGH + 1, z0 + 4, Hull.WIDE, -Hull.HIGH + 1, z0 + 4, Blocks.WHITE_WOOL);
        hull.box(3, -Hull.HIGH, z1 - 3, 6, -Hull.HIGH, z1 - 1, Blocks.STRIPPED_OAK_WOOD);
        hull.box(5, -2, z1, Hull.WIDE - 2, 2, z1, Blocks.BOOKSHELF);
        hull.box(-7, 2, z0, -3, 4, z0, Blocks.BOOKSHELF);
        hull.box(3, 2, z0, 7, 4, z0, Blocks.OCHRE_FROGLIGHT);
    }

    private static void guns(Site site, Hull hull) {
        for (int lane : GUN_LANES) lane(hull, lane, Hold.GUNS);
        // Shot and powder between the lanes, to stand behind.
        for (int z : new int[] {51, 67}) for (int side = -1; side <= 1; side += 2) hull.box(side * 5 - 1, -Hull.HIGH, z, side * 5 + 1, -Hull.HIGH + 1, z, Blocks.BARREL);
        hull.box(-Hull.WIDE, 3, 51, -Hull.WIDE + 1, 4, 51, Blocks.BARREL);
        hull.box(Hull.WIDE - 1, -4, 67, Hull.WIDE, -3, 67, Blocks.BARREL);
        fight(site, "guns", Hold.GUNS, Side.PORT, List.of("guns_in"), List.of("guns_out"), 8,
                List.of(new Site.Spawn[] {spawn(Side.PORT, -5, 60, false), spawn(Side.PORT, 5, 60, false), spawn(Side.PORT, -5, 72, false), spawn(Side.PORT, 5, 72, false), spawn(Side.PORT, 0, 67, false),
                        spawn(Side.PORT, -3, 66, true), spawn(Side.PORT, 3, 58, true)}))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER), Asks.two(Tag.FLYING, Tag.BURSTER));
    }

    private static void galley(Site site, Hull hull) {
        Galley.build(hull);
        int z0 = Hold.GALLEY.from;
        // Stove, pots and cupboards at the stern end.
        hull.box(7, -Hull.HIGH, z0, 9, -Hull.HIGH, z0 + 1, Blocks.SMOKER);
        hull.box(-9, -Hull.HIGH, z0, -6, -Hull.HIGH + 1, z0, Blocks.BARREL);
        hull.box(-9, 2, z0, 9, 3, z0, Blocks.STRIPPED_OAK_WOOD);
        for (int u = -8; u <= 8; u += 4) hull.set(u, 2, z0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        site.supply("galley", Side.KEEL.x(-6, 0), Side.KEEL.feet(), z0 + 9, Direction.EAST);
    }

    private static void hold(Site site, Hull hull) {
        for (int lane : LONG_LANES) lane(hull, lane, Hold.LONG);
        // Cargo: cover on every side, and none of it is where it was after a roll.
        int[][] crates = {{-6, -Hull.HIGH, 119}, {5, -Hull.HIGH, 122}, {-Hull.WIDE, -4, 118}, {-Hull.WIDE, 3, 123}, {Hull.WIDE - 1, -4, 124}, {Hull.WIDE - 1, 3, 119}, {-3, -Hull.HIGH, 134}, {Hull.WIDE - 1, 0, 134}, {-Hull.WIDE, 0, 134}};
        for (int[] c : crates) hull.box(c[0], c[1], c[2], c[0] + 1, c[1] + 1, c[2] + 1, Blocks.BARREL);
        fight(site, "hold", Hold.LONG, Side.STARBOARD, List.of("long_in"), List.of("long_out"), 10,
                List.of(new Site.Spawn[] {spawn(Side.STARBOARD, -4, 121, false), spawn(Side.STARBOARD, 0, 126, false), spawn(Side.STARBOARD, 5, 127, false), spawn(Side.STARBOARD, 5, 133, false),
                        spawn(Side.STARBOARD, -5, 133, false), spawn(Side.STARBOARD, 0, 137, false), spawn(Side.STARBOARD, -3, 125, true), spawn(Side.STARBOARD, 3, 131, true)}))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.HEAVY), Asks.one(Tag.GROUND, Tag.SHOOTER));
    }

    private static void forecastle(Site site, Hull hull) {
        int z = Hold.FORE.from;
        hull.box(-8, -Hull.HIGH, z, -6, -Hull.HIGH, z, Blocks.HAY_BLOCK);
        hull.box(6, -Hull.HIGH, z, 8, -Hull.HIGH + 1, z, Blocks.BARREL);
        site.supply("forecastle_side", Side.PORT.x(0, 5), Side.PORT.feet(), z + 2, Direction.EAST);
        site.supply("forecastle", Side.KEEL.x(-9, 0), Side.KEEL.feet(), z + 9, Direction.EAST);
    }

    private static void main(Site site, Hull hull) {
        // The mast is a pillar on the keel and a bar across the room on either side.
        hull.box(0, -Hull.HIGH, MAST, 0, Hull.HIGH, MAST, Hull.log(Direction.Axis.Y));
        hull.box(-8, 5, MAST, 8, 5, MAST, Hull.log(Direction.Axis.X));
        hull.set(0, 5, MAST, BuildingBlocks.PANEL_BRASS.get().defaultBlockState());
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) for (int z : new int[] {MAST - 14, MAST + 14}) spawns.add(spawn(Side.KEEL, side * 7, z, false));
        site.fights.add(new Site.Fight("boss", trigger(Hold.MAIN), List.of("boss_in"), List.of("boss_out"), spawns, 0, 1, true, null, Wreck::home));
        site.bosses.put("boss", new Site.Boss(EnemyEntities.FIGUREHEAD.id(), new Vec3(0.5, Side.KEEL.feet(), MAST + 9.5),
                (live, boss) -> {
                    Deck deck = new Deck(live, Ship.of(live), (FigureheadEntity) boss);
                    ((FigureheadEntity) boss).setArena(deck);
                },
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.figurehead.round" + round)),
                player -> {}));
    }

    /** Freed, she lets the ship lie on its keel, and there it stays: that way it is a straight walk out. */
    private static void home(LiveSite live) {
        Ship ship = Ship.of(live);
        if (ship != null) ship.settle();
    }

    // ---- Helpers ---------------------------------------------------------------------------------------

    /** Scuffed boards where a gun runs, right round the hold. */
    private static void lane(Hull hull, int z, Hold hold) {
        for (int dz = -1; dz <= 1; dz += 2) {
            Block mark = Blocks.STRIPPED_BIRCH_WOOD;
            hull.box(-Hull.WIDE, -Hull.HIGH - 1, z + dz, Hull.WIDE, -Hull.HIGH - 1, z + dz, mark);
            for (int side = -1; side <= 1; side += 2) hull.box(side * (Hull.WIDE + 1), -Hull.HIGH, z + dz, side * (Hull.WIDE + 1), Hull.HIGH, z + dz, mark);
        }
    }

    /** All three copies of a hold: whoever comes in is in it, whichever way it lies. */
    private static AABB trigger(Hold hold) {
        return box(-Side.APART - Hull.HIGH, 0, hold.from + 2, Side.APART + Hull.HIGH, 2 * Side.AXIS, hold.to - 2);
    }

    private static Site.Fight fight(Site site, String id, Hold hold, Side enter, List<String> locks, List<String> opens, int budget, List<Site.Spawn> spawns) {
        Site.Fight fight = new Site.Fight(id, trigger(hold), locks, opens, spawns, budget, 2, false, null, null);
        site.fights.add(fight);
        return fight;
    }

    /** @param across from the middle of the floor as the ship lies then */
    private static Site.Spawn spawn(Side side, int across, int z, boolean air) {
        int x = (int) Math.floor(side.axis(0).x) + across;
        return air ? Site.air(x, side.feet() + 6, z) : Site.ground(x, side.feet(), z);
    }

    /** One at each side wall on the keel; on a side there is only one way left to go. */
    private static void winches(Site site, Sculpt s, int z) {
        winch(site, s, Side.KEEL, -(Hull.WIDE - 1), z, -1);
        winch(site, s, Side.KEEL, Hull.WIDE - 1, z, 1);
        winch(site, s, Side.PORT, Hull.HIGH - 1, z, 1);
        winch(site, s, Side.STARBOARD, Hull.HIGH - 1, z, -1);
    }

    private static void winch(Site site, Sculpt s, Side side, int across, int z, int way) {
        int x = (int) Math.floor(side.axis(0).x) + across, feet = side.feet();
        s.set(x, feet, z, way < 0 ? Blocks.RED_CONCRETE : Blocks.GREEN_CONCRETE);
        s.set(x, feet + 1, z, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, across > 0 ? Direction.WEST : Direction.EAST));
        s.box(x, feet + 2, z, x, feet + 4, z, Blocks.CHAIN);
        BlockPos at = new BlockPos(x, feet + 1, z);
        site.interacts.add(new Site.Interact("winch_" + side.name().toLowerCase(java.util.Locale.ROOT) + "_" + z + (way < 0 ? "_red" : "_green"), at, (live, player) -> pull(live, player, at, z, way)));
    }

    /** Where the robot finds the winch that rolls the ship that way. */
    public static BlockPos winchAt(Side side, int z, int way) {
        int across = side == Side.KEEL ? way * (Hull.WIDE - 1) : Hull.HIGH - 1;
        return new BlockPos((int) Math.floor(side.axis(0).x) + across, side.feet() + 1, z);
    }

    private static void pull(LiveSite live, ServerPlayer player, BlockPos at, int z, int way) {
        Ship ship = Ship.of(live);
        if (ship == null) return;
        Rooms rooms = Rooms.of(live);
        long now = live.level.getGameTime();
        boolean ready = now >= rooms.rewound.getOrDefault(z, 0L);
        if (!ready || !ship.roll(way)) {
            live.sound(at, SoundEvents.CHAIN_HIT, 1.2f, 0.6f);
            return;
        }
        live.sound(at, SoundEvents.LEVER_CLICK, 1f, 0.6f);
        if (live.fighting("boss")) rooms.rewound.put(z, now + REWINDS);
    }

    /** What is alive in the ship. */
    static final class Rooms {
        private static final String KEY = "wreck_rooms";
        final Ship ship;
        final Cabin cabin;
        final Galley galley;
        final Map<Integer, Long> rewound = new HashMap<>();

        Rooms(LiveSite live) {
            ship = new Ship(live);
            cabin = new Cabin(ship);
            galley = new Galley(ship);
            new Cannons(ship, GUN_LANES);
            new Cannons(ship, LONG_LANES);
            if (live.isCleared("boss")) ship.settle();
            live.memory().put(KEY, this);
        }

        static Rooms of(LiveSite live) {
            return (Rooms) live.memory().get(KEY);
        }
    }

    public static Galley galley(LiveSite live) {
        return Rooms.of(live).galley;
    }

    public static Cabin cabin(LiveSite live) {
        return Rooms.of(live).cabin;
    }

    public static Ship ship(LiveSite live) {
        return Ship.of(live);
    }

    /** The main hold, for its boss. */
    private static final class Deck implements FigureheadEntity.Arena {
        private final LiveSite live;
        private final Ship ship;

        Deck(LiveSite live, Ship ship, FigureheadEntity boss) {
            this.live = live;
            this.ship = ship;
            ship.onRoll((from, to) -> {
                if (!boss.isAlive()) return;
                Vec3 local = boss.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
                boss.onRoll(live.site.world(from.to(to, local.add(0, 1, 0))));
            });
        }

        @Override
        public Vec3 centre() {
            return live.site.world(new Vec3(ship.side().axis(0).x, ship.side().feet(), MAST + 0.5));
        }

        @Override
        public double halfX() {
            return ship.side().half() - 1.2;
        }

        @Override
        public double halfZ() {
            return (Hold.MAIN.to - Hold.MAIN.from) / 2.0 - 1.5;
        }

        @Override
        public Vec3 bar() {
            // The spar while the ship is on its keel, or else the mast itself.
            return live.site.world(ship.side() == Side.KEEL ? ship.at(5, 5, MAST) : ship.at(0, 0, MAST));
        }

        /** She rolls it herself to begin with: the second round on the red side, and the third on the green one. */
        @Override
        public void begin(int round) {
            Rooms.of(live).rewound.clear();
            ship.force(round == 2 ? Side.PORT : Side.STARBOARD);
        }

        @Override
        public void slack() {
            Rooms.of(live).rewound.clear();
        }
    }
}
