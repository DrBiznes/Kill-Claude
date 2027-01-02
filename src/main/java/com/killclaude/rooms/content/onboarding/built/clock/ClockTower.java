package com.killclaude.rooms.content.onboarding.built.clock;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.GrandfatherEntity;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Clock Tower (docs/layers/onboarding/CLOCK_TOWER.md), "being on time": the second building for the tower spot of The Terraces. Five round
 * floors, each a clock that lies on its back, and a stair in the wall from one to the next. A bell with three lamps over it sends the
 * hands three hours on: a puzzle on the first floor, and in the end what the boss doesn't expect. The three fights between have no bells,
 * only long hands that tick round.
 */
public final class ClockTower {
    public static final String ID = "clock_tower";
    public static final Wings.Wing WING = new Wings.Wing(ID, null, EnemyEntities.GRANDFATHER.id(), Blocks.RED_WOOL, 0xC94A3D,
            "A clock tower to climb. Each floor is a clock lying on its back. First a puzzle: ring a bell and the two hands leap as many hours as it has lamps, until every bell is out. Then three fights, the middle one the biggest, where hands as long as the room tick round once a second and hit everybody, who jump over them. Boss, in the great clock at the top: The Grandfather, who hops over the hand when it is on time and is only caught by one that a bell makes come early.");

    /** From one floor's feet to the next, and how high a room is. */
    static final int STOREY = 12, HIGH = 8, TOP_HIGH = 17;
    /** The room, the wall round it, the stair, and the outer wall. */
    private static final double ROOM = 9.6, INNER = 10.6, STAIR = 14, OUTER = 15.4;
    /** The boss's room is the inside of the great clock: how far it reaches, and half the width of the case round it, which juts out over the tower. */
    private static final double TOP = 16;
    private static final int HEAD = 19;
    /** Where the way into each floor is, in degrees from the east, with the clock. The way out is across from it. */
    private static final int[] IN = {180, 270, 0, 90, 180};

    private static final Look WORKS = new Look() {
        {
            trim = BuildingBlocks.TERRACES;
            base = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            body = Mix.of(Blocks.BRICKS);
            course = frieze = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            floor = Mix.of(Blocks.SMOOTH_QUARTZ);
            border = Mix.of(Blocks.DARK_OAK_PLANKS);
            dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            ceiling = Mix.of(Blocks.DARK_OAK_PLANKS);
            roof = Mix.of(Blocks.WAXED_OXIDIZED_CUT_COPPER);
            cover = Mix.of(Blocks.BARREL);
            pier = under = fill = Mix.of(Blocks.BRICKS);
            rock = Mix.of(Blocks.STONE_BRICKS);
            rim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            deck = Mix.of(Blocks.DARK_OAK_PLANKS);
            deckRim = Mix.of(BuildingBlocks.HAZARD_STRIPE.get());
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = frame = stand = BuildingBlocks.PANEL_BRASS.get().defaultBlockState();
            step = stair = Blocks.BRICK_STAIRS;
            slab = Blocks.BRICK_SLAB;
        }
    };

    private final Site site;
    private final Sculpt s;
    private final int x, z, floor, f;
    private final Dial.Plan hall, works, strike, gallery, top;

    private ClockTower(Site site, Sculpt s, int x, int z, int floor) {
        this.site = site;
        this.s = s;
        this.x = x;
        this.z = z;
        this.floor = floor;
        this.f = floor + 1;
        hall = new Dial.Plan("clock_hall", x, feet(0), z, 8.6, 7.8, 3, 2, 2, 1, 1, 2);
        works = new Dial.Plan("clock_works", x, feet(1), z, 0, 9.3);
        strike = new Dial.Plan("clock_strike", x, feet(2), z, 0, 9.3);
        gallery = new Dial.Plan("clock_gallery", x, feet(3), z, 0, 9.3);
        top = new Dial.Plan("clock_top", x, feet(4), z, 14.8, 14, 2, 4, 3, 5);
    }

    private int feet(int storey) {
        return f + STOREY * storey;
    }

