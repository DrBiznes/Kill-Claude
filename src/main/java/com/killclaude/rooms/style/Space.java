package com.killclaude.rooms.style;

import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * An indoor space with its architecture on (ROOM_KIT §2e): a plan with an optional vault over it, divided into bays by
 * posts that stand out from the walls and carry beams across the ceiling. The {@link Look} says what a wall, a bay, a
 * post and a beam are made of; this class only knows where they are.
 */
public final class Space {
    /** How thick the skin is: a face, what shows through it, and what lights that. */
    private static final int SKIN = 3;

    /** Where the bays are. Straight rooms count them from their middle, round ones around it, so a door on an axis is in the middle of a bay. */
    public record Bays(boolean round, double cx, double cz, int count) {
        public static final Bays STRAIGHT = new Bays(false, 0, 0, 8);

        public static Bays round(double cx, double cz, int count) {
            return new Bays(true, cx, cz, count);
        }
    }

    /**
     * One block of a wall as its look sees it.
     *
     * @param v     height above the floor players stand on; negative in a pit
     * @param up    blocks between it and the top of the wall
     * @param t     along the wall from the middle of the bay
     * @param half  half a bay
     * @param bay   which bay, for looks that alternate
     * @param layer 0 is the face, 1 and 2 are behind it
     * @param in    the way the wall faces
     */
    public record Cell(int x, int y, int z, int v, int up, double t, double half, int bay, int layer, Direction in, boolean corner, long seed, float depth) {}

    private final Sculpt s;
    private final Sdf plan;
    private final @Nullable Sdf vault;
    private final Bays bays;
    private final int feet, bottom, top, midX, midZ;
    private final double midY;
    private double t, half;
    private int bay;
    private Direction in = Direction.NORTH;
    private boolean corner;

    private Space(Sculpt s, Sdf plan, @Nullable Sdf vault, int feet, Bays bays) {
        this.s = s;
        this.plan = plan;
        this.vault = vault;
        this.feet = feet;
        this.bays = bays;
        double[] b = plan.bounds();
        this.bottom = (int) Math.floor(b[1]);
        this.top = (int) Math.floor(b[4]) - 1;
        this.midY = (b[1] + b[4]) / 2;
        this.midX = (int) Math.floor((b[0] + b[3] - 1) / 2);
        this.midZ = (int) Math.floor((b[2] + b[5] - 1) / 2);
    }

    /**
     * Empties a space and builds everything round it that nobody has built yet.
     *
     * @param plan  an upright shape: walls, floor at its bottom, ceiling at its top
     * @param vault cuts the space from above into a dome, a barrel or a gable, or null for a flat ceiling
     * @param feet  where players stand; the plan may go deeper
     */
    public static void build(Sculpt s, Sdf plan, @Nullable Sdf vault, int feet, Bays bays) {
        new Space(s, plan, vault, feet, bays).build(false);
    }

    /** For passages: no posts to squeeze past. */
    static void passage(Sculpt s, Sdf plan, int feet) {
        new Space(s, plan, null, feet, Bays.STRAIGHT).build(true);
    }

    private void build(boolean narrow) {
        Look look = s.look;
        double[] b = plan.bounds();
        for (int z = (int) Math.floor(b[2]) - SKIN; z < Math.ceil(b[5]) + SKIN; z++) {
            for (int x = (int) Math.floor(b[0]) - SKIN; x < Math.ceil(b[3]) + SKIN; x++) {
                double wall = plan.at(x + 0.5, midY, z + 0.5);
                if (wall > SKIN) continue;
                if (wall > -4) locate(x, z);
                int crown = crown(x, z);
                double rib = half - Math.abs(t);
                for (int y = bottom - 1; y <= top + 2; y++) {
                    if (wall > 0) {
                        if (y < bottom - 1 || y > top || s.v.get(x, y, z) != null) continue;
                        // A pit holds water or cloud: nothing may be open to the outside down there.
                        if (bottom < feet && y < bottom + 3) {
                            s.set(x, y, z, look.rock);
                            continue;
                        }
                        s.set(x, y, z, look.wall(new Cell(x, y, z, y - feet, top - y, t, half, bay, (int) wall, in, corner, s.seed, s.depth)));
                        // A window may take the top row of the wall. Close it from above, or it opens onto the roofs.
                        if (y == top && !s.v.isFull(x, y, z) && s.v.get(x, y + 1, z) == null) s.set(x, y + 1, z, look.rock);
                    } else if (y < bottom) {
                        if (s.v.get(x, y, z) == null) s.set(x, y, z, wall > -1 ? look.border : look.floor);
                    } else if (y > crown) {
                        if (s.v.get(x, y, z) == null) s.set(x, y, z, look.ceiling(x, y, z, x - midX, z - midZ, s.seed, s.depth));
                    } else {
                        BlockState state = null;
                        int down = crown - y;
                        boolean near = wall > -4 && !corner;
                        if (!narrow && near) state = post(look, -wall, rib, y, down);
                        if (state == null && down == 0) state = beam(look, x, y, z, wall, narrow);
                        s.set(x, y, z, state == null ? Sculpt.AIR : state);
                    }
                }
            }
        }
    }

    /** The highest open block of a column. */
    private int crown(int x, int z) {
        if (vault == null) return top;
        int y = top;
        while (y > bottom && vault.at(x + 0.5, y + 0.5, z + 0.5) > 0) y--;
        return y;
    }

