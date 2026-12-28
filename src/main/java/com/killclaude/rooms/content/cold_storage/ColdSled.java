package com.killclaude.rooms.content.cold_storage;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.sled.Course;
import com.killclaude.physics.sled.Sled;
import com.killclaude.physics.sled.Sledding;
import com.killclaude.physics.sled.Trough;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The sled run through the glacier (docs/layers/cold_storage/README.md §5). The rope goes up from the west shore along the inner
 * face of the ice, past the back of the hotel, with the whole bowl to look at. From the top the way goes back outside of that,
 * through the ice, in one bend after the other, and comes out over the shore again.
 */
public final class ColdSled {
    private ColdSled() {}

    private static final String OWNER = "cold_storage/sled";
    /** Going round the bowl, measured from the north to the west in degrees and from the middle in blocks. */
    private static final double ROPE = 134, RIDE = 148.5, SWING = 4, BENDS = 2.5;
    private static final Course COURSE = new Course(ColdStorage.SHORE + 1, 121, 206, 8, 196,
            new double[][] {{0, 1}, {0.03, 1}, {0.32, 0.64}, {0.36, 0.62}, {0.6, 0.32}, {0.74, 0.28}, {0.88, 0.02}, {0.93, 0}, {1, 0}},
            new double[][] {{440, 2.4, 7}, {468, 2.4, 7}});
    /** On the outside of five bends, one side and then the other. */
    private static final double[] GATES = {315, 342, 371, 402, 430};
    /** A player this near has the sled built. From then on it stays until the run is over. */
    private static final double WAKE = 90;
    private static final Rut RUT = rut();
    private static final Set<Long> ROOM = RUT.floor(6, 7.5, 0, 0).keySet();

    /** In the level's own coordinates. */
    public static Rut rut() {
        List<Vec3> points = new ArrayList<>(List.of(new Vec3(-105.5, 0, 14.5), new Vec3(-105.5, 0, 8), new Vec3(-107.5, 0, -2), new Vec3(-113, 0, -13), new Vec3(-120.5, 0, -24), new Vec3(-125.5, 0, -35)));
        for (int turn = 70; turn > 14; turn -= 6) points.add(round(turn, ROPE - 6 * Math.max(0, 40 - turn) / 25.0));
        points.add(new Vec3(-24, 0, -122));
        points.add(new Vec3(-18, 0, -122));
        for (int turn = -60; turn <= 60; turn += 30) points.add(new Vec3(-18 + 15 * Math.cos(Math.toRadians(turn)), 0, -137 - 15 * Math.sin(Math.toRadians(turn))));
        points.add(new Vec3(-21, 0, -153));
        for (double turn = 18; turn <= 88; turn += 2.5) {
            double share = Math.clamp((turn - 16) / 54, 0, 1);
            points.add(round(turn, RIDE + 2 * Math.max(0, 1 - (turn - 14) / 8) + SWING * Math.sin(2 * Math.PI * BENDS * share)));
        }
        points.add(new Vec3(-149, 0, 6));
        points.add(new Vec3(-149, 0, 22));
        for (int turn = 30; turn <= 150; turn += 30) points.add(new Vec3(-127.25 - 21.75 * Math.cos(Math.toRadians(turn)), 0, 22 + 21.75 * Math.sin(Math.toRadians(turn))));
        points.add(new Vec3(-105.5, 0, 22));
        return COURSE.rut(smooth(points));
    }

    private static Vec3 round(double degrees, double r) {
        return new Vec3(-r * Math.sin(Math.toRadians(degrees)), 0, -r * Math.cos(Math.toRadians(degrees)));
    }

    /** A closed curve through these points, its corners rubbed off, from the first one on. */
    private static List<Vec3> smooth(List<Vec3> points) {
        List<Vec3> out = new ArrayList<>();
        int n = points.size();
        for (int i = 0; i < n; i++) {
            Vec3 a = points.get((i + n - 1) % n), b = points.get(i), c = points.get((i + 1) % n), d = points.get((i + 2) % n);
            int steps = Math.max(2, (int) (b.distanceTo(c) * 2));
            for (int k = 0; k < steps; k++) {
                float t = (float) k / steps;
                out.add(new Vec3(Mth.catmullrom(t, (float) a.x, (float) b.x, (float) c.x, (float) d.x), 0, Mth.catmullrom(t, (float) a.z, (float) b.z, (float) c.z, (float) d.z)));
            }
        }
        for (int again = 0; again < 60; again++) {
            List<Vec3> next = new ArrayList<>(out.size());
            for (int i = 0; i < out.size(); i++) next.add(out.get(i).scale(2).add(out.get((i + out.size() - 1) % out.size())).add(out.get((i + 1) % out.size())).scale(0.25));
            out = next;
        }
        // The first landing has to be the middle of a block.
        Vec3 off = points.getFirst().subtract(out.getFirst());
        List<Vec3> moved = new ArrayList<>(out.size());
        for (Vec3 at : out) moved.add(at.add(off));
        return moved;
    }

    public static List<Trough.Gate> gates(Rut rut) {
        List<Trough.Gate> out = new ArrayList<>();
        for (double at : GATES) out.add(new Trough.Gate(at, rut.bend(at) < 0));
        return out;
    }

    /** Whether nothing else may grow or stand here: along the run, and in sight of the station on the shore. */
    static boolean near(int x, int z) {
        return ROOM.contains(Rut.column(x, z)) || Math.abs(x + 98) < 13 && Math.abs(z - 14) < 17;
    }

