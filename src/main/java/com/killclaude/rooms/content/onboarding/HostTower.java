package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Cottage;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * The Host Tower, the landmark of The Terraces (docs/layers/onboarding/SITES.md): the desk of the Keeper, with nobody at it, in
 * the foot of a tower that wears a headset and smiles over the lake. You can climb it: a balcony half-way, and the
 * Keeper's own room behind the face.
 *
 * <p>The finale changes the face with the stages {@code tower_face_off}, {@code tower_face_angry} and {@code tower_face_smile}.
 */
final class HostTower {
    private HostTower() {}

    private static final Plot PLOT = Terraces.plot("host_tower");
    private static final int X = PLOT.x(), Z = PLOT.z(), GROUND = PLOT.y();
    static final double CX = X + 0.5, CZ = Z + 0.5;
    /** The balcony's floor, the floor behind the face, the loft over it, and where the head's roof starts. */
    static final int BALCONY = GROUND + 28, HEAD = GROUND + 46, LOFT = HEAD + 10, EAVE = HEAD + 24;
    /** The hall's wall, and the inside of the shaft, which the stair fills. */
    private static final double HALL = 13, WELL = 7;
    private static final int HALL_TOP = GROUND + 16;
    /** The head reaches this far from the middle, east-west and north-south. */
    private static final int WIDE = 14, DEEP = 12;
    private static final int SCREEN = Z + DEEP, SCREEN_LOW = HEAD + 3, SCREEN_HALF = 11, SCREEN_HIGH = 18;

    static void build(Site site, Sculpt s) {
        plaza(s);
        hall(s);
        shaft(s);
        head(site, s);
        headset(s);
        balcony(s);
        stair(s);
        lobby(s);
        study(s);
        timber(s);
        renovation(s);
        site.camera("desk", CX, GROUND + 3.2, Z + 14.5, CX, GROUND + 2.5, Z).camera("study", X - 9, HEAD + 3, Z + 8, X + 6, HEAD + 5, Z - 10).camera("context", CX - 1.5, LOFT + 3, CZ - 8.5, CX + 14, LOFT - 14, CZ - 54);
        Cottage.lawn(s, X, Z, PLOT.radius(), GROUND, Blocks.OXEYE_DAISY);
    }

    // ---- Outside -------------------------------------------------------------------------------

