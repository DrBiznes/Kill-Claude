package com.killclaude.rooms.level;

import com.killclaude.combat.Move;
import com.killclaude.director.LootRolls;
import com.killclaude.director.LootRolls.Source;
import com.killclaude.director.Meal;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.items.tool.Tool;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.lift.Lift;
import com.killclaude.rooms.lift.LiftPath;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One authored piece of a layer: a hall, a field or a whole sealed wing. Blocks on a {@link Volume}
 * plus markers, all in the site's own coordinates. Built once per game session from code and
 * never changed after that; {@link LiveSite} holds what happens to it in a run.
 */
public final class Site {
    /** On every entity a run puts into the world; one that turns up without a run is a leftover. */
    public static final String RUN_TAG = "kc_run";

    public enum Mode { GROUND, AIR, TURRET }

    public record Spawn(Vec3 pos, Mode mode) {}

    /**
     * A fight: starts when a player is inside {@code trigger}, shuts {@code locks}, runs its waves, then
     * opens {@code locks} and {@code opens} and counts as a room clear.
     *
     * @param budget threat spent over all waves, before party size (what each costs: {@link com.killclaude.enemy.EnemyEntities})
     * @param elite  the last wave brings an elite
     * @param poi    only if this point of interest is live this run; null for always
     * @param asks   which enemies it wants
     */
    public record Fight(String id, AABB trigger, List<String> locks, List<String> opens, List<Spawn> spawns, int budget, int waves, boolean elite,
            @Nullable String poi, @Nullable Consumer<LiveSite> onClear, Asks asks) {
        /** A fight that asks for nothing and gets a mix. Most should. */
        public Fight(String id, AABB trigger, List<String> locks, List<String> opens, List<Spawn> spawns, int budget, int waves, boolean elite,
                @Nullable String poi, @Nullable Consumer<LiveSite> onClear) {
            this(id, trigger, locks, opens, spawns, budget, waves, elite, poi, onClear, Asks.NOTHING);
        }

        /** What the next wave brings: {@code .wave(many(FODDER, GROUND), one(SHOOTER, FLYING))}. The last one named repeats. */
        public Fight wave(Asks.Slot... slots) {
            return with(asks.wave(slots));
        }

        /** Never an enemy with one of these tags: {@code FLYING} under a low ceiling. */
        public Fight without(Tag... tags) {
            return with(asks.leavingOut(tags));
        }

        /** These enemies and no others, for a room that teaches one. */
        public Fight only(String... enemies) {
            return with(asks.just(enemies));
        }

        /** The last wave ends with this one, by id: a miniboss that no fight buys. */
        public Fight endsWith(String enemy) {
            return with(asks.endingWith(enemy));
        }

        private Fight with(Asks asks) {
            return new Fight(id, trigger, locks, opens, spawns, budget, waves, elite, poi, onClear, asks);
        }
    }

    /**
     * The boss of the fight with this id, instead of waves. The fight's spawns and rules still hold; its budget doesn't.
     *
     * @param at      where it comes in
     * @param onEnter before it is added to the world: what it needs to know of the room
     * @param onRound a round was lost, from 1. The last one is the fight's {@code onClear}
     * @param ready   what a player must hold to fight it, for practice
     * @param crowd   who joins it, round by round, for one player. A round without a list gets Tokens, or Cursors where there is no floor
     */
    public record Boss(ResourceLocation entity, Vec3 at, BiConsumer<LiveSite, BossEntity> onEnter, BiConsumer<LiveSite, Integer> onRound, Consumer<ServerPlayer> ready,
            List<List<ResourceLocation>> crowd) {
        public Boss(ResourceLocation entity, Vec3 at, BiConsumer<LiveSite, BossEntity> onEnter, BiConsumer<LiveSite, Integer> onRound, Consumer<ServerPlayer> ready) {
            this(entity, at, onEnter, onRound, ready, List.of());
        }
    }

    /** @param fact what is marked under {@code progress} once the tool was taken from its stand */
    public record Loan(Tool tool, String fact) {}

    /** Cells that fill with {@code closed} when shut and empty when open. */
    public record Door(String id, List<BlockPos> cells, BlockState closed, boolean startsShut) {}

    /** @param after a fight that must be cleared before the chest appears, or null */
    public record Chest(String id, BlockPos pos, Direction facing, Source source, int tier, @Nullable String after, @Nullable String poi) {}

    /** How hard a chest spot is to get to. The better chests go to the harder ones. */
    public enum Reach { PLAIN, DETOUR, HIDDEN }

    /** A place for a chest you pay to open. Which spots are used, and by what size of chest, is the seed's choice ({@link SiteLoot}). */
    public record ChestSpot(String id, BlockPos pos, Direction facing, Reach reach) {}

