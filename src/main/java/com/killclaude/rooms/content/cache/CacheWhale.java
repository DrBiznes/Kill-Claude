package com.killclaude.rooms.content.cache;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody's submarine, stranded on the west sand (docs/layers/cache/README.md §5b): an iron whale you walk into by the mouth. A salon
 * with round windows and an organ that plays, and the engine behind it. {@code u} counts from its nose to its tail, towards the west.
 */
final class CacheWhale {
    private CacheWhale() {}

    private static final int NOSE = -76, Z = 10, LONG = 40, DECK = Cache.SAND + 2, ENGINE_DECK = DECK + 2, BULKHEAD = 24;

    /** Ground it needs level: x, z, radius. */
    static final List<int[]> KEPT = List.of(new int[] {NOSE + 3, Z, 7}, new int[] {NOSE - 8, Z, 11}, new int[] {NOSE - 18, Z, 11}, new int[] {NOSE - 28, Z, 9}, new int[] {NOSE - 38, Z, 8});

    private static double girth(double u) {
        if (u < 0 || u > LONG) return -1;
        if (u < 5) return 7.6 * Math.sqrt(1 - Mth.square((5 - u) / 5.6));
        return u < 25 ? 7.6 : Mth.lerp(Math.pow((u - 25) / (LONG - 25), 1.15), 7.6, 1.6);
    }

    private static double middle(double u) {
        return Cache.SAND + 7.3 + Math.max(0, u - 26) * 0.4;
    }

    /** Under 0 inside the hull, by about as many blocks as it is to the skin. */
    private static double skin(double u, double y, double z) {
        double r = girth(u);
        return r < 0 ? 9 : Math.hypot((y - middle(u)) / 0.97, z) - r;
    }

    static void build(Site site, Sculpt s) {
        hull(s);
        mouth(s);
        windows(s);
        fins(s);
        tail(site, s);
        salon(site, s);
        engine(site, s);
        site.mapInsides.add(new AABB(NOSE - 33, DECK - 1, Z - 7, NOSE, DECK + 13, Z + 7));
        site.onSetup.add(live -> live.play(new Spout(live)));
        site.camera("whale", -56, 53, 30, -88, 51, 9).camera("whale_side", -92, 56, 40, -96, 52, 10).camera("whale_mouth", -62, 47, 10.5, -80, 49, 10.5)
                .camera("whale_salon", NOSE - 6, DECK + 4, Z + 0.5, NOSE - 24, DECK + 4, Z - 0.5).camera("whale_organ", NOSE - 16, DECK + 3, Z + 2, NOSE - 24, DECK + 4, Z - 2).camera("whale_engine", NOSE - 24.5, ENGINE_DECK + 3, Z + 2.5, NOSE - 32, ENGINE_DECK + 2, Z);
    }

