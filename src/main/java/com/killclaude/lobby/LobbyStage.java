package com.killclaude.lobby;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The lobby's one set, and where everything on it stands. Players stand in a row along x, facing the camera
 * to the south. Shared with the client, which films it from {@link #CAMERA}.
 */
public final class LobbyStage {
    private LobbyStage() {}

    private static final int FLOOR_Y = 100;
    public static final double STAND_Y = FLOOR_Y + 1;

    public static final Vec3 CAMERA = new Vec3(0, STAND_Y + 0.9, 9);
    /** North, a little down: the party stands in the upper half, over the class buttons. */
    public static final float CAMERA_YAW = 180, CAMERA_PITCH = 5;
    /** Vertical, whatever the player's own setting. */
    public static final double CAMERA_FOV = 35;

    /** Towards the camera. */
    static final float PLAYER_YAW = 0;
    private static final double SPACING = 2.3;

    private static final int HALF_WIDTH = 26, BACK_Z = -12, FRONT_Z = 14, HEIGHT = 20;
    /** Middle of the starburst on the back wall, above the party's heads. */
    private static final double BURST_Y = STAND_Y + 3, BURST_RADIUS = 6.5;
    private static final int BURST_RAYS = 12;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WALL = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final BlockState BURST = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
    private static final BlockState FLOOR = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState RUNWAY = Blocks.TERRACOTTA.defaultBlockState();
    private static final BlockState LIGHT = Blocks.LIGHT.defaultBlockState();

    /** Where the {@code index}th of {@code count} players stands. The row is always centred, so a lone host is in the middle. */
    public static Vec3 spot(int index, int count) {
        return new Vec3((index - (count - 1) / 2.0) * SPACING, STAND_Y, 0);
    }

    /** Cheap enough to do once per server start, so there is no build version to keep. */
    static void build(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(-HALF_WIDTH, FLOOR_Y, BACK_Z, HALF_WIDTH, FLOOR_Y + HEIGHT, FRONT_Z)) {
            level.setBlock(pos, at(pos.getX(), pos.getY(), pos.getZ()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static BlockState at(int x, int y, int z) {
        if (y == FLOOR_Y) return z == 0 || z == -1 ? RUNWAY : FLOOR;
        if (z == BACK_Z) return WALL;
        if (z == BACK_Z + 1 && inBurst(x + 0.5, y + 0.5 - BURST_Y)) return BURST;
        // Unseen lamps in front of the wall and over the party.
        if ((z == BACK_Z + 4 || z == -2 || z == 4) && Math.floorMod(x, 5) == 0 && (y - FLOOR_Y) % 5 == 4) return LIGHT;
        return AIR;
    }

    /** Uneven rays around a small core, like the Claude mark. */
    private static boolean inBurst(double dx, double dy) {
        double radius = Math.sqrt(dx * dx + dy * dy);
        if (radius < 1.5) return true;
        double turn = Math.atan2(dy, dx) / Mth.TWO_PI * BURST_RAYS;
        long ray = Math.round(turn);
        double length = BURST_RADIUS - (Math.floorMod(ray, 3) == 1 ? 1.5 : 0);
        double offAxis = Math.abs(turn - ray) / BURST_RAYS * Mth.TWO_PI * radius;
        return radius < length && offAxis < 0.5;
    }
}