    /**
     * A chest spot only one move gets you to (docs/ROOMS_AND_PUZZLES.md §2d). A run puts its best chests into two
     * that take different moves; the others stay empty. The same id space as {@link ChestSpot}.
     */
    public record Secret(String id, BlockPos pos, Direction facing, Move move) {
        /** As the spot of the chest that stands here. */
        ChestSpot spot() {
            return new ChestSpot(id, pos, facing, Reach.HIDDEN);
        }
    }

    /** A cracked lid in the ground: only a Slam breaks it, and it is whole again next run ({@link Lids}). */
    public record Lid(String id, List<BlockPos> cells) {}

    public enum ShrineKind {
        /** Starts a fight that pays Tokens. Once. */
        COMBAT,
        /** Makes the layer's final fight harder and its reward bigger. Once. */
        MOUNTAIN
    }

    /** @param spawns where a combat shrine's enemies appear; empty for the others */
    public record Shrine(String id, BlockPos pos, Direction facing, ShrineKind kind, List<Spawn> spawns) {}

    /** What a supply spot holds: ammo and healing for each player, or a few Tokens for everyone. */
    public enum SupplyKind { SUPPLY, MONEY }

    /**
     * One thing for sale: what kind of thing is the level's choice, which one is up to the seed.
     *
     * @param meal  food that is always the same and can be bought again and again, or null
     * @param shelf its place in the locals' shop, or null for everything that is not theirs
     */
    public record Goods(String id, BlockPos pos, LootRolls.Kind kind, @Nullable Meal meal, LocalShop.@Nullable Shelf shelf) {}

    /**
     * Somebody who lives here (docs/LOCALS.md).
     *
     * @param id     unique in the level; their lines go by it
     * @param paint  from 1 to {@code Folk.PAINTS}
     * @param to     the far end of their walk, for {@code Act.WALK}
     * @param keeper whether they mind the locals' shop
     */
    public record Local(String id, Folk folk, int paint, BlockPos pos, float yaw, Act act, @Nullable BlockPos to, boolean keeper) {}

    /** What a counter sells, and so who stands behind it. */
    public enum Trade {
        SHOP, FOOD;

        /** Null for what the locals sell: one of them stands there, and no shopkeeper. */
        public static @Nullable Trade of(Goods goods) {
            return goods.shelf() != null ? null : goods.meal() == null ? SHOP : FOOD;
        }
    }

    /**
     * Where the shopkeeper stands (docs/SHOPKEEPERS.md): on the floor behind the counter, two blocks of air above it.
     *
     * @param faces the side people come from
     * @param reach how many blocks he may step to either side
     */
    public record Clerk(String id, Trade trade, BlockPos pos, Direction faces, int reach) {}

    public record Supply(String id, BlockPos pos, Direction facing, SupplyKind kind) {}

    /**
     * The layer's one spot for a shrine that a run picks ({@link SpotShrine}). It keeps the 3 by 3 by 3 round {@code pos} at foot
     * height, and the floor one step further on towards {@code facing}, which is where its user stands ({@link LevelChecks}).
     */
    public record ShrineSpot(BlockPos pos, Direction facing) {}

    /**
     * The world's wild grove (docs/RANCH.md §2b): three nodes in a row, which a run puts on stands the level built. The middle one
     * gives food, the two beside it what outfits are sewn with.
     *
     * @param pos    the middle of the grove at foot height
     * @param facing the side people come from
     */
    public record Grove(BlockPos pos, Direction facing) {
        /** Where each node is: one block over the floor, the middle one a step further back. */
        public List<BlockPos> nodes() {
            Direction side = facing.getClockWise();
            return List.of(pos.above().relative(side, -2), pos.above().relative(facing, -1), pos.above().relative(side, 2));
        }

        /** Whether that node, by its place in {@link #nodes}, is the one that gives food. */
        public static boolean food(int node) {
            return node == 1;
        }
    }

    /** Stand inside and you are taken to {@code to}, an arrival's id. A party portal waits for everyone. */
    public record Portal(String id, AABB volume, boolean party, String to) {}

    public record Arrival(String id, Vec3 pos, float yaw) {}

    /**
     * A branch that stands on the main area's own map. The party goes in and out together, as through a portal: its door stays
     * shut until the wool is taken, and standing before it takes you to the arrival {@code in_<id>}.
     *
     * @param inside everywhere the branch can lead a player. Whoever is outside all of it has left
     * @param door   where to stand to go in, outside
     */
    public record Building(String id, List<AABB> inside, AABB door) {}

    /**
     * A round floor for the layer's last boss, with nothing on it that is higher than a low wall.
     *
     * @param centre     its middle, at foot height
     * @param radius     how far from there the boss may go
     * @param piers      how far out along x and z the level's own four piers stand, three across and five high. 0: it has none, and they come up for the fight
     * @param keeperGoes where the Keeper walks off to afterwards, or null to stay
     */
    public record ExamFloor(Vec3 centre, double radius, double piers, @Nullable Vec3 keeperGoes) {}

    /** Right-click a block. */
    public record Interact(String id, BlockPos pos, BiConsumer<LiveSite, ServerPlayer> action) {}

