package com.killclaude.physics.turtle;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.LootRolls;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.Chests;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The sand turtle in dunes of its own: its hill, a loop of about 180 blocks, two stops with a bell. */
@PlaygroundStation
public final class TurtlePlot extends BasicStation {
    private static final int WIDTH = 112, HEIGHT = 20, DEPTH = 104;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/turtle";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double[] STOPS = {0, 0.5};
    /** Height of the sand on its way, and how much higher it is half way between two stops. */
    private static final int SAND = 4;
    private static final double RISE = 0.8;
    /** Level ground on either side of a stop. */
    private static final double LEVEL = 31;
    private static final double WAKE = 90;

    private static int readyFor;
    private static @Nullable Loot loot;

    public TurtlePlot() {
        super("turtle", "SAND TURTLE", District.PLOTS, 11, Blocks.ORANGE_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("hill", "On the hill", "asleep, you on the X", this::hill),
                StationButton.action("wake", "Wake it", "if it is a hill", player -> awake(player.serverLevel()).wake(player.serverLevel())),
                StationButton.action("ride", "Ride it", "on its back", this::ride),
                StationButton.action("second", "Stop 2", "ring for it", this::second),
                StationButton.action("way", "In its way", "right in front of its head", this::inItsWay),
                StationButton.action("reset", "Reset", "a hill again", player -> reset(player.serverLevel())));
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public int version() {
        return 1;
    }

    // ---- The land

    /** The loop, in the world: how high the sand is along it. */
    public static Rut way(Plot plot) {
        int count = 800;
        Vec3 middle = Vec3.atBottomCenterOf(plot.at(WIDTH / 2, SAND, DEPTH / 2));
        List<Vec3> flat = new ArrayList<>();
        // Starts at the west end, going south.
        for (int i = 0; i < count; i++) flat.add(middle.add(-31 * Math.cos(Math.PI * 2 * i / count), 0, 27 * Math.sin(Math.PI * 2 * i / count)));
        double[] along = new double[count + 1];
        for (int i = 0; i < count; i++) along[i + 1] = along[i] + flat.get(i).distanceTo(flat.get((i + 1) % count));
        List<Vec3> line = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double half = along[count] / 2, s = along[i] % half, in = (s - LEVEL) / (half - 2 * LEVEL);
            line.add(flat.get(i).add(0, in <= 0 || in >= 1 ? 0 : RISE * (1 - Math.cos(Math.PI * 2 * in)) / 2, 0));
        }
        return new Rut(line, STOPS);
    }

    /** The plot as it is without the turtle, for each block that isn't grass or air. */
    static Map<BlockPos, BlockState> land(Plot plot, Rut way) {
        Map<Long, Double> floor = Turtle.floor(way);
        Map<BlockPos, BlockState> stops = new HashMap<>();
        for (int i = 0; i < STOPS.length; i++) {
            Stop.floor(way, i).forEach(floor::putIfAbsent);
            Stop.build(way, i, stops::put);
        }
        Map<BlockPos, BlockState> out = new HashMap<>();
        dunes(plot, floor, out);
        out.putAll(stops);
        return out;
    }