    /** Takes 16 blocks round (x, z), 20 round the top of it and 28 to the east there, and 88 up. The door faces west. */
    public static void build(Site site, Sculpt s, int x, int z, int floor) {
        Look before = s.look;
        float depth = s.depth;
        s.look = WORKS;
        s.depth = 0;
        ClockTower tower = new ClockTower(site, s, x, z, floor);
        tower.shell();
        for (int i = 0; i < IN.length; i++) tower.room(i);
        for (int i = 0; i + 1 < IN.length; i++) tower.stair(i);
        tower.hatch();
        tower.clockwork();
        tower.entrance();
        tower.balcony();
        tower.rules();
        s.look = before;
        s.depth = depth;
    }

    // ---- Outside --------------------------------------------------------------------------------------

    private void shell() {
        double cx = x + 0.5, cz = z + 0.5;
        int stage = feet(4) - 2, eaves = feet(4) + TOP_HIGH + 2;
        s.carve(Sdf.cylinder(cx, cz, 17, f, eaves + 16));
        s.fill(Sdf.cylinder(cx, cz, OUTER, floor - 3, eaves), (bx, y, bz, seed, depth) -> {
            int h = y - f;
            if (h < 3) return Blocks.STONE_BRICKS.defaultBlockState();
            if (Math.floorMod(h, STOREY) == STOREY - 1) return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            return (s.roll(bx, y, bz, 5) < 0.16 ? Blocks.GRANITE : Blocks.BRICKS).defaultBlockState();
        });
        // Cream pillars up the outside, clear of the door.
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(15 + i * 30);
            int px = (int) Math.floor(cx + Math.cos(a) * 15.6), pz = (int) Math.floor(cz + Math.sin(a) * 15.6);
            s.box(px, f, pz, px, stage - 1, pz, (bx, y, bz, seed, depth) -> (y - f < 3 ? Blocks.POLISHED_ANDESITE : Math.floorMod(y - f, STOREY) == STOREY - 1 ? Blocks.WAXED_COPPER_BLOCK : Blocks.CUT_SANDSTONE).defaultBlockState());
        }
        // A square case round the top floor, wider than the tower, with a dial on every side. The boss's room is cut out of it.
        s.fill(Sdf.box(x - HEAD, stage, z - HEAD, x + HEAD, eaves, z + HEAD), (bx, y, bz, seed, depth) -> {
            boolean corner = Math.abs(bx - x) >= HEAD - 1 && Math.abs(bz - z) >= HEAD - 1;
            return (y == stage || y == eaves ? Blocks.WAXED_CUT_COPPER : corner ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.WHITE_TERRACOTTA).defaultBlockState();
        });
        // Brackets under it, so that it doesn't hang in the air.
        for (int i = 0; i < 4; i++) {
            int y = stage - 1 - i;
            s.fill(Sdf.cylinder(cx, cz, HEAD - 0.5 - i, y, y).cut(Sdf.cylinder(cx, cz, OUTER, y, y)), (bx, by, bz, seed, depth) -> Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState());
        }
        int mid = feet(4) + 10;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction side = d.getClockWise();
            for (int w = -7; w <= 7; w++) for (int h = -7; h <= 7; h++) {
                double r = Math.hypot(w, h);
                if (r > 7.2) continue;
                boolean hour = r > 4.8 && r < 6 && (w == 0 || h == 0);
                // Glass, so that from inside it is the back of a lit clock.
                Block face = r > 6.1 ? Blocks.WAXED_COPPER_BLOCK : hour ? Blocks.DARK_OAK_PLANKS : Blocks.WHITE_STAINED_GLASS;
                // Five to twelve, on all four.
                if (w == 0 && h >= 0 && h <= 4 || w == -1 && h == 1 || w == -2 && h >= 2 && h <= 3 || r < 1) face = Blocks.DARK_OAK_PLANKS;
                s.set(x + d.getStepX() * HEAD + side.getStepX() * w, mid + h, z + d.getStepZ() * HEAD + side.getStepZ() * w, face);
                if (r > 6.1) continue;
                for (int out = (int) Math.sqrt(TOP * TOP - w * w) - 1; out < HEAD; out++) s.set(x + d.getStepX() * out + side.getStepX() * w, mid + h, z + d.getStepZ() * out + side.getStepZ() * w, Sculpt.AIR);
            }
        }
        // The roof: steep, green, and a lantern on it.
        for (int i = 0; i <= 14; i++) {
            int half = HEAD + 1 - (int) Math.round(i * 1.3), y = eaves + 1 + i;
            s.box(x - half, y, z - half, x + half, y, z + half, i == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.WAXED_OXIDIZED_CUT_COPPER);
        }
        s.box(x - 1, eaves + 16, z - 1, x + 1, eaves + 17, z + 1, Blocks.WAXED_COPPER_BLOCK);
        s.set(x, eaves + 18, z, Blocks.OCHRE_FROGLIGHT);
        s.set(x, eaves + 19, z, Blocks.LIGHTNING_ROD);
        site.mapInsides.add(box(x - 15, f, z - 15, x + 15, stage - 1, z + 15));
        site.mapInsides.add(box(x - HEAD + 1, stage, z - HEAD + 1, x + HEAD - 1, eaves, z + HEAD - 1));
    }

    // ---- Floors and stairs ----------------------------------------------------------------------------

    /** A round room whose floor is a dial, open on two sides. */
    private void room(int storey) {
        int feet = feet(storey), high = storey == 4 ? TOP_HIGH : HIGH;
        double cx = x + 0.5, cz = z + 0.5, room = storey == 4 ? TOP : ROOM, k = room / ROOM;
        s.carve(Sdf.cylinder(cx, cz, room, feet, feet + high - 1));
        // Every floor has walls of its own, so that you know how far up you are.
        Block[] wall = {Blocks.BRICKS, BuildingBlocks.PANEL_VERDIGRIS.get(), BuildingBlocks.PANEL_SAND.get(), Blocks.DARK_OAK_PLANKS, BuildingBlocks.PANEL_LIGHT.get()}, trim = {Blocks.STONE_BRICKS, BuildingBlocks.PANEL_BRASS.get(), Blocks.CUT_SANDSTONE, Blocks.STRIPPED_DARK_OAK_WOOD, BuildingBlocks.PANEL_BRASS.get()};
        s.paint(Sdf.cylinder(cx, cz, room + 1, feet, feet + high - 1).cut(Sdf.cylinder(cx, cz, room, feet, feet + high - 1)), (bx, y, bz, seed, depth) -> y - feet == 2 ? BuildingBlocks.TERRACES.along(Math.abs(bx - x) > Math.abs(bz - z) ? Direction.Axis.Z : Direction.Axis.X) : (y - feet < 2 || y == feet + high - 1 ? trim : wall)[storey].defaultBlockState());
        s.fill(Sdf.cylinder(cx, cz, room, feet - 1, feet - 1), (bx, y, bz, seed, depth) -> {
            double r = Math.hypot(bx - x, bz - z), a = (Math.toDegrees(Math.atan2(bz - z, bx - x)) + 360) % 30, off = Math.min(a, 30 - a) * Math.PI / 180 * r;
            if (r > room - 0.9) return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            if (r > 5.6 * k && off < 0.6 * k) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
            if (r > 4.7 * k && r < 5.6 * k || r < 1.5 * k) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
            return BuildingBlocks.PANEL_LIGHT.get().defaultBlockState();
        });
        s.fill(Sdf.cylinder(cx, cz, room, feet + high, feet + high), (bx, y, bz, seed, depth) -> {
            double r = Math.hypot(bx - x, bz - z);
            return Math.floorMod(bx - x, 4) == 0 && Math.floorMod(bz - z, 4) == 0 && r > 3 ? s.look.light : Math.floorMod(bx - x, 4) == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
        });
        // Lamps between the bells, low enough to light the floor.
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(15 + i * 30);
            s.set((int) Math.floor(cx + Math.cos(a) * (room + 0.5)), feet + 5, (int) Math.floor(cz + Math.sin(a) * (room + 0.5)), s.look.light);
            // The great room is too wide to be lit from its walls alone.
            if (storey == 4) for (double far : new double[] {room - 1.5, room / 2}) s.set((int) Math.floor(cx + Math.cos(a) * far), feet - 1, (int) Math.floor(cz + Math.sin(a) * far), s.look.light);
        }
        // Dark oak columns up the great room, clear of its four windows and its bells.
        if (storey == 4) for (int i = 0; i < 12; i++) {
            if (i % 3 == 0) continue;
            double a = Math.toRadians(i * 30);
            int px = (int) Math.floor(cx + Math.cos(a) * (room - 0.4)), pz = (int) Math.floor(cz + Math.sin(a) * (room - 0.4));
            s.box(px, feet, pz, px, feet + high - 1, pz, Blocks.STRIPPED_DARK_OAK_WOOD);
            for (int h : new int[] {0, 11, high - 1}) s.set(px, feet + h, pz, h == 11 ? s.look.light : BuildingBlocks.PANEL_BRASS.get().defaultBlockState());
        }
        // The top floor is come into from below, through its own floor ({@link #hatch}).
        if (storey < 4) doorway(storey, IN[storey], false);
        doorway(storey, IN[storey] + 180, true);
    }

    /** Through the wall between a floor and the stair, with a landing outside it. */
    private void doorway(int storey, int degrees, boolean out) {
        int feet = feet(storey), dx = (int) Math.round(Math.cos(Math.toRadians(degrees))), dz = (int) Math.round(Math.sin(Math.toRadians(degrees)));
        // The ground floor's way in goes right through, and so does the top floor's way out.
        boolean through = storey == 0 && !out || storey == 4 && out;
        int wall = storey == 4 ? (int) TOP : 10;
        for (int r = wall - 1; r <= wall + (through ? 6 : 3); r++) for (int w = -2; w <= 2; w++) {
            int bx = x + dx * r + dz * w, bz = z + dz * r + dx * w;
            boolean jamb = Math.abs(w) == 2;
            if (jamb && r > wall) continue;
            s.set(bx, feet - 1, bz, Blocks.DARK_OAK_PLANKS);
            for (int h = 0; h < 5; h++) {
                if (jamb || h > 3) {
                    if (r == wall || through && !jamb) s.set(bx, feet + h, bz, h == 3 && jamb ? s.look.light : BuildingBlocks.PANEL_BRASS.get().defaultBlockState());
                } else {
                    s.set(bx, feet + h, bz, Sculpt.AIR);
                }
            }
        }
        if (through && !out) return;
        String id = "clock_" + (out ? "out_" : "in_") + storey;
        site.door(id, x + dx * wall - Math.abs(dz), feet, z + dz * wall - Math.abs(dx), x + dx * wall + Math.abs(dz), feet + 3, z + dz * wall + Math.abs(dx), Blocks.WAXED_COPPER_GRATE.defaultBlockState(), out);
    }

    /** Three quarters round, up to the next floor. */
    private void stair(int storey) {
        double landing = 0.15, from = Math.toRadians(IN[storey] + 180) + landing, sweep = Math.toRadians(270) - 2 * landing, mid = (INNER + STAIR) / 2;
        int y0 = feet(storey) - 1;
        double run = sweep * mid / STOREY;
        s.spiral(x + 0.5, z + 0.5, INNER, STAIR, y0, y0 + STOREY, from, true, run, Mix.of(Blocks.BRICKS), Mix.of(Blocks.DARK_OAK_PLANKS));
        // A window and a lamp every eighth of the way round.
        for (int i = 1; i < 6; i++) {
            double a = from + sweep * i / 6;
            int y = y0 + (int) Math.floor(STOREY * i / 6.0) + 2;
            // None into the floor of the great room, which the last stair comes up into.
            if (storey < 3 || y + 1 < feet(4) - 1) for (double r = STAIR - 0.6; r < 16; r += 0.5) for (int h = 0; h < 2; h++) {
                int bx = (int) Math.floor(x + 0.5 + Math.cos(a) * r), bz = (int) Math.floor(z + 0.5 + Math.sin(a) * r);
                if (s.v.isAir(bx, y + h, bz)) continue;
                s.set(bx, y + h, bz, Blocks.YELLOW_STAINED_GLASS);
            }
            double b = a - sweep / 12;
            s.set((int) Math.floor(x + 0.5 + Math.cos(b) * (INNER - 0.4)), y0 + (int) Math.floor(STOREY * (i - 0.5) / 6.0) + 3, (int) Math.floor(z + 0.5 + Math.sin(b) * (INNER - 0.4)), s.look.light);
        }
    }

    /**
     * The last stair comes up through the floor of the boss's room. While he is fought the opening is shut, so that nobody falls down it and
     * the whole floor is the dial.
     */
    private void hatch() {
        int y = feet(4) - 1, r = (int) STAIR + 1;
        List<BlockPos> cells = new ArrayList<>();
        for (int bx = x - r; bx <= x + r; bx++) for (int bz = z - r; bz <= z + r; bz++) {
            double far = Math.hypot(bx - x, bz - z);
            if (far >= INNER - 0.5 && far <= STAIR + 0.5 && s.v.isAir(bx, y, bz)) cells.add(new BlockPos(bx, y, bz));
        }
        site.doors.put("clock_hatch", new Site.Door("clock_hatch", cells, Blocks.WAXED_CUT_COPPER.defaultBlockState(), false));
    }

    /** Wheels on the walls and ceilings, that nobody can stand on. */
    private void clockwork() {
        for (int storey : new int[] {1, 3, 4}) {
            int y = feet(storey) + (storey == 4 ? TOP_HIGH : HIGH) - 1;
            for (int[] c : storey == 4 ? new int[][] {{-6, -4, 7}, {6, 3, 5}, {5, -8, 3}, {-4, 9, 4}} : new int[][] {{-4, -3, 4}, {3, 2, 3}, {3, -5, 2}}) {
                for (int dx = -c[2] - 1; dx <= c[2] + 1; dx++) for (int dz = -c[2] - 1; dz <= c[2] + 1; dz++) {
                    double r = Math.hypot(dx, dz), a = Math.atan2(dz, dx) * (c[2] * 2) / Math.PI;
                    boolean tooth = r > c[2] + 0.4 && r < c[2] + 1.4 && Math.floorMod((int) Math.round(a), 2) == 0, ring = r <= c[2] + 0.4 && r > c[2] - 1, spoke = r <= c[2] && (dx == 0 || dz == 0);
                    if (tooth || ring || spoke) s.set(x + c[0] + dx, y, z + c[1] + dz, ring || r < 1 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_CUT_COPPER);
                }
            }
        }
    }

    private void entrance() {
        int gx = x - 15;
        s.box(x - 25, floor, z - 3, x - 16, floor, z + 3, (bx, y, bz, seed, depth) -> (Math.abs(bz - z) == 3 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
        s.clear(x - 25, f, z - 3, x - 17, f + 6, z + 3);
        Halls.gate(site, s, "gate_" + ID, gx, f, z, Direction.WEST, true);
        s.clear(gx + 1, f, z - 2, x - 11, f + 4, z + 2);
        site.slots.add(ID);
        site.arrival("gate_" + ID, x - 19.5, f, z + 0.5, 90);
        site.arrival("in_" + ID, x - 7.5, f, z + 0.5, -90);
        site.buildings.put(ID, new Site.Building(ID, List.of(box(x - 14, f - 1, z - 16, x + 24, feet(4) - 4, z + 16), box(x - 16, f + 7, z - 16, x - 14, feet(4) - 4, z + 16),
                box(x - HEAD - 1, feet(4) - 3, z - HEAD - 1, x + 28, feet(4) + 40, z + HEAD + 1)), box(x - 19, f, z - 2, gx - 1, f + 2, z + 2)));
        site.labels.put("gate_" + ID, new Vec3(gx - 0.8, f + 6, z + 0.5));
    }

    /** Where the wool stands, and a line down. Shutters keep out whoever climbs up the outside, and open on the whole layer once the boss is free. */
    private void balcony() {
        int feet = feet(4);
        s.box(x + 19, feet - 1, z - 5, x + 27, feet - 1, z + 5, (bx, y, bz, seed, depth) -> (bx == x + 27 || Math.abs(bz - z) == 5 ? Blocks.WAXED_CUT_COPPER : Blocks.DARK_OAK_PLANKS).defaultBlockState());
        s.clear(x + 21, feet, z - 5, x + 27, feet + 6, z + 5);
        for (int i = 0; i < 5; i++) s.box(x + 20, feet - 2 - i, z - 4, x + 26 - i, feet - 2 - i, z + 4, Blocks.STRIPPED_DARK_OAK_WOOD);
        for (int bx = x + 21; bx <= x + 27; bx++) for (int bz = z - 5; bz <= z + 5; bz++) if (bx == x + 27 || Math.abs(bz - z) == 5) s.set(bx, feet, bz, Blocks.DARK_OAK_FENCE);
        for (int bx : new int[] {x + 21, x + 27}) for (int side : new int[] {-5, 5}) s.box(bx, feet, z + side, bx, feet + 4, z + side, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(x + 21, feet + 5, z - 6, x + 24, feet + 5, z + 6, Blocks.WAXED_OXIDIZED_CUT_COPPER);
        s.set(x + 24, feet + 5, z, s.look.light);
        WoolStand.build(site, s, ID, x + 24, feet, z - 2, Direction.SOUTH);
        BlockPos post = new BlockPos(x + 25, feet, z + 4);
        int ex = x + 25, ez = z + 36, ey = s.top(ex, ez, f + 14, f - 14) + 1;
        com.killclaude.rooms.zip.ZipLine.build(site, s, post, new BlockPos(ex, ey, ez + 1), Blocks.STRIPPED_DARK_OAK_WOOD);
        // All three sides are one door. Last, because the line goes through it.
        List<BlockPos> shutters = new ArrayList<>();
        for (int h = 1; h <= 4; h++) {
            for (int bx = x + 22; bx <= x + 26; bx++) for (int side : new int[] {-5, 5}) shutters.add(new BlockPos(bx, feet + h, z + side));
            for (int bz = z - 4; bz <= z + 4; bz++) shutters.add(new BlockPos(x + 27, feet + h, bz));
        }
        BlockState shut = Blocks.WAXED_OXIDIZED_COPPER_GRATE.defaultBlockState();
        shutters.forEach(p -> s.set(p.getX(), p.getY(), p.getZ(), shut));
        site.doors.put("clock_shutters", new Site.Door("clock_shutters", shutters, shut, true));
        site.route(post.getX() - 1, feet, post.getZ(), ex, ey, ez);
    }

    // ---- What happens ---------------------------------------------------------------------------------

    private void rules() {
        for (Dial.Plan plan : List.of(hall, works, strike, gallery, top)) {
            plan.build(s);
            for (int i = 0; i < plan.numbers().length; i++) {
                int bell = i;
                site.interacts.add(new Site.Interact(plan.id() + "_" + i, plan.bell(i), (live, player) -> dial(live, plan.id()).ring(bell, player)));
            }
        }
        site.hints(ID)
                .step("hall", live -> !live.facts().has(ID, hall.id()))
                .step("works", live -> !live.isCleared("clock_works"))
                .step("strike", live -> !live.isCleared("clock_strike"))
                .step("gallery", live -> !live.isCleared("clock_gallery"))
                .step("boss", live -> !live.isCleared("clock_top"))
                .step("wool", live -> true);
        site.fights.add(fight("clock_works", 1, 8, 2).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED)));
        // The big one: two hands and three waves.
        site.fights.add(fight("clock_strike", 2, 14, 3).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.HEAVY), Asks.one(Tag.GROUND, Tag.SHOOTER)));
        site.fights.add(fight("clock_gallery", 3, 10, 2).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.HEAVY)));
        site.supply("clock_strike", x + 5, feet(2), z + 6, Direction.NORTH);
        site.supply("clock_gallery", x - 5, feet(3), z + 6, Direction.NORTH);

        int feet = feet(4);
        site.arrival("boss_" + ID, x - 9.5, feet, z + 0.5, -90);
        site.fights.add(new Site.Fight("clock_top", room(4, 11), List.of("clock_hatch"), List.of("clock_out_4", "clock_shutters"), spawns(4), 0, 1, true, null,
                live -> live.run.say(Component.translatable("killclaude.boss.grandfather.free"))));
        Vec3 stands = new Vec3(x + 9, feet, z + 0.5);
        site.bosses.put("clock_top", new Site.Boss(EnemyEntities.GRANDFATHER.id(), stands, (live, boss) -> {
            Vec3 centre = live.site.world(top.centre());
            ((GrandfatherEntity) boss).setArena(new GrandfatherEntity.Arena() {
                @Override
                public Vec3 centre() {
                    return centre;
                }

                @Override
                public double radius() {
                    return top.reach();
                }

                @Override
                public void begin(int round) {
                    dial(live, "clock_top").hands(round == 3 ? 2 : 1);
                }
            });
        }, (live, round) -> live.run.say(Component.translatable("killclaude.boss.grandfather.round" + round)), player -> {}));

        site.onSetup.add(this::live);
        for (int i = 0; i + 1 < IN.length; i++) site.camera("clock_" + i, x - 3.5, feet(i) + 5.5, z + 7.5, x + 3, feet(i), z - 3);
        site.camera("clock_4", x - 12, feet + 7, z + 8, x + 6, feet + 4, z - 5);
        site.camera("clock_far", x - 60, f + 40, z + 46, x, f + 30, z).camera("clock_door", x - 32, f + 6, z + 8, x - 8, f + 10, z).camera("clock_wool", x + 44, feet + 10, z + 14, x + 20, feet, z)
                .camera("clock_stair", x + 0.5 + Math.cos(0.6) * 12.3, feet(0) + 3.5, z + 0.5 + Math.sin(0.6) * 12.3, x + 0.5 + Math.cos(1.2) * 12.3, feet(0) + 5, z + 0.5 + Math.sin(1.2) * 12.3);
    }

    private AABB room(int storey, int half) {
        return box(x - half, feet(storey), z - half, x + half, feet(storey) + 4, z + half);
    }

    private List<Site.Spawn> spawns(int storey) {
        List<Site.Spawn> out = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(IN[storey] + 180 + (i - 2.5) * 32), far = storey == 4 ? 10 : 6.5;
            out.add(ground((int) Math.floor(x + 0.5 + Math.cos(a) * far), feet(storey), (int) Math.floor(z + 0.5 + Math.sin(a) * far)));
        }
        return out;
    }

    /** Not in the site yet: every {@code wave} makes a new one, so the caller adds the last. */
    private Site.Fight fight(String id, int storey, int budget, int waves) {
        // Flyers have no room under this ceiling.
        return new Site.Fight(id, room(storey, 6), List.of("clock_in_" + storey), List.of("clock_out_" + storey), spawns(storey), budget, waves, false, null, null).without(Tag.FLYING);
    }

    private static final String KEY = "clock_tower_dials";

    private void live(LiveSite live) {
        Map<String, Dial> dials = new HashMap<>();
        boolean done = live.facts().has(ID, hall.id());
        if (done) live.openDoor("clock_out_0");
        dials.put(hall.id(), Dial.puzzle(live, hall, done, () -> {
            live.facts().mark(ID, hall.id());
            live.openDoor("clock_out_0");
        }));
        dials.put(strike.id(), Dial.fight(live, strike, 2, () -> live.fighting(strike.id())));
        dials.put(works.id(), Dial.fight(live, works, 1, () -> live.fighting(works.id())));
        dials.put(gallery.id(), Dial.fight(live, gallery, 2, () -> live.fighting(gallery.id())));
        dials.put(top.id(), Dial.fight(live, top, 1, () -> live.fighting(top.id())));
        live.memory().put(KEY, dials);
    }

    @SuppressWarnings("unchecked")
    public static Dial dial(LiveSite live, String id) {
        return ((Map<String, Dial>) live.memory().get(KEY)).get(id);
    }
}
