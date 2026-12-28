package com.killclaude.rooms.content.cache;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.CachePalette;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The world's own feature (docs/layers/cache/README.md §5): a copper bell for four on a chain, from the high shelf to the sand and
 * down through the blue hole, inside a ring of falling water, to the grotto. It goes round by itself and comes when it is called.
 */
final class CacheBell {
    private CacheBell() {}

    private static final int X = 56, Z = -88, DECK = Cache.SAND, TOP = DECK + 9, CHAIN = TOP + 54;
    /** The bell, the hole it fits through, and the falling water below the hole's lip. */
    private static final double BELL = 4.3, HOLE = 5.9, RIM = 7.1, WELL = 8.2;
    private static final String ID = "diving_bell";
    /** From the sand: the grotto, the sand and the shelf. */
    private static final int[] STOPS = {Cache.GROTTO - DECK, 0, Cache.SHELF - DECK};
    private static final double SPEED = 4, DWELL = 5;

    static void build(Site site, Sculpt s, boolean openRoof) {
        well(s);
        jetty(s);
        bell(s);
        // What it hangs from.
        int ceiling = openRoof ? Cache.OPEN_ROOF_Y : Cache.ceilingY(X, Z) + 1;
        for (int side = -5; side <= 5; side += 10) CacheMassing.heavyChain(s, X + side, Cache.SHELF + 14, Z, ceiling);

        site.body(new Site.Body(ID, new BlockPos(X - 4, DECK, Z - 4), new BlockPos(X + 4, CHAIN, Z + 4), 120, KinematicMover.hold(), null, null));
        site.laterPaths.put(ID, tour());
        site.link(X, DECK + 1, Z, X + 7, Cache.SHELF + 1, Z);
        site.link(X, DECK + 1, Z, X, Cache.GROTTO + 1, Z - 6);
        call(site, s, 0, X + 5, Z - 8);
        call(site, s, 1, X + 4, Z + 7);
        call(site, s, 2, X + 8, Z + 3);
        site.onSetup.add(live -> {
            Ride ride = new Ride();
            live.memory().put(ID, ride);
            live.drive(ID, ride);
        });
        site.camera("bell", 40, 52, -70, 56, 47, -88).camera("bell_well", 63, 29, -99, 55, 34, -86).camera("bell_shelf", 80, 84, -76, 60, 80, -88);
    }

    /** The blue hole: a lip level with the sand, and under it a round well with water falling down its side. */
    private static void well(Sculpt s) {
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            double r = Math.hypot(dx, dz);
            int x = X + dx, z = Z + dz;
            if (r <= HOLE) s.clear(x, Cache.GROTTO + 1, z, x, DECK, z);
            else if (r <= WELL) {
                s.clear(x, Cache.GROTTO + 1, z, x, DECK - 3, z);
                s.box(x, DECK - 2, z, x, DECK - 1, z, CachePalette.ROCK);
                // Over the walk round the bell the lip hangs lower, and hides where the water comes from.
                if (r <= RIM) {
                    s.set(x, DECK - 3, z, CachePalette.ROCK);
                    s.set(x, Cache.GROTTO, z, Blocks.SMOOTH_STONE);
                }
                s.set(x, DECK, z, r < HOLE + 1 ? Blocks.WAXED_CUT_COPPER : Blocks.SMOOTH_SANDSTONE);
            } else if (r <= WELL + 1.2) for (int y = Cache.GROTTO + 9; y < DECK; y++) s.set(x, y, z, y % 7 == 0 && (dx == 0 || dz == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : CachePalette.ROCK.at(x, y, z, s.seed, 0));
            // The bell's floor ends level with the grotto's.
            if (r <= HOLE) {
                s.set(x, Cache.GROTTO - 1, z, Blocks.DARK_PRISMARINE);
                s.clear(x, Cache.GROTTO, z, x, Cache.GROTTO, z);
            }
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

    private static void bell(Sculpt s) {
        for (int y = DECK; y <= TOP; y++) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double r = Math.hypot(dx, dz), wide = y <= DECK + 5 ? BELL : BELL * Math.sqrt(Math.max(0.03, 1 - Math.pow((y - DECK - 5) / 4.2, 2)));
            if (r > wide) continue;
            boolean door = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
            if (y == DECK) s.set(X + dx, y, Z + dz, r > 3.4 ? Blocks.WAXED_CUT_COPPER : Blocks.DARK_OAK_PLANKS);
            else if (y > DECK + 5) {
                if (r > wide - 1.5 || y == TOP) s.set(X + dx, y, Z + dz, y == DECK + 6 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
            } else if (r > 3.4 && (!door || y == DECK + 5)) s.set(X + dx, y, Z + dz, !door && y > DECK + 1 && y < DECK + 5 && Math.abs(dx) == Math.abs(dz) ? Blocks.GLASS : Blocks.WAXED_COPPER_BLOCK);
        }
        s.set(X, TOP - 1, Z, Blocks.WAXED_CUT_COPPER);
        s.set(X, TOP - 2, Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        CacheMassing.heavyChain(s, X, TOP + 1, Z, CHAIN);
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
                double low = STOPS[0], high = STOPS[2], t = seconds / 60;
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
        private double last, at, speed, waited;
        private int stop = 1, way = 1, called = -1;

        void call(int to) {
            called = to;
            waited = DWELL;
        }

        /** Blocks above the sand's stop. */
        double height() {
            return at;
        }

        @Override
        public Vec3 offset(double seconds) {
            // A path that starts over after its body was built again counts from zero.
            double passed = Math.clamp(seconds - last, 0, 0.1);
            last = seconds;
            double left = STOPS[stop] - at;
            if (Math.abs(left) < 1e-3) {
                speed = 0;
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
            // Eases off and in: never faster than it can still stop.
            speed = Math.min(Math.min(SPEED, speed + 2 * passed), Math.max(0.15, Math.sqrt(4 * Math.abs(left))));
            at += Math.clamp(left, -speed * passed, speed * passed);
            return new Vec3(0, at, 0);
        }

        @Override
        public double topSpeed() {
            return SPEED;
        }
    }
}
