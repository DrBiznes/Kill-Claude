package com.killclaude.rooms.zip;

import com.killclaude.physics.rope.RopeLook;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Builds a zipline into a level: a post at either end, a steel cable between their tops, and a yellow block in the upper post to
 * take hold of. The upper post is as high as the line is steep, so that nobody is dragged over the edge they started from.
 */
public final class ZipLine {
    private ZipLine() {}

    /** Blocks of cable between a post and whoever hangs on it: where a ride starts and where it ends. */
    private static final double OUT = 1.3, IN = 1.0;

    /**
     * @param from the lowest block of the upper post, where feet are
     * @param to   the same for the lower post
     * @param post what both are made of
     * @return the line, already on the site. Its {@code to()} is where riders are put down
     */
    public static Site.Zip build(Site site, Sculpt s, BlockPos from, BlockPos to, Block post) {
        Site.Zip zip = plan(s, from, to, post);
        site.zips.add(zip);
        return zip;
    }

    /** The same without a level to keep its trolley: whoever calls hangs one up ({@link ZipTrolleyEntity#hang}). */
    public static Site.Zip plan(Sculpt s, BlockPos from, BlockPos to, Block post) {
        Vec3 flat = new Vec3(to.getX() - from.getX(), 0, to.getZ() - from.getZ());
        double far = Math.sqrt(flat.lengthSqr() + Math.pow(from.getY() - to.getY(), 2));
        Vec3 way = flat.normalize();
        double slope = Math.max(0, (from.getY() - to.getY()) / far);
        int high = slope > 0.55 ? 6 : slope > 0.25 ? 5 : 4;
        s.box(from.getX(), from.getY(), from.getZ(), from.getX(), from.getY() + high - 1, from.getZ(), post);
        s.box(to.getX(), to.getY(), to.getZ(), to.getX(), to.getY() + 3, to.getZ(), post);
        BlockPos handle = from.above();
        s.set(handle.getX(), handle.getY(), handle.getZ(), RoomBlocks.GOAL_MARK.get());
        // On the faces that look at each other.
        Vec3 a = new Vec3(from.getX() + 0.5, from.getY() + high - 0.4, from.getZ() + 0.5).add(way.scale(0.5));
        Vec3 b = new Vec3(to.getX() + 0.5, to.getY() + 3.5, to.getZ() + 0.5).subtract(way.scale(0.5));
        double length = a.distanceTo(b), sag = Math.min(1.2, 0.15 + length * 0.006);
        s.rope(a, b, sag, RopeLook.CABLE);
        return new Site.Zip(handle, a, b, sag, OUT / length, 1 - IN / length);
    }
}
