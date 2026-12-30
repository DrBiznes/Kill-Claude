package com.killclaude.rooms.content.onboarding.built.playhouse;

import com.killclaude.rooms.block.PullHandleBlock;
import net.minecraft.world.item.DyeColor;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.PrompterEntity;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Playhouse (docs/layers/onboarding/PLAYHOUSE.md), "speaking up": the second building for the house spot of The Terraces. A round theatre with
 * one stage in its middle that is set anew for every act. Ropes let scenery down: cover, then a weapon, and in the end what throws the
 * boss's own voice back. Between the acts the way leads through the trapdoors and under the stage.
 */
public final class Playhouse {
    public static final String ID = "playhouse";
    public static final Wings.Wing WING = new Wings.Wing(ID, null, EnemyEntities.PROMPTER.id(), Blocks.MAGENTA_WOOL, 0xC64FBD,
            "A round theatre with a fight in every act. Pull a rope and painted scenery drops: it stops shots and crushes who stands under it. Trapdoors lead under the stage, where gray megaphones heckle from five windows: drop a window's shutter while its heckler takes its breath. Boss: The Prompter, whose shout has to come back at it from scenery that stands in front of it.");

    /** Where it stands, its floor, feet on the stage and feet under it. */
    static final int X = 86, Z = 68, FLOOR = 46, F = FLOOR + 1, U = FLOOR - 10;
    private static final double STAGE = 14, SEATS = 17, HOUSE = 25, WALL = 28, UNDER = 13;
    static final int EAVES = F + 16;
    private static final Block[] DYES = {Blocks.RED_WOOL, Blocks.ORANGE_WOOL, Blocks.YELLOW_WOOL, Blocks.LIME_WOOL, Blocks.LIGHT_BLUE_WOOL};
    /** The same five, for the handles that hang at the ends of their chains. */
    private static final DyeColor[] PULLS = {DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.LIGHT_BLUE};

    private static final Look HOUSE_LOOK = new Look() {
        {
            trim = BuildingBlocks.TERRACES;
            base = Mix.of(Blocks.MUD_BRICKS);
            body = Mix.of(Blocks.WHITE_TERRACOTTA);
            course = frieze = Mix.of(Blocks.DARK_OAK_PLANKS);
            floor = Mix.of(Blocks.OAK_PLANKS);
            border = Mix.of(Blocks.SPRUCE_PLANKS);
            dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            ceiling = Mix.of(Blocks.SPRUCE_PLANKS);
            roof = Mix.of(Blocks.HAY_BLOCK);
            cover = Mix.of(Blocks.BARREL);
            pier = under = fill = Mix.of(Blocks.MUD_BRICKS);
            rock = Mix.of(Blocks.STONE_BRICKS);
            rim = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            deck = Mix.of(Blocks.OAK_PLANKS);
            deckRim = Mix.of(BuildingBlocks.HAZARD_STRIPE.get());
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            step = stair = Blocks.DARK_OAK_STAIRS;
            slab = Blocks.DARK_OAK_SLAB;
        }
    };

