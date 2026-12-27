package com.killclaude.rooms.sets;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where a room stands in its layout: mirrored left to right or not, then turned round its own doorway, then moved there.
 * A room is written with its doorway's middle on block (0, 1, 0) and goes north from it.
 */
public record Turn(boolean mirror, Rotation rotation, BlockPos to) {
    /** Puts the doorway of a room on {@code cell}, feet high, so that you walk in going {@code way}. */
    static Turn onto(BlockPos cell, Direction way, boolean mirror) {
        Rotation rotation = switch (way) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        return new Turn(mirror, rotation, cell.below());
    }

    public BlockPos at(BlockPos p) {
        BlockPos m = mirror ? new BlockPos(-p.getX(), p.getY(), p.getZ()) : p;
        return m.rotate(rotation).offset(to);
    }

    /** The middle of a block goes to the middle of the block it became. */
    public Vec3 at(Vec3 p) {
        double x = (p.x - 0.5) * (mirror ? -1 : 1), z = p.z - 0.5;
        Vec3 turned = switch (rotation) {
            case CLOCKWISE_90 -> new Vec3(-z, p.y, x);
            case CLOCKWISE_180 -> new Vec3(-x, p.y, -z);
            case COUNTERCLOCKWISE_90 -> new Vec3(z, p.y, -x);
            default -> new Vec3(x, p.y, z);
        };
        return turned.add(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
    }

    public AABB at(AABB box) {
        return new AABB(at(new Vec3(box.minX, box.minY, box.minZ)), at(new Vec3(box.maxX, box.maxY, box.maxZ)));
    }

    public Direction at(Direction way) {
        return rotation.rotate(mirror && way.getAxis() == Direction.Axis.X ? way.getOpposite() : way);
    }

    public float yaw(float yaw) {
        return net.minecraft.util.Mth.wrapDegrees((mirror ? -yaw : yaw) + switch (rotation) {
            case CLOCKWISE_90 -> 90;
            case CLOCKWISE_180 -> 180;
            case COUNTERCLOCKWISE_90 -> -90;
            default -> 0;
        });
    }

    @SuppressWarnings("deprecation")
    public BlockState at(BlockState state) {
        return (mirror ? state.mirror(Mirror.FRONT_BACK) : state).rotate(rotation);
    }
}
