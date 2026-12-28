package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.Vec3;

/**
 * The class hall (docs/HUB.md §2): a long hall under a copper roof with a fire in the middle and a lantern tower over it,
 * and four gabled bays: one for each class, and one to make a noise in. What a class is shows from outside already: the forge smokes, the
 * shooting stall has its awning, the library a round purple window, the music corner a copper ring.
 *
 * <p>In the wrong version one window of the front sits a block too high, and somebody evened out a corner of the floor.
 */
public final class HubClassHall {
    private static final Plot PLOT = Homestead.plot("class_hall");
    /** The block you walk on, and the hall's middle. */
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int X0 = CX - 13, X1 = CX + 13, Z0 = CZ - 7, Z1 = CZ + 7, EAVE = F + 7;
    /** Bays with a teacher, the first ones in {@link #BAY_X}. The last has nobody: it was the Chakram's, until that left the game. */
    static final int CLASSES = 3;
    /** Middle of each bay, the classes in the order of {@code StartingSet}: blade and revolver in the north, wand and music in the south. */
    private static final int[] BAY_X = {CX - 6, CX + 6, CX - 6, CX + 6};

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubClassHall(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubClassHall(site, before).make();
    }

    private static boolean north(int bay) {
        return bay < 2;
    }

    /** Where the teacher of a class stands, on the step in the bay. */
    public static Vec3 teacher(int bay) {
        return new Vec3(BAY_X[bay] + 0.5, F + 1.5, CZ + (north(bay) ? -9 : 9) + 0.5);
    }

    /** Facing the hall. */
    public static float teacherYaw(int bay) {
        return north(bay) ? 0 : 180;
    }

    private void make() {
        List<Lodge.Wing> wings = List.of(
                Lodge.wing(X0, Z0, X1, Z1, EAVE, true),
                new Lodge.Wing(BAY_X[0] - 4, CZ - 12, BAY_X[0] + 4, Z0 + 1, EAVE - 1, false, false, 7),
                new Lodge.Wing(BAY_X[1] - 4, CZ - 12, BAY_X[1] + 4, Z0 + 1, EAVE - 1, false, false, 7),
                new Lodge.Wing(BAY_X[2] - 4, Z1 - 1, BAY_X[2] + 4, CZ + 12, EAVE - 1, false, false, -7),
                new Lodge.Wing(BAY_X[3] - 4, Z1 - 1, BAY_X[3] + 4, CZ + 12, EAVE - 1, false, false, -7),
                new Lodge.Wing(X0 - 2, CZ - 3, X0, CZ + 3, F + 5, true, true, 5));
        Mix floor = (x, y, z, seed, depth) -> (Math.floorMod(x - CX, 5) == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS).defaultBlockState();
        Lodge.house(s, F, wings, Lodge.FILL, floor, Lodge.COPPER);
        tower();
        Lodge.doorway(s, X0, F, CZ, Direction.WEST, 2, 4);
        Lodge.doorway(s, X1, F, CZ, Direction.EAST, 1, 3);
        ends();
        hall();
        forge(BAY_X[0]);
        stall(BAY_X[1]);
        library(BAY_X[2]);
        music(BAY_X[3]);
        for (int bay = 0; bay < 4; bay++) front(bay);
        Lodge.path(s, X0 - 5, CZ + 0.5, X0 - 1, CZ + 0.5, F, 2.6);
        Lodge.path(s, X1 + 1, CZ + 0.5, PLOT.x() + PLOT.radius(), CZ + 0.5, F, 1.8);
        Lodge.lawn(s, PLOT);
        for (int z : new int[] {CZ - 5, CZ + 5}) {
            s.set(X0 - 2, F + 1, z, Blocks.COMPOSTER);
            Lodge.flower(s, X0 - 2, F + 2, z);
        }
        if (before) wrong();
        site.camera("class_out", CX - 32, F + 8, CZ + 20, CX - 2, F + 8, CZ).camera("class_back", CX + 26, F + 16, CZ - 28, CX, F + 7, CZ).camera("class_in", X0 + 2, F + 4, CZ + 0.5, CX + 8, F + 4, CZ + 0.5)
                .camera("class_north", CX, F + 4, CZ + 6, CX, F + 3, CZ - 10).camera("class_south", CX, F + 4, CZ - 6, CX, F + 3, CZ + 10).camera("class_roof", CX - 1, F + 3, CZ + 5, CX + 1, F + 14, CZ - 1);
    }

