package com.killclaude.physics.rope.client;

import com.killclaude.KcIds;
import com.killclaude.physics.rope.RopeLook;
import com.killclaude.physics.rope.RopeSway;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a rope as a square cord, and a chain as links of four bars each, every other one turned a quarter. Links far away are two
 * flat strips instead. The textures come from {@code art/items/rope_textures.py}.
 */
final class RopeDrawer {
    private RopeDrawer() {}

    private static final Map<RopeLook, RenderType> TYPES = new EnumMap<>(RopeLook.class);
    /** Real links up to this many times their width away. */
    private static final double FINE = 130;
    /** Of a link's width: how thick its bars are, and how long it is. */
    private static final double BAR = 0.27, LONG = 1.55;

    static {
        for (RopeLook look : RopeLook.values()) TYPES.put(look, RenderType.entityCutoutNoCull(KcIds.id("textures/entity/rope/" + look.id + ".png")));
    }

    private static final RenderType FITTING = RenderType.entityCutoutNoCull(KcIds.id("textures/entity/rope/fitting.png"));

    /**
     * @param corner the point of the world the pose stands at
     * @param bodyA  this end is tied to a physics body, whose blocks are not the world's; the same for {@code bodyB}
     */
    static void draw(Level level, RopeSway rope, Vec3 corner, float partial, PoseStack stack, MultiBufferSource buffers, boolean bodyA, boolean bodyB) {
        int n = rope.pieces();
        double time = level.getGameTime() % 100000 + partial;
        Vec3[] at = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) at[i] = rope.point(i, partial, time).subtract(corner);
        int[] light = light(level, rope, n);
        VertexConsumer out = buffers.getBuffer(TYPES.get(rope.look));
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(corner);
        if (rope.look.links) links(stack.last(), out, rope.look.width, at, light, camera);
        else cord(stack.last(), out, rope.look.width / 2, at, light);
        VertexConsumer iron = buffers.getBuffer(FITTING);
        fitting(level, stack.last(), iron, rope.look.width, at[0], at[1], corner, bodyA, light[0]);
        fitting(level, stack.last(), iron, rope.look.width, at[n], at[n - 1], corner, bodyB, light[n]);
    }

    // ---- What it ends in -------------------------------------------------------------------------------------

    /**
     * An iron plate on whatever holds this end, and an eye on it that the rope goes through. Without it a chain looks as if it
     * stuck to the wall by itself (james, playtest of 2026-12-28).
     *
     * @param end  the last point, {@code next} the one before it
     * @param body tied to a physics body: the plate lies across the rope, since the body's blocks can't be asked
     */
    private static void fitting(Level level, PoseStack.Pose pose, VertexConsumer out, double width, Vec3 end, Vec3 next, Vec3 corner, boolean body, int light) {
        Vec3 away = next.subtract(end);
        if (away.lengthSqr() < 1.0e-6) return;
        away = away.normalize();
        Vec3 base = end, normal = body ? away : null;
        if (!body) {
            Vec3 world = end.add(corner);
            if (solid(level, world)) {
                // The level put the knot inside the block: the plate is where the rope comes out of it.
                for (double d = 0.05; d < 1.5 && normal == null; d += 0.05) {
                    if (solid(level, world.add(away.scale(d)))) continue;
                    base = end.add(away.scale(d));
                    normal = Vec3.atLowerCornerOf(net.minecraft.core.Direction.getNearest(away.x, away.y, away.z).getNormal());
                }
            } else {
                // On a face: the block behind the one that looks most the rope's way.
                double best = -0.3;
                for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                    Vec3 to = Vec3.atLowerCornerOf(side.getNormal());
                    double facing = -to.dot(away);
                    if (facing <= best || !solid(level, world.add(to.scale(0.3)))) continue;
                    best = facing;
                    normal = to.scale(-1);
                    // Flat on that face, wherever between two blocks the level put the end.
                    double on = Math.round(side.getAxis().choose(world.x, world.y, world.z));
                    base = end.add(to.scale(side.getAxis().choose(to.x, to.y, to.z) * (on - side.getAxis().choose(world.x, world.y, world.z))));
                }
            }
        }
        // Nothing to hold it: a loose end gets no plate.
        if (normal == null) return;
        Vec3 u = Math.abs(normal.y) > 0.9 ? new Vec3(1, 0, 0) : normal.cross(new Vec3(0, 1, 0)).normalize(), v = normal.cross(u);
        double half = Math.min(0.5, Math.max(0.17, width * 1.2)), thick = 0.035, bar = Math.max(0.035, width * 0.16), reach = Math.max(0.16, width * 1.1), gap = width * 0.5 + bar + 0.03;
        plain(pose, out, base.add(normal.scale(thick)), u.scale(half), normal.scale(thick), v.scale(half), light, 0, 0, 0.5f, 0.5f);
        for (int s = -1; s <= 1; s += 2) plain(pose, out, base.add(normal.scale(reach / 2)).add(u.scale(s * gap)), u.scale(bar), normal.scale(reach / 2), v.scale(bar), light, 0.5f, 0, 1, 0.5f);
        plain(pose, out, base.add(normal.scale(reach)), u.scale(gap + bar), normal.scale(bar), v.scale(bar), light, 0.5f, 0.5f, 1, 1);
    }

    private static boolean solid(Level level, Vec3 world) {
        BlockPos pos = BlockPos.containing(world);
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(level, pos).isEmpty();
    }

    /** A box of the fitting's texture: {@code x}, {@code y} and {@code z} reach from the middle to three of its faces. */
    private static void plain(PoseStack.Pose pose, VertexConsumer out, Vec3 middle, Vec3 x, Vec3 y, Vec3 z, int light, float u0, float v0, float u1, float v1) {
        Vec3[][] sides = {{y, x, z}, {z, x, y}, {x, y, z}};
        for (Vec3[] side : sides) for (int s = -1; s <= 1; s += 2) {
            Vec3 at = middle.add(side[0].scale(s)), way = side[0].scale(s).normalize(), a = side[1], b = side[2];
            vertex(pose, out, at.subtract(a).subtract(b), u0, v0, light, way);
            vertex(pose, out, at.add(a).subtract(b), u1, v0, light, way);
            vertex(pose, out, at.add(a).add(b), u1, v1, light, way);
            vertex(pose, out, at.subtract(a).add(b), u0, v1, light, way);
        }
    }

    /** Dark inside a block, so a knot in a beam takes the light of the piece next to it. */
    private static int[] light(Level level, RopeSway rope, int n) {
        int[] light = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            BlockPos pos = BlockPos.containing(rope.resting(i));
            light[i] = level.getBlockState(pos).isSolidRender(level, pos) ? -1 : LevelRenderer.getLightColor(level, pos);
        }
        for (int i = 1; i <= n; i++) if (light[i] < 0) light[i] = light[i - 1];
        for (int i = n - 1; i >= 0; i--) if (light[i] < 0) light[i] = light[i + 1];
        for (int i = 0; i <= n; i++) if (light[i] < 0) light[i] = 0;
        return light;
    }

    private static Vec3 across(Vec3 along) {
        Vec3 side = along.cross(new Vec3(0, 1, 0));
        return side.lengthSqr() < 1.0e-3 ? new Vec3(1, 0, 0) : side.normalize();
    }

    private static void cord(PoseStack.Pose pose, VertexConsumer out, double half, Vec3[] at, int[] light) {
        int n = at.length - 1;
        Vec3[][] corners = new Vec3[n + 1][];
        for (int i = 0; i <= n; i++) {
            Vec3 along = at[Math.min(n, i + 1)].subtract(at[Math.max(0, i - 1)]).normalize(), side = across(along).scale(half), up = side.cross(along);
            corners[i] = new Vec3[] {side.add(up), up.subtract(side), side.add(up).scale(-1), side.subtract(up)};
        }
        double run = 0;
        for (int i = 0; i < n; i++) {
            double next = run + at[i].distanceTo(at[i + 1]);
            // The texture is one side wide and two sides long.
            float v0 = (float) (run / (half * 4)), v1 = (float) (next / (half * 4));
            for (int k = 0; k < 4; k++) {
                Vec3 a = corners[i][k], b = corners[i][(k + 1) % 4], c = corners[i + 1][(k + 1) % 4], d = corners[i + 1][k];
                Vec3 face = a.add(b).normalize();
                vertex(pose, out, at[i].add(a), 0, v0, light[i], face);
                vertex(pose, out, at[i].add(b), 1, v0, light[i], face);
                vertex(pose, out, at[i + 1].add(c), 1, v1, light[i + 1], face);
                vertex(pose, out, at[i + 1].add(d), 0, v1, light[i + 1], face);
            }
            run = next;
        }
    }

    private static void links(PoseStack.Pose pose, VertexConsumer out, double width, Vec3[] at, int[] light, Vec3 camera) {
        int n = at.length - 1;
        double[] run = new double[n + 1];
        for (int i = 1; i <= n; i++) run[i] = run[i - 1] + at[i].distanceTo(at[i - 1]);
        double bar = width * BAR, wanted = width * LONG - bar * 1.9;
        int count = Math.max(1, (int) Math.round(run[n] / wanted));
        // Whole links only: each a little nearer or further than it wants.
        double pitch = run[n] / count;
        double fine = FINE * width * FINE * width;
        int k = 1;
        Vec3 from = at[0];
        for (int i = 0; i < count; i++) {
            double end = (i + 1) * pitch;
            while (k < n && run[k] < end) k++;
            Vec3 to = i == count - 1 ? at[n] : at[k - 1].lerp(at[k], (end - run[k - 1]) / Math.max(1.0e-6, run[k] - run[k - 1]));
            Vec3 along = to.subtract(from).normalize(), side = across(along), up = side.cross(along);
            // Turned an eighth, so that no side of the chain is ever only edges.
            Vec3 one = side.add(up).scale(Math.sqrt(0.5)), other = side.subtract(up).scale(Math.sqrt(0.5));
            Vec3 middle = from.lerp(to, 0.5);
            int bright = light[Math.min(n, k)];
            if (middle.distanceToSqr(camera) < fine) {
                link(pose, out, middle, along, i % 2 == 0 ? one : other, i % 2 == 0 ? other : one, width, pitch + bar * 1.9, bar, bright);
            } else {
                float v = i % 2 * 0.5f;
                strip(pose, out, from, to, one.scale(width / 2), other, 0.5f, v, bright);
                strip(pose, out, from, to, other.scale(width / 2), one, 0.75f, v, bright);
            }
            from = to;
        }
    }

    /** Two long bars and two short ones between them. */
    private static void link(PoseStack.Pose pose, VertexConsumer out, Vec3 middle, Vec3 along, Vec3 wide, Vec3 thin, double width, double length, double bar, int light) {
        double b = bar / 2;
        for (int s = -1; s <= 1; s += 2) {
            box(pose, out, middle.add(wide.scale(s * (width / 2 - b))), along.scale(length / 2 - b), wide.scale(b), thin.scale(b), light);
            box(pose, out, middle.add(along.scale(s * (length / 2 - b))), wide.scale(width / 2 - bar * 0.7), along.scale(b), thin.scale(b), light);
        }
    }

    /** {@code x}, {@code y} and {@code z} reach from the middle to three of its faces. */
    private static void box(PoseStack.Pose pose, VertexConsumer out, Vec3 middle, Vec3 x, Vec3 y, Vec3 z, int light) {
        for (int s = -1; s <= 1; s += 2) {
            face(pose, out, middle.add(y.scale(s)), x, z, y.scale(s).normalize(), 0.5f, light);
            face(pose, out, middle.add(z.scale(s)), x, y, z.scale(s).normalize(), 0.5f, light);
            face(pose, out, middle.add(x.scale(s)), y, z, x.scale(s).normalize(), 0.12f, light);
        }
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, Vec3 middle, Vec3 x, Vec3 y, Vec3 way, float u, int light) {
        vertex(pose, out, middle.subtract(x).subtract(y), 0, 0, light, way);
        vertex(pose, out, middle.add(x).subtract(y), u, 0, light, way);
        vertex(pose, out, middle.add(x).add(y), u, 0.25f, light, way);
        vertex(pose, out, middle.subtract(x).add(y), 0, 0.25f, light, way);
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer out, Vec3 from, Vec3 to, Vec3 half, Vec3 way, float u, float v, int light) {
        // A texel in, or the far mipmap-less picture bleeds into its neighbour.
        float u0 = u + 0.002f, u1 = u + 0.248f, v0 = v + 0.002f, v1 = v + 0.498f;
        vertex(pose, out, from.subtract(half), u0, v0, light, way);
        vertex(pose, out, from.add(half), u1, v0, light, way);
        vertex(pose, out, to.add(half), u1, v1, light, way);
        vertex(pose, out, to.subtract(half), u0, v1, light, way);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 at, float u, float v, int light, Vec3 way) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, (float) way.x, (float) way.y, (float) way.z);
    }
}
