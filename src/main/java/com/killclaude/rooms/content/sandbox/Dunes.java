package com.killclaude.rooms.content.sandbox;

import com.killclaude.director.Economy;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.yacht.Buried;
import com.killclaude.physics.yacht.Jetty;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.physics.yacht.Yacht;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.run.RunEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The sand yacht's loop through the north dunes (docs/layers/sandbox/README.md §5): two long straights and two wide bends, three
 * landings, and three crates in the sand that only a yacht under sail pulls out.
 */
public final class Dunes {
    private Dunes() {}

    private static final String OWNER = "site/sandbox/yacht", HAUL = "haul";
    /** The two bends: how far to either side their middles are, how far north, and their radius. */
    private static final double SIDE = 82, NORTH = -106.5, RADIUS = 19.5;
    /** Of the deck at a landing. */
    private static final double LOW = Sandbox.BEACH + 5;
    /** Half the height of a crest, about how long a wave is, and the level ground on either side of a landing. */
    private static final double CREST = 1.8, WAVE = 33, LEVEL = 9;
    /** Going round from the west end: that one, behind the castle beside the road to the north door, and the east end. */
    private static final double GATE = Math.PI * RADIUS / 2 + SIDE + 9, EAST = Math.PI * RADIUS + 2 * SIDE;
    /** Where the yacht lies when nobody needs it: behind the castle. */
    private static final int HOME = 1;
    /** A player this near to a landing has the yacht built. From then on it stays until the run is over. */
    private static final double WAKE = 80;
    public static final Rut RUT = rut();
    private static final Map<Long, Double> FLOOR = RUT.floor();
    /** The first two pay Tokens, the last has a large chest's loot for everyone. */
    public static final List<Buried> CRATES = List.of(new Buried("near", LEVEL + low(0, 1), false, 1), new Buried("far", GATE + LEVEL + low(1, 2), false, 2),
            new Buried("deep", EAST + LEVEL + low(2, 2), false, 3));

    /** In the level's own coordinates. */
    private static Rut rut() {
        double straight = 2 * SIDE, bend = Math.PI * RADIUS, all = 2 * straight + 2 * bend;
        List<Vec3> line = new ArrayList<>();
        int n = (int) (all * 2);
        for (int i = 0; i < n; i++) {
            double s = all * i / n, at = s;
            double x, z;
            if (at < bend / 2 || at >= bend * 1.5 + 2 * straight) {
                double a = (at < bend / 2 ? at : at - all) / RADIUS;
                x = -SIDE - Math.cos(a) * RADIUS;
                z = NORTH + Math.sin(a) * RADIUS;
            } else if ((at -= bend / 2) < straight) {
                x = -SIDE + at;
                z = NORTH + RADIUS;
            } else if ((at -= straight) < bend) {
                x = SIDE + Math.sin(at / RADIUS) * RADIUS;
                z = NORTH + Math.cos(at / RADIUS) * RADIUS;
            } else {
                x = SIDE - (at - bend);
                z = NORTH - RADIUS;
            }
            line.add(new Vec3(x, height(s, all), z));
        }
        return new Rut(line, 0, GATE / all, EAST / all);
    }

    private static double from(int landing) {
        return landing == 0 ? 0 : landing == 1 ? GATE : landing == 2 ? EAST : 2 * (2 * SIDE + Math.PI * RADIUS);
    }

    private static double span(int landing) {
        return from(landing + 1) - from(landing) - 2 * LEVEL;
    }

    /** From where the waves after a landing begin to one of the dips between them. */
    private static double low(int landing, int dip) {
        return span(landing) / Math.round(span(landing) / WAVE) * dip;
    }

    private static double height(double s, double all) {
        for (int i = 0; i < 3; i++) {
            double in = s - from(i) - LEVEL;
            if (in > 0 && in < span(i)) return LOW + CREST * (1 - Math.cos(Math.PI * 2 * in / low(i, 1)));
        }
        return LOW;
    }

