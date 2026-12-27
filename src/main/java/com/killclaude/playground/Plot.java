package com.killclaude.playground;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * A station's own ground. The board stands at its north end and faces north; local z runs away from the board.
 *
 * @param origin the north-west corner, one above the grass: where feet go
 */
public record Plot(BlockPos origin, Vec3i size) {
    public BlockPos at(int x, int y, int z) {
        return origin.offset(x, y, z);
    }

    public BoundingBox box() {
        return new BoundingBox(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + size.getX() - 1, origin.getY() + size.getY() - 1,
                origin.getZ() + size.getZ() - 1);
    }

    /** Puts a player at a local spot, looking the way {@code yaw} says: 0 is away from the board. */
    public void put(ServerPlayer player, double x, double y, double z, float yaw) {
        PlaygroundBuilder.put(player, Vec3.atLowerCornerOf(origin).add(x, y, z), yaw);
    }
}
