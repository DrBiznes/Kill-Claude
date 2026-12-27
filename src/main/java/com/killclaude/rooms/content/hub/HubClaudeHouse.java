package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.sound.Jukebox;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Claude's house (docs/HUB.md §2): a small house that was added to for years. A long room with a table and a hearth, a
 * kitchen to the south, a round tower full of books at the back, and a bed under the roof that is made too neatly.
 *
 * <p>In the wrong version one course of the chimney is gray and somebody turned a chair to the wall.
 */
public final class HubClaudeHouse {
    private static final Plot PLOT = Homestead.plot("claude_house");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int X0 = CX - 11, X1 = CX + 9, Z0 = CZ - 6, Z1 = CZ + 4, EAVE = F + 8, LOFT = F + 6;
    private static final int TX = CX - 8, TZ = CZ - 8;

    /** Where the jukebox goes: one wide, two high, its front to the south, with free floor before it. Feet, level coordinates. */
    public static final BlockPos JUKEBOX = new BlockPos(CX + 6, F + 1, Z0 + 1);

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubClaudeHouse(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubClaudeHouse(site, before).make();
    }

    private void make() {
        Lodge.house(s, F, List.of(
                Lodge.wing(X0, Z0, X1, Z1, EAVE, true),
                new Lodge.Wing(CX - 1, Z1 - 1, CX + 7, CZ + 11, F + 6, false, false, -5),
                new Lodge.Wing(X1, CZ - 4, X1 + 3, CZ + 2, F + 5, true, true, -5)), Lodge.FILL, Lodge.BOARDS, Lodge.SPRUCE);
        Lodge.doorway(s, X1, F, CZ - 1, Direction.EAST, 1, 3);
        tower();
        loft();
        room();
        kitchen();
        outside();
        Lodge.path(s, X1 + 4, CZ - 0.5, CX + 16, CZ + 0.5, F, 1.9);
        Lodge.lawn(s, PLOT);
        site.labels.put("baker", Site.mid(CX + 3, F + 1, CZ + 7));
        site.labels.put("librarian", Site.mid(TX, F + 1, TZ + 1));
        site.labels.put("gardener", Site.mid(CX + 10, F + 1, CZ + 8));
        site.camera("house_out", CX + 25, F + 11, CZ + 19, CX - 2, F + 6, CZ).camera("house_back", CX - 25, F + 16, CZ - 20, CX - 2, F + 6, CZ).camera("house_in", X1 - 2, F + 3.6, CZ + 1, CX - 8, F + 2.6, CZ - 3)
                .camera("house_hearth", CX - 5, F + 3, CZ + 2, CX + 6, F + 2.4, CZ - 6).camera("house_kitchen", CX + 3.5, F + 3.2, CZ + 1, CX + 3, F + 2, CZ + 10).camera("house_books", TX + 3, F + 3, TZ + 3, TX - 3, F + 4, TZ - 2)
                .camera("house_loft", CX - 6, LOFT + 3, CZ, CX - 11, LOFT + 1, CZ - 3);
    }