    /** Sand up to its way, dunes beside it that can be walked up, and down to the grass at the edge. */
    private static void dunes(Plot plot, Map<Long, Double> floor, Map<BlockPos, BlockState> out) {
        int x0 = plot.origin().getX(), y0 = plot.origin().getY(), z0 = plot.origin().getZ();
        Map<Long, double[]> sand = new HashMap<>();
        ArrayDeque<int[]> open = new ArrayDeque<>();
        floor.forEach((column, y) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            if (!plot.box().isInside(x, y0, z)) return;
            sand.put(column, new double[] {y - y0, 0});
            open.add(new int[] {x, z});
        });
        while (!open.isEmpty()) {
            int[] at = open.poll();
            double[] here = sand.get(Rut.column(at[0], at[1]));
            for (Direction way : Direction.Plane.HORIZONTAL) {
                int x = at[0] + way.getStepX(), z = at[1] + way.getStepZ();
                if (!plot.box().isInside(x, y0, z) || sand.containsKey(Rut.column(x, z))) continue;
                sand.put(Rut.column(x, z), new double[] {here[0], here[1] + 1});
                open.add(new int[] {x, z});
            }
        }
        sand.forEach((column, dune) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            int edge = Math.min(Math.min(x - x0, x0 + WIDTH - 1 - x), Math.min(z - z0, z0 + DEPTH - 1 - z));
            double bank = dune[1] == 0 ? 0 : Math.max(0, Math.min(dune[1] * 0.4, 2.5) + 0.8 * Mth.sin(x * 0.31f) * Mth.cos(z * 0.27f));
            // A hair of slope doesn't take half a block away.
            double top = Math.min(dune[0] + bank + 0.09, 0.5 + edge * 0.5);
            int full = Mth.floor(top);
            for (int y = 0; y < full; y++) out.put(new BlockPos(x, y0 + y, z), (y < full - 1 ? Blocks.SANDSTONE : Blocks.SAND).defaultBlockState());
            out.put(new BlockPos(x, y0 - 1, z), Blocks.SAND.defaultBlockState());
            if (top - full >= 0.5) out.put(new BlockPos(x, y0 + full, z), Blocks.SANDSTONE_SLAB.defaultBlockState());
        });
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        // Whatever lay here went with the old ground.
        Turtle.forget(level, OWNER);
        land(level, plot);
    }

    /** Also for the tests, on ground of their own. */
    public static void land(ServerLevel level, Plot plot) {
        land(plot, way(plot)).forEach((at, state) -> level.setBlock(at, state, FLAGS));
    }

    /** Lays the turtle under its hill on such ground. */
    public static Turtle lay(ServerLevel level, Plot plot, String owner, Turtle.Keeper keeper) {
        Rut way = way(plot);
        Map<BlockPos, BlockState> land = land(plot, way);
        Function<BlockPos, BlockState> ground = at -> land.getOrDefault(at, Blocks.AIR.defaultBlockState());
        Turtle made = Turtle.sleep(level, way, owner, ground, keeper);
        for (int i = 0; i < STOPS.length; i++) made.bell(Stop.bell(way, i), i);
        return made;
    }

    // ---- The turtle

    /** The one on this plot, or null while nobody is near. */
    public static @Nullable Turtle turtle(ServerLevel level) {
        return Turtle.of(level, OWNER);
    }

    private Turtle awake(ServerLevel level) {
        Turtle here = turtle(level);
        return here != null ? here : reset(level);
    }

    private Turtle reset(ServerLevel level) {
        if (loot != null) loot.chests.end();
        loot = null;
        readyFor = 0;
        return lay(level, PlaygroundBuilder.plot(this), OWNER, new Turtle.Keeper() {
            @Override
            public void up(Turtle turtle) {
                loot = new Loot(level, turtle.chest());
            }

            @Override
            public void alone(Turtle turtle) {
                reset(level);
            }
        });
    }

    private void hill(ServerPlayer player) {
        afoot(player);
        PlaygroundBuilder.put(player, reset(player.serverLevel()).cross().add(0, 0.1, 0), 180);
    }

    private void ride(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Turtle turtle = awake(level);
        afoot(player);
        if (turtle.body() != null) {
            mount(player, turtle);
            return;
        }
        PlaygroundBuilder.put(player, turtle.cross().add(0, 0.1, 0), 0);
        turtle.wake(level);
    }

    private static void mount(ServerPlayer player, Turtle turtle) {
        Vec3 at = turtle.point(player.serverLevel(), TurtleShape.STAND.add(0, 0.1, 0));
        if (at != null) PlaygroundBuilder.put(player, at, (float) -Math.toDegrees(SableBridge.yaw(player.serverLevel(), turtle.body())));
    }

    private void second(ServerPlayer player) {
        Rut way = way(PlaygroundBuilder.plot(this));
        afoot(player);
        // With the bell in front and its way behind it.
        Vec3 at = Stop.beside(way, 1, 0, 19.5), to = Vec3.atBottomCenterOf(Stop.bell(way, 1)).subtract(at);
        PlaygroundBuilder.put(player, at.add(0, 0.1, 0), (float) Math.toDegrees(Math.atan2(-to.x, to.z)));
    }

    private void inItsWay(ServerPlayer player) {
        Turtle turtle = awake(player.serverLevel());
        turtle.wake(player.serverLevel());
        Rut way = way(PlaygroundBuilder.plot(this));
        double s = turtle.crawl().along() + 32;
        afoot(player);
        PlaygroundBuilder.put(player, way.at(s).add(0, 0.6, 0), (float) Math.toDegrees(-way.yaw(s)) + 180);
    }

    private static void afoot(ServerPlayer player) {
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        // Whoever was carried a moment ago is let go at that speed, once their own game has seen where they are now.
        DelayedHits.later(4, () -> {
            if (player.isRemoved() || SableBridge.bodyUnder(player) != null) return;
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
        });
    }

    /** As with the yacht: its bodies are not saved with the world. It lies down when someone comes, and again when everybody has left it. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        SableBridge.removeStrays(level, Turtle.name(OWNER), Set.copyOf(PhysicsRegistry.bodies(level, OWNER)));
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        if (turtle(level) != null || level.players().stream().noneMatch(p -> p.position().closerThan(middle, WAKE))) readyFor = 0;
        else if (++readyFor >= 3) reset(level);
    }

    /** What is in the chest on its back: the big chest's real loot, free, and once for everyone until it is a hill again. */
    private static final class Loot implements Chests.Host {
        private final ServerLevel level;
        private final Chests chests = new Chests("playground_turtle", this);
        private final Set<UUID> had = new HashSet<>();

        Loot(ServerLevel level, BlockPos chest) {
            this.level = level;
            chests.add(new Chests.Spot("turtle", ChestKind.BIG, chest, TurtleShape.CHEST_LOOKS, false));
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public List<ServerPlayer> party() {
            return level.players();
        }

        @Override
        public boolean here(ServerPlayer player) {
            return player.level() == level;
        }

        @Override
        public boolean had(Chests.Spot spot, UUID player) {
            return had.contains(player);
        }

        @Override
        public void setHad(Chests.Spot spot, ServerPlayer player) {
            had.add(player.getUUID());
        }

        @Override
        public int price(Chests.Spot spot) {
            return 0;
        }

        @Override
        public @Nullable Component pay(ServerPlayer player, Chests.Spot spot) {
            return null;
        }

        @Override
        public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.@Nullable Kind lean) {
            return LootRolls.roll(player, LootRolls.Source.BIG_CHEST, 1, player.getRandom().nextLong(), false, lean);
        }
    }
}