    /**
     * Runs when something enters the box and when the last thing leaves it.
     *
     * @param minMass loose bodies count from this mass on; players always count
     */
    public record Sensor(String id, AABB box, boolean players, double minMass, Consumer<LiveSite> on, @Nullable Consumer<LiveSite> off) {}

    /**
     * A physics body: the blocks in the box, taken out of the world when the site wakes up.
     *
     * @param path  driven along this path if set
     * @param pivot hinged through this block around {@code axis} if set
     */
    public record Body(String id, BlockPos from, BlockPos to, double mass, KinematicMover.@Nullable Path path, @Nullable BlockPos pivot, Direction.@Nullable Axis axis) {}

    /** Blocks to change all at once: a water level, a bridge, the floor opening. */
    public record Stage(String id, Map<BlockPos, BlockState> blocks) {}

    /**
     * Something heavy that hangs and can come down ({@link com.killclaude.rooms.hook.Weights}).
     *
     * @param pos    its lowest block: a crumbling anchor, or any other block if it is only ever dropped by the level
     * @param with   blocks that fall along with it
     * @param hold   ticks it bears somebody who hangs on it, or 0 if nobody can
     * @param back   ticks until it is there again
     * @param landed told where it hit the floor, in level coordinates
     */
    public record Weight(BlockPos pos, List<BlockPos> with, int hold, int back, @Nullable BiConsumer<LiveSite, Vec3> landed) {}

    /**
     * A handle for the Hookshot to pull ({@link com.killclaude.rooms.hook.Handles}).
     *
     * @param at   its middle
     * @param body the physics body it sits on, or null
     * @param rest ticks before it can be pulled again
     */
    public record Handle(String id, Vec3 at, Direction faces, @Nullable String body, int rest, BiConsumer<LiveSite, ServerPlayer> onPull) {}

    public record Launch(AABB pad, Vec3 velocity) {}

    /**
     * A zipline, by {@code rooms/zip/ZipLine}.
     *
     * @param handle the yellow block in the upper post; the trolley that waits on the cable takes the click too
     * @param a      the upper end of the cable, {@code b} the lower one, {@code sag} how far its middle hangs
     * @param t0     where on the cable a ride starts, 0 to 1, and {@code t1} where it ends
     */
    public record Zip(BlockPos handle, Vec3 a, Vec3 b, double sag, double t0, double t1) {
        /** Where the feet of somebody are who hangs at {@code t} of the cable. */
        public Vec3 feet(double t) {
            return com.killclaude.physics.rope.RopeCurve.at(a, b, sag, t).subtract(0, com.killclaude.rooms.zip.ZipTrolleyEntity.HANG, 0);
        }

        public Vec3 from() {
            return feet(t0);
        }

        /** Where riders are put down. */
        public Vec3 to() {
            return feet(t1);
        }
    }

    /** @param fov vertical, in degrees */
    public record Camera(String name, Vec3 eye, Vec3 look, double fov) {
        public Camera(String name, Vec3 eye, Vec3 look) {
            this(name, eye, look, 70);
        }
    }

    /** A move the reachability check does not model: a platform ride, a push, a dive. Feet positions, one way. */
    public record Route(BlockPos from, BlockPos to) {}

    /**
     * A crossing with the Hookshot: from standing at {@code from}, along the anchors in order, to {@code land}. An anchor
     * may be part of a body; it is checked where it was authored.
     */
    public record Hook(String id, Vec3 from, BlockPos land, List<BlockPos> anchors) {}

    /**
     * What stands round a wool, by {@code style/WoolStand}.
     *
     * @param front  the side players come from; the wool comes out here when it is taken
     * @param petals floor that takes the wool's colour, nearest first
     */
    public record Stand(BlockPos wool, Direction front, List<BlockPos> petals) {}

    /** One of the monument's sockets: {@code cells} fill with wool, then {@code bed} (soil) blooms and {@code band} (paving) takes the colour, both nearest first. */
    public record Socket(List<BlockPos> cells, List<BlockPos> bed, List<BlockPos> band) {
        /** The middle of the wool that goes in. */
        public Vec3 middle() {
            Vec3 sum = Vec3.ZERO;
            for (BlockPos cell : cells) sum = sum.add(Vec3.atCenterOf(cell));
            return sum.scale(1.0 / cells.size());
        }
    }

    /**
     * What the monument does besides taking wool, by {@code style/Monument}.
     *
     * @param marks  the twelve hours: a third of them light up with every wool
     * @param sun    what the middle of it turns into with the second wool, in the order it happens
     * @param design which of {@code style/monument} this is
     * @param lit    an hour that is lit
     * @param tint   what a socket's bed and band turn into; null for the sundial's flower beds
     */
    public record Dial(Vec3 centre, List<Socket> sockets, List<BlockPos> marks, Map<BlockPos, BlockState> sun, String design, BlockState lit, @Nullable Tint tint) {}

