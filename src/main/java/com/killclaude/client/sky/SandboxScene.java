package com.killclaude.client.sky;

import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Round The Sandbox (docs/SKIES.md §3): the garden it stands in, as big as it is for somebody ten centimetres tall. A fence, trees, the house, and
 * a cat on the fence. Now and then the wind picks up sand.
 */
final class SandboxScene extends Scene {
    /** Local height of the lawn, and how far out the boards stand. */
    private static final double LAWN = 60, BOARDS = Sandbox.FRAME + 6, FENCE = 430, END = 900;
    private static final int GRASS = 0x6DA13F, GRASS2 = 0x7BB04A, EARTH = 0x6B4A2F, PLANK = 0xF3EFE4, BARK = 0x6E4A2C, LEAVES = 0x4C8A36, LEAVES2 = 0x5B9A3E, BRICK = 0xC8694B, WALL = 0xF2DDB0, ROOF = 0x9C4433, GLASS = 0x9CC9E8, FRAME = 0xFBF8EE, FUR = 0x4A4A52;
    private static final Vec3 CAT = new Vec3(170, LAWN + 84, -FENCE);
    private static final Vec3 DUSTY = new Vec3(0.88, 0.75, 0.53), GRAINS = new Vec3(0.97, 0.88, 0.68);

    private final FarLevel level = new FarLevel("sandbox", new Vector3f(1, 1, 1));
    private final HighClouds clouds = new HighClouds(0x5A2D, 420, 0.34f, 0.06f);
    private final Flakes sand = new Flakes(new Flakes.Kind(26, 0.045f, 0.32f, 0, true), 3600, 0x5A4DL);
    private final Dust dust = new Dust(0xD15L);
    private @Nullable VertexBuffer garden, tail;

    SandboxScene() {
        super(Sandbox.ORIGIN, 400, 400);
    }

    @Override
    float[] reach(Vec3 eye, float seen) {
        double gust = Skies.strength(Weather.SAND);
        // The furthest thing to walk to stays in sight.
        return new float[] {(float) Mth.lerp(gust, 220, 60), (float) Mth.lerp(gust, 1300, 480)};
    }

    /** The air itself turns to sand. */
    @Override
    Vec3 haze(Vec3 eye) {
        Vec3 calm = Vec3.fromRGB24(Minecraft.getInstance().level.getBiome(BlockPos.containing(eye)).value().getFogColor());
        return calm.lerp(DUSTY, 0.85 * gust());
    }

