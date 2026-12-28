package com.killclaude.client.sky;

import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Round the way home and the last fight (docs/SKIES.md §5): the last hour of light, and far out, over the sea of clouds, a piece of every
 * world the run went through. The way ahead, to the north, stays empty for Claude's own island.
 */
final class HomewardScene extends Scene {
    /** What an island is a piece of. A new layer gets one here. */
    private enum Piece { GARDEN, SANDBOX, ICE, VAULT, CRUMB }

    /** @param up how high over the clouds its ground lies */
    private record Island(Piece piece, double x, double up, double z, double wide) {}

    private static final Vec3 EVENING = new Vec3(1, 0.8, 0.76);
    private static final int CELL = 6;
    private static final float REACH = 1500;
    private static final int ROCK = 0x8B7C74, ROCK2 = 0x75685F, GRASS = 0x7C9C4C, MOSS = 0x66873F, CLIFF = 0xE3DED4, BLOSSOM = 0xEFA6C8, LEAVES = 0x44702F, TRUNK = 0x4A3130, WALL = 0xF1E7D3, ROOF = 0xB3553C, LAMP = 0xFFD98A,
            SAND = 0xE2CF9A, SAND2 = 0xD6C088, BOARD = 0xA85A33, RED = 0xD9483E, TEAL = 0x3F9C93, SNOW = 0xF3F6FA, ICE = 0x9CC3EA, ICE2 = 0x7FA9DA, PRISM = 0x3F7F72, PRISM2 = 0x5B9C90, COPPER = 0xB8674A, PATINA = 0x5FA58C, GOLD = 0xF2C14E, WATER = 0x7CC3DE;

    private final CloudSea sea = new CloudSea(true);
    private final HighClouds clouds = new HighClouds(0x40AD, 320, 0.45f, 0.04f);
    private final Island[] islands;
    private @Nullable VertexBuffer mesh;

    private HomewardScene(BlockPos middle, double alongX, double alongZ, Island... islands) {
        super(middle, alongX, alongZ);
        this.islands = islands;
    }

    /** Along both sides of the road, and behind it. From any step of it two or three are in sight. */
    static HomewardScene road(BlockPos middle) {
        return new HomewardScene(middle, 400, 530,
                new Island(Piece.GARDEN, 400, 46, 330, 84), new Island(Piece.SANDBOX, -390, 38, 180, 76), new Island(Piece.ICE, 430, 34, -60, 88), new Island(Piece.VAULT, -420, 42, -230, 80),
                new Island(Piece.GARDEN, -500, 60, 560, 96), new Island(Piece.SANDBOX, 470, 52, -430, 70), new Island(Piece.ICE, -470, 48, -640, 78), new Island(Piece.VAULT, 210, 40, 900, 74),
                new Island(Piece.CRUMB, 300, 60, 150, 24), new Island(Piece.CRUMB, -320, 74, -20, 30), new Island(Piece.CRUMB, 330, 52, -270, 22), new Island(Piece.CRUMB, -310, 44, -430, 26), new Island(Piece.CRUMB, -160, 66, 760, 34),
                new Island(Piece.CRUMB, 360, 70, 560, 28));
    }

    /** All round the last town. */
    static HomewardScene town(BlockPos middle) {
        return new HomewardScene(middle, 400, 400,
                new Island(Piece.GARDEN, 330, 44, 300, 84), new Island(Piece.SANDBOX, -440, 34, 150, 78), new Island(Piece.ICE, 420, 40, -190, 86), new Island(Piece.VAULT, -300, 46, -370, 80), new Island(Piece.GARDEN, -260, 70, 480, 66),
                new Island(Piece.CRUMB, 60, 60, 430, 30), new Island(Piece.CRUMB, 390, 74, 60, 24), new Island(Piece.CRUMB, 120, 50, -440, 34), new Island(Piece.CRUMB, -390, 66, -90, 26), new Island(Piece.CRUMB, -60, 78, -480, 22));
    }

    @Override
    void behind(Frame frame) {
        if (mesh == null) mesh = build();
        Vec3 color = frame.level().getCloudColor(0).multiply(EVENING);
        Backdrop drop = Backdrop.behind(frame, REACH);
        clouds.draw(drop, frame, color, 0.85);
        drop.haze(150, 1500).tint(1, 0.9, 0.86, 1).draw(mesh, origin.x, CloudSea.LEVEL, origin.z);
        sea.behind(drop, frame, color);
        drop.done();
    }