    /** A lantern over the ridge: glass on all four sides, so the fire below stands in daylight. */
    private void tower() {
        int y0 = EAVE + 6, y1 = EAVE + 13;
        s.clear(CX - 1, EAVE + 1, CZ - 1, CX + 1, y1, CZ + 1);
        for (int x = CX - 2; x <= CX + 2; x++) {
            for (int z = CZ - 2; z <= CZ + 2; z++) {
                boolean ex = Math.abs(x - CX) == 2, ez = Math.abs(z - CZ) == 2;
                if (!ex && !ez) continue;
                s.box(x, y0, z, x, y1, z, ex && ez ? Mix.of(Lodge.POST) : Mix.of(Blocks.GLASS_PANE));
                for (int y : new int[] {y0, y0 + 3, y1}) if (!(ex && ez)) s.set(x, y, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, ex ? Direction.Axis.Z : Direction.Axis.X));
            }
        }
        // A steep hat with a wide brim, and a rod for the weather.
        for (int i = 0; i <= 3; i++) {
            int r = 3 - i, y = y1 + 1 + i * 2 - (i > 0 ? 1 : 0);
            for (int x = CX - r; x <= CX + r; x++) {
                for (int z = CZ - r; z <= CZ + r; z++) {
                    int dx = x - CX, dz = z - CZ;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) < r) continue;
                    if (r == 0) {
                        s.box(x, y - 1, z, x, y, z, Blocks.WAXED_CUT_COPPER);
                        continue;
                    }
                    Direction in = Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
                    s.set(x, y, z, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, in, false));
                    if (i > 0) s.set(x, y - 1, z, Blocks.WAXED_CUT_COPPER);
                }
            }
        }
        int tip = y1 + 7;
        s.set(CX, tip, CZ, Blocks.WAXED_COPPER_BLOCK);
        s.set(CX, tip + 1, CZ, Blocks.LIGHTNING_ROD);
        // The lamp itself, on a long chain, over the fire and out of its smoke.
        s.set(CX, y1, CZ, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int d : new int[] {-1, 1}) s.set(CX + d, y1, CZ, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int d : new int[] {-1, 1}) Lodge.hang(s, CX + d, y1 - 1, CZ, 3);
    }

    /** The two ends of the hall: tall glass over the doors. */
    private void ends() {
        for (int x : new int[] {X0, X1}) {
            for (int z = CZ - 4; z <= CZ + 4; z++) {
                int high = EAVE + 6 - Math.abs(z - CZ);
                for (int y = EAVE + 1; y <= high; y++) {
                    boolean bar = z == CZ || y == EAVE + 3;
                    if (x == X0 && y < F + 10) continue;
                    s.set(x, y, z, bar ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState());
                }
            }
        }
        s.wallSign(X0 - 3, F + 3, CZ - 3, Direction.WEST, "killclaude.hub.hall.sign", 4);
        s.set(X0 - 1, F + 5, CZ, Lodge.HANGING);
    }

    private void hall() {
        // Beams from wall to wall, each with a pair of lanterns.
        for (int x : new int[] {CX - 9, CX, CX + 9}) {
            if (x != CX) for (int z = Z0 + 1; z < Z1; z++) s.set(x, EAVE, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            if (x != CX) for (int d : new int[] {-3, 3}) Lodge.hang(s, x, EAVE - 1, CZ + d, 1);
        }
        for (int x = X0 + 1; x < X1; x++) {
            if (Math.abs(x - CX) < 4) continue;
            for (int d = -1; d <= 1; d++) s.set(x, F + 1, CZ + d, d == 0 ? Blocks.ORANGE_CARPET : Blocks.BROWN_CARPET);
        }
        // The fire: a ring of stone you can sit on.
        for (int x = CX - 3; x <= CX + 3; x++) {
            for (int z = CZ - 3; z <= CZ + 3; z++) {
                double d = Math.hypot(x - CX, z - CZ);
                if (d > 3.3) continue;
                s.set(x, F, z, Lodge.BRICK);
                // One real fire: more, and the smoke hides the teachers.
                if (d < 0.5) s.set(x, F + 1, z, Blocks.CAMPFIRE);
                else if (d < 1.2) s.set(x, F + 1, z, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, x == CX ? Direction.Axis.Z : Direction.Axis.X));
                else if (d < 2.3) s.set(x, F + 1, z, slab(Blocks.STONE_BRICK_SLAB, false));
            }
        }
        // Tables along the way in, and what people left on them.
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * 4;
            for (int x = X0 + 2; x <= X0 + 3; x++) s.set(x, F + 1, z, slab(Blocks.SPRUCE_SLAB, true));
            s.set(X0 + 2, F + 2, z, side < 0 ? Blocks.POTTED_ORANGE_TULIP : Blocks.CAKE);
            s.set(X0 + 3, F + 2, z, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
            Lodge.clutter(s, X1 - 1, F + 1, CZ + side * 5, Direction.WEST);
            s.set(CX, F + 1, CZ + side * 6, facing(Blocks.LECTERN, side < 0 ? Direction.SOUTH : Direction.NORTH));
        }
    }

    /** What every bay has: its own floor, a step to stand on, a name over the way in. */
    private void front(int bay) {
        int x = BAY_X[bay], out = north(bay) ? -1 : 1;
        Block paving = new Block[] {Blocks.POLISHED_DEEPSLATE, Blocks.PACKED_MUD, Blocks.PURPLE_TERRACOTTA, Blocks.WAXED_CUT_COPPER}[bay];
        for (int px = x - 3; px <= x + 3; px++) for (int k = 7; k <= 11; k++) s.set(px, F, CZ + out * k, paving);
        for (int px = x - 1; px <= x + 1; px++) for (int k = 9; k <= 10; k++) s.set(px, F + 1, CZ + out * k, slab(Blocks.SMOOTH_STONE_SLAB, false));
        Direction in = out < 0 ? Direction.SOUTH : Direction.NORTH;
        // The hall's wall stops here: two posts with a lamp each, and the banner of the bay on the beam between them.
        for (int px : new int[] {x - 4, x + 4}) {
            s.box(px, F + 1, CZ + out * 7, px, EAVE, CZ + out * 7, Lodge.POST);
            s.set(px, F + 4, CZ + out * 6, facing(Blocks.SPRUCE_TRAPDOOR, in));
            s.set(px, F + 5, CZ + out * 6, Blocks.LANTERN);
        }
        String key = "killclaude.hub." + (before ? "before." : "after.") + "sign." + new String[] {"blade", "revolver", "wand", "music"}[bay];
        s.wallSign(x - 4, F + 2, CZ + out * 6, in, key, 4);
        Block banner = new Block[] {Blocks.RED_WALL_BANNER, Blocks.YELLOW_WALL_BANNER, Blocks.PURPLE_WALL_BANNER, Blocks.ORANGE_WALL_BANNER}[bay];
        s.set(x + 4, F + 3, CZ + out * 6, facing(banner, in));
    }

    /** Blade: a forge, with a chimney that smokes over the whole yard. */
    private void forge(int x) {
        int z = CZ - 12;
        s.box(x - 1, F, z - 1, x + 1, F + 6, z, Blocks.BRICKS);
        s.box(x - 1, F + 7, z - 1, x + 1, F + 15, z, (px, py, pz, seed, depth) -> (py > F + 13 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
        for (int px : new int[] {x - 2, x + 2}) s.box(px, F + 1, z, px, F + 4, z, Blocks.BRICKS);
        s.set(x, F + 16, z, Blocks.CAMPFIRE);
        s.set(x - 1, F + 16, z, Blocks.BRICK_WALL);
        s.set(x + 1, F + 16, z, Blocks.BRICK_WALL);
        s.box(x - 1, F + 1, z, x + 1, F + 2, z, Sculpt.AIR);
        for (int px = x - 1; px <= x + 1; px++) s.set(px, F + 1, z, px == x ? Blocks.LAVA_CAULDRON : Blocks.MAGMA_BLOCK);
        s.box(x - 1, F + 3, z + 1, x + 1, F + 3, z + 1, stairs(Blocks.BRICK_STAIRS, Direction.NORTH, true));
        s.set(x - 3, F + 1, z + 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(BlockStateProperties.LIT, true));
        s.set(x - 3, F + 1, z + 2, Blocks.SMITHING_TABLE);
        s.set(x - 3, F + 1, z + 4, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        s.set(x + 3, F + 1, z + 2, facing(Blocks.ANVIL, Direction.NORTH));
        s.set(x + 3, F + 1, z + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        s.set(x + 3, F + 1, z + 4, Blocks.IRON_BLOCK);
        for (int px : new int[] {x - 3, x + 3}) for (int k = 0; k < 2; k++) s.set(px, F + 6 - k, z + 3, Blocks.CHAIN);
    }

    /** Revolver: a stall at a fair. Straw to shoot into, bottles on a shelf. */
    private void stall(int x) {
        int z = CZ - 12;
        for (int px = x - 3; px <= x + 3; px++) {
            s.set(px, F + 1, z + 1, Blocks.HAY_BLOCK);
            s.set(px, F + 2, z + 1, Math.abs(px - x) == 2 ? Blocks.TARGET : Blocks.HAY_BLOCK);
            s.set(px, F + 3, z + 1, slab(Blocks.SPRUCE_SLAB, false));
            s.set(px, F + 4, z + 1, Sculpt.AIR);
            // The awning on the outside: red and white, whatever the weather.
            Block stripe = Math.floorMod(px - x, 2) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
            s.set(px, F + 7, z - 1, stripe);
            s.set(px, F + 6, z - 2, stripe);
        }
        int[] bottles = {-3, -1, 0, 2, 3};
        for (int i = 0; i < bottles.length; i++) {
            s.set(x + bottles[i], F + 4, z + 1, (i % 2 == 0 ? Blocks.GREEN_CANDLE : Blocks.BROWN_CANDLE).defaultBlockState().setValue(BlockStateProperties.CANDLES, 1 + i % 3));
        }
        for (int side : new int[] {-3, 3}) {
            s.set(x + side, F + 1, z + 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            s.set(x + side, F + 1, z + 4, facing(Blocks.BARREL, side < 0 ? Direction.EAST : Direction.WEST));
        }
        s.set(x - 3, F + 2, z + 3, Blocks.JACK_O_LANTERN);
        s.set(x + 3, F + 2, z + 3, Blocks.LANTERN);
    }

    /** Wand: books to the rafters round a purple window. */
    private void library(int x) {
        int z = CZ + 12;
        for (int px = x - 3; px <= x + 3; px++) {
            for (int y = F + 1; y <= F + 8; y++) {
                double d = Math.hypot(px - x, y - F - 6);
                if (d < 2.6) s.set(px, y, z, Math.floorMod(px + y, 3) == 0 ? Blocks.MAGENTA_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS);
                else if (d < 3.4) s.set(px, y, z, Blocks.STRIPPED_SPRUCE_WOOD);
                if (y <= F + 3) s.set(px, y, z - 1, y == F + 2 && Math.abs(px - x) == 1 ? facing(Blocks.CHISELED_BOOKSHELF, Direction.NORTH) : Blocks.BOOKSHELF.defaultBlockState());
            }
        }
        // The window needs the wall's post and sill out of its way.
        s.clear(x - 2, F + 3, z + 1, x + 2, F + 6, z + 1);
        for (int side : new int[] {-3, 3}) {
            for (int k = 2; k <= 4; k++) for (int y = F + 1; y <= F + (k == 4 ? 2 : 4); y++) s.set(x + side, y, z - k, Blocks.BOOKSHELF);
            s.set(x + side, F + 3, z - 4, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        }
        s.set(x - 2, F + 4, z - 1, Blocks.AMETHYST_CLUSTER);
        s.set(x, F + 4, z - 1, Blocks.AMETHYST_BLOCK);
        s.set(x + 2, F + 4, z - 1, Blocks.LARGE_AMETHYST_BUD);
        s.set(x - 2, F + 1, z - 5, Blocks.ENCHANTING_TABLE);
    }

    /** Music: three note blocks on the step, each with a sound of its own from what it stands on, a bell and some slime. */
    private void music(int x) {
        int z = CZ + 12;
        for (int px = x - 4; px <= x + 4; px++) {
            for (int y = F + 2; y <= F + 11; y++) {
                double d = Math.hypot(px - x, y - F - 7);
                if (d > 2.5 && d < 3.5) s.set(px, y, z + 1, Blocks.WAXED_COPPER_BLOCK);
                else if (d <= 2.5) {
                    s.set(px, y, z + 1, Sculpt.AIR);
                    s.set(px, y, z, d < 1 ? Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true) : Blocks.ORANGE_STAINED_GLASS.defaultBlockState());
                }
            }
        }
        for (int px : new int[] {x - 2, x, x + 2}) {
            s.set(px, F + 1, z - 1, Blocks.WAXED_COPPER_BLOCK);
            s.set(px, F + 2, z - 1, px == x ? facing(Blocks.BELL, Direction.NORTH) : Blocks.SLIME_BLOCK.defaultBlockState());
        }
        Block[] under = {Blocks.CLAY, Blocks.GOLD_BLOCK, Blocks.PACKED_ICE};
        NoteBlockInstrument[] sounds = {NoteBlockInstrument.FLUTE, NoteBlockInstrument.BELL, NoteBlockInstrument.CHIME};
        for (int i = 0; i < 3; i++) {
            s.set(x - 1 + i, F + 1, z - 2, under[i]);
            s.set(x - 1 + i, F + 2, z - 2, Blocks.NOTE_BLOCK.defaultBlockState().setValue(BlockStateProperties.NOTEBLOCK_INSTRUMENT, sounds[i]).setValue(BlockStateProperties.NOTE, 4 * i));
        }
        for (int side : new int[] {-3, 3}) {
            for (int k = 2; k <= 4; k += 2) {
                s.set(x + side, F + 1, z - k, Blocks.WAXED_CUT_COPPER);
                s.set(x + side, F + 2, z - k, Blocks.WAXED_COPPER_GRATE);
            }
        }
    }

    /** Small enough that you need a second look. */
    private void wrong() {
        // One front window a block higher than its twin.
        int z = CZ + 5;
        for (int d = -1; d <= 1; d++) {
            if (!s.v.at(X0, F + 3, z + d).is(Blocks.GLASS_PANE)) continue;
            s.set(X0, F + 3, z + d, Lodge.FILL);
            s.set(X0, F + 6, z + d, Blocks.GLASS_PANE);
        }
        for (int x = X1 - 3; x < X1; x++) for (int k = CZ + 2; k <= CZ + 3; k++) s.set(x, F, k, Blocks.GRAY_CONCRETE);
        s.set(CX + 9, EAVE - 2, CZ + 3, Blocks.SOUL_LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** For the checks: where you stand to talk to a teacher. */
    static BlockPos before(int bay) {
        return new BlockPos(BAY_X[bay], F + 1, CZ + (north(bay) ? -6 : 6));
    }
}