    /** The ground under it, for the land: {x, z, height}. */
    static double[][] road() {
        int n = 120;
        double[][] way = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            Vec3 at = RUT.at(RUT.length() * i / n);
            way[i] = new double[] {at.x, at.z, at.y - 2.4};
        }
        return way;
    }

    /** Whether nothing may grow or stand here: the yacht, its mast and its crates come by. */
    static boolean near(int x, int z) {
        return FLOOR.containsKey(Rut.column(x, z)) || CRATES.stream().anyMatch(crate -> Math.hypot(crate.at(RUT).getX() - x, crate.at(RUT).getZ() - z) < 6);
    }

    /** The bed, cut to the half block, with the lines its runners have worn. */
    static void bed(Sculpt s) {
        FLOOR.forEach((column, y) -> {
            int x = (int) (column >> 32), z = (int) (long) column, full = Mth.floor(y);
            s.box(x, full - 3, z, x, full - 1, z, Blocks.SMOOTH_SANDSTONE);
            s.clear(x, full, z, x, full + 14, z);
            if (y - full >= 0.5) s.set(x, full, z, Blocks.SMOOTH_SANDSTONE_SLAB);
        });
        for (double at = 0; at < RUT.length(); at += 0.4) for (int side = -1; side <= 1; side += 2) {
            Vec3 p = RUT.at(at).add(RUT.right(at).scale(2.1 * side));
            Double y = FLOOR.get(Rut.column(Mth.floor(p.x), Mth.floor(p.z)));
            if (y == null) continue;
            BlockPos pos = BlockPos.containing(p.x, Mth.floor(y), p.z);
            if (s.v.isAir(pos.getX(), pos.getY(), pos.getZ())) s.set(pos.getX(), pos.getY() - 1, pos.getZ(), Blocks.RED_SANDSTONE);
            else s.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.RED_SANDSTONE_SLAB);
        }
    }

    static void build(Site site, Sculpt s) {
        BiConsumer<BlockPos, BlockState> set = (pos, state) -> s.set(pos.getX(), pos.getY(), pos.getZ(), state);
        for (int i = 0; i < 3; i++) Jetty.build(RUT, i, FLOOR.keySet(), Sandbox.BEACH, set);
        for (Buried crate : CRATES) crate.ground(RUT, set);
        Vec3 dock = RUT.at(GATE);
        site.arrival("yacht", dock.x, LOW, dock.z + 5, 180);
        site.camera("yacht", dock.x + 16, LOW + 9, dock.z + 16, dock.x - 6, LOW, dock.z - 8);
        Vec3 deep = RUT.at(CRATES.get(2).along());
        site.camera("yacht_crate", deep.x + 9, LOW + 6, deep.z - 4, deep.x, LOW, deep.z + 5);
        site.onSetup.add(live -> live.play(new Sails(live)));
    }

    /** The one of this run, or null before anybody was near. */
    public static Yacht yacht(LiveSite live) {
        return PhysicsRegistry.bodies(live.level, OWNER).stream().map(Yacht::of).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** The yacht in a run: there from the first time somebody comes near, gone when the run is over. */
    private static final class Sails extends Show {
        Sails(LiveSite live) {
            super(live);
            for (Buried crate : CRATES) if (had(crate)) crate.flag(RUT, live::set, false);
        }

        private boolean had(Buried crate) {
            return site.facts().has(HAUL, crate.id());
        }

        @Override
        protected boolean play() {
            if (t % 10 != 0 || yacht(site) != null) return false;
            Vec3 home = site.site.world(RUT.at(RUT.landing(HOME)));
            if (site.playersHere().stream().noneMatch(p -> p.position().distanceTo(home) < WAKE) || !site.level.isLoaded(BlockPos.containing(home))) return false;
            PhysicsRegistry.remove(site.level, OWNER);
            Vec3 by = Vec3.atLowerCornerOf(site.site.origin);
            Yacht made = Yacht.launch(site.level, RUT.moved(by), OWNER, HOME);
            if (made == null) return false;
            for (int i = 0; i < 3; i++) made.bell(site.site.world(Jetty.bell(RUT, i)), i);
            List<Buried> left = CRATES.stream().filter(crate -> !had(crate)).toList();
            for (Buried crate : left) {
                crate.flag(RUT, site::set, true);
                crate.crate(RUT, site::set);
            }
            made.buried(left, new Yacht.Digs() {
                @Override
                public void hooked(Buried crate) {
                    crate.flag(RUT, site::set, false);
                }

                @Override
                public void home(Buried crate, Vec3 at) {
                    if (!site.facts().mark(HAUL, crate.id())) return;
                    if (crate.sail() == com.killclaude.physics.yacht.Sailing.FULL) {
                        site.loot().treasure(HAUL + "_" + crate.id(), at);
                        return;
                    }
                    int pay = Economy.HAUL_PAY[crate.sail() - 1];
                    site.run.pay(RunEvent.Pay.HAUL, Economy.pay(pay, site.run.layer()), Component.translatable("killclaude.yacht.haul"));
                }
            });
            return false;
        }

        @Override
        public void end() {
            super.end();
            PhysicsRegistry.remove(site.level, OWNER);
        }
    }
}