    private static void hull(Sculpt s) {
        for (int u = 0; u <= LONG; u++) for (int y = Cache.SAND - 1; y <= Cache.SAND + 22; y++) for (int dz = -9; dz <= 9; dz++) {
            double d = skin(u + 0.5, y + 0.5, dz);
            if (d > 0) continue;
            int x = NOSE - u, deck = u < BULKHEAD ? DECK : ENGINE_DECK;
            double up = y + 0.5 - middle(u + 0.5);
            if (d > -1.3 || u > 34) s.set(x, y, Z + dz, plating(u, up, dz));
            else if (y < deck) s.set(x, y, Z + dz, Blocks.POLISHED_DEEPSLATE);
            else if (y == deck) s.set(x, y, Z + dz, u % 6 == 3 || Math.abs(dz) == 3 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
            else s.set(x, y, Z + dz, Sculpt.AIR);
        }
    }

    /** Dark iron above, a copper belly, and a brass line between them. */
    private static net.minecraft.world.level.block.state.BlockState plating(int u, double up, int dz) {
        if (up > -3 && up < -2) return BuildingBlocks.CACHE.along(Direction.Axis.X);
        if (up < -2.9) return (u % 5 == 0 ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_CUT_COPPER).defaultBlockState();
        // A seam of copper down the middle of its back.
        return (dz == 0 && up > 0 ? Blocks.WAXED_CUT_COPPER : BuildingBlocks.HULL_PLATE.get()).defaultBlockState();
    }

    /** Wide open, with its jaw on the sand for a ramp. */
    private static void mouth(Sculpt s) {
        s.clear(NOSE - 6, DECK + 1, Z - 3, NOSE + 1, DECK + 4, Z + 3);
        for (int i = -1; i <= 7; i++) {
            int x = NOSE - 1 + i, y = i < 2 ? DECK : i < 4 ? DECK - 1 : Cache.SAND, half = i < 4 ? 4 : i < 6 ? 3 : 2;
            if (i == 7) half = 2;
            for (int dz = -half; dz <= half; dz++) {
                boolean lip = Math.abs(dz) == half;
                s.box(x, Cache.SAND - 1, Z + dz, x, y, Z + dz, lip ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
                s.clear(x, y + 1, Z + dz, x, DECK + 3, Z + dz);
                if (lip && i % 2 == 0) s.set(x, y + 1, Z + dz, Blocks.CALCITE);
            }
        }
        // The upper teeth.
        for (int dz = -3; dz <= 3; dz += 2) if (!s.v.isAir(NOSE - 3, DECK + 5, Z + dz)) s.set(NOSE - 3, DECK + 4, Z + dz, Blocks.QUARTZ_PILLAR);
        for (int side = -1; side <= 1; side += 2) s.set(NOSE - 7, DECK, Z + side * 2, Blocks.OCHRE_FROGLIGHT);
    }

    /** Two eyes, and behind them the salon's two great windows. */
    private static void windows(Sculpt s) {
        for (int side = -1; side <= 1; side += 2) {
            window(s, 7, side, 2.2, 1);
            window(s, 15.5, side, 3.4, 0.6);
            // A brow, so that everybody sees they are eyes.
            for (int du = -3; du <= 2; du++) for (int out = 0; out <= 1; out++) {
                int dz = 0;
                while (skin(7.5 + du, middle(7) + 3.5 + du * 0.4, dz) < 0) dz++;
                s.set(NOSE - 7 - du, (int) Math.round(middle(7) + 3.4 + du * 0.4), Z + side * (dz - 1 + out), Blocks.WAXED_COPPER_BLOCK);
            }
        }
    }

    private static void window(Sculpt s, double u, int side, double r, double lift) {
        for (int x = NOSE - (int) (u + r + 2); x <= NOSE - u + r + 2; x++) for (int y = DECK; y <= DECK + 12; y++) {
            double along = NOSE - x + 0.5 - u - 0.5, high = y + 0.5 - middle(u) - lift, d = Math.hypot(along, high);
            if (d > r + 1.05) continue;
            for (int dz = 2; dz <= 8; dz++) {
                double k = skin(NOSE - x + 0.5, y + 0.5, dz);
                if (k > 0 || k <= -1.3) continue;
                // One pane deep, whatever the curve of the hull does.
                boolean outer = skin(NOSE - x + 0.5, y + 0.5, dz + 1) > 0;
                s.set(x, y, Z + side * dz, d > r ? BuildingBlocks.PANEL_BRASS.get().defaultBlockState() : outer ? BuildingBlocks.SEA_GLASS.get().defaultBlockState() : Sculpt.AIR);
            }
        }
    }

    private static void fins(Sculpt s) {
        for (int side = -1; side <= 1; side += 2) for (int out = 0; out <= 6; out++) for (int w = 0; w <= 5 - out / 2; w++) {
            int x = NOSE - 9 - out / 2 - w, z = Z + side * (7 + out), y = DECK + 2 - out / 3;
            s.set(x, y, z, out == 6 || w == 0 ? BuildingBlocks.CACHE.along(Direction.Axis.X) : BuildingBlocks.HULL_PLATE.get().defaultBlockState());
        }
        // The tower on its back is the blowhole as well.
        int x = NOSE - 11, top = (int) (middle(11) + 7);
        s.fill(Sdf.cylinder(x + 0.5, Z + 0.5, 2.7, top - 1, top + 3), Mix.of(BuildingBlocks.HULL_PLATE.get()));
        s.fill(Sdf.cylinder(x + 0.5, Z + 0.5, 3.2, top + 3, top + 3), Mix.of(Blocks.WAXED_CUT_COPPER));
        s.set(x, top + 3, Z, Blocks.WAXED_COPPER_GRATE);
        s.box(x - 2, top + 4, Z, x - 2, top + 6, Z, Blocks.LIGHTNING_ROD);
        s.set(x - 2, top + 7, Z, Blocks.WAXED_COPPER_BLOCK);
        s.set(x - 1, top + 7, Z, BuildingBlocks.SEA_GLASS.get());
    }

    private static final String SCREW = "whale_screw";

    /** A fluke for a rudder, and a screw that hasn't noticed yet that the sea is gone. */
    private static void tail(Site site, Sculpt s) {
        int y = (int) middle(LONG);
        for (int side = -1; side <= 1; side += 2) for (int out = 0; out <= 8; out++) for (int w = 0; w <= 5 - out / 2; w++)
            s.set(NOSE - LONG + 2 - out / 2 - w, y + 1 + out / 4, Z + side * out, w == 0 ? Blocks.WAXED_CUT_COPPER : BuildingBlocks.HULL_PLATE.get());
        // It hangs under the fluke, on a post of its own.
        int sx = NOSE - LONG + 1, sy = y - 6;
        s.clear(sx - 1, Cache.SAND + 1, Z - 4, sx + 1, sy + 3, Z + 4);
        s.box(sx + 1, sy, Z, sx + 1, y - 2, Z, Blocks.POLISHED_DEEPSLATE);
        for (int dy = -3; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) {
            boolean blade = dy == 0 || dz == 0 || Math.abs(dy) == 1 && Math.abs(dz) == 1;
            if (blade && Math.hypot(dy, dz) < 3.2) s.set(sx, sy + dy, Z + dz, dy == 0 && dz == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.WAXED_CUT_COPPER);
        }
        site.body(new Site.Body(SCREW, new BlockPos(sx, sy - 3, Z - 3), new BlockPos(sx, sy + 3, Z + 3), 30, new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                return Vec3.ZERO;
            }

            @Override
            public double pitch(double seconds) {
                return seconds * 0.7;
            }

            @Override
            public double topSpeed() {
                return 1;
            }

            @Override
            public double topSpin() {
                return 1;
            }
        }, null, null));
    }

