package com.killclaude.rooms.building;

import com.killclaude.rooms.building.BuildingBlocks.Trim;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Lays strips round areas and trim round openings, so nobody has to work out which way a corner turns. */
public final class Edges {
    private Edges() {}

    @FunctionalInterface
    public interface Area {
        boolean has(int x, int y, int z);
    }

    /** A strip round a rectangle of floor. {@code y} is where feet are. */
    public static void border(Sculpt s, StripBlock strip, int x0, int y, int z0, int x1, int z1) {
        outline(s, strip, Direction.DOWN, x0, y, z0, x1, y, z1, (x, h, z) -> true);
    }

    /**
     * A strip along the outside of any flat area: a round platform, a path, a door in a wall. The cells are those the strip
     * lies in, in front of the surface. Whatever stands in one of them stays, and the line stops there.
     *
     * @param on   where the surface is, seen from the strip: down for a floor
     * @param area which cells of the box belong to it. Outside the box nothing does
     */
    public static void outline(Sculpt s, StripBlock strip, Direction on, int x0, int y0, int z0, int x1, int y1, int z1, Area area) {
        Direction[] edges = StripBlock.edges(on);
        for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
            Area in = (x, y, z) -> x >= Math.min(x0, x1) && x <= Math.max(x0, x1) && y >= Math.min(y0, y1) && y <= Math.max(y0, y1)
                    && z >= Math.min(z0, z1) && z <= Math.max(z0, z1) && area.has(x, y, z);
            if (!has(in, p) || !s.v.isAir(p.getX(), p.getY(), p.getZ())) continue;
            boolean any = false;
            for (int i = 0; i < 4; i++) any |= !has(in, p.relative(edges[i])) || !has(in, p.relative(edges[i]).relative(edges[(i + 1) % 4]));
            if (any) {
                s.set(p.getX(), p.getY(), p.getZ(), strip.lying(on, edge -> !has(in, p.relative(edge)),
                        i -> !has(in, p.relative(edges[i]).relative(edges[(i + 1) % 4]))));
            }
        }
    }

    private static boolean has(Area area, BlockPos p) {
        return area.has(p.getX(), p.getY(), p.getZ());
    }

    /**
     * Trim round an opening: a post on each side and a lintel over it.
     *
     * @param x     the left foot of the opening, for someone looking at it, inside the opening
     * @param faces which way that side looks
     */
    public static void doorFrame(Sculpt s, Trim trim, int x, int y, int z, Direction faces, int width, int height) {
        Direction right = faces.getCounterClockWise();
        for (int w = -1; w <= width; w++) {
            int px = x + right.getStepX() * w, pz = z + right.getStepZ() * w;
            boolean post = w == -1 || w == width;
            if (post) for (int h = 0; h < height; h++) s.set(px, y + h, pz, trim.along(Direction.Axis.Y));
            s.set(px, y + height, pz, post ? trim.corner().get().defaultBlockState() : trim.along(right.getAxis()));
        }
    }
}