    /** What one block of a monument's bed or band becomes in the colour of the wool beside it. */
    public interface Tint {
        BlockState of(BlockPos cell, net.minecraft.world.item.DyeColor dye);
    }

    /**
     * A hidden smile, found by looking at it (docs/STORY.md §5a, the motif).
     *
     * @param at    the middle of it
     * @param size  from there to its edge
     * @param range from how far away it still counts as seen
     * @param from  where a player's eyes are when it is right in front of them; {@link LevelChecks} keeps that view open
     */
    public record Smile(String id, Vec3 at, double size, double range, Vec3 from) {
        /** Whether somebody whose eyes are at {@code eye} and who looks along {@code look} is looking at it, with nothing in between. Level coordinates. */
        public boolean seen(Site site, Vec3 eye, Vec3 look) {
            Vec3 to = at.subtract(eye);
            double far = to.length();
            if (far > range || far < 0.5) return false;
            double off = Math.acos(Math.max(-1, Math.min(1, to.dot(look) / far / look.length())));
            if (off > Math.max(Math.toRadians(3), Math.atan(size * 0.8 / far))) return false;
            Vec3 step = to.scale(0.5 / far);
            for (double t = 0; t < far - size * 0.6 - 1; t += 0.5) {
                eye = eye.add(step);
                BlockPos p = BlockPos.containing(eye);
                // You can look through a window.
                BlockState there = site.volume.at(p.getX(), p.getY(), p.getZ());
                if (there.canOcclude() && !there.is(net.minecraft.world.level.block.Blocks.WATER) || there.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) return false;
            }
            return true;
        }
    }

    /** @param letterbox within sight of {@code feet}, a short walk away */
    public record Lost(String id, BlockPos feet, BlockPos letterbox) {
        private static final int[][] ROUND = {{3, 1}, {1, 3}, {-2, 3}, {-3, -1}, {1, -3}};

        /** Round its feet, where the flowers stand that it counts. */
        public List<BlockPos> round() {
            return java.util.Arrays.stream(ROUND).map(at -> feet.offset(at[0], 0, at[1])).toList();
        }
    }

    public final String id;
    /** Where local (0, 0, 0) stands in the run dimension. Fixed: a level is stamped once and reused by every run. */
    public final BlockPos origin;
    /** The dimension it stands in. */
    public net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension = com.killclaude.KcIds.RUN;
    public final Volume volume = new Volume();
    public final Sculpt sculpt;

