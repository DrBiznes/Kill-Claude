package com.killclaude.client.sky;

import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Round The Terraces (docs/SKIES.md §2): the sea of clouds, and out of it other garden mountains on every side, with trees, falls and a house or
 * two. A balloon goes round. Now and then a light shower passes, and leaves a rainbow.
 */
final class TerracesScene extends Scene {
    private static final int CELL = 7;
    private static final int GRASS = 0x7FAE4E, MOSS = 0x5F8F43, BLOSSOM = 0xF0A9CB, LEAVES = 0x3F6E36, TRUNK = 0x4A3130, WALL = 0xF1E7D3, ROOF = 0xB3553C, FALL = 0x9ED8EE;
    /** The mountains: x and z in the site, how wide, how high over the clouds. */
    private static final double[][] PEAKS = {{-430, -250, 95, 120}, {-560, 60, 120, 78}, {-380, 330, 70, 52}, {-60, 520, 110, 70}, {330, 400, 80, 96}, {540, 120, 105, 62}, {450, -230, 85, 150}, {150, -520, 130, 175}, {-230, -540, 90, 98}};
    /** The sky's arc: opposite the sun, as real ones are. Colours from outside to inside. */
    private static final int[] BOW = {0xF26B5E, 0xF5A256, 0xF6E27A, 0x8FD67E, 0x6FB5EE, 0x9A83DC};
    private static final float BOW_FAR = 90, BOW_WIDE = 0.74f, BOW_BAND = 0.016f;

    private final FarLevel level = new FarLevel("terraces", new Vector3f(1, 1, 1));
    private final CloudSea sea = new CloudSea();
    private final HighClouds clouds = new HighClouds(0x7E44, 300, 0.3f, 0.05f);
    private final Flakes rain = new Flakes(new Flakes.Kind(20, 0.025f, 0.75f, 0, true), 1500, 0x4A1L);
    private final Flakes petals = new Flakes(new Flakes.Kind(24, 0.12f, 0, 0.9f, true), 160, 0x9E7L);
    private @Nullable VertexBuffer peaks, balloon;

    TerracesScene() {
        super(Terraces.ORIGIN, 400, 400);
    }

    @Override
    float[] reach(Vec3 eye, float seen) {
        return new float[] {130, 850};
    }

