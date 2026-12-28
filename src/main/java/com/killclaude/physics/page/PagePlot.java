package com.killclaude.physics.page;

import com.killclaude.KcIds;
import com.killclaude.physics.PhysicsProps;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An open book with one leaf that turns: a meadow by day, on its back the same meadow at night, a village under it on the west
 * page and a pond under it on the east. A crate has to get onto the gold at night, which has a hedge all round it: it only gets
 * in from above, so it is put in the right place by day and thrown.
 */
@PlaygroundStation
public final class PagePlot extends BasicStation {
    public static final String OWNER = PlaygroundBuilder.OWNER + "/page";
    private static final String GUEST = "kc_page_guest";
    private static final int WIDTH = 46, HEIGHT = 30, DEPTH = 32;
    /** The hinge, where the leaf begins, and the height people walk at. */
    private static final int MIDDLE = WIDTH / 2, NORTH = 9, PAPER = 2, LONG = 16;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int OUT = (int) Turning.OUTER, TAB = OUT + 3;
    /** The gold: out and along, three by three. */
    public static final int GOLD_OUT = 8, GOLD_ALONG = 10;
    private static final double WAKE = 60, SLEEP = 90;

    private static int readyFor;

    public PagePlot() {
        super("page", "TURNING PAGE", District.PLOTS, 8, Blocks.RED_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ride", "Stand on the page", "then turn it", this::stand),
                StationButton.action("turn", "Turn the page", "or click anything red", p -> turn(p.serverLevel())),
                StationButton.action("tab", "Stand at the tab", "and stay behind", this::tab),
                StationButton.action("guests", "Tokens on the page", "turn it on them", this::guests),
                StationButton.action("reset", "Reset", "a new book", p -> reset(p.serverLevel())));
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public int version() {
        return 3;
    }

    // ---- The book

    @Override
    public void build(ServerLevel level, Plot plot) {
        BlockState cover = Blocks.RED_NETHER_BRICKS.defaultBlockState(), paper = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        for (int x = 1; x < WIDTH - 1; x++) {
            for (int z = 4; z < DEPTH - 1; z++) {
                boolean edge = x == 1 || x == WIDTH - 2 || z == 4 || z == DEPTH - 2;
                level.setBlock(plot.at(x, 0, z), cover, FLAGS);
                if (!edge) level.setBlock(plot.at(x, 1, z), paper, FLAGS);
            }
        }
        // Lines of print round the outside.
        for (int z = 7; z < DEPTH - 5; z += 2) {
            for (int x = 3; x < WIDTH - 3; x++) {
                int out = Math.abs(x * 2 + 1 - WIDTH) / 2;
                if (out > OUT + 1 && x % 7 != z % 5 && Math.abs(z - NORTH - LONG / 2) > 2) level.setBlock(plot.at(x, 1, z), Blocks.CUT_SANDSTONE.defaultBlockState(), FLAGS);
            }
        }
        for (int out = 2; out < OUT; out++) {
            for (int along = 0; along < LONG; along++) {
                level.setBlock(plot.at(MIDDLE + out, 1, NORTH + along), pond(out, along), FLAGS);
                level.setBlock(plot.at(MIDDLE - 1 - out, 1, NORTH + along), village(out, along), FLAGS);
            }
        }
        // The fold: too high for a crate, and low enough for the leaf to clear it. Like everything red it turns the page.
        for (int x = MIDDLE - 1; x <= MIDDLE; x++) {
            for (int z = NORTH; z < NORTH + LONG; z++) level.setBlock(plot.at(x, PAPER, z), PageBlocks.EDGE.get().defaultBlockState(), FLAGS);
        }
        // The tabs: red card that sticks out from under the leaf.
        for (int way : new int[] {-1, 1}) {
            for (int out = OUT; out <= TAB; out++) {
                for (int along = -1; along <= 1; along++) level.setBlock(tabAt(plot, way, out).offset(0, -1, along), PageBlocks.EDGE.get().defaultBlockState(), FLAGS);
            }
            level.setBlock(tabAt(plot, way, TAB), PageBlocks.EDGE.get().defaultBlockState(), FLAGS);
        }
        BlockState steps = Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int x = MIDDLE - 3; x < MIDDLE + 3; x++) {
            level.setBlock(plot.at(x, 0, 3), steps, FLAGS);
            level.setBlock(plot.at(x, 1, 4), steps, FLAGS);
        }
    }