    public final List<Fight> fights = new ArrayList<>();
    /** What has to be true before a fight that somebody walks into begins, by its id. One that isn't in here always may. */
    public final Map<String, java.util.function.Predicate<LiveSite>> fightWhen = new HashMap<>();
    /** By fight id. */
    public final Map<String, Boss> bosses = new LinkedHashMap<>();
    public final Map<String, Door> doors = new LinkedHashMap<>();
    public final List<Chest> chests = new ArrayList<>();
    public final List<ChestSpot> chestSpots = new ArrayList<>();
    public final List<Secret> secrets = new ArrayList<>();
    public final List<Lid> lids = new ArrayList<>();
    /** What Claude stops at besides work orders ({@code follower/Sight}), by the name his lines about it have. */
    public final Map<String, Vec3> sights = new LinkedHashMap<>();
    public final List<Shrine> shrines = new ArrayList<>();
    public final List<Supply> supplies = new ArrayList<>();
    /** One to a main area. Which item it shows is the run's seed's choice ({@link SiteLoot}). */
    public @Nullable ShrineSpot shrineSpot;
    public @Nullable Grove grove;
    public final List<Goods> goods = new ArrayList<>();
    public final List<Clerk> clerks = new ArrayList<>();
    public final List<Local> locals = new ArrayList<>();
    /** The one that the locals run, or null. */
    public @Nullable LocalShop localShop;
    public final List<Portal> portals = new ArrayList<>();
    public final Map<String, Arrival> arrivals = new LinkedHashMap<>();
    public final List<Interact> interacts = new ArrayList<>();
    /** What Claude tells somebody who is stuck here, by the branch's id: this site's own, or a building's ({@link #hints(String)}). */
    public final Map<String, Hints> hints = new LinkedHashMap<>();
    public final List<Sensor> sensors = new ArrayList<>();
    /** Floor plates that stop a crate sliding onto them ({@link com.killclaude.physics.PlateCatch}); add with {@link #catchPlate}. */
    public final List<AABB> catches = new ArrayList<>();
    public final Map<String, Body> bodies = new LinkedHashMap<>();
    /** Paths a body is sent on during the run, for the level checks. */
    public final Map<String, KinematicMover.Path> laterPaths = new HashMap<>();
    public final Map<String, Stage> stages = new LinkedHashMap<>();
    /** What {@link Guards} worked out for each body, kept. */
    final Map<String, List<com.killclaude.physics.PlatformGuard.Column>> guards = new java.util.concurrent.ConcurrentHashMap<>();
    public final List<AABB> pits = new ArrayList<>();
    /** Feet positions nobody can get out of again, worked out by {@link Reachable}: standing on one brings you back. */
    public it.unimi.dsi.fastutil.longs.LongSet traps = it.unimi.dsi.fastutil.longs.LongSets.EMPTY_SET;
    public final List<Launch> launches = new ArrayList<>();
    public final List<Zip> zips = new ArrayList<>();
    public final List<Lift> lifts = new ArrayList<>();
    public final List<Camera> cameras = new ArrayList<>();
    /** Roads that have to stay clear for their whole length ({@link LevelChecks}). */
    public final List<com.killclaude.rooms.sculpt.Land.Road> roads = new ArrayList<>();
    public final List<Route> routes = new ArrayList<>();
    public final List<Hook> hooks = new ArrayList<>();
    public final List<Weight> weights = new ArrayList<>();
    public final List<Handle> handles = new ArrayList<>();
    public final List<Smile> smiles = new ArrayList<>();
    public final List<Lost> lost = new ArrayList<>();
    /** Wool blocks to take, by wing id. A sealed wing has one, a field one per building wing. */
    public final Map<String, BlockPos> wools = new LinkedHashMap<>();
    /** The stand each wool is on, by wing id. */
    public final Map<String, Stand> stands = new LinkedHashMap<>();
    /** One cell of each of the monument's three sockets. */
    public final List<BlockPos> monument = new ArrayList<>();
    public @Nullable Dial dial;
    public @Nullable BlockPos bigChest;
    /** The big chest isn't there from the start, and {@link #bigChest} is only where it will be found: the level brings it with {@link SiteLoot#bigChestAt}. */
    public boolean bigChestComes;
    /** The box of the weapon shrine, a block that does its own work; named here so it can be checked and pointed at. */
    public @Nullable BlockPos shrine;
    /** Where a floating label can hang, by id: {@code gate_<slot>} names the wing behind a gate. */
    public final Map<String, Vec3> labels = new LinkedHashMap<>();
    /** Wing slots this hub offers, in order. A slot's door is {@code gate_<slot>} and its arrival back is {@code gate_<slot>}. */
    public final List<String> slots = new ArrayList<>();
    /** Points of interest: about half are live in a run. */
    public final List<String> pois = new ArrayList<>();
    /** Where the final exam's enemies appear and where it is fought. */
    public final List<Spawn> examSpawns = new ArrayList<>();
    public @Nullable AABB examTrigger;
    /** What the boss of the layer needs to know of the floor it fights on. */
    public @Nullable ExamFloor examFloor;
    /** What the party rings to start the exam, from inside the trigger. Null: walking into the trigger starts it. */
    public @Nullable BlockPos examBell;
    /** Ticks between the start and the first wave, for what the level does in between. */
    public int examDelay;
    /** Tokens that lie about on the way through this branch, on layer 1, as the coins on a sled course's ice do. They are part of what the branch pays ({@code Economy}). */
    public int lying;
    public final Map<String, Building> buildings = new LinkedHashMap<>();
    /** Moves everyone has while they are in there, by the branch's id: this site's own, or a building's. */
    public final Map<String, Set<Move>> lends = new HashMap<>();
    /** Tools that belong to a branch, by its id: this site's own, or a building's. */
    public final Map<String, Loan> tools = new HashMap<>();
    /** What changes for good when a wool is placed, with how many are in now. Called again for each when a run is opened that was left. */
    public @Nullable BiConsumer<LiveSite, Integer> onWool;
    /** Called when the exam starts and when it is won. */
    public @Nullable Consumer<LiveSite> onExamStart, onExamWon;
    /**
     * Called once when the site is set up for a run, also for one that was left. Whatever a fact changes for good is put back here
     * from {@link LiveSite#facts}. Nobody has arrived yet and nothing makes a sound.
     */
    public final List<Consumer<LiveSite>> onSetup = new ArrayList<>();

    /**
     * Places of this level that are seen from the side (docs/CAMERA.md §3b), in its own coordinates: whoever stands in one has the camera
     * off to one side and a pointer for a crosshair. Adding one here is all a level does; {@link LiveSite} tells the players.
     */
    public final List<com.killclaude.camera.SideZone> sides = new ArrayList<>();

    /**
     * How the minimap looks at the level (docs/HUD_AND_UI.md §3): {@code true} cuts it off just above the player's head and shows only
     * what they have seen, for anything with a roof; {@code false} looks down from the sky. The level says so because the map can't
     * tell by itself: most of our roofs are glass.
     */
    public boolean mapInside;
    /** Parts of an open level where the map looks inside all the same: a building big enough to get lost in, a cave. */
    public final List<AABB> mapInsides = new ArrayList<>();
    /** Where there is no map at all, minimap or big: it would give away what a room asks you to remember. */
    public final List<AABB> mapHidden = new ArrayList<>();