    @Override
    void behind(Frame frame) {
        if (garden == null) {
            garden = garden();
            tail = new FarMesh().box(-3, -4, -3, 3, 2, 3, FUR).box(-3, -10, -3, 3, -4, 3, FUR).done();
        }
        Backdrop drop = Backdrop.behind(frame, (float) (END * 1.45));
        clouds.draw(drop, frame, frame.level().getCloudColor(0), 0.92);
        float dust = (float) Skies.strength(Weather.SAND);
        drop.haze(300 - 260 * dust, 1900 - 700 * dust).tint(1, 1, 1, 1).draw(garden, origin.x, origin.y, origin.z);
        // Its tail hangs over the fence and swings, a piece at a time.
        for (int i = 0; i < 6; i++) drop.draw(tail, origin.x + CAT.x + 32 + Math.sin(frame.time() * 0.045 - i * 0.5) * i * 2.2, origin.y + CAT.y - i * 8, origin.z + CAT.z + 9);
        drop.done();
        Dust.sky(frame, gust(), DUSTY);
        level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void veil(Frame frame) {
        double gust = gust();
        Vec3 wind = new Vec3(0.28 + 0.4 * gust, -0.02, 0.1 + 0.16 * gust);
        dust.draw(frame, gust, wind, DUSTY);
        sand.draw(frame, 0.03 + 0.97 * gust, wind, GRAINS, (float) (0.4 + 0.45 * gust));
    }

    /** 0 while it is calm, 1 in a sandstorm. */
    private static double gust() {
        return Mth.clamp((Skies.strength(Weather.SAND) - Weather.SAND.least) / (1 - Weather.SAND.least), 0, 1);
    }

    private static VertexBuffer garden() {
        FarMesh out = new FarMesh();
        lawn(out);
        fence(out);
        house(out, -250, -640);
        tree(out, 330, -300, 150, 88);
        tree(out, -360, 180, 118, 70);
        tree(out, 300, 340, 132, 78);
        sunflowers(out);
        swing(out, 270, -40);
        cat(out);
        // A ball somebody forgot, and a watering can.
        for (int k = -6; k < 6; k++) {
            double r = 30 * Math.sqrt(1 - Math.pow((k + 0.5) / 6, 2)), y = LAWN + 30 + k * 5;
            out.box(-232 - r, y, 226 - r * 0.6, -232 + r, y + 5, 226 + r * 0.6, k % 4 < 2 && k % 4 > -3 ? 0xE8534A : 0xF7F3EA).box(-232 - r * 0.6, y, 226 - r, -232 + r * 0.6, y + 5, 226 + r, k % 4 < 2 && k % 4 > -3 ? 0xE8534A : 0xF7F3EA);
        }
        out.box(20, LAWN, 236, 66, LAWN + 44, 276, 0x4FA39A).box(66, LAWN + 12, 252, 84, LAWN + 20, 260, 0x4FA39A).box(80, LAWN + 20, 252, 98, LAWN + 46, 260, 0x4FA39A).box(94, LAWN + 44, 246, 104, LAWN + 58, 266, 0x3D857D)
                .box(4, LAWN + 36, 253, 20, LAWN + 41, 259, 0x3D857D).box(4, LAWN + 10, 253, 9, LAWN + 41, 259, 0x3D857D).box(4, LAWN + 8, 253, 20, LAWN + 13, 259, 0x3D857D);
        return out.done();
    }

    /** Mown in stripes, with the hole the box stands in: its earth is what you see where the canyon runs out. */
    private static void lawn(FarMesh out) {
        int tile = 50;
        for (int x = -(int) END; x < END; x += tile) for (int z = -(int) END; z < END; z += tile) {
            double x0 = x, x1 = x + tile, z0 = z, z1 = z + tile;
            int color = Math.floorMod(x / tile, 2) == 0 ? GRASS : GRASS2;
            boolean hole = x1 > -BOARDS && x0 < BOARDS && z1 > -BOARDS && z0 < BOARDS;
            if (!hole) out.top(x0, z0, x1, z1, LAWN, color);
        }
        // The rest between the tiles and the boards.
        double in = BOARDS, edge = Math.ceil(BOARDS / tile) * tile;
        out.top(-edge, -edge, edge, -in, LAWN, GRASS);
        out.top(-edge, in, edge, edge, LAWN, GRASS);
        out.top(-edge, -in, -in, in, LAWN, GRASS);
        out.top(in, -in, edge, in, LAWN, GRASS);
        out.south(-in, in, -60, LAWN, -in, EARTH);
        out.north(-in, in, -60, LAWN, in, EARTH);
        out.east(-in, -60, LAWN, -in, in, EARTH);
        out.west(in, -60, LAWN, -in, in, EARTH);
        out.top(-in, -in, in, in, -60, EARTH);
        // Longer grass, as high as a house to you.
        for (int i = 0; i < 900; i++) {
            double a = Noise.at(11, i * 1.7, 0, 0) * 40, r = BOARDS * 1.45 + Noise.at(12, i * 1.7, 0, 0) * 330, x = Math.cos(a) * r, z = Math.sin(a) * r, h = 8 + Noise.at(13, i * 1.7, 0, 0) * 22;
            if (Math.max(Math.abs(x), Math.abs(z)) < BOARDS + 6) continue;
            out.box(x - 1.6, LAWN, z - 1.6, x + 1.6, LAWN + h, z + 1.6, i % 3 == 0 ? LEAVES2 : GRASS);
            out.box(x + 1.6, LAWN, z - 1, x + 4, LAWN + h * 0.6, z + 1.4, GRASS2);
            if (i % 9 == 0) out.box(x - 5, LAWN + h, z - 5, x + 5, LAWN + h + 3, z + 5, 0xFFFFFF).box(x - 2, LAWN + h + 3, z - 2, x + 2, LAWN + h + 4.5, z + 2, 0xF4C542);
        }
    }

    /** White pickets on all four sides. The house stands behind the northern one. */
    private static void fence(FarMesh out) {
        for (double at = -FENCE; at < FENCE; at += 26) for (int side = 0; side < 4; side++) {
            double off = side % 2 == 0 ? -FENCE : FENCE;
            for (int k = 0; k < 4; k++) {
                // A picket, narrower at its top.
                double low = k == 0 ? LAWN : LAWN + 68 + k * 4, high = LAWN + 72 + k * 4, in = k == 0 ? 0 : k * 2.4;
                if (side < 2) out.box(at + in, low, off - 2, at + 18 - in, high, off + 2, PLANK);
                else out.box(off - 2, low, at + in, off + 2, high, at + 18 - in, PLANK);
            }
        }
        for (double y : new double[] {LAWN + 18, LAWN + 50}) for (int s = -1; s <= 1; s += 2) {
            out.box(-FENCE, y, s * (FENCE + 4) - 2, FENCE, y + 8, s * (FENCE + 4) + 2, 0xDDD8CB);
            out.box(s * (FENCE + 4) - 2, y, -FENCE, s * (FENCE + 4) + 2, y + 8, FENCE, 0xDDD8CB);
        }
    }

    private static void house(FarMesh out, double x, double z) {
        double w = 200, d = 90, y = LAWN, h = 190, face = z + d;
        out.box(x - w, y, z - d, x + w, y + 24, z + d + 3, BRICK).box(x - w, y + 24, z - d, x + w, y + h, z + d, WALL);
        for (int k = 0; k < 12; k++) out.box(x - w - 14, y + h + k * 9, z - d - 18 + k * 9, x + w + 14, y + h + 9 + k * 9, z + d + 18 - k * 9, k % 2 == 0 ? ROOF : 0xA84C39);
        out.box(x + 90, y + h + 40, z - 20, x + 126, y + h + 140, z + 10, BRICK).box(x + 86, y + h + 140, z - 24, x + 130, y + h + 148, z + 14, 0x8D8D90);
        for (double wx : new double[] {-150, -62, 100}) for (double wy : new double[] {52, 126}) {
            out.box(x + wx, y + wy, face, x + wx + 48, y + wy + 46, face + 3, FRAME);
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) out.box(x + wx + 4 + i * 21, y + wy + 4 + j * 20, face + 3, x + wx + 23 + i * 21, y + wy + 22 + j * 20, face + 4, GLASS);
            out.box(x + wx - 4, y + wy - 12, face, x + wx + 52, y + wy, face + 12, 0x7A4B2C);
            for (int f = 0; f < 5; f++) out.box(x + wx + f * 11, y + wy, face + 3, x + wx + 8 + f * 11, y + wy + 8, face + 11, f % 2 == 0 ? 0xE8534A : 0xF4C542);
        }
        // The back door stands open a crack, with its light on. Somebody will call them in for dinner.
        out.box(x + 8, y, face, x + 66, y + 104, face + 4, FRAME).box(x + 14, y + 8, face + 4, x + 60, y + 98, face + 6, 0x3F7D6E).box(x + 14, y + 8, face + 6, x + 24, y + 98, face + 7, 0xFFE7A8).box(x - 6, y, face, x + 80, y + 8, face + 40, 0xB9B4AA);
    }