    // ---- Inside ------------------------------------------------------------------------------------

    private static final BlockPos KEYS = new BlockPos(NOSE - BULKHEAD + 3, DECK + 1, Z - 2);

    private static void salon(Site site, Sculpt s) {
        int f = DECK + 1;
        s.box(NOSE - 20, f, Z - 1, NOSE - 8, f, Z + 1, Blocks.RED_CARPET);
        for (int u : new int[] {9, 17}) {
            int x = NOSE - u, top = (int) (middle(u) + 5);
            s.box(x, top - 1, Z, x, top + 1, Z, Blocks.CHAIN);
            s.set(x, top - 2, Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            for (int side = -1; side <= 1; side += 2) s.set(x + 1, DECK, Z + side * 3, Blocks.OCHRE_FROGLIGHT);
        }
        // Armchairs at the great windows, with a table between them. Books further back.
        for (int side = -1; side <= 1; side += 2) {
            Direction out = side < 0 ? Direction.NORTH : Direction.SOUTH;
            s.set(NOSE - 13, f, Z + side * 3, Sculpt.stairs(Blocks.CRIMSON_STAIRS, out.getOpposite(), false));
            s.set(NOSE - 16, f, Z + side * 3, Sculpt.stairs(Blocks.CRIMSON_STAIRS, out.getOpposite(), false));
            s.set(NOSE - 14, f, Z + side * 3, Blocks.DARK_OAK_FENCE);
            s.set(NOSE - 14, f + 1, Z + side * 3, Blocks.BROWN_CARPET);
        }
        for (int u = 20; u <= 23; u++) for (int y = f; y <= f + 3; y++) {
            int dz = 1;
            while (skin(u + 0.5, y + 0.5, dz + 1) < -1.3) dz++;
            s.set(NOSE - u, y, Z + dz, u == 20 ? Blocks.DARK_OAK_LOG : Blocks.BOOKSHELF);
        }
        s.set(NOSE - 8, f, Z - 4, Blocks.CARTOGRAPHY_TABLE);
        s.set(NOSE - 8, f, Z + 4, Blocks.LODESTONE);

        // The bulkhead, with the organ before it and the way aft beside it.
        for (int y = f; y <= f + 14; y++) for (int dz = -8; dz <= 8; dz++) if (skin(BULKHEAD + 0.5, y + 0.5, dz) < -1.3) s.set(NOSE - BULKHEAD, y, Z + dz, y == f + 6 ? BuildingBlocks.TRIM_CACHE_CORNER.get() : Blocks.DARK_OAK_PLANKS);
        s.box(NOSE - BULKHEAD, f, Z + 1, NOSE - BULKHEAD, f + 4, Z + 3, Sculpt.AIR);
        for (int i = 0; i < 2; i++) s.box(NOSE - BULKHEAD + 1 - i, f + i, Z + 1, NOSE - BULKHEAD + 1 - i, f + i, Z + 3, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
        organ(site, s, f);
    }

    /** Pipes of brass, tallest at the sides. Press the keys. */
    private static void organ(Site site, Sculpt s, int f) {
        int back = KEYS.getX() - 2;
        int[] tall = {8, 6, 5, 6, 7};
        for (int i = 0; i < tall.length; i++) {
            int z = KEYS.getZ() - 2 + i;
            for (int y = f; y <= f + tall[i]; y++) if (skin(NOSE - back + 0.5, y + 0.5, z - Z) < -1.3) s.set(back, y, z, y < f + 2 ? Blocks.DARK_OAK_LOG.defaultBlockState() : BuildingBlocks.CACHE.along(Direction.Axis.Y));
            if (i > 0) s.set(back + 1, f + 2, z, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP));
        }
        s.box(back + 1, f, KEYS.getZ() - 1, back + 1, f + 1, KEYS.getZ() + 2, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(KEYS.getX(), f, KEYS.getZ() - 1, KEYS.getX(), f, KEYS.getZ() + 1, Sculpt.slab(Blocks.QUARTZ_SLAB, true));
        s.set(KEYS.getX(), f, KEYS.getZ(), Blocks.NOTE_BLOCK);
        s.set(KEYS.getX() + 2, f, KEYS.getZ(), Sculpt.slab(Blocks.CRIMSON_SLAB, false));
        site.interacts.add(new Site.Interact("organ", KEYS, (live, player) -> play(live)));
    }

    private static final String PLAYING = "organ";
    /** The first bars of Bach's Toccata in D minor: the tick, the notes (as MIDI counts them) and nothing else. */
    private static final int[][] TOCCATA = {
            {0, 81, 69}, {3, 79, 67}, {6, 81, 69}, {32, 79, 67}, {35, 77, 65}, {38, 76, 64}, {41, 74, 62}, {44, 73, 61}, {50, 74, 62},
            {80, 69, 57}, {83, 67, 55}, {86, 69, 57}, {110, 64}, {115, 65, 53}, {120, 61, 49}, {126, 62, 50},
            {156, 57, 45}, {159, 55, 43}, {162, 57, 45}, {186, 55, 43}, {189, 53, 41}, {192, 52, 40}, {195, 50, 38}, {198, 49, 37}, {204, 50, 38},
            {236, 38}, {246, 61}, {252, 64}, {258, 67}, {264, 70}, {270, 73}, {276, 76}, {300, 38, 50, 74, 69}, {306, 66, 62}, {312, 74, 66, 69}};

    private static void play(LiveSite live) {
        Long until = (Long) live.memory().get(PLAYING);
        if (until != null && live.level.getGameTime() < until) return;
        live.memory().put(PLAYING, live.level.getGameTime() + 340);
        for (int[] bar : TOCCATA) live.after(bar[0], () -> {
            for (int i = 1; i < bar.length; i++) note(live, bar[i]);
        });
    }

    /** Each pipe is a note block that reaches its note: two octaves each. */
    private static void note(LiveSite live, int note) {
        int low = note >= 54 ? 54 : 30;
        SoundEvent pipe = (note >= 54 ? SoundEvents.NOTE_BLOCK_BIT : SoundEvents.NOTE_BLOCK_DIDGERIDOO).value();
        live.sound(KEYS.above(3), pipe, 1.6f, (float) Math.pow(2, (Math.min(note, low + 24) - low - 12) / 12.0));
        if (note >= 66) live.sound(KEYS.above(3), SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.4f, (float) Math.pow(2, (note - 78) / 12.0));
        Vec3 at = live.site.world(new Vec3(KEYS.getX() - 1.5, DECK + 7 + note % 3, KEYS.getZ() - 1.5 + note % 5));
        live.level.sendParticles(ParticleTypes.NOTE, at.x, at.y, at.z, 1, 0, 0, 0, 1);
    }

    /** The boiler still glows. Whoever comes this far finds a chest. */
    private static void engine(Site site, Sculpt s) {
        int f = ENGINE_DECK + 1, x = NOSE - 29;
        for (int u = 26; u <= 29; u++) for (int y = f; y <= f + 2; y++) {
            int dz = 1;
            while (skin(u + 0.5, y + 0.5, -dz - 1) < -1.3) dz++;
            if (u < 29) s.set(NOSE - u, y, Z - dz, u == 27 && y == f ? Sculpt.facing(Blocks.BLAST_FURNACE, Direction.SOUTH).setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true) : Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
        }
        // The shaft to the screw, and its flywheel.
        s.box(NOSE - 34, f + 2, Z, NOSE - 31, f + 2, Z, Blocks.POLISHED_DEEPSLATE);
        s.set(NOSE - 28, f + 4, Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        int top = f + 5;
        while (skin(28.5, top + 0.5, 0) < -1.3) s.set(NOSE - 28, top++, Z, Blocks.CHAIN);
        site.lootChest("whale", x, f, Z + 1, Direction.EAST, Site.Reach.DETOUR);
    }

    /** It breathes. */
    private static final class Spout extends Show {
        private Spout(LiveSite site) {
            super(site);
        }

        @Override
        protected boolean play() {
            int now = t % 220;
            if (now >= 36 || now % 2 != 0) return false;
            Vec3 hole = new Vec3(NOSE - 10.5, (int) (middle(11) + 7) + 4.2, Z + 0.5);
            for (int i = 0; i < 5; i++) particles(ParticleTypes.SPLASH, hole.add(0, i * 0.8, 0), 6, 0.15 + i * 0.12, 0.1);
            particles(ParticleTypes.CLOUD, hole.add(0, 1, 0), 3, 0.2, 0.05);
            if (now == 0) site.sound(BlockPos.containing(hole), SoundEvents.DOLPHIN_SWIM, 2, 0.5f);
            if (now == 0) site.sound(BlockPos.containing(hole), SoundEvents.PLAYER_SPLASH, 1, 0.6f);
            return false;
        }
    }
}