    private static BlockPos tabAt(Plot plot, int way, int out) {
        return plot.at(way > 0 ? MIDDLE + out : MIDDLE - 1 - out, PAPER, NORTH + LONG / 2);
    }

    private static BlockState pond(int out, int along) {
        double far = Math.hypot((out - 8) / 1.2, along - 7.5);
        if (out == 7 && far >= 5.4) return PageBlocks.EDGE.get().defaultBlockState();
        return (far < 4 ? Blocks.WATER : far < 5.4 ? Blocks.SMOOTH_QUARTZ : Blocks.TERRACOTTA).defaultBlockState();
    }

    private static BlockState village(int out, int along) {
        if (out == 7) return PageBlocks.EDGE.get().defaultBlockState();
        return (Math.abs(along - 8) < 2 || Math.abs(out - 7) < 1 ? Blocks.SMOOTH_STONE : Blocks.BROWN_TERRACOTTA).defaultBlockState();
    }

    private static boolean edge(int out, int along) {
        return out == 2 || out == OUT - 1 || along == 0 || along == LONG - 1;
    }

    private static BlockState meadow(int out, int along) {
        if (out == OUT - 1 || out == 7) return PageBlocks.EDGE.get().defaultBlockState();
        if (edge(out, along)) return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        return (Math.abs(along - 6 - Math.round(2 * Math.sin(out * 0.5))) < 1 ? Blocks.TERRACOTTA : Blocks.LIME_TERRACOTTA).defaultBlockState();
    }

    private static BlockState meadowAtNight(int out, int along) {
        if (out >= GOLD_OUT && out < GOLD_OUT + 3 && along >= GOLD_ALONG && along < GOLD_ALONG + 3) return Blocks.GOLD_BLOCK.defaultBlockState();
        if (out == OUT - 1 || out == 7) return PageBlocks.EDGE.get().defaultBlockState();
        if (edge(out, along)) return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        return (Math.abs(along - 6 - Math.round(2 * Math.sin(out * 0.5))) < 1 ? Blocks.TERRACOTTA : Blocks.CYAN_TERRACOTTA).defaultBlockState();
    }

    // ---- What stands up