    private void locate(int x, int z) {
        double px = x + 0.5, pz = z + 0.5;
        double nx = plan.at(px - 0.5, midY, pz) - plan.at(px + 0.5, midY, pz), nz = plan.at(px, midY, pz - 0.5) - plan.at(px, midY, pz + 0.5);
        in = Math.abs(nx) > Math.abs(nz) ? nx > 0 ? Direction.EAST : Direction.WEST : nz > 0 ? Direction.SOUTH : Direction.NORTH;
        if (bays.round) {
            double dx = px - bays.cx, dz = pz - bays.cz, r = Math.hypot(dx, dz);
            double a = (Math.atan2(dz, dx) / (Math.PI * 2) + 1) * bays.count, wide = Math.PI * 2 * r / bays.count;
            bay = Math.floorMod((int) Math.round(a), bays.count);
            t = (a - Math.round(a)) * wide;
            half = wide / 2;
            corner = false;
        } else {
            boolean alongZ = in.getAxis() == Direction.Axis.X;
            int at = alongZ ? z - midZ : x - midX, p = bays.count;
            bay = Math.floorDiv(at + p / 2, p);
            t = Math.floorMod(at + p / 2, p) - p / 2;
            half = p / 2.0;
            corner = Math.min(Math.abs(nx), Math.abs(nz)) > 0.2 * Math.max(Math.abs(nx), Math.abs(nz)) + 1e-9 || nx == 0 && nz == 0;
        }
    }

    /** A wide foot, a slim shaft and a head that spreads to carry the ceiling. */
    private @Nullable BlockState post(Look look, double wall, double rib, int y, int down) {
        int v = y - feet, deep = (int) wall;
        double near = bays.round ? 0.75 : 0.6;
        if (v < 0) return deep < 1 && rib < near + 0.5 || deep < 2 && v == -1 && rib < near ? look.pier.at((int) (bay + 100), y, 0, s.seed, s.depth) : null;
        if (v == 0 && deep < 2 && rib < near + 1) return look.foot;
        boolean flat = vault == null && look.heads;
        if (flat && (down == 0 && deep < 3 && rib < near + 1.5 || down == 1 && deep < 2 && rib < near + 1 || down == 2 && deep < 2 && rib < near)) return look.head;
        return deep < 1 && rib < near ? look.post(bay * 2 + (t < 0 ? 0 : 2), v, down) : null;
    }

    private @Nullable BlockState beam(Look look, int x, int y, int z, double wall, boolean narrow) {
        if (bays.round) {
            double dx = x + 0.5 - bays.cx, dz = z + 0.5 - bays.cz, r = Math.hypot(dx, dz);
            double a = (Math.atan2(dz, dx) / (Math.PI * 2) + 1) * bays.count + 0.5;
            boolean spoke = r > 5 && Math.abs(a - Math.round(a)) * Math.PI * 2 * r / bays.count < 0.7;
            // Lamps set into the spokes, or a dome is a dark hole.
            if (spoke && Math.floorMod((int) r, 6) == 2) return look.light;
            return spoke || Math.abs(r - 5) < 0.7 ? look.beam : cornice(look, wall);
        }
        int p = bays.count;
        boolean across = Math.floorMod(z - midZ + p / 2, p) == 0, along = Math.floorMod(x - midX + p / 2, p) == 0;
        double[] b = plan.bounds();
        boolean longZ = b[5] - b[2] >= b[3] - b[0];
        if (narrow) return (longZ ? across : along) ? look.beam : cornice(look, wall);
        if (vault != null) {
            int off = Math.abs(longZ ? x - midX : z - midZ);
            return !(longZ ? across : along) ? null : off % 9 == 6 && wall < -2 ? look.light : look.beam;
        }
        return across || along ? look.beam : cornice(look, wall);
    }

    private @Nullable BlockState cornice(Look look, double wall) {
        return vault == null && wall > -1 && !corner && look.stair != null ? Sculpt.stairs(look.stair, in.getOpposite(), true) : null;
    }

    // ---- Vaults ---------------------------------------------------------------------------------

    /** A round roof along z (or x) that starts at {@code spring} and rises {@code rise}. */
    public static Sdf barrel(double x0, double x1, double spring, double rise, boolean alongZ) {
        double c = (x0 + x1 + 1) / 2, w = (x1 + 1 - x0) / 2 + 0.3;
        return Sdf.of(new double[] {-1e4, -1e4, -1e4, 1e4, 1e4, 1e4}, (x, y, z) -> {
            double u = ((alongZ ? x : z) - c) / w, h = Math.max(0, y - spring) / rise;
            return (Math.sqrt(u * u + h * h) - 1) * Math.min(w, rise);
        });
    }

    /** A pitched roof with its ridge along z. */
    public static Sdf gable(double x0, double x1, double eaves, double pitch) {
        double c = (x0 + x1 + 1) / 2, w = (x1 + 1 - x0) / 2;
        return Sdf.of(new double[] {-1e4, -1e4, -1e4, 1e4, 1e4, 1e4}, (x, y, z) -> y - eaves - (w - Math.abs(x - c)) * pitch);
    }

    public static Sdf dome(double cx, double cz, double r, double spring, double rise) {
        return Sdf.of(new double[] {-1e4, -1e4, -1e4, 1e4, 1e4, 1e4}, (x, y, z) -> {
            double u = Math.hypot(x - cx, z - cz) / (r + 0.3), h = Math.max(0, y - spring) / rise;
            return (Math.sqrt(u * u + h * h) - 1) * Math.min(r, rise);
        });
    }

    /** How wavy a line is at a place, -1 to 1: for rock and moss that climb a wall as one mass and not as spots. */
    static double wave(long seed, int x, int y, int z, double size) {
        return Noise.at(seed, x / size, y / size, z / size) * 2 - 1;
    }
}
