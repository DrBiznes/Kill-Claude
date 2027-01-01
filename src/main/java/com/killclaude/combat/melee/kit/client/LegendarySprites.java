package com.killclaude.combat.melee.kit.client;

import com.killclaude.KcIds;
import com.killclaude.combat.melee.kit.PixelArt;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The flat pixel-art sprites of the Legendary melee weapons ({@code textures/fx/legendary.png}, drawn by {@code art/fx/legendary_atlas.py}),
 * each in three colours of the weapon's own. A frame is {@link #begin}, any number of sprites, {@link #end}. Client thread only.
 */
public final class LegendarySprites {
    private LegendarySprites() {}

    /** The order is the order of the rows of the sheet. */
    public enum Row {
        ARC90, ARC120, ARC150, ARC180, ARC300, RING, HEAVY90, HEAVY120, HEAVY150, HEAVY180, HEAVY300, HEAVY_RING,
        THRUST, SPARK, POP, WAVE, COLUMN, SPIKE, CRACK, BOLT, BEAM, CUT, DROP, SPLASH,
        HAND0, HAND1, HAND2, HAND3, TRUNK, CLUMP, BARK, LEAF, KATANA, SHARD, SOLID
    }

    public static final int FRAMES = 8;
    private static final int ROWS = Row.values().length;
    /** The outer edge of an arc, as a share of half its cell. */
    public static final double ARC_EDGE = 0.96;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static final ResourceLocation TEXTURE = KcIds.id("textures/fx/legendary.png");
    private static final RenderType TYPE = RenderType.create("killclaude_legendary", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536,
            false, false, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));
    private static final ByteBufferBuilder MEMORY = new ByteBufferBuilder(1 << 16);

    private static BufferBuilder buffer;
    public static Vec3 eye = Vec3.ZERO, right = new Vec3(1, 0, 0), up = UP, look = new Vec3(0, 0, 1);
    public static boolean ownEyes;

    public static void begin(Camera camera) {
        eye = camera.getPosition();
        right = new Vec3(camera.getLeftVector()).scale(-1);
        up = new Vec3(camera.getUpVector());
        look = new Vec3(camera.getLookVector());
        ownEyes = !camera.isDetached();
        buffer = new BufferBuilder(MEMORY, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    public static void end() {
        MeshData mesh = buffer.build();
        if (mesh == null) return;
        RenderSystem.depthMask(true); // render types assume it is on; the weather pass can leave it off
        TYPE.draw(mesh);
    }

    /** Small things close to the eye thin out, so that they can be seen past. */
    public static float thin(Vec3 at, float alpha) {
        double near = ownEyes ? 1.9 : 1.2, d = at.distanceTo(eye);
        return d >= near ? alpha : alpha * (float) Math.max(0, (d - 0.5) / (near - 0.5));
    }

    /**
     * The part of a cell from {@code u0} to {@code u1} across and {@code v0} to {@code v1} up (each -1 to 1), on a piece whose middle is
     * {@code at} and whose half edges to the right and to the top are {@code x} and {@code y}. A colour below 0 is left out.
     */
    public static void part(Row row, int frame, Vec3 at, Vec3 x, Vec3 y, double u0, double v0, double u1, double v1, int core, int body, int edge, float alpha) {
        if (alpha < 0.1f) return;
        int f = Mth.clamp(frame, 0, FRAMES - 1);
        Vec3 a = at.add(x.scale(u0)).add(y.scale(v0)), b = at.add(x.scale(u1)).add(y.scale(v0));
        Vec3 c = at.add(x.scale(u1)).add(y.scale(v1)), d = at.add(x.scale(u0)).add(y.scale(v1));
        for (int layer = 0; layer < 3; layer++) {
            int rgb = layer == 0 ? core : layer == 1 ? body : edge;
            if (rgb < 0) continue;
            float width = FRAMES * 3, from = layer * FRAMES + f;
            float s0 = (from + (float) (u0 + 1) / 2) / width, s1 = (from + (float) (u1 + 1) / 2) / width;
            float t0 = (row.ordinal() + (float) (1 - v0) / 2) / ROWS, t1 = (row.ordinal() + (float) (1 - v1) / 2) / ROWS;
            vertex(a, s0, t0, rgb, alpha);
            vertex(b, s1, t0, rgb, alpha);
            vertex(c, s1, t1, rgb, alpha);
            vertex(d, s0, t1, rgb, alpha);
        }
    }

    public static void quad(Row row, int frame, Vec3 at, Vec3 x, Vec3 y, int core, int body, int edge, float alpha) {
        part(row, frame, at, x, y, -1, -1, 1, 1, core, body, edge, alpha);
    }

    /** Facing the camera, turned by {@code turn} radians. */
    public static void facing(Row row, int frame, Vec3 at, double half, double turn, int core, int body, int edge, float alpha) {
        Vec3 x = right.scale(Math.cos(turn)).add(up.scale(Math.sin(turn))).scale(half);
        Vec3 y = up.scale(Math.cos(turn)).subtract(right.scale(Math.sin(turn))).scale(half);
        quad(row, frame, at, x, y, core, body, edge, thin(at, alpha));
    }

    /** Standing on {@code foot}, turned about the upright to the camera. */
    public static void standing(Row row, int frame, Vec3 foot, double halfWidth, double height, int core, int body, int edge, float alpha) {
        Vec3 side = new Vec3(eye.z - foot.z, 0, foot.x - eye.x);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 middle = foot.add(0, height / 2, 0);
        quad(row, frame, middle, side.scale(halfWidth), UP.scale(height / 2), core, body, edge, thin(middle, alpha));
    }

    /** A direction across {@code along} that shows its flat side to the camera from {@code at}. */
    public static Vec3 across(Vec3 at, Vec3 along) {
        Vec3 side = along.cross(eye.subtract(at));
        return side.lengthSqr() < 1e-8 ? up : side.normalize();
    }

    /** One cell stretched from a to b (the cell's left to its right), turned to the camera. */
    public static void stretch(Row row, int frame, Vec3 a, Vec3 b, double half, int core, int body, int edge, float alpha) {
        Vec3 way = b.subtract(a), middle = a.add(way.scale(0.5));
        if (way.lengthSqr() < 0.01) return;
        quad(row, frame, middle, way.scale(0.5), across(middle, way).scale(half), core, body, edge, alpha);
    }

    /**
     * A strip from a to b of cells one after another, each {@code tile} long (the last one cut off). {@code side} is the direction across it,
     * or null for one turned to the camera.
     */
    public static void strip(Row row, int frame, Vec3 a, Vec3 b, double half, double tile, Vec3 side, int core, int body, int edge, float alpha) {
        Vec3 way = b.subtract(a);
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length);
        tile = Math.max(0.2, tile);
        for (double d = 0; d < length - 1e-3; d += tile) {
            double to = Math.min(length, d + tile);
            Vec3 middle = a.add(dir.scale(d + tile / 2));
            Vec3 across = side != null ? side : across(a.add(dir.scale((d + to) / 2)), dir);
            part(row, frame, middle, dir.scale(tile / 2), across.scale(half), -1, -1, (to - d) / tile * 2 - 1, 1,
                    core, body, edge, thin(a.add(dir.scale((d + to) / 2)), alpha));
        }
    }

    /**
     * The crescent sprite of a swing whose circle is round {@code middle}, out to {@code radius}: {@code ahead} is the way to the middle of
     * the arc and {@code across} the way to where the swing begins. The frame is how far the swing is.
     */
    public static void arc(Vec3 middle, Vec3 ahead, Vec3 across, double radius, double degrees, boolean heavy, int frame, int core, int body, int edge, float alpha) {
        int span = degrees >= 330 ? 5 : degrees >= 240 ? 4 : degrees >= 165 ? 3 : degrees >= 135 ? 2 : degrees >= 105 ? 1 : 0;
        Row row = Row.values()[(heavy ? Row.HEAVY90 : Row.ARC90).ordinal() + span];
        double half = radius / ARC_EDGE;
        quad(row, frame, middle, across.scale(half), ahead.scale(half), core, body, edge, alpha);
    }

    /** One flat rectangle of one colour. */
    public static void flat(Vec3 at, Vec3 halfX, Vec3 halfY, int rgb, float alpha) {
        quad(Row.SOLID, 0, at, halfX, halfY, rgb, -1, -1, alpha);
    }

    /** A drawing of a weapon's, flat, {@code x} to its right and {@code y} to its top; {@code from} of its height, from its foot, is hidden. */
    public static void drawing(PixelArt art, int core, int body, int edge, Vec3 middle, Vec3 x, Vec3 y, double pixel, double from, float alpha) {
        double left = -art.width() * pixel / 2, top = art.height() * pixel / 2;
        for (int row = 0; row < art.height(); row++) {
            double high = (art.height() - row - 0.5) * pixel;
            if (high < from) continue;
            String line = art.rows()[row];
            for (int i = 0; i < line.length(); ) {
                char c = line.charAt(i);
                int end = i + 1;
                while (end < line.length() && line.charAt(end) == c) end++;
                int rgb = switch (c) {
                    case 'c' -> core;
                    case 'b' -> body;
                    case 'e' -> edge;
                    case 'k' -> 0x0B0E15;
                    case 'w' -> 0xFFFFFF;
                    case 'g' -> 0x969CA3;
                    case 'd' -> 0x454B52;
                    default -> -1;
                };
                if (rgb >= 0) {
                    Vec3 at = middle.add(x.scale(left + (i + end) * pixel / 2)).add(y.scale(top - (row + 0.5) * pixel));
                    flat(at, x.scale((end - i) * pixel / 2), y.scale(pixel / 2), rgb, thin(at, alpha));
                }
                i = end;
            }
        }
    }

    private static void vertex(Vec3 p, float u, float v, int rgb, float alpha) {
        buffer.addVertex((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v)
                .setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(alpha, 0, 1) * 245));
    }
}