    private static final BlockState BEAM = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), CURTAIN = Blocks.RED_WOOL.defaultBlockState(), GOLD = Blocks.YELLOW_TERRACOTTA.defaultBlockState();
    private static final double CX = X + 0.5, CZ = Z + 0.5;

    private final Site site;
    private final Sculpt s;

    private Playhouse(Site site, Sculpt s) {
        this.site = site;
        this.s = s;
    }

    /** Takes 30 blocks round its middle, a way west to x - 44, 13 down and 38 up. The door faces west. */
    public static void build(Site site, Sculpt s) {
        Look before = s.look;
        float depth = s.depth;
        s.look = HOUSE_LOOK;
        s.depth = 0;
        Playhouse house = new Playhouse(site, s);
        house.shell();
        house.seats();
        house.stage();
        house.under();
        house.stairs();
        house.honour();
        house.entrance();
        house.rules();
        s.look = before;
        s.depth = depth;
    }

    private static Sdf round(double r, int y0, int y1) {
        return Sdf.cylinder(CX, CZ, r, y0, y1);
    }

    // ---- The house ------------------------------------------------------------------------------------

    /** White walls between dark timbers, and thatch round an eye of glass. */
    private void shell() {
        s.carve(round(30, F, F + 38));
        s.fill(round(WALL - 0.5, FLOOR - 13, FLOOR), Mix.of(Blocks.MUD_BRICKS));
        s.fill(round(WALL, F, EAVES), (bx, y, bz, seed, depth) -> {
            int h = y - F;
            double r = Math.hypot(bx - X, bz - Z), post = (Math.atan2(bz - Z, bx - X) / (Math.PI * 2) + 1) * 24, t = Math.abs(post - Math.round(post)) * Math.PI * 2 * r / 24;
            if (h < 2) return Blocks.MUD_BRICKS.defaultBlockState();
            if (t < 0.6 || h % 5 == 1) return BEAM;
            if (r > WALL - 1.2 && h % 5 == 4 && t > 2.4) return Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
            return Blocks.WHITE_TERRACOTTA.defaultBlockState();
        });
        s.carve(round(HOUSE, F, EAVES));
        s.paint(round(HOUSE + 1, F, EAVES).cut(round(HOUSE, F, EAVES)), (bx, y, bz, seed, depth) -> {
            double post = (Math.atan2(bz - Z, bx - X) / (Math.PI * 2) + 1) * 24, t = Math.abs(post - Math.round(post));
            int h = y - F;
            return t < 0.09 ? h == 9 ? s.look.light : BEAM : h == 14 || h == 7 ? BuildingBlocks.TERRACES.along(Math.abs(bx - X) > Math.abs(bz - Z) ? Direction.Axis.Z : Direction.Axis.X) : h > 7 ? CURTAIN : Blocks.SPRUCE_PLANKS.defaultBlockState();
        });
        s.fill(Sdf.lathe(CX, CZ, 31, EAVES, EAVES + 16, y -> 30.4 - (y - EAVES) / 0.72), (bx, y, bz, seed, depth) -> {
            double r = Math.hypot(bx - X, bz - Z), edge = 30.4 - (y - EAVES) / 0.72;
            if (r < edge - 3.2 && y < EAVES + 15) return Sculpt.AIR;
            if (r < 9.5) return Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
            return y == EAVES ? BEAM : (s.roll(bx, y, bz, 6) < 0.14 ? Blocks.STRIPPED_OAK_WOOD : Blocks.HAY_BLOCK).defaultBlockState();
        });
        // A flag on a pole, up when there is a play on.
        s.box(X, EAVES + 13, Z, X, EAVES + 21, Z, BEAM);
        s.box(X + 1, EAVES + 18, Z, X + 5, EAVES + 20, Z, Blocks.MAGENTA_WOOL);
        s.set(X + 5, EAVES + 19, Z, Sculpt.AIR);
        // The heavens: two great beams, and what hangs from them.
        for (int d = -25; d <= 25; d++) {
            for (int w = 0; w <= 1; w++) {
                s.set(X + d, F + 14 + w, Z, BEAM);
                s.set(X, F + 14 + w, Z + d, BEAM);
            }
            if (Math.abs(d) == 9 || Math.abs(d) == 15) {
                s.set(X + d, F + 13, Z, s.look.light);
                s.set(X, F + 13, Z + d, s.look.light);
            }
        }
        site.mapInsides.add(box(X - 27, FLOOR - 13, Z - 27, X + 27, EAVES + 16, Z + 27));
    }

    /** Benches all round, one step up every two blocks. */
    private void seats() {
        s.fill(round(HOUSE, FLOOR, FLOOR), (bx, y, bz, seed, depth) -> Math.hypot(bx - X, bz - Z) > STAGE ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
        s.fill(round(HOUSE, F, F + 3), (bx, y, bz, seed, depth) -> {
            double r = Math.hypot(bx - X, bz - Z);
            int high = r < SEATS ? 0 : (int) ((r - SEATS) / 2) + 1, h = y - F;
            if (h >= high) return Sculpt.AIR;
            boolean front = (r - SEATS) % 2 < 1;
            return h < high - 1 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : front ? CURTAIN : Blocks.DARK_OAK_PLANKS.defaultBlockState();
        });
        // Lamps in the front of the first bench.
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * (i + 0.5) / 8;
            s.set((int) Math.floor(CX + Math.cos(a) * (SEATS + 0.3)), F, (int) Math.floor(CZ + Math.sin(a) * (SEATS + 0.3)), s.look.light);
        }
    }

    // ---- The stage ------------------------------------------------------------------------------------

    private void stage() {
        s.fill(round(STAGE, FLOOR, FLOOR), (bx, y, bz, seed, depth) -> {
            double r = Math.hypot(bx - X, bz - Z);
            return r > STAGE - 1.1 ? GOLD : (Math.floorMod(bx, 4) == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.OAK_PLANKS).defaultBlockState();
        });
        for (int i = 0; i < 4; i++) {
            Direction d = Stage.SIDES.get(i);
            // A line on the floor where the flat comes down, in the colour of its rope.
            for (int w = -2; w <= 2; w++) {
                BlockPos p = Stage.cell(X, FLOOR, Z, i, Stage.FLAT, w);
                s.set(p.getX(), p.getY(), p.getZ(), Stage.COLOURS[i]);
                for (int h = 0; h < Stage.TALL; h++) s.set(p.getX(), F + Stage.HANGS + h, p.getZ(), Stage.paint(i, 0, w, h));
            }
            for (int w : new int[] {-2, 2}) {
                BlockPos p = Stage.cell(X, F, Z, i, Stage.FLAT, w);
                s.box(p.getX(), F + Stage.HANGS + Stage.TALL, p.getZ(), p.getX(), EAVES + 8, p.getZ(), Blocks.CHAIN);
            }
            for (BlockPos p : Stage.trapCells(X, FLOOR, Z, i)) s.set(p.getX(), p.getY(), p.getZ(), Stage.BOARD);
            BlockPos rope = Stage.rope(X, F, Z, i);
            s.set(rope.getX(), rope.getY(), rope.getZ(), PullHandleBlock.of(Stage.ROPES[i]));
            s.box(rope.getX(), F + 2, rope.getZ(), rope.getX(), F + 13, rope.getZ(), Blocks.CHAIN);
            int side = i;
            site.interacts.add(new Site.Interact("play_rope_" + i, rope, (live, player) -> on(live).pull(side, player)));
        }
        s.box(X, F, Z, X, F + 13, Z, BEAM);
    }

    // ---- Under it -------------------------------------------------------------------------------------

    /** Where the rope of a window's shutter is pulled. */
    static BlockPos shutterRope(int window) {
        return new BlockPos(X - 4, U + 1, Z - 6 + window * 3);
    }

    /** The middle of a window, in the plane of the hecklers. */
    static BlockPos window(int window) {
        return new BlockPos(X, U + 1, Z - 6 + window * 3);
    }

    /** Where nobody may stand: the shutters and what comes up behind them. */
    static final AABB BOARD = new AABB(X - 1, U, Z - 7, X + 1, U + 7, Z + 8);
    /** Where the audience of the hecklers is. */
    static final AABB PIT = new AABB(X - 14, U - 3, Z - 14, X + 15, U + 7, Z + 15);

    private static final BlockState STEEL = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), STAND = Blocks.GRAY_CONCRETE.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    /**
     * Everything on the board that moves: the shutters in front, the hecklers behind them and the footlights in the floor.
     *
     * @param ticks the time, for what blinks
     */
    static void board(Hecklers game, long ticks, BiConsumer<BlockPos, BlockState> set) {
        for (int i = 0; i < Hecklers.WINDOWS; i++) {
            int high = game.high(i);
            Hecklers.Heckler heckler = null;
            for (Hecklers.Heckler h : game.up()) if (h.window == i) heckler = h;
            for (int w = 0; w < 3; w++) for (int h = 0; h < 7; h++) {
                int z = Z - 7 + i * 3 + w, row = h - high;
                set.accept(new BlockPos(X - 1, U + h, z), row < 0 || row > 2 ? AIR : (row == 2 ? DYES[i] : row == 1 ? Blocks.LIME_CONCRETE : Blocks.GREEN_CONCRETE).defaultBlockState());
                set.accept(new BlockPos(X, U + h, z), heckler == null ? AIR : megaphone(heckler, w, h, ticks));
            }
        }
        for (int i = 0; i < Hecklers.LAMPS; i++) set.accept(new BlockPos(X - 2, U - 1, Z - 6 + i * 2), i < game.lamps() ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : STAND);
    }

    /** A gray megaphone on a stand, seen from the front. It swells and its mouth blinks while it takes its breath. */
    private static BlockState megaphone(Hecklers.Heckler heckler, int w, int h, long ticks) {
        int sunk = switch (heckler.does) {
            case RISES -> 3 - Math.min(3, heckler.ticks * 3 / Hecklers.RISES + 1);
            case HIT, SHOUTED -> Math.max(0, (heckler.ticks - Hecklers.GOES + 6) / 2);
            default -> 0;
        };
        int row = h + sunk;
        if (row > 2) return AIR;
        boolean breath = heckler.does == Hecklers.Does.BREATHES, mouth = row == 1 && w == 1;
        if (mouth) return (switch (heckler.does) {
            case BREATHES -> ticks / (heckler.ticks * 3 > heckler.breath * 2 ? 2 : 4) % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.WHITE_CONCRETE;
            case SHOUTED -> Blocks.REDSTONE_BLOCK;
            default -> Blocks.BLACK_CONCRETE;
        }).defaultBlockState();
        if (row == 0) return w == 1 ? STAND : breath ? STEEL : AIR;
        return STEEL;
    }

    private void under() {
        s.carve(round(UNDER, U, U + 7));
        s.fill(round(UNDER, U - 1, U - 1), (bx, y, bz, seed, depth) -> (Math.floorMod(bz, 5) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState());
        s.paint(round(UNDER + 1, U, U + 7).cut(round(UNDER, U, U + 7)), (bx, y, bz, seed, depth) -> {
            double post = (Math.atan2(bz - Z, bx - X) / (Math.PI * 2) + 1) * 16, t = Math.abs(post - Math.round(post));
            return t < 0.1 ? y == U + 4 ? s.look.light : BEAM : Blocks.MUD_BRICKS.defaultBlockState();
        });
        s.fill(round(UNDER, U + 8, FLOOR - 1), (bx, y, bz, seed, depth) -> y > U + 8 ? Blocks.OAK_PLANKS.defaultBlockState()
                : Math.floorMod(bx - X, 5) == 0 && Math.floorMod(bz - Z, 5) == 0 ? s.look.light : Math.floorMod(bx - X, 5) == 0 ? BEAM : Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int i = 0; i < 4; i++) {
            for (BlockPos p : Stage.trapCells(X, FLOOR, Z, i)) s.box(p.getX(), U + 8, p.getZ(), p.getX(), FLOOR - 1, p.getZ(), Sculpt.AIR);
            // The sea for the second act, two deep, so that nobody lands hard.
            for (int o = Stage.TRAP - 2; o <= Stage.TRAP + 3; o++) for (int w = -4; w <= 4; w++) {
                BlockPos p = Stage.cell(X, U, Z, i, o, w);
                if (Math.hypot(p.getX() - X, p.getZ() - Z) > UNDER - 0.3) continue;
                boolean rim = o == Stage.TRAP - 2 || o == Stage.TRAP + 3 || Math.abs(w) == 4;
                s.set(p.getX(), U - 3, p.getZ(), Blocks.LIGHT_BLUE_CONCRETE);
                s.box(p.getX(), U - 2, p.getZ(), p.getX(), U - 1, p.getZ(), rim ? GOLD : Blocks.WATER.defaultBlockState());
            }
        }
        // A night sky behind the windows, a pelmet over them, and a line on the floor in each rope's colour, as upstairs.
        for (int d = -7; d <= 7; d++) {
            for (int h = 0; h < 7; h++) s.set(X + 1, U + h, Z + d, h > 2 && Math.floorMod(d * 7 + h * 3, 11) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLUE_CONCRETE);
            for (int dx = -1; dx <= 1; dx++) s.set(X + dx, U + 7, Z + d, dx == 0 || Math.floorMod(d, 3) == 1 ? CURTAIN : GOLD);
        }
        board(new Hecklers(0, false), 0, (p, state) -> s.set(p.getX(), p.getY(), p.getZ(), state));
        for (int i = 0; i < Hecklers.WINDOWS; i++) {
            for (int w = 0; w < 3; w++) s.set(X - 1, U - 1, Z - 7 + i * 3 + w, DYES[i]);
            BlockPos rope = shutterRope(i);
            s.set(rope.getX(), U - 1, rope.getZ(), DYES[i]);
            s.set(rope.getX(), U + 1, rope.getZ(), PullHandleBlock.of(PULLS[i]));
            s.box(rope.getX(), U + 2, rope.getZ(), rope.getX(), U + 7, rope.getZ(), Blocks.CHAIN);
            int nth = i;
            site.interacts.add(new Site.Interact("play_shutter_" + i, rope, (live, player) -> on(live).pullShutter(nth, player)));
        }
        site.arrival("under_" + ID, X - 5.5, U, Z + 0.5, -90);
        for (int i : new int[] {0, 3}) {
            BlockPos from = Stage.cell(X, F, Z, i, Stage.TRAP - 2, 0), to = Stage.cell(X, U, Z, i, Stage.TRAP - 2, i == 0 ? -3 : 0);
            site.route(from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ());
        }
    }

    /** From under the stage up into the house. */
    private void stairs() {
        s.clear(X + 5, U, Z + 9, X + 8, U + 3, Z + 18);
        s.box(X + 5, U - 1, Z + 10, X + 8, U - 1, Z + 18, Blocks.DARK_OAK_PLANKS);
        s.set(X + 8, U + 3, Z + 15, s.look.light);
        s.clear(X - 11, F, Z + 14, X + 1, F + 5, Z + 20);
        s.box(X - 11, FLOOR, Z + 15, X + 1, FLOOR, Z + 20, Blocks.SPRUCE_PLANKS);
        s.flight(X + 4, U, Z + 18, Direction.WEST, 3, 11, Blocks.DARK_OAK_STAIRS, Mix.of(Blocks.DARK_OAK_PLANKS));
        for (int bx = X - 6; bx <= X; bx++) for (int side : new int[] {15, 19}) s.set(bx, F, Z + side, Blocks.DARK_OAK_FENCE);
        for (int bz = 15; bz <= 19; bz++) s.set(X, F, Z + bz, Blocks.DARK_OAK_FENCE);
        for (int bx = X + 5; bx <= X + 8; bx++) for (int h = 0; h < 4; h++) if (bx == X + 5 || bx == X + 8 || h == 3) s.set(bx, U + h, Z + 14, BEAM);
        site.door("play_up", X + 6, U, Z + 14, X + 7, U + 2, Z + 14, Blocks.WAXED_COPPER_GRATE.defaultBlockState(), true);
    }

    /** The box of honour behind its curtain, across from the way in, where the wool stands. */
    private void honour() {
        s.box(X + 15, FLOOR, Z - 5, X + 25, F + 7, Z + 5, (bx, y, bz, seed, depth) -> y == F + 7 ? GOLD : BEAM);
        s.box(X + 16, FLOOR, Z - 4, X + 24, FLOOR, Z + 4, Blocks.RED_CONCRETE);
        s.clear(X + 15, F, Z - 4, X + 24, F + 6, Z + 4);
        s.paint(Sdf.box(X + 25, F, Z - 4, X + 25, F + 6, Z + 4), (bx, y, bz, seed, depth) -> y == F + 5 && (bz - Z) % 2 == 0 ? s.look.light : Blocks.WHITE_TERRACOTTA.defaultBlockState());
        for (int h = 0; h <= 6; h++) for (int side : new int[] {-4, 4}) s.set(X + 15, F + h, Z + side, GOLD);
        site.door("play_box", X + 15, F, Z - 3, X + 15, F + 6, Z + 3, CURTAIN, true);
        WoolStand.build(site, s, ID, X + 21, F, Z, Direction.WEST);
    }

    private void entrance() {
        int gx = X - 27;
        s.box(X - 44, FLOOR, Z - 3, gx, FLOOR, Z + 3, (bx, y, bz, seed, depth) -> (Math.abs(bz - Z) == 3 ? Blocks.MUD_BRICKS : Blocks.OAK_PLANKS).defaultBlockState());
        s.clear(X - 44, F, Z - 3, gx - 1, F + 7, Z + 3);
        s.box(gx, F, Z - 4, X - 16, F + 5, Z + 4, BEAM);
        s.box(gx + 1, FLOOR, Z - 3, X - 15, FLOOR, Z + 3, Blocks.RED_CONCRETE);
        s.clear(gx + 2, F, Z - 3, X - 22, F + 4, Z + 3);
        s.clear(X - 21, F, Z - 2, X - 14, F + 3, Z + 2);
        Halls.gate(site, s, "gate_" + ID, gx, F, Z, Direction.WEST, true);
        s.clear(gx + 1, F, Z - 2, gx + 2, F + 3, Z + 2);
        for (int side : new int[] {-1, 1}) s.set(X - 24, F + 4, Z + side * 2, s.look.light);
        // A painted tree over the way, and the first rope.
        List<BlockPos> tree = new ArrayList<>();
        for (int w = -2; w <= 2; w++) for (int h = 0; h < 4; h++) tree.add(new BlockPos(X - 20, F + h, Z + w));
        BlockState leaves = Blocks.LIME_CONCRETE.defaultBlockState();
        String[] picture = {"bbtbb", "blltb", "lllll", "blllb"};
        tree.forEach(p -> s.set(p.getX(), p.getY(), p.getZ(), switch (picture[p.getY() - F].charAt(p.getZ() - Z + 2)) {
            case 't' -> Blocks.BROWN_CONCRETE;
            case 'l' -> Blocks.LIME_CONCRETE;
            default -> Blocks.LIGHT_BLUE_CONCRETE;
        }));
        site.doors.put("play_tree", new Site.Door("play_tree", tree, leaves, true));
        BlockPos rope = new BlockPos(X - 23, F + 1, Z - 2);
        s.set(rope.getX(), rope.getY(), rope.getZ(), PullHandleBlock.of(DyeColor.LIME));
        s.box(rope.getX(), F + 2, rope.getZ(), rope.getX(), F + 4, rope.getZ(), Blocks.CHAIN);
        site.interacts.add(new Site.Interact("play_first", rope, (live, player) -> {
            if (live.facts().has(ID, "tree")) return;
            live.facts().mark(ID, "tree");
            live.openDoor("play_tree");
        }));
        // The curtain a fight closes.
        site.door("play_curtain", X - 17, F, Z - 2, X - 17, F + 3, Z + 2, CURTAIN, false);
        site.slots.add(ID);
        site.arrival("gate_" + ID, X - 34.5, F, Z + 0.5, 90);
        site.arrival("in_" + ID, X - 23.5, F, Z + 0.5, -90);
        site.buildings.put(ID, new Site.Building(ID, List.of(box(X - 26, FLOOR - 13, Z - 28, X + 28, EAVES + 22, Z + 28)), box(X - 31, F, Z - 2, gx - 1, F + 2, Z + 2)));
        site.labels.put("gate_" + ID, new Vec3(gx - 1.2, F + 6, Z + 0.5));
        for (int side : new int[] {-1, 1}) {
            Props.lampPost(s, X - 33, F, Z + side * 5, 4);
            Props.flowerBed(s, X - 40, F, Z + side * 5 - 1, X - 36, Z + side * 5 + 1, Blocks.PINK_TULIP, Blocks.WHITE_TULIP);
        }
    }

    // ---- What happens ---------------------------------------------------------------------------------

    private static final String KEY = "playhouse_stage";
    /** The fact that the hecklers are quiet. */
    static final String SHUT = "hecklers";

    public static Stage on(LiveSite live) {
        return (Stage) live.memory().get(KEY);
    }

    private void rules() {
        AABB trigger = box(X - 9, F, Z - 9, X + 9, F + 3, Z + 9);
        List<String> locks = List.of("play_curtain");
        site.fights.add(new Site.Fight("play_one", trigger, locks, List.of(), spawns(), 10, 2, false, null, live -> live.run.say(Component.translatable("killclaude.playhouse.fall"))).without(Tag.FLYING)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER)));
        site.fights.add(new Site.Fight("play_two", trigger, locks, List.of(), spawns(), 12, 2, false, null, live -> {
            on(live).act(2);
            live.memory().put("playhouse_bow", live.level.getGameTime() + 160);
        }).without(Tag.FLYING).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.HEAVY)));
        site.fightWhen.put("play_two", live -> live.facts().has(ID, SHUT));
        site.supply("play_one", X - 8, U, Z + 8, Direction.NORTH);
        site.supply("play_two", X + 1, F, Z - 16, Direction.SOUTH);

        site.arrival("boss_" + ID, X - 15.5, F, Z + 0.5, -90);
        site.fights.add(new Site.Fight("play_three", box(X - 7, F, Z - 7, X + 7, F + 3, Z + 7), locks, List.of("play_box"), spawns(), 0, 1, true, null,
                live -> live.run.say(Component.translatable("killclaude.boss.prompter.free"))));
        // Time to take a breath after the second act.
        site.fightWhen.put("play_three", live -> live.isCleared("play_two") && live.level.getGameTime() >= (long) live.memory().getOrDefault("playhouse_bow", 0L));
        Vec3 stands = Vec3.atBottomCenterOf(Stage.cell(X, F, Z, 1, Stage.TRAP, 0));
        site.bosses.put("play_three", new Site.Boss(EnemyEntities.PROMPTER.id(), stands, (live, boss) -> {
            on(live).act(2);
            ((PrompterEntity) boss).setArena(new PrompterEntity.Arena() {
                @Override
                public Vec3 middle() {
                    return on(live).trap(-1);
                }

                @Override
                public Vec3 trap(int side) {
                    return on(live).trap(side);
                }

                @Override
                public boolean covered(int side) {
                    return on(live).isDown(side);
                }

                @Override
                public void blow(int side) {
                    on(live).blow(side);
                }
            });
        }, (live, round) -> live.run.say(Component.translatable("killclaude.boss.prompter.round" + round)), player -> {}));

        site.hints(ID)
                .step("tree", live -> !live.facts().has(ID, "tree"))
                .step("act_one", live -> !live.isCleared("play_one"))
                .step("hecklers", live -> !live.facts().has(ID, SHUT), Playhouse::watch)
                .step("act_two", live -> !live.isCleared("play_two"))
                .step("boss", live -> !live.isCleared("play_three"))
                .step("wool", live -> true);
        site.onSetup.add(live -> {
            boolean quiet = live.facts().has(ID, SHUT);
            if (live.facts().has(ID, "tree")) live.openDoor("play_tree");
            if (quiet) live.openDoor("play_up");
            Stage stage = new Stage(live, X, F, Z, quiet);
            live.memory().put(KEY, stage);
            stage.act(live.isCleared("play_two") ? 2 : quiet ? 1 : 0);
        });
        site.camera("play_far", X - 62, F + 30, Z + 34, X, F + 10, Z).camera("play_door", X - 48, F + 5, Z + 9, X - 20, F + 8, Z).camera("play_foyer", X - 24.5, F + 2, Z + 1, X - 18, F + 1.6, Z - 1)
                .camera("play_stage", X - 15, F + 3, Z + 6, X + 4, F + 2, Z - 2).camera("play_house", X - 20, F + 8, Z - 10, X + 4, F + 3, Z + 4).camera("play_up", X - 13, F + 2, Z + 2, X, F + 12, Z)
                .camera("play_under", X - 11, U + 4, Z + 4, X, U + 2, Z - 1).camera("play_stairs", X + 7, U + 2, Z + 10, X + 3, U + 3, Z + 18).camera("play_top", X - 13, F + 4, Z + 13, X - 2, F, Z + 17)
                .camera("play_box", X + 6, F + 3, Z + 2, X + 20, F + 2, Z).camera("play_wool", X + 16, F + 3, Z + 2, X + 21, F + 1, Z);
    }

    private static final String[] DYE_NAMES = {"red", "orange", "yellow", "lime", "light_blue"};

    /** The colour of the window to watch now. */
    private static Object[] watch(LiveSite live) {
        int window = on(live) == null ? -1 : on(live).hecklers.watch();
        return new Object[] {Component.translatable("color.minecraft." + DYE_NAMES[window < 0 ? 2 : window])};
    }

    /** On the front benches, all round but the way in, the stairs and the box. */
    private static List<Site.Spawn> spawns() {
        List<Site.Spawn> out = new ArrayList<>();
        for (int degrees : new int[] {-135, -105, -75, -45, 35, 60, 140}) {
            double a = Math.toRadians(degrees);
            out.add(ground((int) Math.floor(CX + Math.cos(a) * 18), F + 1, (int) Math.floor(CZ + Math.sin(a) * 18)));
        }
        return out;
    }
}