    static void build(Site site, Sculpt s, Land land) {
        Trough.build(RUT, gates(RUT), 2, (pos, state) -> s.set(pos.getX(), pos.getY(), pos.getZ(), state));
        for (double at = 4; at < RUT.length(); at += 9) {
            light(s, at);
            post(s, land, at);
        }
        for (int landing = Sledding.BOTTOM; landing <= Sledding.TOP; landing++) station(s, land, landing);
        Vec3 top = RUT.at(RUT.landing(Sledding.TOP)), low = RUT.at(0);
        site.camera("sled", low.x + 11, low.y + 8, low.z + 14, low.x - 8, low.y + 1, low.z - 12);
        site.camera("sled_top", top.x, top.y + 1.7, top.z, -40, 70, -20);
        site.arrival("sled", low.x + 6, Mth.floor(low.y + 0.01), low.z, 90);
        Vec3 tunnel = RUT.at(425), on = RUT.at(440);
        site.camera("sled_tunnel", tunnel.x, tunnel.y + 1.7, tunnel.z, on.x, on.y + 0.8, on.z);
        Vec3 out = RUT.at(490), shore = RUT.at(520);
        site.camera("sled_out", out.x, out.y + 1.7, out.z, shore.x, shore.y, shore.z);
        site.onSetup.add(live -> live.play(new Ride(live)));
    }

    /** In the top of a wall, on one side and then on the other. */
    private static void light(Sculpt s, double at) {
        double side = Math.floorMod((int) (at / 9), 2) == 0 ? 4.3 : -4.3;
        Vec3 wall = RUT.at(at).add(RUT.right(at).scale(side));
        BlockPos pos = BlockPos.containing(wall.x, RUT.at(at).y + 0.2, wall.z);
        if (s.v.isFull(pos.getX(), pos.getY(), pos.getZ())) s.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.OCHRE_FROGLIGHT);
    }

    /** Where it stands over the ground it stands on timber. */
    private static void post(Sculpt s, Land land, double at) {
        for (int side = -1; side <= 1; side += 2) {
            Vec3 foot = RUT.at(at).add(RUT.right(at).scale(side * 3.2));
            int x = Mth.floor(foot.x), z = Mth.floor(foot.z), ground = land.top(x, z);
            if (ground == Land.NONE) continue;
            for (int y = ground + 1; y < foot.y - 2; y++) if (s.v.isAir(x, y, z)) s.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
        }
    }

    /** Planks level with the sled on the side of the bowl, and a bell on them. */
    private static void station(Sculpt s, Land land, int landing) {
        double along = RUT.landing(landing);
        Vec3 at = RUT.at(along), right = RUT.right(along), ahead = new Vec3(right.z, 0, -right.x);
        Set<Long> passes = RUT.floor(Trough.HALF_LONG, 2.2, 0, 0).keySet();
        int top = Mth.floor(at.y + 0.01);
        double wide = wide(landing);
        for (double u = -4; u <= 4; u += 0.5) for (double w = 2; w <= wide; w += 0.5) {
            Vec3 p = at.add(ahead.scale(u)).add(right.scale(w));
            int x = Mth.floor(p.x), z = Mth.floor(p.z), ground = land.top(x, z);
            if (passes.contains(Rut.column(x, z))) continue;
            s.clear(x, top, z, x, top + 4, z);
            s.set(x, top - 1, z, Blocks.SPRUCE_PLANKS);
            boolean corner = Math.abs(u) == 4 && w == wide;
            if (corner) for (int y = ground + 1; y < top - 1; y++) s.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
            if (corner) s.set(x, top, z, Blocks.LANTERN);
        }
        BlockPos bell = bell(landing);
        s.set(bell.getX(), bell.getY(), bell.getZ(), Blocks.BELL);
    }

    /** The one at the top is narrow, so that the bowl is what you see from the sled and not planks. */
    private static double wide(int landing) {
        return landing == Sledding.TOP ? 5 : 8;
    }

    static BlockPos bell(int landing) {
        double s = RUT.landing(landing);
        Vec3 right = RUT.right(s), ahead = new Vec3(right.z, 0, -right.x);
        return BlockPos.containing(RUT.at(s).add(ahead.scale(2.6)).add(right.scale(wide(landing) - 1.4)).add(0, 0.1, 0));
    }

    /** The one of this run, or null before anybody was near. */
    public static Sled sled(LiveSite live) {
        List<UUID> here = PhysicsRegistry.bodies(live.level, OWNER);
        return here.isEmpty() ? null : Sled.of(here.getFirst());
    }

    /** The sled in a run: there from the first time somebody comes near, gone when the run is over. */
    private static final class Ride extends Show {
        Ride(LiveSite live) {
            super(live);
        }

        @Override
        protected boolean play() {
            if (t % 10 != 0 || sled(site) != null) return false;
            Vec3 home = site.site.world(RUT.at(0)), top = site.site.world(RUT.at(RUT.landing(Sledding.TOP)));
            if (site.playersHere().stream().noneMatch(p -> p.position().distanceTo(home) < WAKE || p.position().distanceTo(top) < WAKE)) return false;
            if (!site.level.isLoaded(BlockPos.containing(home))) return false;
            PhysicsRegistry.remove(site.level, OWNER);
            Sled made = Sled.launch(site.level, RUT.moved(Vec3.atLowerCornerOf(site.site.origin)), gates(RUT), OWNER);
            for (int i = Sledding.BOTTOM; made != null && i <= Sledding.TOP; i++) made.station(site.site.world(bell(i)), i);
            return false;
        }

        @Override
        public void end() {
            super.end();
            PhysicsRegistry.remove(site.level, OWNER);
        }
    }
}
