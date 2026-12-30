package com.killclaude.rooms.content.cold_storage.hidden.snow_globe;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Look;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The room round The Snow Globe (docs/layers/cold_storage/README.md §4a): a curio shop in the harbor town, at night, and you are as big as
 * a toy in it. The globe stands on the shop's table. Everything here is to look at; the branch is inside the globe.
 */
final class CurioShop {
    private CurioShop() {}

    /** From the middle to a wall, and from the table to the ceiling. */
    static final int HALF = 46, TALL = 58;
    private static final int WAINSCOT = 13, LOW_SHELF = 19, HIGH_SHELF = 38, DEEP = 11;

    /** The two round rooms at its ends: a house in the town, white boards over dark wood. */
    static final Look TOWN = new Look() {
        {
            trim = BuildingBlocks.COLD_STORAGE;
            base = course = frieze = border = dark = cover = Mix.of(Blocks.SPRUCE_PLANKS);
            body = Mix.of(BuildingBlocks.CLAPBOARD_WHITE.get());
            floor = Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 1);
            ceiling = roof = Mix.of(BuildingBlocks.PANEL_SLATE.get());
            pier = under = fill = Mix.of(Blocks.SPRUCE_PLANKS);
            rock = Mix.of(Blocks.STONE_BRICKS);
            rim = deckRim = Mix.of(BuildingBlocks.CLAPBOARD_RED.get());
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = foot = head = stand = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            frame = BuildingBlocks.TRIM_COLD_STORAGE_CORNER.get().defaultBlockState();
            step = stair = Blocks.SPRUCE_STAIRS;
            slab = Blocks.SPRUCE_SLAB;
        }
    };

    static void build(Sculpt s) {
        room(s);
        window(s);
        shelves(s);
        onTheTable(s);
        lamps(s);
    }

    private static void room(Sculpt s) {
        int h = HALF;
        for (int x = -h; x <= h; x++) for (int z = -h; z <= h; z++) {
            // The table's boards run toward the globe, eight wide.
            int board = Math.floorMod(z + 4, 8);
            Block top = board == 0 ? Blocks.DARK_OAK_PLANKS : Math.floorDiv(z + 4, 8) % 2 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS;
            s.set(x, 0, z, top);
            s.set(x, -1, z, Blocks.SPRUCE_PLANKS);
            boolean beam = Math.floorMod(x, 14) <= 1;
            s.set(x, TALL, z, Blocks.DARK_OAK_PLANKS);
            if (beam) s.box(x, TALL - 3, z, x, TALL - 1, z, Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        for (int along = -h; along <= h; along++) for (int y = 1; y < TALL; y++) for (Direction side : Direction.Plane.HORIZONTAL) {
            boolean ew = side.getAxis() == Direction.Axis.X;
            int x = ew ? side.getStepX() * h : along, z = ew ? along : side.getStepZ() * h;
            BlockState block;
            // Wood panels as tall as a house, the town's trim, and striped paper over it.
            if (y <= WAINSCOT) block = (Math.floorMod(along, 11) == 0 || y <= 2 || y == WAINSCOT ? Blocks.STRIPPED_DARK_OAK_WOOD : BuildingBlocks.PANEL_SLATE.get()).defaultBlockState();
            else if (y <= WAINSCOT + 2 || y >= TALL - 5) block = BuildingBlocks.COLD_STORAGE.along(ew ? Direction.Axis.Z : Direction.Axis.X);
            else block = (Math.floorMod(along, 12) < 6 ? BuildingBlocks.CLAPBOARD_OCHRE : BuildingBlocks.CLAPBOARD_WHITE).get().defaultBlockState();
            s.set(x, y, z, block);
        }
    }

    /** The shop's window is the whole east wall: the harbor town outside, in the snow. */
    private static void window(Sculpt s) {
        int x = HALF, half = 30, low = WAINSCOT + 3, high = TALL - 9;
        for (int z = -half - 2; z <= half + 2; z++) for (int y = low - 2; y <= high + 2; y++) {
            boolean in = Math.abs(z) <= half && y >= low && y <= high;
            boolean bar = Math.floorMod(z, 15) == 0 || (y - low) % 14 == 13;
            s.set(x, y, z, !in || bar ? Blocks.STRIPPED_SPRUCE_WOOD : BuildingBlocks.CLEAR_GLASS.get());
            for (int out = 1; out <= 12; out++) {
                boolean shell = !in || out == 12;
                if (!shell) s.set(x + out, y, z, Sculpt.AIR);
                else s.set(x + out, y, z, s.roll(x + out, y, z, 5) < 0.012 && y > high - 14 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.BLUE_TERRACOTTA);
            }
        }
        // Snow on the sill, and a row of houses beyond it with their lamps lit.
        for (int z = -half; z <= half; z++) for (int out = 1; out <= 11; out++) {
            int up = (int) (2.5 + 2 * Math.sin(z / 5.0) + out / 3.0 - (out == 1 ? 1.5 : 0));
            s.box(x + out, low, z, x + out, low + Math.max(0, up), z, Blocks.SNOW_BLOCK);
        }
        Block[] walls = {BuildingBlocks.CLAPBOARD_RED.get(), BuildingBlocks.CLAPBOARD_WHITE.get(), BuildingBlocks.CLAPBOARD_SLATE.get(), BuildingBlocks.CLAPBOARD_OCHRE.get(), BuildingBlocks.CLAPBOARD_GRAY.get()};
        for (int i = 0; i < 5; i++) {
            int z = -24 + i * 12, tall = 11 + (i * 7) % 5, foot = low + 3;
            s.box(x + 7, foot, z - 4, x + 10, foot + tall, z + 4, walls[i]);
            for (int step = 0; step <= 5; step++) s.box(x + 6, foot + tall + step, z - 5 + step, x + 10, foot + tall + step, z + 5 - step, BuildingBlocks.SHINGLES_SNOWY.block().get());
            for (int side : new int[] {-2, 2}) for (int up = 4; up < tall - 1; up += 5) s.box(x + 7, foot + up, z + side, x + 7, foot + up + 1, z + side, Blocks.OCHRE_FROGLIGHT);
        }
    }

    /** Two boards along the north and the south wall, with the rest of the stock on them. */
    private static void shelves(Sculpt s) {
        for (int side : new int[] {-1, 1}) for (int y : new int[] {LOW_SHELF, HIGH_SHELF}) {
            int back = side * (HALF - 1), front = side * (HALF - DEEP);
            s.box(-HALF + 1, y, Math.min(back, front), HALF - 1, y + 1, Math.max(back, front), Blocks.STRIPPED_DARK_OAK_WOOD);
            s.box(-HALF + 1, y, front, HALF - 1, y + 1, front, BuildingBlocks.PANEL_BRASS.get());
            for (int x = -35; x <= 35; x += 35) for (int k = 1; k < DEEP - 1; k++) s.box(x - 1, y - DEEP + 1 + k, side * (HALF - k), x + 1, y - 1, side * (HALF - k), Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        int n = -(HALF - 6), p = HALF - 6, low = LOW_SHELF + 2, high = HIGH_SHELF + 2;
        globe(s, -24, low, n, 7, 0);
        books(s, -14, low, n, 5, 1);
        globe(s, 20, low, n, 6, 1);
        books(s, 28, low, n, 6, 3);
        books(s, -40, high, n, 7, 0);
        globe(s, -8, high, n, 7, 2);
        candle(s, 6, high, n, 8);
        books(s, 16, high, n, 5, 2);
        globe(s, 38, high, n, 5, 0);
        books(s, -40, low, p, 5, 2);
        candle(s, -20, low, p, 9);
        globe(s, -6, low, p, 7, 2);
        books(s, 6, low, p, 7, 0);
        globe(s, 36, low, p, 6, 1);
        globe(s, -32, high, p, 7, 1);
        books(s, -20, high, p, 6, 1);
        globe(s, 12, high, p, 6, 0);
        candle(s, 24, high, p, 7);
        books(s, 30, high, p, 5, 3);
    }

    /** A smaller globe of the same kind: 0 a tree, 1 a house, 2 a lighthouse. */
    private static void globe(Sculpt s, int x, int y, int z, int r, int inside) {
        double cx = x + 0.5, cz = z + 0.5, cy = y + 2 + r * 0.8;
        int half = Math.min(r, DEEP - 6);
        r = half;
        s.fill(Sdf.cylinder(cx, cz, r - 0.3, y, y + 1), Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD));
        s.fill(Sdf.cylinder(cx, cz, r - 0.6, y + 2, y + 2), Mix.of(BuildingBlocks.PANEL_BRASS.get()));
        cy = y + 2 + r * 0.8;
        s.fill(Sdf.sphere(cx, cy, cz, r).and(Sdf.box(x - r - 1, y + 3, z - r - 1, x + r + 1, y + 3 * r, z + r + 1)), Mix.of(BuildingBlocks.CLEAR_GLASS.get()));
        s.fill(Sdf.sphere(cx, cy, cz, r - 1.2).and(Sdf.box(x - r - 1, y + 3, z - r - 1, x + r + 1, y + 3 * r, z + r + 1)), Mix.of(Blocks.AIR));
        s.fill(Sdf.cylinder(cx, cz, r - 1.4, y + 3, y + 3), Mix.of(Blocks.SNOW_BLOCK));
        switch (inside) {
            case 0 -> {
                s.box(x, y + 4, z, x, y + 7, z, Blocks.SPRUCE_LOG);
                for (int up = 0; up < 3; up++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) == (up == 1 ? 2 : 1)) s.set(x + dx, y + 5 + up, z + dz, (up == 1 ? Blocks.SPRUCE_WOOD : Blocks.STRIPPED_WARPED_HYPHAE));
                }
                s.set(x, y + 8, z, Blocks.OCHRE_FROGLIGHT);
            }
            case 1 -> {
                s.box(x - 1, y + 4, z - 1, x + 1, y + 5, z + 1, BuildingBlocks.CLAPBOARD_RED.get());
                for (int side : new int[] {-1, 1}) s.set(x, y + 5, z + side, Blocks.OCHRE_FROGLIGHT);
                s.box(x - 1, y + 6, z - 1, x + 1, y + 6, z + 1, Blocks.SNOW_BLOCK);
                s.set(x, y + 7, z, Blocks.SNOW_BLOCK);
            }
            default -> {
                for (int up = 4; up <= 7; up++) s.set(x, y + up, z, up % 2 == 0 ? BuildingBlocks.CLAPBOARD_RED.get() : BuildingBlocks.CLAPBOARD_WHITE.get());
                s.set(x, y + 8, z, Blocks.OCHRE_FROGLIGHT);
            }
        }
    }

    private static final Block[] COVERS = {Blocks.RED_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.BLACK_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA};

    /** A row of books that stand, with bands of brass on their backs. */
    private static void books(Sculpt s, int x, int y, int z, int many, int first) {
        int front = z < 0 ? z + 4 : z - 4, back = z < 0 ? z - 4 : z + 4;
        for (int i = 0; i < many; i++) {
            int bx = x + i * 2, tall = 10 + (int) (s.roll(bx, y, z, 8) * 5);
            Block cover = COVERS[(first + i * 5) % COVERS.length];
            s.box(bx, y, Math.min(front, back), bx + 1, y + tall, Math.max(front, back), cover);
            for (int band : new int[] {2, tall - 2}) s.box(bx, y + band, front, bx + 1, y + band, front, BuildingBlocks.PANEL_BRASS.get());
        }
    }

    private static void candle(Sculpt s, int x, int y, int z, int tall) {
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 3.4, y, y), Mix.of(BuildingBlocks.PANEL_BRASS.get()));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.6, y + 1, y + tall), Mix.of(Blocks.CALCITE));
        s.set(x, y + tall + 1, z, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(x, y + tall + 2, z, x, y + tall + 3, z, Blocks.OCHRE_FROGLIGHT);
    }

    /** Beside the way to the globe: what the keeper was busy with. It walls nothing off. */
    private static void onTheTable(Sculpt s) {
        // Two books on top of each other, and one that leans.
        s.box(-42, 1, 16, -26, 3, 27, COVERS[1]);
        s.box(-41, 2, 15, -27, 2, 15, Blocks.CALCITE);
        s.box(-40, 4, 17, -27, 6, 27, COVERS[0]);
        s.box(-39, 5, 16, -28, 5, 16, Blocks.CALCITE);
        candle(s, -38, 1, -20, 10);
        candle(s, 34, 1, -30, 8);
        candle(s, 34, 1, 30, 12);
        // A pencil.
        for (int k = 0; k < 24; k++) {
            Block part = k < 2 ? Blocks.PINK_TERRACOTTA : k < 4 ? BuildingBlocks.PANEL_BRASS.get() : k < 20 ? Blocks.YELLOW_TERRACOTTA : k < 23 ? Blocks.STRIPPED_OAK_WOOD : Blocks.BLACK_CONCRETE;
            int fat = k < 20 ? 2 : k < 22 ? 1 : 0;
            s.box(-14 + k, 1, 36, -14 + k, 1 + fat, 36 + fat, part);
        }
        // Buttons.
        int[][] buttons = {{-30, -34, 4}, {-20, -30, 3}, {26, 36, 4}};
        for (int[] b : buttons) for (int dx = -b[2]; dx <= b[2]; dx++) for (int dz = -b[2]; dz <= b[2]; dz++) {
            boolean hole = Math.abs(dx) == 1 && Math.abs(dz) == 1;
            if (Math.hypot(dx, dz) <= b[2] + 0.3 && !hole) s.set(b[0] + dx, 1, b[1] + dz, b[2] == 3 ? Blocks.RED_TERRACOTTA : Blocks.CYAN_TERRACOTTA);
        }
        // The price: a tag on the table by the door.
        s.box(-34, 1, -9, -33, 9, -9, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int x = -39; x <= -28; x++) for (int y = 6; y <= 13; y++) if (x > -39 || y > 6 && y < 13) s.set(x, y, -8, Blocks.CALCITE);
    }

    /** Three big shades that hang from the ceiling, and light on the table where no lamp reaches. */
    private static void lamps(Sculpt s) {
        for (int[] at : new int[][] {{-31, 0}, {31, -20}, {31, 20}}) {
            int y = 34;
            for (int down = 0; down < 6; down++) {
                double r = 2.6 + down * 0.9;
                s.fill(Sdf.cylinder(at[0] + 0.5, at[1] + 0.5, r, y + 5 - down, y + 5 - down), Mix.of(BuildingBlocks.PANEL_VERDIGRIS.get()));
                if (down > 0) s.fill(Sdf.cylinder(at[0] + 0.5, at[1] + 0.5, r - 1.2, y + 5 - down, y + 5 - down), Mix.of(down == 5 ? Blocks.OCHRE_FROGLIGHT : Blocks.WHITE_CONCRETE));
            }
            s.box(at[0], y + 6, at[1], at[0], TALL - 1, at[1], Blocks.CHAIN);
        }
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13);
        for (int x = -40; x <= 40; x += 8) for (int z = -40; z <= 40; z += 8) for (int y : new int[] {4, 30, 50}) {
            if (Math.hypot(x, z) > 27 && s.v.isAir(x, y, z)) s.set(x, y, z, light);
        }
        for (int z = -24; z <= 24; z += 8) s.set(HALF + 5, 28, z, light);
        // The big one's own spruces and snow stay with the globe.
        Frost.spruce(s, -14, 10, 9, 7);
        Frost.spruce(s, 16, 10, -8, 6);
    }
}
