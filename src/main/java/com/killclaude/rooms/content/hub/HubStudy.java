package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Claude's study (docs/HUB.md §10): a round room under his house, where the host decides whether a real model thinks for him. Stairs
 * lead down from the long room. This is the room only; what the things in it do is {@code world/hub/study}, and what floats over
 * them is drawn by each player's own game.
 *
 * <p>In the wrong version one of the copper ribs is gray.
 */
public final class HubStudy {
    private static final Plot HOUSE = Homestead.plot("claude_house");
    private static final int F = HOUSE.y(), STEPS = 11, TOP_X = HOUSE.x() - 4, Z = HOUSE.z() - 2;
    /** The floor you walk on, and the middle of the room. */
    private static final int R = F - STEPS, RX = TOP_X - STEPS - 8, RZ = Z;
    public static final int RADIUS = 8;

    /** The table everything floats over. Level coordinates, as everything here. */
    public static final BlockPos TABLE = new BlockPos(RX, R + 1, RZ);
    /** Feet, at the bottom of the stairs, looking at the table. */
    public static final Vec3 ARRIVE = Site.mid(RX + 6, R + 1, RZ);
    public static final float ARRIVE_YAW = 90;

    /** The consoles, from left to right as you come in, in the order you need them. */
    public enum Control {
        KEY(60), PROVIDER(100), MODEL(140), SWITCH(180), CAP_RUN(220), CAP_MONTH(260), BELL(300), BACK(332);

        /** The block you use. It stands on another one, which counts too. */
        public final BlockPos at;
        /** For the caps: the lowest pane of the glass that fills up. */
        public final BlockPos glass;

        Control(int degrees) {
            at = around(degrees, 6).above(2);
            glass = around(degrees, 7.4).above(2);
        }

        public boolean cap() {
            return this == CAP_RUN || this == CAP_MONTH;
        }
    }

    /** How many panes high the glass is. */
    public static final int GLASS = 3;

    private static BlockPos around(double degrees, double r) {
        // From the east, where you come in, over the south.
        double a = Math.toRadians(degrees);
        return new BlockPos((int) Math.round(RX + Math.cos(a) * r), R, (int) Math.round(RZ + Math.sin(a) * r));
    }

