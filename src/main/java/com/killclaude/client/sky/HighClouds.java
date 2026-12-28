package com.killclaude.client.sky;

import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Blocky clouds high over a world, behind everything real. */
final class HighClouds {
    private static final int CELL = 20, OUT = 40;
    static final float REACH = CELL * OUT;

    private final float level, cover, speed;
    private final int seed;
    private @Nullable VertexBuffer mesh;
    private int builtX = Integer.MIN_VALUE, builtZ;

    /**
     * @param level world height of their undersides
     * @param cover how much of the sky they take, 0 to 1
     * @param speed blocks a tick, towards the west
     */
    HighClouds(int seed, float level, float cover, float speed) {
        this.seed = seed;
        this.level = level;
        this.cover = cover;
        this.speed = speed;
    }

    void draw(Backdrop drop, Frame frame, Vec3 color, double alpha) {
        double drift = frame.time() * speed % 1_000_000;
        int cellX = (int) Math.floor((frame.eye().x + drift) / CELL), cellZ = (int) Math.floor(frame.eye().z / CELL);
        if (mesh == null || cellX != builtX || cellZ != builtZ) {
            builtX = cellX;
            builtZ = cellZ;
            if (mesh != null) mesh.close();
            mesh = build(cellX, cellZ);
        }
        drop.haze(REACH * 0.3f, REACH * 0.95f).tint(color.x, color.y, color.z, alpha).draw(mesh, builtX * CELL - drift, level, builtZ * CELL);
    }

    /** How many steps thick the cloud is over a cell, 0 for open sky. */
    private int thick(int x, int z) {
        // The noise's middle half holds nearly all of its values.
        double over = Noise.fbm(seed, x / 6.0, z / 4.0, 3) - (0.75 - cover * 0.5);
        return over < 0 ? 0 : 1 + (int) Math.min(3, over * 16);
    }

    private VertexBuffer build(int cx, int cz) {
        int row = 2 * OUT + 2;
        int[] thick = new int[row * row];
        for (int i = 0; i < row; i++) for (int j = 0; j < row; j++) thick[i * row + j] = thick(cx + i - OUT - 1, cz + j - OUT - 1);
        FarMesh out = new FarMesh();
        for (int i = 1; i <= 2 * OUT; i++) for (int j = 1; j <= 2 * OUT; j++) {
            int at = i * row + j, t = thick[at];
            if (t == 0 || Math.hypot(i - OUT - 1, j - OUT - 1) > OUT) continue;
            double x = (i - OUT - 1) * CELL, z = (j - OUT - 1) * CELL, h = 4 + t * 5;
            // Thin edges let the light through, the thick middle is grayer from below.
            int gray = 250 - t * 9;
            out.top(x, z, x + CELL, z + CELL, h, 0xFFFFFF);
            out.under(x, z, x + CELL, z + CELL, 0, gray << 16 | gray << 8 | Math.min(255, gray + 4));
            if (thick[at - row] < t) out.west(x, side(thick[at - row]), h, z, z + CELL, 0xFFFFFF);
            if (thick[at + row] < t) out.east(x + CELL, side(thick[at + row]), h, z, z + CELL, 0xFFFFFF);
            if (thick[at - 1] < t) out.north(x, x + CELL, side(thick[at - 1]), h, z, 0xFFFFFF);
            if (thick[at + 1] < t) out.south(x, x + CELL, side(thick[at + 1]), h, z + CELL, 0xFFFFFF);
        }
        return out.done();
    }

    private static double side(int next) {
        return next == 0 ? 0 : 4 + next * 5;
    }
}