    private static void tree(FarMesh out, double x, double z, double trunk, double crown) {
        out.box(x - 16, LAWN, z - 16, x + 16, LAWN + trunk + 20, z + 16, BARK).box(x - 24, LAWN, z - 10, x + 24, LAWN + 16, z + 10, BARK).box(x - 10, LAWN, z - 24, x + 10, LAWN + 12, z + 24, BARK)
                .box(x + 10, LAWN + trunk * 0.7, z - 6, x + 60, LAWN + trunk * 0.7 + 12, z + 6, BARK);
        out.ball(x, LAWN + trunk + crown * 0.55, z, crown, crown * 0.7, 13, LEAVES).ball(x + crown * 0.7, LAWN + trunk + crown * 0.2, z + crown * 0.2, crown * 0.55, crown * 0.42, 13, LEAVES2)
                .ball(x - crown * 0.65, LAWN + trunk + crown * 0.35, z - crown * 0.3, crown * 0.6, crown * 0.45, 13, LEAVES2);
    }

    /** In a row along the eastern fence, looking at the box. */
    private static void sunflowers(FarMesh out) {
        for (int i = 0; i < 7; i++) {
            double z = 60 + i * 44, x = FENCE - 26, h = 104 + Noise.at(5, i * 2.3, 0, 0) * 50, y = LAWN + h;
            out.box(x - 2.5, LAWN, z - 2.5, x + 2.5, y, z + 2.5, 0x57883A).box(x - 4, LAWN + h * 0.45, z, x + 2, LAWN + h * 0.45 + 4, z + 22, LEAVES2).box(x - 4, LAWN + h * 0.6, z - 22, x + 2, LAWN + h * 0.6 + 4, z, LEAVES2);
            out.box(x - 5, y - 18, z - 10, x - 1, y + 18, z + 10, 0xF4C542).box(x - 5, y - 10, z - 18, x - 1, y + 10, z + 18, 0xF4C542).box(x - 5, y - 14, z - 14, x - 1, y + 14, z + 14, 0xE8B02E).box(x - 8, y - 8, z - 8, x - 4, y + 8, z + 8, 0x5A3A20);
        }
    }