    /**
     * Somewhere worth finding again, marked on the locator bar and named on the map (HUD_AND_UI §2a). No sign stands over it.
     *
     * @param id   its name is {@code killclaude.hub.place.<id>}
     * @param icon stands for it on the bar and the map
     * @param way  about where you arrive when you click it on the map
     */
    public record Place(String id, Vec3 pos, net.minecraft.world.item.Item icon, Vec3 way) {}

    /** The first one is always on the bar, the others while they are among the nearest. */
    public final List<Place> places = new ArrayList<>();

    /** Ground kept free for buildings that are not there yet, or that stand there now. */
    public final List<Plot> plots = new ArrayList<>();
    /** The biome its chunks get: colours of grass, water, sky and haze. Null leaves the dimension's own. */
    public net.minecraft.resources.@Nullable ResourceKey<net.minecraft.world.level.biome.Biome> biome;

    public Site(String id, BlockPos origin, long seed) {
        this.id = id;
        this.origin = origin;
        this.sculpt = new Sculpt(volume, seed);
    }

    /** Maps of one layer that differ in what stands on them share their ground: this is the same for all of them. */
    public String ground() {
        return id.split("\\.")[0];
    }

    // ---- Shorthands for authors ----------------------------------------------------------------

    /** The hints of a branch, to add its steps to in the order they are done ({@link Hints}). */
    public Hints hints(String branch) {
        return hints.computeIfAbsent(branch, Hints::new);
    }

    /** The trigger of a fight that only code starts. */
    public static final AABB NEVER = box(-999, 0, -999, -998, 1, -998);

    /** A plate three across with its middle here: it catches crates. */
    public void catchPlate(int cx, int feet, int cz) {
        // Half a block in from the copper's edge: a crate is on the plate when its middle is over it.
        catches.add(box(cx - 1, feet, cz - 1, cx + 1, feet, cz + 1).deflate(0.5, 0, 0.5));
    }

