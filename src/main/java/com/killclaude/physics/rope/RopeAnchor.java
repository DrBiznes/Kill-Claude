package com.killclaude.physics.rope;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * What an end of a rope or chain holds on to: the spot on a block where its bracket sits, and the way that face looks. The drawing
 * and the level checks both ask here, so that a level can't hang an end where the game would draw no bracket (james, 2026-12-29:
 * the hub gate's chains ended half a block off their clamps and so had nothing at all).
 *
 * @param base   on the face of the block
 * @param normal out of that face, one of the six ways
 */
public record RopeAnchor(Vec3 base, Vec3 normal) {
    /** How far from its block an end may be. Further than this is a bracket too long to believe. */
    public static final double REACH = 1.3;

    /**
     * @param solid whether a block can hold a bracket
     * @param end   where the rope ends
     * @param away  the way the rope leaves that end, of length one
     * @return null when nothing within {@link #REACH} can hold it
     */
    public static @Nullable RopeAnchor find(Predicate<BlockPos> solid, Vec3 end, Vec3 away) {
        BlockPos cell = BlockPos.containing(end);
        if (solid.test(cell)) {
            // The level put the knot inside the block: the bracket is where the rope comes out of it.
            for (double d = 0.05; d < 2; d += 0.05) {
                if (solid.test(BlockPos.containing(end.add(away.scale(d))))) continue;
                return new RopeAnchor(end.add(away.scale(d)), Vec3.atLowerCornerOf(Direction.getNearest(away.x, away.y, away.z).getNormal()));
            }
            return null;
        }
        RopeAnchor best = null;
        double least = REACH * REACH;
        for (BlockPos at : BlockPos.betweenClosed(cell.offset(-2, -2, -2), cell.offset(2, 2, 2))) {
            if (!solid.test(at)) continue;
            Vec3 on = new Vec3(Math.clamp(end.x, at.getX(), at.getX() + 1.0), Math.clamp(end.y, at.getY(), at.getY() + 1.0), Math.clamp(end.z, at.getZ(), at.getZ() + 1.0));
            Vec3 out = end.subtract(Vec3.atCenterOf(at));
            Direction face = Direction.getNearest(out.x, out.y, out.z);
            // A face another block covers holds nothing you could see.
            if (solid.test(at.relative(face))) continue;
            // A little for the side the rope leaves by: of two blocks as near, the one behind the end.
            double far = on.distanceToSqr(end) - 0.02 * Vec3.atLowerCornerOf(face.getNormal()).dot(away);
            if (far >= least) continue;
            least = far;
            // On the face itself, also when the nearest point was an edge.
            Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
            double plane = face.getAxis().choose(at.getX(), at.getY(), at.getZ()) + (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
            Vec3 flat = on.with(face.getAxis(), plane);
            best = new RopeAnchor(flat, normal);
        }
        return best;
    }
}