    /** Older than the rest, or it looks it. Books all the way up. */
    private void tower() {
        double cx = TX + 0.5, cz = TZ + 0.5;
        int top = F + 17;
        s.fill(Sdf.cylinder(cx, cz, 4.7, F - 2, top), (x, y, z, seed, depth) -> y < F + 9 ? Lodge.FOOT.at(x, y, z, seed, depth) : Lodge.BRICK.at(x, y, z, seed, depth));
        s.carve(Sdf.cylinder(cx, cz, 3.7, F + 1, top));
        s.fill(Sdf.cylinder(cx, cz, 3.7, F, F), Lodge.BOARDS);
        for (int x = TX - 4; x <= TX + 4; x++) {
            for (int z = TZ - 4; z <= TZ + 4; z++) {
                double d = Math.hypot(x - TX, z - TZ);
                if (d > 3.7 || d < 2.7 || x > TX && z > TZ) continue;
                for (int y = F + 1; y <= F + 12; y++) if (y != F + 7) s.set(x, y, z, Blocks.BOOKSHELF);
                s.set(x, F + 7, z, slab(Blocks.SPRUCE_SLAB, true));
            }
        }
        // Tall slits high up, and a ring under the hat.
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.39;
            int x = (int) Math.floor(cx + Math.cos(a) * 4.2), z = (int) Math.floor(cz + Math.sin(a) * 4.2);
            for (int y = F + 13; y <= F + 15; y++) s.set(x, y, z, Blocks.GLASS);
        }
        s.fill(Sdf.cylinder(cx, cz, 5.4, top, top).cut(Sdf.cylinder(cx, cz, 3.7, top, top)), Mix.of(Blocks.SPRUCE_PLANKS));
        s.fill(Sdf.cone(cx, cz, 6.1, 0.5, top + 1, top + 10), Mix.uniform(Blocks.WAXED_CUT_COPPER, 7, Blocks.WAXED_EXPOSED_CUT_COPPER, 1));
        s.carve(Sdf.cone(cx, cz, 4.4, 0.2, top + 1, top + 7));
        s.box(TX, top + 11, TZ, TX, top + 12, TZ, Blocks.WAXED_COPPER_BLOCK);
        s.set(TX, top + 13, TZ, Blocks.LIGHTNING_ROD);
        s.box(TX - 3, top, TZ, TX + 3, top, TZ, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        Lodge.hang(s, TX, top - 1, TZ, 7);
        // Into the long room, across the corner.
        s.clear(TX + 1, F + 1, TZ + 2, TX + 4, F + 3, TZ + 4);
        s.box(TX + 1, F, TZ + 2, TX + 4, F, TZ + 4, Blocks.SPRUCE_PLANKS);
        s.set(TX - 1, F + 1, TZ - 1, facing(Blocks.LECTERN, Direction.SOUTH));
        s.set(TX + 2, F + 1, TZ - 1, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
    }

    /** Under the roof, over the west end. The stairs are the best he ever built, and he says so. */
    private void loft() {
        for (int x = X0 + 1; x <= CX - 5; x++) {
            for (int z = Z0 + 1; z < Z1; z++) {
                if (Math.hypot(x - TX, z - TZ) < 4.7) continue;
                s.set(x, LOFT, z, Blocks.SPRUCE_PLANKS);
                if (x == CX - 5 && z < Z1 - 2) s.set(x, LOFT + 1, z, Blocks.SPRUCE_FENCE);
            }
        }
        for (int z = Z0 + 3; z < Z1; z++) s.set(CX - 5, LOFT, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        for (int i = 0; i < 6; i++) {
            for (int z = Z1 - 2; z < Z1; z++) {
                int x = CX - i, y = F + 1 + i;
                s.set(x, y, z, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
                if (i > 0) s.set(x, y - 1, z, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, true));
                s.clear(x, y + 1, z, x, y + 2, z);
            }
        }
        s.sign(CX + 1, F + 1, Z1 - 1, Direction.EAST, "killclaude.hub.sign.stairs", 4);
        BlockState bed = facing(Blocks.ORANGE_BED, Direction.WEST);
        s.set(X0 + 1, LOFT + 1, CZ, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        s.set(X0 + 2, LOFT + 1, CZ, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        s.set(X0 + 1, LOFT + 1, CZ + 1, Blocks.BARREL);
        s.set(X0 + 1, LOFT + 2, CZ + 1, Blocks.LANTERN);
        s.set(X0 + 1, LOFT + 1, CZ - 1, facing(Blocks.CHEST, Direction.EAST));
        s.box(X0 + 3, LOFT + 1, CZ - 1, X0 + 4, LOFT + 1, CZ + 1, Blocks.ORANGE_CARPET);
        // A round window at the head of the bed.
        for (int z = CZ - 2; z <= CZ; z++) for (int y = LOFT + 3; y <= LOFT + 4; y++) s.set(X0, y, z, Blocks.GLASS_PANE);
    }

    private void room() {
        // The hearth takes the middle of the north wall, its chimney stands outside.
        int hx = CX + 1;
        s.box(hx - 2, F, Z0 - 1, hx + 2, F + 6, Z0, Blocks.BRICKS);
        s.box(hx - 1, F + 7, Z0 - 1, hx + 1, F + 17, Z0, Blocks.BRICKS);
        s.box(hx - 2, F + 7, Z0 - 1, hx + 2, F + 7, Z0 - 1, stairs(Blocks.BRICK_STAIRS, Direction.SOUTH, false));
        s.box(hx - 1, F + 16, Z0 - 1, hx + 1, F + 16, Z0, before ? Blocks.GRAY_CONCRETE : Blocks.STONE_BRICKS);
        s.set(hx, F + 18, Z0, Blocks.CAMPFIRE);
        s.clear(hx - 1, F + 1, Z0, hx + 1, F + 2, Z0);
        s.box(hx - 1, F + 1, Z0, hx + 1, F + 1, Z0, Blocks.CAMPFIRE);
        s.box(hx - 2, F + 4, Z0 + 1, hx + 2, F + 4, Z0 + 1, slab(Blocks.SPRUCE_SLAB, true));
        s.set(hx - 2, F + 5, Z0 + 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2).setValue(BlockStateProperties.LIT, true));
        s.set(hx, F + 5, Z0 + 1, Blocks.POTTED_ORANGE_TULIP);
        s.set(hx + 2, F + 5, Z0 + 1, Blocks.DECORATED_POT);
        s.box(hx - 1, F, Z0 + 1, hx + 1, F, Z0 + 1, Blocks.BRICKS);
        for (int side : new int[] {-1, 1}) s.set(hx + side * 3, F + 1, Z0 + 2, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, false));
        s.box(hx - 1, F + 1, Z0 + 2, hx + 1, F + 1, Z0 + 3, Blocks.ORANGE_CARPET);
        // The table: laid for eight, seven chairs.
        for (int x = CX - 2; x <= CX + 4; x++) s.set(x, F + 1, CZ, slab(Blocks.SPRUCE_SLAB, true));
        for (int i = 0; i < 7; i++) {
            boolean north = i % 2 == 0;
            Direction back = north ? Direction.NORTH : Direction.SOUTH;
            s.set(CX - 2 + i, F + 1, CZ + (north ? -1 : 1), stairs(Blocks.SPRUCE_STAIRS, before && i == 4 ? back.getOpposite() : back, false));
        }
        s.set(CX - 1, F + 2, CZ, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        s.set(CX + 1, F + 2, CZ, Blocks.CAKE);
        s.set(CX + 3, F + 2, CZ, Blocks.POTTED_FERN);
        // Under the loft: shelves and the desk he plans on.
        s.box(X0 + 1, F + 1, CZ - 2, X0 + 1, F + 3, CZ + 1, Blocks.BOOKSHELF);
        s.set(X0 + 1, F + 1, CZ + 2, Blocks.CARTOGRAPHY_TABLE);
        s.set(X0 + 1, F + 1, CZ + 3, Blocks.CRAFTING_TABLE);
        for (int x : new int[] {CX - 8, CX + 5}) Lodge.hang(s, x, x < CX - 5 ? LOFT - 1 : EAVE + 2, CZ + (x < CX ? 1 : 0), x < CX ? 0 : 2);
        for (int x = CX + 5; x <= CX + 5; x++) for (int z = Z0 + 1; z < Z1; z++) s.set(x, EAVE + 3, z, s.v.isAir(x, EAVE + 3, z) ? Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z) : s.v.at(x, EAVE + 3, z));
        s.clear(JUKEBOX.getX(), JUKEBOX.getY(), JUKEBOX.getZ(), JUKEBOX.getX(), JUKEBOX.getY() + 1, JUKEBOX.getZ() + 2);
        Jukebox.build(JUKEBOX, Direction.SOUTH, (at, state) -> s.set(at.getX(), at.getY(), at.getZ(), state));
        site.labels.put("jukebox", Site.mid(JUKEBOX.getX(), JUKEBOX.getY(), JUKEBOX.getZ() + 1));
    }

    private void kitchen() {
        int z = CZ + 10;
        BlockState[] counter = {Blocks.BARREL.defaultBlockState(), facing(Blocks.SMOKER, Direction.NORTH), Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3),
                facing(Blocks.FURNACE, Direction.NORTH), slab(Blocks.SMOOTH_STONE_SLAB, true), slab(Blocks.SMOOTH_STONE_SLAB, true), Blocks.COMPOSTER.defaultBlockState()};
        for (int i = 0; i < counter.length; i++) s.set(CX + i, F + 1, z, counter[i]);
        s.set(CX + 5, F + 2, z, Blocks.CAKE);
        s.set(CX, F + 2, z, Blocks.POTTED_RED_MUSHROOM);
        for (int k = CZ + 6; k <= CZ + 8; k++) s.set(CX, F + 1, k, k == CZ + 7 ? facing(Blocks.CHEST, Direction.EAST) : Blocks.BARREL.defaultBlockState());
        for (int k = CZ + 6; k <= CZ + 8; k++) s.set(CX + 6, F + 1, k, Blocks.HAY_BLOCK);
        Lodge.hang(s, CX + 3, F + 9, CZ + 6, 1);
    }

    private void outside() {
        Lodge.bench(s, X1 + 2, F + 1, CZ - 6, Direction.EAST);
        s.sign(X1 + 5, F + 1, CZ - 3, Direction.EAST, "killclaude.hub." + (before ? "before" : "after") + ".sign.house", 4);
        s.set(X1 + 5, F + 1, CZ + 2, Blocks.SPRUCE_FENCE);
        s.set(X1 + 5, F + 2, CZ + 2, facing(Blocks.BARREL, Direction.EAST));
        // Firewood under the kitchen's west wall, washing on the line behind it.
        for (int x = CX - 6; x <= CX - 3; x++) for (int y = 0; y < 3 - (x == CX - 6 ? 1 : 0); y++) s.set(x, F + 1 + y, Z1 + 3, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        for (int x : new int[] {CX - 9, CX - 3}) s.box(x, F + 1, CZ + 10, x, F + 3, CZ + 10, Blocks.SPRUCE_FENCE);
        for (int i = 0; i < 5; i++) {
            s.set(CX - 8 + i, F + 3, CZ + 10, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            if (i % 2 == 0) s.set(CX - 8 + i, F + 2, CZ + 10, facing(i == 2 ? Blocks.ORANGE_WALL_BANNER : Blocks.WHITE_WALL_BANNER, Direction.SOUTH));
        }
        for (int k = 0; k < 3; k++) s.set(CX + 9 + k, F + 1, CZ - 9 - k % 2, k == 1 ? Blocks.BEE_NEST : Blocks.FLOWERING_AZALEA);
    }
}