    @Override
    void among(Frame frame) {
        sea.among(frame, frame.level().getCloudColor(0).multiply(EVENING));
    }

    private VertexBuffer build() {
        FarMesh out = new FarMesh();
        for (int i = 0; i < islands.length; i++) {
            Island land = islands[i];
            ground(out, land, 0x15A + i * 31L);
            double x = land.x, y = land.up, z = land.z;
            switch (land.piece) {
                case GARDEN -> garden(out, x, y, z, land.wide, i);
                case SANDBOX -> sandbox(out, x, y, z, land.wide);
                case ICE -> ice(out, x, y, z, land.wide);
                case VAULT -> vault(out, x, y, z);
                case CRUMB -> tree(out, x, y + top(land, 0x15A + i * 31L, x, z), z, i % 2 == 0 ? BLOSSOM : LEAVES);
            }
        }
        return out.done();
    }

    /** How far inside the island's edge a place is: 1 in its middle, 0 or less outside. */
    private static double inside(Island land, long seed, double x, double z) {
        double dx = Math.abs(x - land.x), dz = Math.abs(z - land.z);
        if (land.piece == Piece.SANDBOX) return 1 - Math.max(dx, dz) / (land.wide * 0.85);
        return 1 - Math.hypot(dx, dz) / land.wide - (Noise.fbm(seed, x / 30, z / 30, 2) - 0.5) * 0.9;
    }

    /** The ground over the island's own level. Only where {@link #inside} is over 0. */
    private static double top(Island land, long seed, double x, double z) {
        double in = Math.min(1, inside(land, seed, x, z)), rough = Noise.fbm(seed + 7, x / 26, z / 26, 3);
        return switch (land.piece) {
            case GARDEN -> Math.floor(in * 5.2 + rough) * 13;
            case SANDBOX -> 6 + Math.round(rough * 6) * 2;
            case ICE -> Math.floor(Math.max(0, in - 0.12) * 4 + rough * 1.6) * 11;
            case VAULT -> Math.round((1 - in) * (1 - in) * 4 + rough * 3) * 3;
            case CRUMB -> Math.round(in * 4 + rough) * 2;
        };
    }

    private static double bottom(Island land, long seed, double x, double z) {
        double in = Math.min(1, inside(land, seed, x, z));
        return -4 - Math.round(Math.pow(Math.max(0, in), 0.8) * land.wide * 0.8 / 6 + Noise.fbm(seed + 9, x / 16, z / 16, 2) * 3) * 6;
    }

