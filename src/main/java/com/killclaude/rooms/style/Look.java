package com.killclaude.rooms.style;

import com.killclaude.rooms.building.BuildingBlocks.Trim;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What one branch is made of (STORY §5e): its materials, its posts, and what fills the bays of its walls. The rooms and
 * machines in {@link Halls} read everything from here, so a branch changes its clothes without its rooms knowing.
 * {@link #LAB} is the plain lab the main areas still use. The branches' own are in {@link Looks}.
 */
public class Look {
    public static final Look LAB = new Look();

    // Walls, from the floor up.
    public Mix base = Onb.BASE, body = Onb.WALL, frieze = Onb.PANEL, course = Onb.PANEL;
    /** Under the floor of a room with a drop, and what comes through the walls deep in a branch. */
    public Mix rock = Onb.ROCK, pier = Onb.STEEL;
    public Mix floor = Onb.FLOOR, border = Onb.FLOOR;
    /** The edge of anything you can fall off: one bright line, the same all through a branch. */
    public Mix rim = Onb.METAL, under = Onb.PANEL, fill = Onb.STEEL;
    /** Moving platforms. */
    public Mix deck = Onb.DECK, deckRim = Mix.of(Blocks.GRAY_CONCRETE);
    public Mix ceiling = Onb.ROOF, roof = Onb.ROOF, dark = Onb.PANEL, cover = Onb.WALL;
    public BlockState light = Onb.LIGHT, beam = Blocks.GRAY_CONCRETE.defaultBlockState(), foot = Blocks.QUARTZ_BRICKS.defaultBlockState(), shaft = Blocks.QUARTZ_PILLAR.defaultBlockState(),
            head = Blocks.QUARTZ_BRICKS.defaultBlockState(), jamb = Blocks.GRAY_CONCRETE.defaultBlockState(), frame = Blocks.QUARTZ_BRICKS.defaultBlockState(),
            stand = Blocks.QUARTZ_PILLAR.defaultBlockState(), glass = Blocks.GLASS.defaultBlockState(), hanging = Blocks.LANTERN.defaultBlockState();
    public Block step = Blocks.SMOOTH_QUARTZ_STAIRS, slab = Blocks.SMOOTH_QUARTZ_SLAB;
    /** Runs round the top of a wall, upside down. */
    public @Nullable Block stair = Blocks.SMOOTH_QUARTZ_STAIRS;
    /** The world's own band with a pattern: in place of {@link #course} along the walls, and round every door. */
    public @Nullable Trim trim;
    /** Whether posts spread out under a flat ceiling. */
    public boolean heads = true;
    /** Blocks from one row of windows to the next in a tall room. */
    public int storey = 11;

    /** Every seventh block of a shaft is a lamp. */
    public BlockState post(int bay, int v, int down) {
        return v % 7 == 4 && down > 1 ? light : shaft;
    }

    public BlockState ceiling(int x, int y, int z, int fromMidX, int fromMidZ, long seed, float depth) {
        return ceiling.at(x, y, z, seed, depth);
    }

    /**
     * What is in the middle of a bay, or null for plain wall. Air in the face makes a recess.
     *
     * @param h height above the storey's floor line, 0 to {@link #storey} - 1
     */
    protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
        return null;
    }

    public BlockState wall(Space.Cell c) {
        if (c.v() < 0) return below(c);
        int h = c.v() % storey, floor = c.v() / storey;
        // The room must be tall enough for the whole of this storey.
        boolean fits = floor == 0 ? c.v() + c.up() >= 6 : c.up() + h >= 8;
        BlockState in = c.corner() || !fits ? null : bay(c, h, floor);
        if (in != null) return in;
        // Deep in a branch the rock comes up from the floor, as one mass with a green edge.
        double line = c.depth() < 0.25 ? -9 : (c.depth() - 0.25) * 7 + Space.wave(c.seed() + 3, c.x(), 0, c.z(), 7) * (3 + c.depth() * 5);
        if (c.v() < line) return c.v() > line - 1.2 ? Blocks.MOSS_BLOCK.defaultBlockState() : rock.at(c.x(), c.y(), c.z(), c.seed(), c.depth());
        if (trim != null && (c.v() == 2 || h == 0 && c.v() > 2)) return trim.along(c.in().getClockWise().getAxis());
        Mix mix = c.v() < 2 ? base : c.v() == 2 || h == 0 ? course : c.up() < 2 ? frieze : body;
        return mix.at(c.x(), c.y(), c.z(), c.seed(), c.depth());
    }

    /** The sides of a drop: tall blind arches between the piers, going down into rock. */
    protected BlockState below(Space.Cell c) {
        double t = Math.abs(c.t());
        if (c.v() >= -2) return (c.v() == -1 ? course : base).at(c.x(), c.y(), c.z(), c.seed(), c.depth());
        boolean arch = !c.corner() && t < c.half() - 1 && c.v() <= -4 - (int) (t * t / 3);
        if (arch && c.layer() == 0) return Sculpt.AIR;
        // The backs of the arches carry a light low down, so the drop has a bottom.
        if (arch && c.layer() == 1 && t < 0.6 && Math.floorMod(c.v(), 10) == 1) return light;
        return (c.v() > -4 - 2 * Space.wave(c.seed(), c.x(), 0, c.z(), 5) ? base : rock).at(c.x(), c.y(), c.z(), c.seed(), c.depth());
    }

    // ---- Shapes bays are made from ----------------------------------------------------------------

    /** Inside an opening {@code half} wide to each side with a round top, from row {@code low} to {@code high}. */
    protected static boolean arched(double t, int h, int low, int high, double half) {
        double a = Math.abs(t), over = h - (high - half);
        return h >= low && h <= high && a <= half + 0.01 && (over <= 0 || Math.hypot(a, over) <= half + 0.45);
    }

    protected static boolean circle(double t, int h, double middle, double r) {
        return Math.hypot(t, h - middle) <= r;
    }

    protected static BlockState axis(Block log, Direction.Axis axis) {
        return log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    protected static BlockState ledge(Block slab) {
        return Sculpt.slab(slab, true);
    }

    protected static double roll(Space.Cell c, int salt) {
        return Mix.unit(Mix.hash(c.seed() + salt * 7919L, c.x(), c.y(), c.z()));
    }

    /** One roll for a whole bay. */
    protected static double rollBay(Space.Cell c, int floor, int salt) {
        return Mix.unit(Mix.hash(c.seed() + salt * 104729L, c.bay(), floor, c.in().ordinal()));
    }
}
