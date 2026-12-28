package com.killclaude.rooms.content.cache;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The world's own feature (docs/layers/cache/README.md §5): a little copper submarine for four that runs on toothed rails, from the high
 * shelf to the sand, down through the blue hole inside a ring of falling water to the grotto, and on into the deep ({@link CacheDeep}).
 * It goes round by itself and comes when it is called.
 */
final class CacheBell {
    private CacheBell() {}

    static final int X = 56, Z = -88, DECK = Cache.SAND;
    private static final int KEEL = DECK - 3, TOP = DECK + 9;
    /** The cabin, the hole it fits through, and the falling water below the hole's lip. */
    private static final double BELL = 4.3, HOLE = 5.9, RIM = 7.1, WELL = 8.2;
    private static final String ID = "diving_bell";
    /** From the sand: the deep, the grotto, the sand and the shelf. */
    static final int[] STOPS = {CacheDeep.FLOOR - DECK, Cache.GROTTO - DECK, 0, Cache.SHELF - DECK};
    private static final int SAND_STOP = 2;
    private static final double SPEED = 4, DWELL = 5;
    /** Where the squid holds it on its way down, for how long, and how fast it falls when it lets go. */
    private static final double GRAB = -51, HELD = 2.8, DROP = 10;
    /** The frame ends just over the cabin at the shelf. */
    private static final int CROWN = Cache.SHELF + 13;

    static void build(Site site, Sculpt s, boolean openRoof) {
        well(s);
        dock(s);
        jetty(s);
        rails(s);
        cabin(s);
        // What the frame hangs from.
        int ceiling = openRoof ? Cache.OPEN_ROOF_Y : Cache.ceilingY(X, Z) + 1;
        for (int side = -6; side <= 6; side += 12) CacheMassing.heavyChain(s, X + side, CROWN + 1, Z, ceiling);

        site.body(new Site.Body(ID, new BlockPos(X - 4, KEEL, Z - 4), new BlockPos(X + 4, TOP, Z + 4), 120, KinematicMover.hold(), null, null));
        site.laterPaths.put(ID, tour());
        site.link(X, DECK + 1, Z, X + 7, Cache.SHELF + 1, Z);
        site.link(X, DECK + 1, Z, X, Cache.GROTTO + 1, Z - 6);
        site.link(X, DECK + 1, Z, X, CacheDeep.FLOOR + 1, Z - 7);
        call(site, s, 0, X + 5, Z - 6);
        call(site, s, 1, X + 5, Z - 8);
        call(site, s, 2, X + 4, Z - 7);
        call(site, s, 3, X + 8, Z + 3);
        site.onSetup.add(live -> {
            Ride ride = new Ride(live);
            live.memory().put(ID, ride);
            live.drive(ID, ride);
        });
        site.camera("bell", 72, 50, -104, 56, 48, -88).camera("bell_window", 42, 49, -74, 56, 47, -88).camera("bell_well", 63, 29, -99, 55, 34, -86).camera("bell_shelf", 80, 84, -76, 60, 80, -88)
                .camera("bell_inside", 58.2, 46.7, -89.4, 50, 45.5, -80);
    }

