package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubeStation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** The mail tubes on the hub's land (docs/HUB.md §3): {@link Homestead#TUBES} with a station at every end. */
public final class HubTubes {
    private HubTubes() {}

    /** The plots with a station, in the order of the network. */
    static final List<String> STOPS = List.of("post_office", "tube_gate", "tube_yard", "tube_ranch", "tube_old_town", "tube_lighthouse", "ledge");
    /** Over the middle of the wall of request cards at the gate, where the cards come out. */
    private static final Vec3 WALL = Vec3.atBottomCenterOf(HubGate.cardsArrive()).add(0, 0.2, 0);

    /** In the level's own coordinates. */
    public static TubeNet net(boolean before) {
        List<TubeNet.Stop> stops = new ArrayList<>();
        for (String id : STOPS) {
            Plot plot = Homestead.plot(id);
            stops.add(new TubeNet.Stop(id, new Vec3(plot.x() + 0.5, plot.y() + 1, plot.z() + 0.5), top(plot), plot.faces(), !id.equals("post_office")));
        }
        List<TubeNet.Line> lines = new ArrayList<>();
        for (List<Vec3> way : Homestead.TUBES) {
            // The land counts from the corner of a block, a pipe hangs over its middle.
            List<Vec3> bends = way.subList(1, way.size() - 1).stream().map(p -> p.add(0.5, 0, 0.5)).toList();
            lines.add(new TubeNet.Line(stopAt(way.get(0)), stopAt(way.get(way.size() - 1)), bends));
        }
        TubeNet.Chute wall = new TubeNet.Chute(STOPS.indexOf("tube_gate"), List.of(WALL.add(0, 4, 0)), WALL);
        return new TubeNet("hub", stops, lines, List.of(wall), STOPS.indexOf("tube_gate"), before);
    }

    private static double top(Plot plot) {
        for (List<Vec3> way : Homestead.TUBES) for (Vec3 end : List.of(way.get(0), way.get(way.size() - 1))) if (over(plot, end)) return end.y;
        throw new IllegalArgumentException("No tube ends at " + plot.id());
    }

    private static int stopAt(Vec3 end) {
        for (int i = 0; i < STOPS.size(); i++) if (over(Homestead.plot(STOPS.get(i)), end)) return i;
        throw new IllegalArgumentException("No station under " + end);
    }

    private static boolean over(Plot plot, Vec3 end) {
        return plot.x() == end.x && plot.z() == end.z;
    }

    /** Where they are in the world. */
    public static TubeNet inWorld(boolean before) {
        return World.of(before);
    }

    /** The shape of the island, worked out anew: it takes a moment. In the level's own coordinates. */
    public static Land land() {
        return Homestead.shape();
    }

    /** The island for the map at every station, by places in the world. */
    public static TubeNets.Ground ground() {
        Land land = land();
        return (x, z) -> {
            int lx = (int) Math.floor(x) - Homestead.ORIGIN.getX(), lz = (int) Math.floor(z) - Homestead.ORIGIN.getZ();
            return land.top(lx, lz) != Land.NONE && (land.water(lx, lz) == Land.NONE || HarbourLand.outside(lx, lz) <= 0);
        };
    }

    /** Worked out when somebody first asks. */
    private static final class World {
        private static final TubeNet BEFORE = net(true).moved(Vec3.atLowerCornerOf(Homestead.ORIGIN)), AFTER = net(false).moved(Vec3.atLowerCornerOf(Homestead.ORIGIN));

        static TubeNet of(boolean before) {
            return before ? BEFORE : AFTER;
        }
    }

    /** The widest road is this far from its middle to its edge, and a post leaves room beside it. */
    private static final double ROADSIDE = 4;

    /** No post stands on a road or at its edge, where people walk: a pipe spans a road without one. */
    private static boolean offRoads(Land land, int x, int z) {
        return !land.paved(x, z) && land.toRoad(x, z) > ROADSIDE && !HarbourLand.built(x, z);
    }

    /** Stations and posts. After whatever stands round them, so that a floor may run straight through. */
    static void build(Site site, Land land, boolean before) {
        TubeNet net = net(before);
        for (int i = 0; i < STOPS.size(); i++) TubeStation.build(site.sculpt, net, i);
        TubeStation.posts(site.sculpt, net, land::top, (x, z) -> land.top(x, z) != Land.NONE && offRoads(land, x, z) && !land.onPlot(x, z) && !land.nearWater(x, z, 1));
        site.camera("tubes", 60, 158, 60, 10, 132, 0).camera("tube_station", 10, 124.5, -5, 16.5, 123.5, -16.5).camera("tube_gate", 6, 143, -66, 18, 143, -86)
                // From where a party arrives, up the road: no post may stand in it.
                .camera("tube_spawn", 0.5, 116.7, 84.5, 0.5, 118, 60);
    }
}