    private static void tree(Scene scene, int out, int along, int high, BlockState leaves) {
        scene.box(out, 0, along, 1, high, 1, Blocks.BIRCH_LOG.defaultBlockState());
        // Two crossed cards, as a paper tree is made.
        scene.box(out - 2, high, along, 5, 2, 1, leaves).box(out, high, along - 2, 1, 2, 5, leaves).box(out - 1, high + 2, along, 3, 1, 1, leaves).box(out, high + 2, along - 1, 1, 1, 3, leaves);
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static Scene day() {
        Scene scene = new Scene();
        tree(scene, 5, 13, 3, leaves(Blocks.BIRCH_LEAVES));
        tree(scene, 11, 2, 3, leaves(Blocks.CHERRY_LEAVES));
        return scene;
    }

    private static Scene night() {
        Scene scene = new Scene();
        BlockState hedge = leaves(Blocks.DARK_OAK_LEAVES);
        scene.box(GOLD_OUT - 1, 0, GOLD_ALONG - 1, 5, 2, 1, hedge).box(GOLD_OUT - 1, 0, GOLD_ALONG + 3, 5, 2, 1, hedge)
                .box(GOLD_OUT - 1, 0, GOLD_ALONG, 1, 2, 3, hedge).box(GOLD_OUT + 3, 0, GOLD_ALONG, 1, 2, 3, hedge);
        for (int[] lamp : new int[][] {{4, 13}, {12, 7}}) scene.box(lamp[0], 0, lamp[1], 1, 3, 1, Blocks.DARK_OAK_LOG.defaultBlockState()).add(lamp[0], 3, lamp[1], Blocks.SHROOMLIGHT.defaultBlockState());
        return scene;
    }

    private static Scene houses() {
        Scene scene = new Scene();
        int[][] at = {{3, 1}, {9, 1}, {9, 11}};
        BlockState[] walls = {Blocks.YELLOW_TERRACOTTA.defaultBlockState(), Blocks.WHITE_TERRACOTTA.defaultBlockState(), Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState()};
        for (int i = 0; i < at.length; i++) {
            int out = at[i][0], along = at[i][1];
            scene.box(out, 0, along, 4, 3, 4, walls[i]).add(out + 1, 1, along + 3, Blocks.SHROOMLIGHT.defaultBlockState());
            scene.box(out, 3, along, 4, 1, 4, Blocks.BRICKS.defaultBlockState()).box(out + 1, 4, along, 2, 1, 4, Blocks.BRICKS.defaultBlockState());
        }
        return scene;
    }

    private static Scene reeds() {
        Scene scene = new Scene();
        BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState(), cap = Blocks.RED_MUSHROOM_BLOCK.defaultBlockState();
        for (int[] at : new int[][] {{3, 2, 3}, {12, 13, 4}, {12, 2, 2}}) scene.box(at[0], 0, at[1], 1, at[2], 1, stem).box(at[0] - 1, at[2], at[1] - 1, 3, 1, 3, cap);
        return scene;
    }

    private static Scene castle() {
        Scene scene = new Scene();
        BlockState wall = Blocks.QUARTZ_BRICKS.defaultBlockState(), roof = Blocks.PURPLE_TERRACOTTA.defaultBlockState();
        scene.box(4, 0, 1, 7, 3, 1, wall);
        for (int out = 4; out < 11; out += 2) scene.add(out, 3, 1, wall);
        for (int out : new int[] {3, 11}) scene.box(out - 1, 0, 1, 2, 5, 2, wall).box(out - 1, 5, 1, 2, 1, 2, roof);
        scene.box(6, 0, 1, 3, 6, 2, wall).box(6, 6, 1, 3, 1, 2, roof).add(7, 7, 1, roof).add(7, 8, 1, Blocks.GOLD_BLOCK.defaultBlockState()).add(7, 4, 2, Blocks.SHROOMLIGHT.defaultBlockState());
        return scene;
    }

    // ---- The leaf

    /** The one on this plot, or null while nobody is near. */
    public static @org.jetbrains.annotations.Nullable Page page(ServerLevel level) {
        return PhysicsRegistry.bodies(level, OWNER).stream().map(Page::of).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    /** The first block east of the hinge, over the paper. */
    public static BlockPos corner(Plot plot) {
        return plot.at(MIDDLE, PAPER, NORTH);
    }

    private void reset(ServerLevel level) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Page old = page(level);
        if (old != null) old.tidy(level);
        PhysicsRegistry.remove(level, OWNER);
        guestsGone(level, plot);
        BlockPos corner = corner(plot);
        // What stood on the bare pages when the world was left.
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-OUT, 0, 0), corner.offset(OUT - 1, 10, LONG - 1))) {
            if (pos.getY() > corner.getY() || Math.abs(pos.getX() * 2 + 1 - corner.getX() * 2) > 2) level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
        }
        Page page = Page.lay(level, OWNER, corner, LONG, PagePlot::meadow, PagePlot::meadowAtNight, day(), night(), reeds(), houses());
        readyFor = 0;
        if (page == null) return;
        page.prize(new Page.Prize(new AABB(GOLD_OUT, 0.5, GOLD_ALONG, GOLD_OUT + 3, 4, GOLD_ALONG + 3), castle()));
        Vec3 from = Vec3.atLowerCornerOf(corner);
        page.put(level, prop(PhysicsProps.CRATE), from.add(6.5, 1.1, 9.5));
        page.put(level, prop(PhysicsProps.BIG_CRATE), from.add(5, 1.1, 4));
        page.put(level, prop(PhysicsProps.BEAM), from.add(10.5, 1.1, 8.5));
        for (int i = 0; i < 3; i++) page.put(level, prop(PhysicsProps.CRATE), from.add(8.5, 1.1 + i * 1.05, 3.5));
        // One on the bare page, to be pressed.
        page.put(level, prop(PhysicsProps.CRATE), from.add(-4.5, 0, 7.5));
    }

    /** One of the physics yard's props as a thing that a page can throw. */
    public static Page.Loose prop(PhysicsProps kind) {
        return new Page.Loose() {
            @Override
            public UUID make(ServerLevel level, BlockPos lowest, String owner) {
                List<UUID> before = PhysicsRegistry.bodies(level, owner);
                kind.spawn(level, lowest, lowest, owner);
                return PhysicsRegistry.bodies(level, owner).stream().filter(id -> !before.contains(id)).findFirst().orElse(null);
            }

            @Override
            public int wide() {
                return kind == PhysicsProps.BIG_CRATE ? 2 : kind == PhysicsProps.BEAM ? 5 : 1;
            }

            @Override
            public int deep() {
                return kind == PhysicsProps.BIG_CRATE ? 2 : 1;
            }
        };
    }

    /** As with the toys: not saved with the world, built when someone comes and gone when they leave. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(MIDDLE, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        SableBridge.removeStrays(level, Page.name(OWNER), Set.copyOf(here));
        if (near > SLEEP) {
            Page page = page(level);
            if (page != null) page.tidy(level);
            PhysicsRegistry.remove(level, OWNER);
            readyFor = 0;
        } else if (near < WAKE && page(level) == null && ++readyFor >= 3) {
            reset(level);
        }
    }

    // ---- The buttons

    private void turn(ServerLevel level) {
        Page page = page(level);
        if (page == null) reset(level);
        else page.turn(level);
    }

    private void stand(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Playground.fight(player);
        if (page(player.serverLevel()) == null) reset(player.serverLevel());
        Page page = page(player.serverLevel());
        if (page == null) return;
        boolean west = page.over();
        plot.put(player, west ? MIDDLE - 6 : MIDDLE + 6, PAPER + 1.1, NORTH + 6.5, west ? -90 : 90);
        player.sendSystemMessage(Component.literal("Click anything red to turn it: the ribbon or the edge under you, the fold, a tab. The gold is only there at night, behind a hedge: put the small crate in its place by day, then turn."));
    }

    private void tab(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Playground.fight(player);
        if (page(player.serverLevel()) == null) reset(player.serverLevel());
        plot.put(player, MIDDLE + TAB + 2.5, PAPER + 0.1, NORTH + LONG / 2 + 0.5, 90);
    }

    private void guests(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        tab(player);
        ServerLevel level = player.serverLevel();
        guestsGone(level, plot);
        Page page = page(level);
        if (page == null) return;
        Vec3 from = Vec3.atLowerCornerOf(corner(plot));
        for (int i = 0; i < 5; i++) {
            if (!(BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level) instanceof Mob mob)) continue;
            double out = 4.5 + i * 1.5;
            mob.moveTo(from.x + (page.over() ? -out : out), from.y + 1.1, from.z + 5.5 + i % 2, 90, 0);
            mob.addTag(GUEST);
            level.addFreshEntity(mob);
        }
    }

    private static void guestsGone(ServerLevel level, Plot plot) {
        for (Entity old : level.getEntities((Entity) null, AABB.of(plot.box()).inflate(16), e -> e.getTags().contains(GUEST))) old.discard();
    }
}