    public static AABB box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1);
    }

    public static Vec3 mid(int x, int y, int z) {
        return new Vec3(x + 0.5, y, z + 0.5);
    }

    public static Spawn ground(int x, int y, int z) {
        return new Spawn(mid(x, y, z), Mode.GROUND);
    }

    public static Spawn air(int x, int y, int z) {
        return new Spawn(mid(x, y, z), Mode.AIR);
    }

    public static Spawn turret(int x, int y, int z) {
        return new Spawn(mid(x, y, z), Mode.TURRET);
    }

    /** Everyone has this move for as long as they are in this branch, and hands it back at the door. Then its way may need it. */
    public Site lend(Move move) {
        return lend(id, move);
    }

    /** The same for a branch that stands in this level, by its {@link Building}'s id. */
    public Site lend(String branch, Move move) {
        lends.computeIfAbsent(branch, k -> EnumSet.noneOf(Move.class)).add(move);
        return this;
    }

    /**
     * This branch's tool. Everyone has it for as long as they are in here, from the moment its stand was used, and hands it back at
     * the door (COMBAT_AND_ITEMS §2.7). The stand only marks {@code fact} under {@code progress}.
     */
    public Site lendTool(Tool tool, String fact) {
        return lendTool(id, tool, fact);
    }

    /** The same for a branch that stands in this level, by its {@link Building}'s id. */
    public Site lendTool(String branch, Tool tool, String fact) {
        tools.put(branch, new Loan(tool, fact));
        return this;
    }

    public Site door(String id, int x0, int y0, int z0, int x1, int y1, int z1, BlockState closed, boolean startsShut) {
        List<BlockPos> cells = new ArrayList<>();
        BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1).forEach(p -> cells.add(p.immutable()));
        doors.put(id, new Door(id, cells, closed, startsShut));
        // The authored state is what the door starts as.
        for (BlockPos p : cells) volume.set(p.getX(), p.getY(), p.getZ(), startsShut ? closed : null);
        return this;
    }

    /** @param y feet, in level coordinates */
    public Site place(String id, double x, double y, double z, net.minecraft.world.item.Item icon) {
        return place(id, new Vec3(x, y, z), icon, new Vec3(x, y, z));
    }

    /** With somewhere else to arrive: in front of the door, not in the middle of the house. */
    public Site place(String id, Vec3 pos, net.minecraft.world.item.Item icon, Vec3 way) {
        places.add(new Place(id, pos, icon, way));
        return this;
    }

    /** The nearest feet position with solid ground and room for a body, or null. Level coordinates, and as the level was built. */
    public @Nullable BlockPos standNear(Vec3 at) {
        BlockPos from = BlockPos.containing(at), best = null;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-5, -3, -5), from.offset(5, 3, 5))) {
            int x = pos.getX(), y = pos.getY(), z = pos.getZ();
            if (!volume.isFull(x, y - 1, z) || !volume.isAir(x, y, z) || !volume.isAir(x, y + 1, z)) continue;
            if (best == null || pos.distToCenterSqr(at) < best.distToCenterSqr(at)) best = pos.immutable();
        }
        return best;
    }

    /** All of it, in world coordinates. */
    public AABB zone() {
        int[] b = volume.bounds();
        return new AABB(b[0], b[1], b[2], b[3] + 1, b[4] + 1, b[5] + 1).move(origin);
    }

    /** Whether somebody whose feet are at {@code feet}, in level coordinates, has no map. */
    public boolean mapHidden(Vec3 feet) {
        return mapHidden.stream().anyMatch(box -> box.contains(feet.x, feet.y + 0.1, feet.z));
    }

    /** Whether the minimap looks inside for somebody whose feet are at {@code feet}, in level coordinates. */
    public boolean mapInside(Vec3 feet) {
        return mapInside || mapInsides.stream().anyMatch(box -> box.contains(feet.x, feet.y + 0.1, feet.z));
    }

    public Site chest(String id, int x, int y, int z, Direction facing, Source source, int tier, @Nullable String after) {
        chests.add(new Chest(id, new BlockPos(x, y, z), facing, source, tier, after, null));
        return this;
    }

    public Site lootChest(String id, int x, int y, int z, Direction facing, Reach reach) {
        chestSpots.add(new ChestSpot(id, new BlockPos(x, y, z), facing, reach));
        return this;
    }

    /** Two or more for each move in every main area. The position is the empty block the chest stands in, with floor under it. */
    public Site secret(String id, int x, int y, int z, Direction facing, Move move) {
        secrets.add(new Secret(id, new BlockPos(x, y, z), facing, move));
        return this;
    }

    /** What a Slam breaks, over a hollow. The blocks are the level's own; put them there first. */
    public Site lid(String id, int x0, int y0, int z0, int x1, int y1, int z1) {
        List<BlockPos> cells = new ArrayList<>();
        BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1).forEach(p -> cells.add(p.immutable()));
        lids.add(new Lid(id, List.copyOf(cells)));
        return this;
    }

    public Site combatShrine(String id, int x, int y, int z, Direction facing, List<Spawn> spawns) {
        shrines.add(new Shrine(id, new BlockPos(x, y, z), facing, ShrineKind.COMBAT, List.copyOf(spawns)));
        return this;
    }

    public Site mountainShrine(String id, int x, int y, int z, Direction facing) {
        shrines.add(new Shrine(id, new BlockPos(x, y, z), facing, ShrineKind.MOUNTAIN, List.of()));
        return this;
    }

    /** Where this world's wild grove is. One to a world. */
    public Site grove(int x, int y, int z, Direction facing) {
        grove = new Grove(new BlockPos(x, y, z), facing);
        return this;
    }

    /** Where this world's Shrine of Chance or Copy Press stands, whichever the seed brings ({@link SpotShrines}). One to a world. */
    public Site shrineSpot(int x, int y, int z, Direction facing) {
        shrineSpot = new ShrineSpot(new BlockPos(x, y, z), facing);
        return this;
    }

    public Site supply(String id, int x, int y, int z, Direction facing) {
        return supply(id, x, y, z, facing, SupplyKind.SUPPLY);
    }

    public Site supply(String id, int x, int y, int z, Direction facing, SupplyKind kind) {
        supplies.add(new Supply(id, new BlockPos(x, y, z), facing, kind));
        return this;
    }

    public Site goods(String id, int x, int y, int z, LootRolls.Kind kind) {
        goods.add(new Goods(id, new BlockPos(x, y, z), kind, null, null));
        return this;
    }

    public Site meal(String id, int x, int y, int z, Meal meal) {
        goods.add(new Goods(id, new BlockPos(x, y, z), LootRolls.Kind.FOOD, meal, null));
        return this;
    }

    /** One shelf of the locals' shop. {@code LocalStall.build} places all three. */
    public Site localGoods(LocalShop shop, LocalShop.Shelf shelf, int x, int y, int z) {
        localShop = shop;
        goods.add(new Goods("local_" + shelf.name().toLowerCase(java.util.Locale.ROOT), new BlockPos(x, y, z), LootRolls.Kind.ITEM, null, shelf));
        return this;
    }

    /**
     * One of the locals, on whatever ground there is near {@code y}. Small plants make room. Call it when everything else is built.
     *
     * @param yaw where they look: 0 is south, 90 west, 180 north
     */
    public Site local(String id, Folk folk, int paint, int x, int y, int z, float yaw, Act act) {
        locals.add(new Local(id, folk, paint, footing(x, y, z), yaw, act, null, false));
        return this;
    }

    /** One who walks to and fro. There has to be an easy way between the two. */
    public Site localWalks(String id, Folk folk, int paint, int x, int y, int z, int toX, int toY, int toZ) {
        locals.add(new Local(id, folk, paint, footing(x, y, z), 0, Act.WALK, footing(toX, toY, toZ), false));
        return this;
    }

    private BlockPos footing(int x, int y, int z) {
        int ground = sculpt.top(x, z, y + 4, y - 5);
        if (ground == Integer.MIN_VALUE) throw new IllegalArgumentException(id + " has no ground for somebody at " + x + ", " + y + ", " + z);
        for (int up = 1; up <= 2; up++) if (!volume.isAir(x, ground + up, z)) sculpt.set(x, ground + up, z, Sculpt.AIR);
        return new BlockPos(x, ground + 1, z);
    }

    /** Every shop and every food stand has one; the game test {@code everyShopIsStaffed} asks for him. */
    public Site clerk(Trade trade, int x, int y, int z, Direction faces, int reach) {
        clerks.add(new Clerk(trade.name().toLowerCase(java.util.Locale.ROOT), trade, new BlockPos(x, y, z), faces, reach));
        return this;
    }

    /**
     * The place of the quest for one kind of Subagent (docs/SUBAGENTS.md §4). {@code home} is where it stands, {@code marks} are
     * the places the quest needs, in an order that the quest knows.
     */
    public record Quest(String id, BlockPos home, List<BlockPos> marks) {}

    public final List<Quest> quests = new java.util.ArrayList<>();

    public Site quest(String id, BlockPos home, BlockPos... marks) {
        quests.add(new Quest(id, home, List.of(marks)));
        return this;
    }

    /** A quiet corner for a lost Subagent, and where its letterbox would stand. The run fills one of them, or none. */
    public Site lost(String id, int x, int y, int z, int boxX, int boxY, int boxZ) {
        lost.add(new Lost(id, new BlockPos(x, y, z), new BlockPos(boxX, boxY, boxZ)));
        return this;
    }

    public Site arrival(String id, double x, double y, double z, float yaw) {
        arrivals.put(id, new Arrival(id, new Vec3(x, y, z), yaw));
        return this;
    }

    public Site camera(String name, double x, double y, double z, double lx, double ly, double lz) {
        cameras.add(new Camera(name, new Vec3(x, y, z), new Vec3(lx, ly, lz)));
        return this;
    }

    /** A camera with a lens of its own, such as the lobby's. */
    public Site camera(String name, Vec3 eye, Vec3 look, double fov) {
        cameras.add(new Camera(name, eye, look, fov));
        return this;
    }

    public Site body(Body body) {
        bodies.put(body.id(), body);
        return this;
    }

    /** A chairlift, ridden both ways. The level builds the stations and towers round it; rope, wheels and chairs come by themselves. */
    public Site lift(Lift lift) {
        lifts.add(lift);
        LiftPath path = new LiftPath(lift);
        for (boolean high : new boolean[] {false, true}) {
            routes.add(new Route(BlockPos.containing(path.boarding(high).add(0, 0.1, 0)), BlockPos.containing(path.landing(!high).add(0, 0.1, 0))));
        }
        return this;
    }

    public Site route(int x0, int y0, int z0, int x1, int y1, int z1) {
        routes.add(new Route(new BlockPos(x0, y0, z0), new BlockPos(x1, y1, z1)));
        return this;
    }

    /** A crossing with the Hookshot, which counts as a route. {@link LevelChecks} makes sure every pull is in reach and clear. */
    public Site hook(String id, Vec3 from, BlockPos land, BlockPos... anchors) {
        hooks.add(new Hook(id, from, land, List.of(anchors)));
        BlockPos start = BlockPos.containing(from);
        return route(start.getX(), start.getY(), start.getZ(), land.getX(), land.getY(), land.getZ());
    }

    /** Both ways. */
    public Site link(int x0, int y0, int z0, int x1, int y1, int z1) {
        return route(x0, y0, z0, x1, y1, z1).route(x1, y1, z1, x0, y0, z0);
    }

    /** Records what the given work changes as a stage, and leaves the volume as it was. */
    public Site stage(String id, Consumer<Sculpt> work) {
        Volume scratch = new Volume();
        work.accept(new Sculpt(scratch, sculpt.seed));
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        scratch.forEachSection((key, states) -> {
            int sx = net.minecraft.core.SectionPos.x(key) << 4, sy = net.minecraft.core.SectionPos.y(key) << 4, sz = net.minecraft.core.SectionPos.z(key) << 4;
            for (int i = 0; i < 4096; i++) {
                if (states[i] != null) blocks.put(new BlockPos(sx + (i & 15), sy + (i >> 8), sz + (i >> 4 & 15)), states[i]);
            }
        });
        stages.put(id, new Stage(id, blocks));
        return this;
    }

    public BlockPos world(BlockPos local) {
        return local.offset(origin);
    }

    public Vec3 world(Vec3 local) {
        return local.add(origin.getX(), origin.getY(), origin.getZ());
    }

    public AABB world(AABB local) {
        return local.move(origin.getX(), origin.getY(), origin.getZ());
    }

    public BlockState authored(BlockPos local) {
        return volume.at(local.getX(), local.getY(), local.getZ());
    }
}