    /** Its columns, without the sides between two that touch. */
    private static void ground(FarMesh out, Island land, long seed) {
        int reach = (int) (land.wide * 1.45 / CELL);
        for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) {
            double x = land.x + i * CELL, z = land.z + j * CELL;
            if (inside(land, seed, x, z) <= 0) continue;
            double high = land.up + top(land, seed, x, z), low = land.up + bottom(land, seed, x, z), x1 = x + CELL, z1 = z + CELL;
            double roll = Noise.at(seed + 3, i * 3.7, 0.5, j * 3.7);
            int cover = switch (land.piece) {
                case GARDEN, CRUMB -> roll > 0.6 ? MOSS : GRASS;
                case SANDBOX, VAULT -> roll > 0.6 ? SAND2 : SAND;
                case ICE -> SNOW;
            };
            out.top(x, z, x1, z1, high, cover);
            out.under(x, z, x1, z1, low, 0x5A4E4A);
            for (int side = 0; side < 4; side++) {
                double nx = x + (side == 0 ? CELL : side == 1 ? -CELL : 0), nz = z + (side == 2 ? CELL : side == 3 ? -CELL : 0);
                boolean open = inside(land, seed, nx, nz) <= 0;
                double nextHigh = open ? low : land.up + top(land, seed, nx, nz), nextLow = open ? high : land.up + bottom(land, seed, nx, nz);
                if (nextHigh < high) wall(out, land, side, x, z, Math.max(low, nextHigh), high);
                if (!open && nextLow > low) wall(out, land, side, x, z, low, Math.min(high, nextLow));
            }
        }
    }

    /** One side of a column, in bands of rock with the layer's own on top. */
    private static void wall(FarMesh out, Island land, int side, double x, double z, double low, double high) {
        for (double y = low; y < high; ) {
            double up = Math.min(high, Math.floor(y / 6) * 6 + 6);
            boolean band = Math.floorMod((int) Math.floor(y / 6), 3) == 0, deep = y < land.up - 8;
            int color = deep ? band ? ROCK2 : ROCK : switch (land.piece) {
                case GARDEN, CRUMB -> up == high ? MOSS : CLIFF;
                case SANDBOX -> SAND2;
                case ICE -> band ? ICE2 : ICE;
                case VAULT -> band ? PRISM2 : PRISM;
            };
            switch (side) {
                case 0 -> out.east(x + CELL, y, up, z, z + CELL, color);
                case 1 -> out.west(x, y, up, z, z + CELL, color);
                case 2 -> out.south(x, x + CELL, y, up, z + CELL, color);
                default -> out.north(x, x + CELL, y, up, z, color);
            }
            y = up;
        }
    }

    /** Terraces with blossom, a house with its lamps lit, and water that falls into the clouds. */
    private void garden(FarMesh out, double x, double y, double z, double wide, int i) {
        Island land = islands[i];
        long seed = 0x15A + i * 31L;
        for (int k = 0; k < 16; k++) {
            double a = k * 2.4, r = wide * (0.25 + 0.6 * Noise.at(seed, k * 1.7, 0, 0)), tx = x + Math.cos(a) * r, tz = z + Math.sin(a) * r;
            if (inside(land, seed, tx, tz) > 0.06) tree(out, tx, y + top(land, seed, tx, tz), tz, k % 3 == 0 ? LEAVES : BLOSSOM);
        }
        double h = y + top(land, seed, x, z);
        out.box(x - 9, h, z - 7, x + 9, h + 12, z + 7, WALL);
        for (int k = 0; k < 4; k++) out.box(x - 11 + k * 2.6, h + 12 + k * 2.6, z - 9, x + 11 - k * 2.6, h + 14.6 + k * 2.6, z + 9, ROOF);
        out.box(x - 5, h + 4, z - 7.4, x - 1, h + 9, z + 7.4, LAMP).box(x + 9, h, z - 4, x + 17, h + 34, z + 4, WALL).box(x + 7.5, h + 34, z - 5.5, x + 18.5, h + 39, z + 5.5, ROOF).box(x + 8.6, h + 24, z - 4.4, x + 17.4, h + 30, z + 4.4, LAMP);
        for (int s = -1; s <= 1; s += 2) out.box(x - 24, -14, z + s * wide * 0.62 - 3, x - 14, y + 14, z + s * wide * 0.62 + 3, WATER);
    }

    /** The box, with a castle and the bucket it came out of. */
    private static void sandbox(FarMesh out, double x, double y, double z, double wide) {
        double r = wide * 0.85 + 6;
        for (int s = -1; s <= 1; s += 2) {
            out.box(x - r - 5, y - 8, z + s * r - 5, x + r + 5, y + 20, z + s * r + 5, BOARD);
            out.box(x + s * r - 5, y - 8, z - r - 5, x + s * r + 5, y + 20, z + r + 5, BOARD);
        }
        double h = y + 12;
        out.box(x - 24, h, z - 24, x + 24, h + 22, z + 24, SAND);
        for (int cx = -1; cx <= 1; cx += 2) for (int cz = -1; cz <= 1; cz += 2) {
            double tx = x + cx * 24, tz = z + cz * 24;
            out.box(tx - 9, h, tz - 9, tx + 9, h + 40, tz + 9, SAND2);
            for (int k = 0; k < 4; k++) out.box(tx + (k & 1) * 12 - 9, h + 40, tz + (k >> 1) * 12 - 9, tx + (k & 1) * 12 - 3, h + 46, tz + (k >> 1) * 12 - 3, SAND2);
        }
        out.box(x - 11, h + 22, z - 11, x + 11, h + 58, z + 11, SAND).box(x - 0.8, h + 58, z - 0.8, x + 0.8, h + 80, z + 0.8, TRUNK).box(x, h + 68, z - 0.6, x + 16, h + 80, z + 0.6, RED);
        for (int k = 0; k < 5; k++) out.box(x + 40 - k, h + k * 6, z + 34 - k, x + 58 + k, h + 6 + k * 6, z + 52 + k, k == 4 ? 0xF7F3EA : TEAL);
    }

    /** A glacier, and the lighthouse of the harbor. Its lamp burns. */
    private void ice(FarMesh out, double x, double y, double z, double wide) {
        for (int k = 0; k < 7; k++) {
            double a = k * 0.9 + 0.4, r = wide * (0.3 + 0.07 * (k % 4)), h = 34 + k * 13 % 40, sx = x + Math.cos(a) * r, sz = z + Math.sin(a) * r;
            for (int s = 0; s < 4; s++) out.box(sx - 9 + s * 2.2, y + s * h / 4, sz - 9 + s * 2.2, sx + 9 - s * 2.2, y + 20 + (s + 1) * h / 4, sz + 9 - s * 2.2, s == 3 ? SNOW : s % 2 == 0 ? ICE : ICE2);
        }
        double base = y + 40;
        for (int k = 0; k < 7; k++) out.box(x - 10 + k * 0.7, k == 0 ? y : base - 10 + k * 10, z - 10 + k * 0.7, x + 10 - k * 0.7, base + k * 10, z + 10 - k * 0.7, k % 2 == 0 ? SNOW : RED);
        out.box(x - 8, base + 60, z - 8, x + 8, base + 62, z + 8, 0x3A3F4A).box(x - 4.5, base + 62, z - 4.5, x + 4.5, base + 71, z + 4.5, LAMP).box(x - 7, base + 71, z - 7, x + 7, base + 75, z + 7, RED).box(x - 3, base + 75, z - 3, x + 3, base + 79, z + 3, RED);
    }

    /** The sea floor without its sea: a copper diving bell, a chest of gold, coral, and a chain that still hangs from it. */
    private static void vault(FarMesh out, double x, double y, double z) {
        double h = y + 3;
        out.box(x - 24, h, z - 24, x + 24, h + 30, z + 24, COPPER).box(x - 27, h + 28, z - 27, x + 27, h + 33, z + 27, PATINA).ball(x, h + 33, z, 25, 26, 5, PATINA).box(x - 3, h + 57, z - 3, x + 3, h + 70, z + 3, COPPER);
        for (int s = -1; s <= 1; s += 2) {
            out.box(x - 9, h + 9, z + s * 24.5 - 1, x + 9, h + 25, z + s * 24.5 + 1, GOLD).box(x - 6, h + 12, z + s * 25.5 - 1, x + 6, h + 22, z + s * 25.5 + 1, LAMP);
            out.box(x + s * 24.5 - 1, h + 9, z - 9, x + s * 24.5 + 1, h + 25, z + 9, GOLD).box(x + s * 25.5 - 1, h + 12, z - 6, x + s * 25.5 + 1, h + 22, z + 6, LAMP);
        }
        out.box(x + 34, h, z - 16, x + 50, h + 14, z + 10, 0x6B4326).box(x + 33, h + 14, z - 17, x + 51, h + 17, z + 11, GOLD).box(x + 34, h + 17, z - 16, x + 50, h + 22, z + 10, 0x6B4326);
        for (int k = 0; k < 12; k++) {
            double a = k * 0.53, r = 44 + k % 3 * 6, cx = x + Math.cos(a) * r, cz = z + Math.sin(a) * r;
            int color = k % 3 == 0 ? 0xD85C8A : k % 3 == 1 ? 0xE08A3A : 0x4A6FD0;
            out.box(cx - 2, h, cz - 2, cx + 2, h + 15 + k % 4 * 3, cz + 2, color).box(cx - 7, h + 8, cz - 2, cx + 7, h + 11, cz + 2, color).box(cx - 2, h + 11, cz - 7, cx + 2, h + 14, cz + 7, color);
        }
        for (int k = 0; k < 9; k++) out.box(x - (k % 2 == 0 ? 4 : 1.5), y - 46 - k * 9, z - (k % 2 == 0 ? 1.5 : 4), x + (k % 2 == 0 ? 4 : 1.5), y - 36 - k * 9, z + (k % 2 == 0 ? 1.5 : 4), 0x4B4E57);
    }

    private static void tree(FarMesh out, double x, double y, double z, int crown) {
        out.box(x - 0.9, y, z - 0.9, x + 0.9, y + 8, z + 0.9, TRUNK).box(x - 6, y + 7, z - 6, x + 6, y + 12, z + 6, crown).box(x - 3.5, y + 12, z - 3.5, x + 3.5, y + 15, z + 3.5, crown);
    }
}