    private HubStudy() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        double cx = RX + 0.5, cz = RZ + 0.5;
        Sdf outside = Sdf.cylinder(cx, cz, RADIUS + 1.3, R - 1, R + 4).union(Sdf.ellipsoid(cx, R + 5, cz, RADIUS + 1.3, 4.2, RADIUS + 1.3));
        Sdf inside = Sdf.cylinder(cx, cz, RADIUS, R + 1, R + 4).union(Sdf.ellipsoid(cx, R + 5, cz, RADIUS, 3.1, RADIUS));
        s.fill(outside, (x, y, z, seed, depth) -> skin(x, y, z, before));
        // The way down gets its walls first, so that the room can be opened into it.
        s.box(TOP_X - STEPS - 1, R, Z - 1, TOP_X, F - 3, Z + 2, Lodge.BRICK);
        s.box(TOP_X - STEPS + 1, F - 2, Z - 1, TOP_X, F - 1, Z + 2, Lodge.BRICK);
        s.carve(inside.and(Sdf.box(RX - 20, R + 1, RZ - 20, RX + 20, R + 20, RZ + 20)));
        way(s);
        table(s);
        for (Control c : Control.values()) console(s, c);
        // Small lights low on the wall between the consoles: what floats here brings its own.
        for (int a : new int[] {80, 120, 160, 200, 240, 280}) put(s, at(a, 7.4), Blocks.SOUL_LANTERN.defaultBlockState());
        shelf(s, 30);
        site.labels.put("study_in", ARRIVE);
        site.camera("study_in", RX + 7, R + 3.4, RZ + 0.5, RX - 4, R + 3, RZ + 0.5).camera("study_back", RX - 5, R + 4, RZ + 4, RX + 6, R + 2.5, RZ - 3)
                .camera("study_left", RX + 1.5, R + 3, RZ + 0.5, RX - 2, R + 2.6, RZ + 7).camera("study_right", RX + 1.5, R + 3, RZ + 0.5, RX - 2, R + 2.6, RZ - 7)
                .camera("study_stairs", TOP_X + 4, F + 3, Z + 0.5, TOP_X - 5, F - 3, Z + 0.5);
    }

    private static BlockPos at(double degrees, double r) {
        return around(degrees, r).above();
    }

    private static BlockState skin(int x, int y, int z, boolean before) {
        double dx = x - RX, dz = z - RZ, r = Math.hypot(dx, dz);
        if (y <= R) {
            if (r < 2.3) return Blocks.WAXED_CUT_COPPER.defaultBlockState();
            if (r > 4 && r < 5) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
            return (r < 4 ? Blocks.SPRUCE_PLANKS : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        }
        // Copper ribs up the wall and over the ceiling, between the consoles.
        double turn = Math.toDegrees(Math.atan2(dz, dx)) + 360, off = Math.abs((turn + 20) % 40 - 20);
        int rib = (int) Math.floor((turn + 20) % 360 / 40);
        if (r > 1.5 && off * Math.PI / 180 * r < 0.75 && rib != 0) return (before && rib == 6 ? Blocks.GRAY_CONCRETE : Blocks.WAXED_EXPOSED_CUT_COPPER).defaultBlockState();
        return (y == R + 1 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState();
    }

    /** Down from the long room, two wide, with a rail round the hole. */
    private static void way(Sculpt s) {
        for (int i = 0; i < STEPS; i++) {
            int x = TOP_X - i, y = F - i, open = Math.min(F, y + 4);
            for (int z = Z; z <= Z + 1; z++) {
                s.clear(x, y + 1, z, x, open, z);
                s.set(x, y, z, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
            }
            if (open == F && i > 0) for (int z : new int[] {Z - 1, Z + 2}) s.set(x, F + 1, z, Blocks.SPRUCE_FENCE);
        }
        s.box(TOP_X - 5, F + 1, Z, TOP_X - 5, F + 1, Z + 1, Blocks.SPRUCE_FENCE);
        s.clear(TOP_X - STEPS - 1, R + 1, Z, TOP_X - STEPS, R + 4, Z + 1);
        s.set(TOP_X - 7, F - 4, Z, Lodge.HANGING);
        s.sign(TOP_X + 1, F + 1, Z + 2, Direction.EAST, "killclaude.study.sign", 4);
    }

    private static void table(Sculpt s) {
        s.set(TABLE.getX(), R + 1, TABLE.getZ(), Blocks.BEACON);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = TABLE.relative(d), corner = side.relative(d.getClockWise());
            put(s, side, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, d.getOpposite(), true));
            put(s, corner, Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState());
        }
    }

    private static void console(Sculpt s, Control c) {
        BlockPos p = c.at;
        put(s, p.below(), (c == Control.KEY ? Blocks.LODESTONE : Blocks.WAXED_CHISELED_COPPER).defaultBlockState());
        Direction in = Direction.getNearest(RX - p.getX(), 0, RZ - p.getZ());
        put(s, p, switch (c) {
            case SWITCH, PROVIDER -> facing(Blocks.LEVER, in).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
            case BELL -> facing(Blocks.BELL, in);
            default -> facing(Blocks.POLISHED_BLACKSTONE_BUTTON, in).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        });
        if (!c.cap()) return;
        BlockPos g = c.glass;
        s.box(g.getX(), g.getY() - 1, g.getZ(), g.getX(), g.getY() - 1, g.getZ(), Blocks.WAXED_CUT_COPPER);
        s.box(g.getX(), g.getY(), g.getZ(), g.getX(), g.getY() + GLASS - 1, g.getZ(), Blocks.GLASS);
        put(s, g.above(GLASS), Blocks.WAXED_CUT_COPPER.defaultBlockState());
    }

    private static void shelf(Sculpt s, int degrees) {
        BlockPos p = at(degrees, 7);
        s.box(p.getX(), p.getY(), p.getZ(), p.getX(), p.getY() + 2, p.getZ(), Blocks.BOOKSHELF);
        put(s, p.west(), facing(Blocks.LECTERN, Direction.WEST));
    }

    private static void put(Sculpt s, BlockPos at, BlockState state) {
        s.set(at.getX(), at.getY(), at.getZ(), state);
    }
}