    @Override
    void behind(Frame frame) {
        if (peaks == null) {
            peaks = peaks();
            balloon = balloon();
        }
        Vec3 white = frame.level().getCloudColor(0);
        Backdrop drop = Backdrop.behind(frame, HighClouds.REACH);
        clouds.draw(drop, frame, white, 0.8);
        drop.haze(200, 1250).tint(1, 1, 1, 1).draw(peaks, origin.x, CloudSea.LEVEL, origin.z);
        // Once round in about twenty minutes.
        double way = frame.time() * 0.00026;
        drop.haze(200, 1250).draw(balloon, origin.x + Math.cos(way) * 330, CloudSea.LEVEL + 118 + 8 * Math.sin(frame.time() * 0.008), origin.z + Math.sin(way) * 330);
        sea.behind(drop, frame, white);
        drop.done();
        double wet = Skies.strength(Weather.SHOWER), was = Skies.strengthAt(Weather.SHOWER, frame.time() - 700);
        bow(frame, (float) Math.min(1, Math.max(wet * 0.6, was)) * 0.42f);
        level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void among(Frame frame) {
        sea.among(frame, frame.level().getCloudColor(0));
    }

    @Override
    void veil(Frame frame) {
        double wet = Skies.strength(Weather.SHOWER);
        rain.draw(frame, wet, new Vec3(-0.1, -0.95, 0.04), new Vec3(0.82, 0.92, 1), 0.42f);
        petals.draw(frame, 1 - wet * 0.7, new Vec3(-0.045, -0.028, 0.02), new Vec3(1, 0.76, 0.87), 0.9f);
    }

    private void bow(Frame frame, float alpha) {
        if (alpha < 0.01f) return;
        double turn = frame.level().getTimeOfDay(0) * Mth.TWO_PI;
        // The sun's way is east to west. Its foot points stand a little under the horizon, behind the clouds.
        Vec3 away = new Vec3(Math.sin(turn), 0, 0.25).normalize(), side = new Vec3(-away.z, 0, away.x);
        // Laid over the sky, not added to it: added to a bright sky, every colour turns white.
        Paint.start(false);
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = 48;
        for (int band = 0; band < BOW.length; band++) for (int i = 0; i < steps; i++) for (int c = 0; c < 4; c++) {
            float a = Mth.PI * (i + (c == 1 || c == 2 ? 1 : 0)) / steps, r = BOW_WIDE - (band + (c >= 2 ? 1 : 0)) * BOW_BAND;
            Vec3 at = away.scale(Mth.cos(r)).add(side.scale(Mth.sin(r) * Mth.cos(a))).add(0, Mth.sin(r) * Mth.sin(a), 0).scale(BOW_FAR);
            float up = Mth.clamp(Mth.sin(a) * 2.2f - 0.1f, 0, 1);
            out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor((BOW[band] >> 16 & 255) / 255f, (BOW[band] >> 8 & 255) / 255f, (BOW[band] & 255) / 255f, alpha * up);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        Paint.end();
        RenderSystem.enableDepthTest();
    }

    /** Height over the clouds of one mountain at a place, or 0: steep sides, and a few wide terraces at heights of their own. */
    private static int height(int which, double x, double z) {
        double[] p = PEAKS[which];
        double bend = Noise.fbm(0x9EA + which, x / 48, z / 48, 3) - 0.5, d = Math.hypot(x - p[0], z - p[1]) / p[2] + bend * 1.5;
        if (d > 1) return 0;
        // A shoulder to one side, a crag on the other.
        double lean = Noise.at(0x51DE + which, x / 70, 0.5, z / 70), h = p[3] * Math.pow(1 - Math.max(0, d), 0.6) * (0.55 + 0.75 * lean), step = 17 + which * 5 % 13;
        return (int) (Math.floor(h / step + 0.35) * step + h % 6 * 0.5 + 3);
    }

    private static VertexBuffer peaks() {
        FarMesh out = new FarMesh();
        for (int which = 0; which < PEAKS.length; which++) {
            double[] p = PEAKS[which];
            int reach = (int) (p[2] * 1.6 / CELL), summit = 0;
            double sx = p[0], sz = p[1];
            for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) {
                double x = p[0] + i * CELL, z = p[1] + j * CELL;
                int h = height(which, x + CELL / 2.0, z + CELL / 2.0);
                if (h == 0) continue;
                if (h > summit) {
                    summit = h;
                    sx = x;
                    sz = z;
                }
                double roll = Noise.at(0x7EE + which, i * 3.7, 0.5, j * 3.7);
                out.top(x, z, x + CELL, z + CELL, h, roll > 0.6 ? MOSS : GRASS);
                cliff(out, which, x, z, h, i, j);
                if (roll < 0.24 && h > 8) tree(out, x + 3.5, h, z + 3.5, Noise.at(0x7EF, i, 0, j) > 0.4 ? BLOSSOM : LEAVES);
            }
            // Somebody lives on every other one.
            if (which % 2 == 0) {
                out.box(sx - 5, summit, sz - 5, sx + 11, summit + 10, sz + 9, WALL);
                for (int k = 0; k < 4; k++) out.box(sx - 7 + k * 2.4, summit + 10 + k * 2.4, sz - 7, sx + 13 - k * 2.4, summit + 12.4 + k * 2.4, sz + 11, ROOF);
                if (which % 4 == 0) out.box(sx + 11, summit, sz - 3, sx + 19, summit + 30, sz + 5, WALL).box(sx + 9.5, summit + 30, sz - 4.5, sx + 20.5, summit + 34, sz + 6.5, ROOF).box(sx + 12, summit + 34, sz - 2, sx + 18, summit + 40, sz + 4, ROOF);
            }
        }
        return out.done();
    }

    /** White rock with gray bands, and here and there water that falls into the clouds. */
    private static void cliff(FarMesh out, int which, double x, double z, int h, int i, int j) {
        boolean wet = Noise.at(0xFA11 + which, i / 1.4, 0.5, j / 1.4) > 0.83;
        for (int side = 0; side < 4; side++) {
            int dx = side == 0 ? 1 : side == 1 ? -1 : 0, dz = side == 2 ? 1 : side == 3 ? -1 : 0;
            int next = height(which, x + CELL / 2.0 + dx * CELL, z + CELL / 2.0 + dz * CELL), low = next == 0 ? -34 : next;
            for (int y = low; y < h; ) {
                int up = Math.min(h, Math.floorDiv(y, 7) * 7 + 7), color = wet && h - low > 12 ? FALL : up == h ? 0x7D9459 : Math.floorMod(Math.floorDiv(y, 7) + which, 3) == 0 ? 0xC9C6C2 : 0xE6E3DC;
                switch (side) {
                    case 0 -> out.east(x + CELL, y, up, z, z + CELL, color);
                    case 1 -> out.west(x, y, up, z, z + CELL, color);
                    case 2 -> out.south(x, x + CELL, y, up, z + CELL, color);
                    default -> out.north(x, x + CELL, y, up, z, color);
                }
                y = up;
            }
        }
    }

    private static void tree(FarMesh out, double x, double y, double z, int crown) {
        out.box(x - 0.8, y, z - 0.8, x + 0.8, y + 7, z + 0.8, TRUNK).box(x - 5, y + 6, z - 5, x + 5, y + 10, z + 5, crown).box(x - 3, y + 10, z - 3, x + 3, y + 13, z + 3, crown);
    }

    /** In Claude's colours, with a basket. */
    private static VertexBuffer balloon() {
        FarMesh out = new FarMesh();
        for (int k = -7; k < 7; k++) {
            double y = k * 3, r = 20 * Math.sqrt(1 - Math.pow((k + 0.5) / 7, 2)) * (k < 0 ? 1 + k * 0.045 : 1);
            int color = Math.floorMod(k, 4) < 2 ? 0xD97757 : 0xF6EBDD;
            out.box(-r, y, -r * 0.6, r, y + 3, r * 0.6, color).box(-r * 0.6, y, -r, r * 0.6, y + 3, r, color);
        }
        for (int c = 0; c < 4; c++) out.box((c & 1) * 6 - 3.3, -31, (c & 2) * 3 - 3.3, (c & 1) * 6 - 2.7, -21, (c & 2) * 3 - 2.7, TRUNK);
        return out.box(-4, -36, -4, 4, -31, 4, 0x8A5A33).done();
    }
}