    /** The blue hole: a lip level with the sand, and under it a round well with water falling down its side, and then a plain shaft. */
    private static void well(Sculpt s) {
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            double r = Math.hypot(dx, dz);
            int x = X + dx, z = Z + dz;
            if (r <= HOLE) s.clear(x, CacheDeep.ROOF - 2, z, x, DECK, z);
            else if (r <= WELL) {
                s.clear(x, Cache.GROTTO + 1, z, x, DECK - 3, z);
                s.box(x, DECK - 2, z, x, DECK - 1, z, CachePalette.ROCK);
                // Over the walk round the hole the lip hangs lower, and hides where the water comes from.
                if (r <= RIM) {
                    s.set(x, DECK - 3, z, CachePalette.ROCK);
                    s.set(x, Cache.GROTTO, z, Blocks.WAXED_CUT_COPPER);
                }
                s.set(x, DECK, z, r < HOLE + 1 ? Blocks.WAXED_CUT_COPPER : Blocks.SMOOTH_SANDSTONE);
            } else if (r <= WELL + 1.2) for (int y = Cache.GROTTO + 9; y < DECK; y++) s.set(x, y, z, y % 7 == 0 && (dx == 0 || dz == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : CachePalette.ROCK.at(x, y, z, s.seed, 0));
            // Rings of lamps in the shaft below, to ride past.
            if (r > HOLE && r <= HOLE + 1.1) for (int y = CacheDeep.ROOF; y < Cache.GROTTO; y++) s.set(x, y, z, y % 4 != 2 ? Blocks.WAXED_EXPOSED_CUT_COPPER : (dx + dz) % 3 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.WAXED_COPPER_BLOCK);
            // A dry gap to the north, towards the shrine.
            if (r > RIM && r <= WELL && !(dz < 0 && Math.abs(dx) <= 2)) {
                s.set(x, Cache.GROTTO - 1, z, dx * dz % 3 == 0 ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE);
                s.set(x, Cache.GROTTO, z, Blocks.WATER);
            }
        }
        // Once every wall stands.
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            double r = Math.hypot(dx, dz);
            if (r > RIM && r <= WELL && !(dz < 0 && Math.abs(dx) <= 2)) Cache.fall(s, X + dx, Cache.GROTTO + 1, DECK - 3, Z + dz);
        }
    }

    /** In the city's square: a basin that whoever fell all the way lands in, and that the keel settles into. */
    private static void dock(Sculpt s) {
        int g = CacheDeep.FLOOR;
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
            double r = Math.hypot(dx, dz);
            int x = X + dx, z = Z + dz;
            if (r > HOLE + 1.1) continue;
            if (r > HOLE) s.box(x, g - 5, z, x, g, z, Blocks.WAXED_CUT_COPPER);
            else {
                s.set(x, g - 5, z, Math.floorMod(dx, 3) == 0 && Math.floorMod(dz, 3) == 0 ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE);
                s.box(x, g - 4, z, x, g, z, Blocks.WATER);
            }
        }
    }

    /** Four toothed columns from the basin to the crown, and rings that hold them together where they stand free. */
    private static void rails(Sculpt s) {
        for (int side = -1; side <= 1; side += 2) for (int end = -1; end <= 1; end += 2) for (int y = CacheDeep.FLOOR - 4; y <= CROWN; y++) {
            s.set(X + side * 5, y, Z + end * 3, (y & 1) == 0 ? Blocks.POLISHED_DEEPSLATE : BuildingBlocks.HULL_PLATE.get());
        }
        for (int y : new int[] {-19, 7, 57, 69, CROWN}) for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
            double r = Math.hypot(dx, dz);
            if (r > HOLE && r <= RIM && s.v.isAir(X + dx, y, Z + dz)) s.set(X + dx, y, Z + dz, dx == 0 || dz == 0 ? Blocks.OCHRE_FROGLIGHT : BuildingBlocks.HULL_PLATE.get());
        }
        // The winding house on the crown: a wheel on its side.
        for (int k = -7; k <= 7; k++) {
            s.set(X + k, CROWN + 1, Z, Blocks.WAXED_CUT_COPPER);
            s.set(X, CROWN + 1, Z + k, Blocks.WAXED_CUT_COPPER);
        }
        s.fill(Sdf.cylinder(X + 0.5, Z + 0.5, 2.6, CROWN + 1, CROWN + 2), CachePalette.COPPER);
    }

    /** From the shelf out to where the bell stops. */
    private static void jetty(Sculpt s) {
        int y = Cache.SHELF;
        for (int x = X + 6; x <= 77; x++) for (int z = Z - 2; z <= Z + 3; z++) {
            boolean side = z == Z - 2 || z == Z + 3;
            if (s.v.isFull(x, y, z)) continue;
            s.set(x, y, z, side ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
            if (side) s.set(x, y + 1, z, Blocks.DARK_OAK_FENCE);
            if (side && x % 5 == 2) {
                s.set(x, y + 2, z, Blocks.LANTERN);
                s.box(x, y - 2, z, x, y - 1, z, Blocks.DARK_OAK_LOG);
            }
        }
        // Struts back to the rock.
        for (int z = Z - 1; z <= Z + 2; z += 3) for (int i = 0; i <= 7; i++) for (int up = 0; up <= 1; up++) if (s.v.isAir(70 + i, y - 1 - i + up - 1, z)) s.set(70 + i, y - 1 - i + up - 1, z, Blocks.DARK_OAK_LOG);
    }

    /** Doors to the north and the east, and round windows everywhere else. */
    private static void cabin(Sculpt s) {
        for (int y = KEEL; y <= TOP; y++) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double r = Math.hypot(dx, dz);
            double wide = y < DECK ? BELL * Math.sqrt(1 - Math.pow((DECK - y) / 4.4, 2)) : y <= DECK + 5 ? BELL : BELL * Math.sqrt(Math.max(0.03, 1 - Math.pow((y - DECK - 5) / 4.2, 2)));
            if (r > wide) continue;
            boolean door = dz < 0 && Math.abs(dx) <= 1 || dx > 0 && Math.abs(dz) <= 1;
            int x = X + dx, z = Z + dz, up = y - DECK;
            if (up < 0) s.set(x, y, z, y == KEEL && r < 1.2 ? Blocks.SEA_LANTERN : up == -1 ? Blocks.WAXED_CUT_COPPER : BuildingBlocks.HULL_PLATE.get());
            else if (up == 0) s.set(x, y, z, r > 3.4 ? Blocks.WAXED_CUT_COPPER : Blocks.DARK_OAK_PLANKS);
            else if (up > 5) {
                if (r > wide - 1.95 || y == TOP) s.set(x, y, z, up == 6 ? BuildingBlocks.HULL_PLATE.get() : up == 7 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
            } else if (r > 3.4 && (!door || up == 5)) s.set(x, y, z, pane(dx, dz, up) ? BuildingBlocks.SEA_GLASS.get() : up == 1 || up == 5 ? BuildingBlocks.HULL_PLATE.get() : Blocks.WAXED_COPPER_BLOCK);
        }
        // Two lamps in front, over the great window, and one inside.
        for (int side = -1; side <= 1; side += 2) s.set(X + side, DECK + 6, Z + 4, Blocks.SEA_LANTERN);
        s.set(X, TOP - 1, Z, Blocks.WAXED_CUT_COPPER);
        s.set(X, TOP - 2, Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // A dial between the windows, for those who like to know how deep.
        s.set(X - 3, DECK + 3, Z + 3, Blocks.WAXED_COPPER_BULB);
    }

    /** One great window to the south, one to the west, each five wide and round at the corners, and one more by the door. */
    private static boolean pane(int dx, int dz, int up) {
        if (up < 2 || up > 4) return dz == 4 && dx == 0 && up == 1 || dx == -4 && dz == 0 && up == 1;
        return dz >= 3 && Math.abs(dx) <= 2 || dx <= -3 && Math.abs(dz) <= 2 || dx == 3 && dz == -3 && up == 3;
    }

    /** A small bell on a post. Ring it, and the big one comes. */
    private static void call(Site site, Sculpt s, int stop, int x, int z) {
        int y = DECK + STOPS[stop] + 1;
        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
        s.set(x, y + 1, z, Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, net.minecraft.core.Direction.SOUTH));
        BlockPos at = new BlockPos(x, y + 1, z);
        site.interacts.add(new Site.Interact("call_bell_" + stop, at, (live, player) -> {
            live.sound(at, SoundEvents.BELL_BLOCK, 2, 1.3f);
            ride(live).call(stop);
        }));
    }

    static Ride ride(LiveSite live) {
        return (Ride) live.memory().get(ID);
    }

    /** All its ways once, for the level's checks. */
    private static KinematicMover.Path tour() {
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                double low = STOPS[0], high = STOPS[STOPS.length - 1], t = seconds / 60;
                return new Vec3(0, t < 0.35 ? high * t / 0.35 : high + (low - high) * Math.min(1, (t - 0.35) / 0.6), 0);
            }

            @Override
            public double topSpeed() {
                return SPEED;
            }
        };
    }

    /** Up and down by itself, with a rest at every stop. A call goes before the round. Server thread only. */
    static final class Ride implements KinematicMover.Path {
        private final LiveSite live;
        private double last, at, speed, waited, held;
        private int stop = SAND_STOP, way = 1, called = -1;
        /** On this way down the squid has already had it. */
        private boolean let;

        Ride(LiveSite live) {
            this.live = live;
        }

        void call(int to) {
            called = to;
            waited = DWELL;
        }

        /** Blocks above the sand's stop. */
        double height() {
            return at;
        }

        /** 0 to 1: how hard it is being shaken. */
        private double shaking() {
            return held > 0 ? Math.sin(Math.PI * Math.min(1, held / HELD)) : 0;
        }

        @Override
        public Vec3 offset(double seconds) {
            // A path that starts over after its body was built again counts from zero.
            double passed = Math.clamp(seconds - last, 0, 0.1);
            last = seconds;
            double left = STOPS[stop] - at;
            if (Math.abs(left) < 1e-3) {
                speed = 0;
                let = false;
                waited += passed;
                if (waited < DWELL) return new Vec3(0, at, 0);
                waited = 0;
                if (called >= 0) {
                    stop = called;
                    called = -1;
                } else {
                    if (stop + way < 0 || stop + way >= STOPS.length) way = -way;
                    stop += way;
                }
                return new Vec3(0, at, 0);
            }
            boolean down = left < 0;
            if (down && !let && at > GRAB && at - speed * passed <= GRAB) {
                at = GRAB;
                speed = 0;
                held = 1e-6;
                let = true;
                noise(SoundEvents.ELDER_GUARDIAN_AMBIENT, 0.55f);
                noise(SoundEvents.ANVIL_LAND, 0.4f);
            }
            if (held > 0) {
                held += passed;
                if (held < HELD) return new Vec3(Math.sin(seconds * 21) * 0.12 * shaking(), at, Math.sin(seconds * 17) * 0.12 * shaking());
                held = 0;
                noise(SoundEvents.CHAIN_BREAK, 0.5f);
            }
            // Eases off and in: never faster than it can still stop. Out of the squid's arms it falls, slower than anyone in it would.
            boolean falls = down && let;
            double top = falls ? DROP : SPEED, pull = falls ? 9 : 2;
            speed = Math.min(Math.min(top, speed + pull * passed), Math.max(0.15, Math.sqrt((falls ? 9 : 4) * Math.abs(left))));
            at += Math.clamp(left, -speed * passed, speed * passed);
            return new Vec3(0, at, 0);
        }

        private void noise(SoundEvent sound, float pitch) {
            BlockPos where = new BlockPos(X, (int) (DECK + at) + 3, Z);
            live.after(0, () -> live.sound(where, sound, 2.5f, pitch));
        }

        @Override
        public double roll(double seconds) {
            return Math.sin(seconds * 9) * 0.05 * shaking();
        }

        @Override
        public double pitch(double seconds) {
            return Math.sin(seconds * 7 + 1) * 0.05 * shaking();
        }

        @Override
        public double topSpeed() {
            return DROP;
        }

        @Override
        public double topSpin() {
            return 1;
        }
    }
}
