package com.killclaude.client.sky;

import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The sea of clouds that open levels stand in (docs/STORY.md §5a). Blocky like the game's own clouds, but closed: vanilla's have
 * holes, and through a hole you see that there is nothing below. Close by it lies between the real blocks, further out behind them.
 *
 * <p>Not drawn from {@code DimensionSpecialEffects.renderClouds}: Sodium draws clouds by itself and never asks there.
 */
final class CloudSea {
    /** The world height it lies around: under every open map and over the foot of their cliffs, so the ground is never seen. */
    static final float LEVEL = 62;
    /** How far it is seen. */
    static final float REACH = 576;
    /** A block of cloud is this wide; the sea is {@code 2 * OUT} of them across, and {@code 2 * NEAR} are among the real blocks. */
    private static final int CELL = 12, OUT = 48, NEAR = 26;
    private static final float SWELL = 10, STEP = 2;

    private final boolean melts;
    private @Nullable VertexBuffer near, far;
    private int builtX = Integer.MIN_VALUE, builtZ;

    CloudSea() {
        this(false);
    }

    /** @param melts its rim thins out into whatever sky is behind it. For a low sun: the haze has one colour, and that sky has two */
    CloudSea(boolean melts) {
        this.melts = melts;
    }

    private static double drift(Frame frame) {
        return frame.time() * 0.03 % 1_000_000;
    }

    private void ready(Frame frame) {
        int cellX = (int) Math.floor((frame.eye().x + drift(frame)) / CELL), cellZ = (int) Math.floor(frame.eye().z / CELL);
        if (near != null && cellX == builtX && cellZ == builtZ) return;
        builtX = cellX;
        builtZ = cellZ;
        if (near != null) {
            near.close();
            far.close();
        }
        float[] heights = new float[(2 * OUT + 2) * (2 * OUT + 2)];
        for (int i = 0; i < 2 * OUT + 2; i++) for (int j = 0; j < 2 * OUT + 2; j++) heights[i * (2 * OUT + 2) + j] = height(cellX + i - OUT - 1, cellZ + j - OUT - 1);
        near = mesh(heights, true);
        far = mesh(heights, false);
    }

    /** What is out of the real blocks' reach. */
    void behind(Backdrop drop, Frame frame, Vec3 color) {
        ready(frame);
        draw(drop, frame, far, color);
    }

    void among(Frame frame, Vec3 color) {
        ready(frame);
        Backdrop drop = Backdrop.among(frame);
        draw(drop, frame, near, color);
        drop.done();
    }

    private void draw(Backdrop drop, Frame frame, VertexBuffer mesh, Vec3 color) {
        drop.haze(REACH * 0.25f, REACH * (melts ? 1.6f : 0.97f)).tint(color.x, color.y, color.z, 1).draw(mesh, builtX * CELL - drift(frame), LEVEL, builtZ * CELL);
    }

    private static float height(int x, int z) {
        double n = Noise.fbm(0xC10D, x / 5.5, z / 5.5, 3);
        return (float) (Math.round(Math.max(-1, Math.min(1, (n - 0.5) * 4.5)) * SWELL / STEP) * STEP);
    }

    private VertexBuffer mesh(float[] heights, boolean near) {
        FarMesh out = new FarMesh();
        int row = 2 * OUT + 2;
        for (int i = -OUT; i < OUT; i++) for (int j = -OUT; j < OUT; j++) {
            if ((i >= -NEAR && i < NEAR && j >= -NEAR && j < NEAR) != near) continue;
            if (melts) {
                double left = 1 - Math.hypot(i + 0.5, j + 0.5) / OUT;
                if (left < 0.02) continue;
                out.alpha((float) Math.min(1, left / 0.4));
            }
            int at = (i + OUT + 1) * row + j + OUT + 1;
            float h = heights[at], x = i * CELL, z = j * CELL;
            // Troughs are a little darker, so the swell reads from above.
            int lit = (int) (255 * Math.min(1, 0.91f + h / SWELL * 0.09f)), color = lit << 16 | lit << 8 | Math.min(255, lit + 3);
            out.top(x, z, x + CELL, z + CELL, h, color);
            // Sides are lit more evenly than on solid things.
            int side = shade(color, 1.14f);
            if (heights[at - row] < h) out.west(x, heights[at - row], h, z, z + CELL, side);
            if (heights[at + row] < h) out.east(x + CELL, heights[at + row], h, z, z + CELL, color);
            if (heights[at - 1] < h) out.north(x, x + CELL, heights[at - 1], h, z, side);
            if (heights[at + 1] < h) out.south(x, x + CELL, heights[at + 1], h, z + CELL, color);
        }
        return out.done();
    }

    private static int shade(int color, float by) {
        return Math.min(255, (int) ((color >> 16 & 255) * by)) << 16 | Math.min(255, (int) ((color >> 8 & 255) * by)) << 8 | Math.min(255, (int) ((color & 255) * by));
    }
}