    private static void plaza(Sculpt s) {
        s.fill(Sdf.cylinder(CX, CZ, 19.6, GROUND, GROUND), Cottage.PAVING);
        Cottage.ring(s, CX, CZ, 18.6, 19.7, GROUND, Mix.of(Blocks.CUT_SANDSTONE));
        // The way in, straight on from the shore path.
        s.box(X - 3, GROUND, Z + 18, X + 3, GROUND, Z + 23, Cottage.PAVING);
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 2; i++) Cottage.bench(s, X + side * (8 + i * 4) + (side > 0 ? 0 : 1), GROUND + 1, Z + 20 - i * 2, Direction.SOUTH);
    }

    private static void hall(Sculpt s) {
        int f = GROUND + 1;
        Cottage.drum(s, CX, CZ, f, HALL_TOP, HALL, y -> HALL, 1.6, (x, y, z, seed, depth) -> y == f ? Blocks.CUT_SANDSTONE.defaultBlockState()
                : y == HALL_TOP - 1 ? Cottage.TRIM : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        s.fill(Sdf.cylinder(CX, CZ, HALL - 1, GROUND, GROUND), Cottage.FLOOR);
        // A porch all round it: twelve pillars under a wide skirt of tiles.
        Cottage.roof(s, Sdf.cylinder(CX, CZ, 20.4, 0, 100).cut(Sdf.cylinder(CX, CZ, HALL - 0.4, 0, 100)), f + 7, in -> 0);
        s.carve(Sdf.cylinder(CX, CZ, 21, f + 6, f + 16).cut(Sdf.cylinder(CX, CZ, HALL, f + 6, f + 16)));
        Cottage.roof(s, Sdf.cylinder(CX, CZ, 20.4, 0, 100), f + 7, in -> in > 8.2 ? -40 : Cottage.slope(8, 7, 1.25).applyAsDouble(in));
        s.carve(Sdf.cylinder(CX, CZ, HALL - 1.6, f, HALL_TOP));
        for (int i = 0; i < 12; i++) {
            double a = (i + 0.5) / 12 * Math.PI * 2;
            int x = (int) Math.floor(CX + Math.cos(a) * 18), z = (int) Math.floor(CZ + Math.sin(a) * 18);
            Cottage.pillar(s, x, f, z, 6);
            double b = i / 12.0 * Math.PI * 2;
            if (i == 3) continue;
            Cottage.porthole(s, CX, CZ, b, HALL - 1.7, HALL + 0.1, f + 3.5, 2.3);
            int lx = (int) Math.floor(CX + Math.cos(b) * 16), lz = (int) Math.floor(CZ + Math.sin(b) * 16);
            int under = s.top(lx, lz, f + 14, f + 5);
            while (under > f + 5 && !s.v.isAir(lx, under - 1, lz)) under--;
            Cottage.hang(s, lx, under - 1, lz, 1);
            planter(s, b);
        }
        Cottage.archway(s, CX, CZ, Math.PI / 2, HALL - 1.7, HALL + 0.1, f, 2.6, 3.5);
        for (int side = -1; side <= 1; side += 2) s.set(X + side * 4, f + 3, Z + 13, Sculpt.facing(Blocks.WALL_TORCH, Direction.SOUTH));
    }

    /** A box of flowers against the hall's wall, under a window. */
    private static void planter(Sculpt s, double angle) {
        for (int w = -2; w <= 2; w++) {
            int x = (int) Math.floor(CX + Math.cos(angle) * 13.9 - Math.sin(angle) * w), z = (int) Math.floor(CZ + Math.sin(angle) * 13.9 + Math.cos(angle) * w);
            if (!s.v.isAir(x, GROUND + 1, z)) continue;
            s.set(x, GROUND + 1, z, w % 2 == 0 ? Cottage.leaves(Blocks.FLOWERING_AZALEA_LEAVES) : Cottage.leaves(Blocks.AZALEA_LEAVES));
        }
    }

    /** Slim in the middle and flared under the head, like the pillars. */
    private static double girth(double y) {
        return 9 + 3.6 * Math.pow(Noise.step(GROUND + 34, GROUND + 14, y), 1.6) + 4.6 * Math.pow(Noise.step(HEAD - 9, HEAD + 1, y), 2);
    }

    private static void shaft(Sculpt s) {
        s.fill(Sdf.lathe(CX, CZ, 14, HALL_TOP, HEAD - 1, HostTower::girth), (x, y, z, seed, depth) -> {
            int v = y - HALL_TOP;
            return v == 1 || v == 10 || v == 20 ? Cottage.TRIM : v == 0 || v == 2 ? Blocks.WHITE_TERRACOTTA.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        });
        s.carve(Sdf.cylinder(CX, CZ, WELL, HALL_TOP, HEAD - 1));
        // Ribs in the flare, so that it opens like a flower.
        for (int i = 0; i < 16; i++) {
            double a = (i + 0.5) / 16 * Math.PI * 2;
            for (int y = HEAD - 9; y < HEAD; y++) s.set((int) Math.floor(CX + Math.cos(a) * (girth(y + 0.5) + 0.4)), y, (int) Math.floor(CZ + Math.sin(a) * (girth(y + 0.5) + 0.4)), Cottage.TRIM);
        }
        // Windows that climb with the stair.
        for (int i = 0; i < 9; i++) {
            double y = HALL_TOP + 5 + i * 2.7, a = Math.PI / 2 + 0.75 + i * 0.95;
            if (Math.abs(Math.IEEEremainder(a - Math.PI / 2, Math.PI * 2)) < 0.6 && y > BALCONY - 3) continue;
            Cottage.porthole(s, CX, CZ, a, WELL - 0.2, 13, y, 1.4);
        }
    }

    private static Sdf plan(double grow, int y0, int y1) {
        return Sdf.slabRound(X - WIDE - grow, y0, Z - DEEP - grow, X + WIDE + grow, y1, Z + DEEP + grow, 6 + grow);
    }

    private static void head(Site site, Sculpt s) {
        s.fill(plan(-1, HEAD - 1, HEAD - 1), Mix.of(Cottage.TRIM));
        s.fill(plan(0, HEAD, EAVE), (x, y, z, seed, depth) -> y == HEAD || y == EAVE - 1 ? Cottage.TRIM : y == HEAD + 1 || y == EAVE ? Blocks.WHITE_TERRACOTTA.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        s.carve(plan(-2, HEAD + 1, EAVE + 2));
        s.fill(plan(-1, HEAD, HEAD), Cottage.FLOOR);
        // The hat: a deep eave, a soft bell of tiles, and a lantern room on top.
        Cottage.roof(s, plan(3, 0, 100), EAVE + 1, in -> 14 * Math.pow(Math.min(1, in / 15.4), 1.35) + 0.6 * Math.min(1, in));
        int top = EAVE + 13;
        s.fill(Sdf.cylinder(CX, CZ, 3.4, top, top + 1), Mix.of(Cottage.TRIM));
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) / 8 * Math.PI * 2;
            for (int y = top + 2; y < top + 6; y++) s.set((int) Math.floor(CX + Math.cos(a) * 3), y, (int) Math.floor(CZ + Math.sin(a) * 3), Blocks.STRIPPED_BIRCH_LOG);
        }
        s.fill(Sdf.cylinder(CX, CZ, 1.3, top + 2, top + 5), Mix.of(Cottage.GLOW));
        Cottage.roof(s, Sdf.cylinder(CX, CZ, 5, 0, 100), top + 6, Cottage.slope(4.6, 7, 1.5));
        for (int i = 0; i < 4; i++) s.set(X, top + 14 + i, Z, i < 3 ? Blocks.CHAIN.defaultBlockState() : Blocks.LIGHTNING_ROD.defaultBlockState());

        // Small round windows at the sides and the back.
        for (int dz : new int[] {-6, 6}) for (int side = -1; side <= 1; side += 2) window(s, X + side * WIDE, HEAD + 6, Z + dz, side > 0 ? Direction.EAST : Direction.WEST, 2);
        window(s, X, LOFT + 6, Z - DEEP, Direction.NORTH, 5);
        for (int side = -1; side <= 1; side += 2) window(s, X + side * 8, HEAD + 5, Z - DEEP, Direction.NORTH, 2);
        face(site, s);
    }

    /** A round window in a flat wall two deep. (x, y, z) is its middle, on the outer face. */
    private static void window(Sculpt s, int x, int y, int z, Direction out, int r) {
        Direction side = out.getClockWise();
        for (int w = -r - 1; w <= r + 1; w++) {
            for (int h = -r - 1; h <= r + 1; h++) {
                double d = Math.hypot(w, h);
                if (d > r + 1.25) continue;
                int px = x + side.getStepX() * w, pz = z + side.getStepZ() * w;
                // The big one is one clear pane: it is there to look out of.
                boolean frame = d > r + 0.3, bar = r < 4 && (w == 0 || h == 0);
                s.set(px, y + h, pz, frame ? Cottage.TRIM : bar ? Blocks.BIRCH_PLANKS.defaultBlockState() : (r > 3 ? Blocks.GLASS : Blocks.WHITE_STAINED_GLASS).defaultBlockState());
                if (!frame) s.set(px - out.getStepX(), y + h, pz - out.getStepZ(), Sculpt.AIR);
            }
        }
    }

    private enum Mood { SMILE, ANGRY, OFF }

    /** One cell of the screen: {@code w} from the middle, {@code v} up from its bottom row. */
    private static BlockState pixel(Mood mood, int w, int v) {
        int a = Math.abs(w);
        BlockState dark = Blocks.BLACK_CONCRETE.defaultBlockState();
        return switch (mood) {
            case OFF -> dark;
            case SMILE -> {
                boolean eye = a >= 5 && a <= 7 && v >= 9 && v <= 13 && !((a == 5 || a == 7) && (v == 9 || v == 13));
                boolean mouth = a <= 4 && v == 4 || (a == 4 || a == 5) && v == 5 || a == 6 && v == 6;
                yield eye || mouth ? Cottage.GLOW : a >= 9 && v >= 6 && v <= 7 ? Blocks.PINK_TERRACOTTA.defaultBlockState() : dark;
            }
            case ANGRY -> {
                boolean eye = a >= 4 && a <= 8 && v >= 9 && v <= 8 + Math.min(4, a - 2);
                boolean mouth = a <= 6 && v == (Math.floorMod(w, 4) < 2 ? 4 : 5) || a == 7 && v == 3;
                yield eye || mouth ? Blocks.SEA_LANTERN.defaultBlockState() : dark;
            }
        };
    }

    private static void screen(Sculpt s, Mood mood) {
        for (int w = -SCREEN_HALF; w <= SCREEN_HALF; w++) {
            for (int v = 0; v < SCREEN_HIGH; v++) {
                if (corner(Math.abs(w), v, SCREEN_HALF, SCREEN_HIGH)) continue;
                s.set(X + w, SCREEN_LOW + v, SCREEN, pixel(mood, w, v));
            }
        }
    }

    /** The eyes turn to whoever is nearest, for as long as the face is its own. */
    private static void follow(Site site) {
        Consumer<LiveSite> before = site.onSetup;
        site.onSetup = live -> {
            if (before != null) before.accept(live);
            glance(live);
        };
    }

    private static void glance(LiveSite live) {
        // With everyone in a branch the tower's chunks sleep, and reading a block there would load them again each time.
        if (live.playersHere().isEmpty()) {
            live.after(10, () -> glance(live));
            return;
        }
        Vec3 face = new Vec3(CX, SCREEN_LOW + 11, SCREEN + 1);
        Vec3 nearest = null;
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.getEyePosition().subtract(Vec3.atLowerCornerOf(live.site.origin));
            if (!player.isSpectator() && at.z > face.z && (nearest == null || at.distanceToSqr(face) < nearest.distanceToSqr(face))) nearest = at;
        }
        double side = nearest == null ? 0 : (nearest.x - face.x) / (nearest.z - face.z);
        int now = side > 0.35 ? 1 : side < -0.35 ? -1 : 0;
        // The finale puts another face on; that one looks where it likes.
        boolean own = live.level.getBlockState(live.site.world(new BlockPos(X, SCREEN_LOW + 4, SCREEN))).is(Cottage.GLOW.getBlock());
        if (own) {
            for (int w = -SCREEN_HALF + 2; w <= SCREEN_HALF - 2; w++) {
                for (int v = 9; v <= 13; v++) live.set(new BlockPos(X + w, SCREEN_LOW + v, SCREEN), pixel(Mood.SMILE, w - now, v));
            }
        }
        live.after(10, () -> glance(live));
    }

    private static boolean corner(int a, int v, int half, int high) {
        int in = half - a, up = Math.min(v, high - 1 - v);
        return in + up < 2;
    }

    private static void face(Site site, Sculpt s) {
        // A birch frame that stands proud of the wall, with its corners off.
        for (int w = -SCREEN_HALF - 1; w <= SCREEN_HALF + 1; w++) {
            for (int v = -1; v <= SCREEN_HIGH; v++) {
                int a = Math.abs(w);
                boolean inside = a <= SCREEN_HALF && v >= 0 && v < SCREEN_HIGH && !corner(a, v, SCREEN_HALF, SCREEN_HIGH);
                if (inside || corner(a, v + 1, SCREEN_HALF + 1, SCREEN_HIGH + 2)) {
                    if (inside) s.set(X + w, SCREEN_LOW + v, SCREEN - 1, Blocks.BIRCH_PLANKS);
                    continue;
                }
                for (int d = -1; d <= 1; d++) s.set(X + w, SCREEN_LOW + v, SCREEN + d, Cottage.TRIM);
            }
        }
        screen(s, Mood.SMILE);
        follow(site);
        site.stage("tower_face_off", o -> screen(o, Mood.OFF));
        site.stage("tower_face_angry", o -> screen(o, Mood.ANGRY));
        site.stage("tower_face_smile", o -> screen(o, Mood.SMILE));
    }

    /** It answers every question, so it wears a headset. */
    private static void headset(Sculpt s) {
        int y = HEAD + 12;
        for (int side = -1; side <= 1; side += 2) {
            for (int out = 1; out <= 3; out++) {
                int x = X + side * (WIDE + out);
                double r = out == 1 ? 4.6 : out == 2 ? 4.1 : 2.6;
                for (int dy = -5; dy <= 5; dy++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        double d = Math.hypot(dy, dz);
                        if (d <= r) s.set(x, y + dy, Z + dz, out == 1 ? Cottage.TRIM : out == 3 && d < 1.5 ? Cottage.GLOW : Blocks.TERRACOTTA.defaultBlockState());
                    }
                }
            }
        }
        // The microphone, on its arm round the west cheek.
        int x = X - WIDE - 2;
        for (int i = 0; i <= 14; i++) s.set(x, y - 4 - i * 6 / 14, Z + i, Cottage.TRIM);
        for (int i = 0; i <= 5; i++) s.set(x + i, y - 10, Z + 15, Cottage.TRIM);
        s.fill(Sdf.sphere(x + 6.5, y - 9.5, Z + 15.5, 1.6), Mix.of(Blocks.TERRACOTTA));
    }

    private static void balcony(Sculpt s) {
        s.fill(Sdf.cone(CX, CZ, girth(BALCONY - 4), 12.6, BALCONY - 4, BALCONY - 1).cut(Sdf.cylinder(CX, CZ, girth(BALCONY - 4) - 1, BALCONY - 4, BALCONY - 1)), Cottage.WALL);
        Cottage.ring(s, CX, CZ, WELL, 13.4, BALCONY, Cottage.FLOOR);
        Cottage.ring(s, CX, CZ, 12.4, 13.4, BALCONY, Mix.of(Cottage.TRIM));
        s.ringRail(CX, CZ, 13.4, BALCONY + 1, Blocks.BIRCH_FENCE.defaultBlockState(), a -> false);
        for (int i = 0; i < 10; i++) {
            double a = (i + 0.5) / 10 * Math.PI * 2;
            int x = (int) Math.floor(CX + Math.cos(a) * 13.6), z = (int) Math.floor(CZ + Math.sin(a) * 13.6);
            for (int dx = 0; dx <= 1; dx++) for (int dy = -1 - i % 2; dy <= 0; dy++) if (!s.v.isFull(x + dx, BALCONY + dy, z)) s.set(x + dx, BALCONY + dy, z, i % 3 == 0 ? Cottage.leaves(Blocks.CHERRY_LEAVES) : Cottage.leaves(Blocks.FLOWERING_AZALEA_LEAVES));
        }
        Cottage.archway(s, CX, CZ, Math.PI / 2, WELL - 0.3, 10.8, BALCONY + 1, 1.6, 2);
        Cottage.bench(s, X - 4, BALCONY + 1, Z + 10, Direction.SOUTH);
        s.set(X + 4, BALCONY + 1, Z + 10, Blocks.LANTERN);
    }

    // ---- Inside --------------------------------------------------------------------------------

    private static void stair(Sculpt s) {
        // It has to pass the balcony's door in the south, so it is wound back from there.
        double run = 1.7, r0 = 2, r1 = 6.8, per = run / ((r0 + r1) / 2);
        s.fill(Sdf.cylinder(CX, CZ, r0, GROUND + 1, HEAD - 1), (x, y, z, seed, depth) -> y % 7 == 0 ? Cottage.GLOW : Blocks.STRIPPED_BIRCH_LOG.defaultBlockState());
        s.spiral(CX, CZ, r0, r1, GROUND, HEAD, Math.PI / 2 - per * (BALCONY - GROUND), true, run, Mix.of(Blocks.BIRCH_PLANKS), Mix.of(Cottage.TRIM));
        for (int x = X - 7; x <= X + 7; x++) {
            for (int z = Z - 7; z <= Z + 7; z++) {
                for (int y = GROUND; y <= HEAD + 1; y++) {
                    if (s.v.at(x, y, z).is(Blocks.SMOOTH_QUARTZ_SLAB)) s.set(x, y, z, Sculpt.slab(Blocks.BIRCH_SLAB, false));
                    double d = Math.hypot(x + 0.5 - CX, z + 0.5 - CZ);
                    // Below the shaft its outer side is open, so it gets a rail there.
                    if (y > GROUND + 1 && y < HALL_TOP && d > r1 - 1.01 && d <= r1 && s.v.at(x, y, z) == Cottage.TRIM && s.v.isAir(x, y + 1, z)) s.set(x, y + 1, z, Blocks.BIRCH_FENCE);
                }
            }
        }
    }

    /** The Keeper's desk. The tea is cold. */
    private static void lobby(Sculpt s) {
        int f = GROUND + 1;
        // Round the hall: shelves of requests, never two alike, with a gap for every window.
        for (int i = 0; i < 12; i++) {
            if (i == 2 || i == 3) continue;
            double a = (i + 0.5) / 12 * Math.PI * 2;
            for (int w = -1; w <= 1; w++) {
                int x = (int) Math.floor(CX + Math.cos(a) * 10.8 - Math.sin(a) * w), z = (int) Math.floor(CZ + Math.sin(a) * 10.8 + Math.cos(a) * w);
                for (int h = 0; h < 5; h++) s.set(x, f + h, z, h == 4 ? Cottage.TRIM : s.roll(x, h, z, 301) < 0.75 ? Blocks.BOOKSHELF.defaultBlockState() : Sculpt.facing(Blocks.BARREL, Direction.UP));
            }
        }
        // The desk faces the way in, under the stair, so you walk up to it and find nobody.
        int dx = X - 2, dz = Z + 6;
        for (int w = 0; w <= 4; w++) s.set(dx + w, f, dz, w == 0 || w == 4 ? Cottage.TRIM : Sculpt.slab(Blocks.BIRCH_SLAB, true));
        s.set(dx, f + 1, dz, Blocks.LANTERN);
        s.set(dx + 1, f + 1, dz, Blocks.FLOWER_POT);
        s.set(dx + 3, f + 1, dz, Blocks.POTTED_DEAD_BUSH);
        s.set(dx + 2, f + 1, dz, Blocks.WHITE_CARPET);
        s.wallSign(dx + 2, f, dz + 1, Direction.SOUTH, "killclaude.sign.desk", 4);
        // Pushed back in a hurry.
        s.set(dx + 1, f, dz - 2, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.WEST, false));
        for (int i = 0; i < 4; i++) {
            double a = (i + 0.5) / 4 * Math.PI * 2;
            int x = (int) Math.floor(CX + Math.cos(a) * 9), z = (int) Math.floor(CZ + Math.sin(a) * 9), y = HALL_TOP;
            while (y > f + 8 && s.v.isAir(x, y, z)) y--;
            if (s.v.isAir(x, HALL_TOP, z)) s.set(x, HALL_TOP, z, Cottage.TRIM);
            Cottage.hang(s, x, HALL_TOP - 1, z, 5);
        }
    }

    /** Behind the face: where the Keeper lives, and the loft with the context window. */
    private static void study(Sculpt s) {
        int f = HEAD + 1;
        s.fill(plan(-2, LOFT, LOFT).and(Sdf.box(X - 20, LOFT, Z - 20, X + 20, LOFT, Z - 4)), Cottage.FLOOR);
        for (int x = X - WIDE + 2; x <= X + WIDE - 2; x++) if (s.v.isFull(x, LOFT, Z - 4) && Math.abs(x - X - 9) > 1) s.set(x, LOFT + 1, Z - 4, Blocks.BIRCH_FENCE);
        for (int side = -1; side <= 1; side += 2) Cottage.pillar(s, X + side * 9, f, Z - 5, LOFT - f);
        for (int y = f; y <= LOFT; y++) {
            s.set(X + 9, y, Z - 3, Sculpt.facing(Blocks.LADDER, Direction.SOUTH));
            s.set(X + 9, y, Z - 4, Cottage.TRIM);
        }
        // One bed, made. One pair of slippers' worth of rug.
        bed(s, X - 10, f, Z - 8, Direction.NORTH);
        s.box(X - 9, f, Z - 9, X - 8, f, Z - 6, Blocks.WHITE_CARPET);
        s.set(X - 11, f, Z - 9, Blocks.BARREL);
        s.set(X - 11, f + 1, Z - 9, Blocks.LANTERN);
        // The face from behind: its lamps shine through on this side too.
        for (int side = -1; side <= 1; side += 2) s.box(X + side * 6 - 1, SCREEN_LOW + 9, SCREEN - 1, X + side * 6 + 1, SCREEN_LOW + 13, SCREEN - 1, Cottage.GLOW);
        s.box(X - 4, SCREEN_LOW + 4, SCREEN - 1, X + 4, SCREEN_LOW + 4, SCREEN - 1, Cottage.GLOW);
        s.wallSign(X, f + 1, SCREEN - 2, Direction.NORTH, "killclaude.sign.behind", 4);
        for (int x : new int[] {X - 10, X - 9, X + 8, X + 9, X + 10}) for (int h = 0; h < 3; h++) s.set(x, f + h, SCREEN - 3, h == 1 && x == X + 9 ? Sculpt.facing(Blocks.BARREL, Direction.NORTH) : Blocks.BOOKSHELF.defaultBlockState());
        // Where it draws up new worlds, on a round rug.
        s.fill(Sdf.cylinder(X + 8.5, Z + 3.5, 3.4, f, f), (x, y, z, seed, depth) -> (Math.hypot(x + 0.5 - X - 8.5, z + 0.5 - Z - 3.5) > 2.4 ? Blocks.BROWN_CARPET : Blocks.WHITE_CARPET).defaultBlockState());
        s.set(X + 9, f, Z + 2, Blocks.CARTOGRAPHY_TABLE);
        s.set(X + 9, f, Z + 3, Blocks.CRAFTING_TABLE);
        s.set(X + 9, f, Z + 4, Sculpt.facing(Blocks.LOOM, Direction.WEST));
        s.set(X + 7, f, Z + 3, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.WEST, false));
        s.set(X + 9, f + 1, Z + 4, Blocks.POTTED_ALLIUM);
        for (int z = Z - 3; z <= Z + 3; z++) for (int h = 0; h < 2; h++) s.set(X - 12, f + h, z, z == Z ? Cottage.TRIM : h == 0 ? Sculpt.facing(Blocks.BARREL, Direction.EAST) : Blocks.BOOKSHELF.defaultBlockState());
        for (int z : new int[] {Z - 2, Z + 1, Z + 3}) s.set(X - 12, f + 2, z, z == Z + 1 ? Blocks.POTTED_FERN : Blocks.POTTED_PINK_TULIP);
        // Upstairs: a chair, a pot, and a very large window.
        s.set(X, LOFT + 1, Z - 7, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.SOUTH, false));
        s.set(X + 2, LOFT + 1, Z - 8, Blocks.POTTED_WHITE_TULIP);
        s.wallSign(X - 7, LOFT + 2, Z - DEEP + 2, Direction.SOUTH, "killclaude.sign.context", 4);
        s.fill(Sdf.cylinder(CX, Z - 7, 2.4, LOFT + 1, LOFT + 1).cut(Sdf.box(X - 1, LOFT + 1, Z - 8, X + 2, LOFT + 1, Z - 7)), Mix.of(Blocks.WHITE_CARPET));
        // Beams, and lanterns on them, some low and some high.
        for (int dz : new int[] {-7, 0, 7}) {
            s.box(X - 12, EAVE, Z + dz, X + 12, EAVE, Z + dz, Cottage.TRIM);
            for (int side = -1; side <= 1; side += 2) Cottage.hang(s, X + side * (dz == 0 ? 9 : 5), EAVE - 1, Z + dz, dz < 0 ? 3 : dz == 0 ? 14 : 9);
        }
        for (int side = -1; side <= 1; side += 2) Cottage.hang(s, X + side * 5, LOFT - 1, Z - 8, 1);
    }

    /** Posts, a rail and a boarded foot on the inside walls of hall and study, and beams under the hall's ceiling. The outside stays plain. */
    private static void timber(Sculpt s) {
        for (int x = X - 13; x <= X + 13; x++) {
            for (int z = Z - 13; z <= Z + 13; z++) {
                double d = Math.hypot(x + 0.5 - CX, z + 0.5 - CZ), a = (Math.atan2(z + 0.5 - CZ, x + 0.5 - CX) / (Math.PI * 2) + 1) * 12, off = Math.abs(a - Math.floor(a) - 0.5) * Math.PI * 2 * d / 12;
                for (int y = GROUND + 1; y < HALL_TOP; y++) {
                    if (d < 10 || d > HALL || !bare(s, x, y, z)) continue;
                    int h = y - GROUND;
                    if (h == 8 || h == 14) s.set(x, y, z, Cottage.TRIM);
                    else if (h > 8 && off < 0.6) s.set(x, y, z, Blocks.STRIPPED_BIRCH_LOG);
                }
                if (d > WELL && d < 11.4 && off < 0.6 && s.v.isAir(x, HALL_TOP - 1, z)) s.set(x, HALL_TOP - 1, z, Cottage.TRIM);
                for (int y = HEAD + 1; y < EAVE; y++) {
                    if (Math.abs(x - X) < WIDE - 2 && Math.abs(z - Z) < DEEP - 2 || z > Z + DEEP - 2 || !bare(s, x, y, z)) continue;
                    int h = y - HEAD;
                    boolean post = Math.floorMod(x - X, 8) == 4 && Math.abs(z - Z) >= DEEP - 2 || Math.floorMod(z - Z, 8) == 0 && Math.abs(x - X) >= WIDE - 2;
                    if (h == 3 || h == 10) s.set(x, y, z, Cottage.TRIM);
                    else if (h < 3) s.set(x, y, z, Blocks.BIRCH_PLANKS);
                    else if (post) s.set(x, y, z, Blocks.STRIPPED_BIRCH_LOG);
                }
            }
        }
    }

    /** Plain wall with a room in front of it, on the side towards the middle. */
    private static boolean bare(Sculpt s, int x, int y, int z) {
        BlockState wall = s.v.at(x, y, z);
        if (!wall.is(Blocks.SMOOTH_SANDSTONE) && !wall.is(Blocks.WHITE_TERRACOTTA)) return false;
        return s.v.isAir(x - Integer.signum(x - X), y, z) || s.v.isAir(x, y, z - Integer.signum(z - Z));
    }

    static void bed(Sculpt s, int x, int y, int z, Direction head) {
        BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, head);
        s.set(x, y, z, bed.setValue(BedBlock.PART, BedPart.FOOT));
        s.set(x + head.getStepX(), y, z + head.getStepZ(), bed.setValue(BedBlock.PART, BedPart.HEAD));
    }

    // ---- Improvements nobody asked for ---------------------------------------------------------

    private static void renovation(Sculpt s) {
        // A gray box on the shaft's west side that stops half-way, with the scaffolding it was put up from.
        int x1 = X - 8, x0 = X - 13, y0 = HALL_TOP + 1, y1 = y0 + 9;
        Cottage.slab(s, x0, y0, Z - 3, x1, y1, Z + 3);
        s.set(x0 - 1, y1 - 2, Z, Blocks.SEA_LANTERN);
        for (int z : new int[] {Z - 4, Z + 4}) {
            int low = s.top(x0, z, y1, GROUND) + 1;
            Cottage.scaffold(s, x0, low, z, x0, y1 + 2, z);
        }
        // A door on the third floor, to nothing.
        int dz = Z;
        int dx = (int) Math.floor(CX + girth(HALL_TOP + 7.5));
        for (int y = HALL_TOP + 5; y <= HALL_TOP + 9; y++) for (int z = dz - 1; z <= dz + 1; z++) s.set(dx, y, z, Blocks.LIGHT_GRAY_CONCRETE);
        s.set(dx + 1, HALL_TOP + 5, dz, Sculpt.slab(Blocks.STONE_SLAB, true));
        door(s, dx, HALL_TOP + 6, dz, Direction.WEST);
        // And what it says about all that, by the way in.
        Cottage.slab(s, X - 6, GROUND + 1, Z + 14, X - 5, GROUND + 3, Z + 14);
        s.set(X - 6, GROUND + 4, Z + 14, Blocks.SEA_LANTERN);
        Cottage.workOrder(s, X - 5, GROUND + 2, Z + 15, Direction.SOUTH, "tower");
    }

    static void door(Sculpt s, int x, int y, int z, Direction facing) {
        Block door = Blocks.BIRCH_DOOR;
        s.set(x, y, z, Sculpt.facing(door, facing).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        s.set(x, y + 1, z, Sculpt.facing(door, facing).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }
}
