package com.killclaude.rooms.lift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A square rope through any row of points.
 *
 * <p>Adapted from {@code RopeStrandRenderer} and {@code SimMathUtils} of the Simulated Project (Create Aeronautics),
 * Copyright (c) The Simulated Team / The Creators of Aeronautics, MIT License: the notice is in
 * {@code META-INF/licenses/simulated-project.txt}. Theirs draws a stretched model per piece with a knot over each joint. This one turns
 * the corners the same way and joins them into one skin, which needs no knots and lets the texture run along.
 */
public final class RopeMesh {
    private RopeMesh() {}

    @FunctionalInterface
    public interface Light {
        int at(Vec3 point);
    }

    /** Copies of the texture per block of rope. */
    private static final float GRAIN = 2;

    /**
     * @param points in the space {@code pose} draws in
     * @param half   half the rope's width
     * @param run    how far the rope has moved along itself, in blocks
     * @param light  asked for each point
     */
    public static void draw(PoseStack.Pose pose, VertexConsumer out, List<Vec3> points, float half, double run, Light light) {
        int n = points.size();
        Vector3f[] last = null;
        int lastLight = 0;
        // Kept small, so the texture does not get coarse on a long day.
        float v = (float) -((run * GRAIN) % 1);
        for (int i = 0; i < n; i++) {
            Vec3 at = points.get(i), before = points.get(Math.max(0, i - 1)), after = points.get(Math.min(n - 1, i + 1));
            Vector3f[] ring = ring(at, orientation(after.subtract(before).normalize()), half);
            int lit = light.at(at);
            if (last != null) {
                float to = v + (float) at.distanceTo(before) * GRAIN;
                for (int side = 0; side < 4; side++) {
                    int next = (side + 1) % 4;
                    Vector3f face = new Vector3f(last[side]).add(last[next]).mul(0.5f).sub(before.toVector3f()).normalize();
                    float u = side * 0.25f;
                    vertex(pose, out, last[side], u, v, lastLight, face);
                    vertex(pose, out, last[next], u + 0.25f, v, lastLight, face);
                    vertex(pose, out, ring[next], u + 0.25f, to, lit, face);
                    vertex(pose, out, ring[side], u, to, lit, face);
                }
                v = to;
            }
            last = ring;
            lastLight = lit;
        }
    }

    /** From straight up to {@code way}; from straight down for a rope that goes down, where the short turn would twist it. */
    private static Quaternionf orientation(Vec3 way) {
        if (way.y >= -0.15) return turn(new Vec3(0, 1, 0), way);
        return turn(new Vec3(0, -1, 0), way).rotateZ((float) Math.PI);
    }

    private static Quaternionf turn(Vec3 from, Vec3 to) {
        Vec3 cross = from.cross(to);
        return new Quaternionf((float) cross.x, (float) cross.y, (float) cross.z, 1 + (float) from.dot(to)).normalize();
    }

    private static Vector3f[] ring(Vec3 at, Quaternionf turn, float half) {
        Vector3f[] out = {new Vector3f(-half, 0, -half), new Vector3f(-half, 0, half), new Vector3f(half, 0, half), new Vector3f(half, 0, -half)};
        for (Vector3f corner : out) turn.transform(corner).add((float) at.x, (float) at.y, (float) at.z);
        return out;
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vector3f at, float u, float v, int light, Vector3f normal) {
        out.addVertex(pose, at.x, at.y, at.z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, normal.x, normal.y, normal.z);
    }
}