    private static void swing(FarMesh out, double x, double z) {
        for (int s = -1; s <= 1; s += 2) for (int leg = -1; leg <= 1; leg += 2) for (int k = 0; k < 10; k++) out.box(x + leg * (30 - k * 3) - 3, LAWN + k * 13, z + s * 58 - 3, x + leg * (30 - k * 3) + 3, LAWN + 13 + k * 13, z + s * 58 + 3, 0xC2453A);
        out.box(x - 4, LAWN + 128, z - 62, x + 4, LAWN + 136, z + 62, 0xC2453A);
        for (int s = -1; s <= 1; s += 2) out.box(x - 0.8, LAWN + 34, z + s * 14 - 0.8, x + 0.8, LAWN + 128, z + s * 14 + 0.8, 0xB9B4AA);
        out.box(x - 8, LAWN + 30, z - 18, x + 8, LAWN + 34, z + 18, 0x3E6FB5);
    }

    /** Asleep on top of the northern fence, with its face to the box. */
    private static void cat(FarMesh out) {
        double x = CAT.x, y = CAT.y, z = CAT.z;
        out.box(x - 30, y, z - 10, x + 34, y + 24, z + 10, FUR).box(x - 22, y + 24, z - 8, x + 28, y + 29, z + 8, FUR);
        out.box(x - 52, y + 2, z - 10, x - 28, y + 24, z + 14, FUR).box(x - 51, y + 24, z - 2, x - 44, y + 32, z + 4, FUR).box(x - 36, y + 24, z - 2, x - 29, y + 32, z + 4, FUR);
        out.box(x - 48, y + 13, z + 14, x - 43, y + 14.5, z + 15, 0x17171A).box(x - 37, y + 13, z + 14, x - 32, y + 14.5, z + 15, 0x17171A).box(x - 42, y + 8, z + 14, x - 38, y + 11, z + 15.5, 0xE79AA3).box(x - 45, y + 3, z + 14, x - 35, y + 8, z + 15, 0xE9E6E0);
        out.box(x - 26, y - 14, z + 8, x - 18, y + 4, z + 14, 0xE9E6E0);
    }
}
