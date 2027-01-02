package com.killclaude.rooms.content.cold_storage;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.style.GroveNooks;
import com.killclaude.rooms.style.ShrineNooks;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.HotelShell;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.IceHotel;
import com.killclaude.rooms.content.cold_storage.built.lighthouse.Lighthouse;
import com.killclaude.rooms.content.cold_storage.built.lighthouse.Slide;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Frost;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

/**
 * Cold Storage, an alternate layer 2 main area (docs/layers/cold_storage/README.md): "snow day. forever."
 * A frozen lake in a stepped glacier bowl, with a tilted icebreaker stuck in the middle.
 *
 * <p>x is east, z is south, the arena is at (0, 0). You arrive in the south and look north.
 */
public final class ColdStorage {
    private ColdStorage() {}

    /** Ground block heights: frozen lake, snow shore, and the four glacier steps (top 118 to 130). */
    public static final int LAKE = 60, SHORE = 64, STEP1 = 76, STEP2 = 90, STEP3 = 104, STEP4 = 118;
    /** The finale's floe radius and outer breaking-ring radius round (0, 0), at {@link #LAKE}. */
    public static final int ARENA = 26, ARENA_EDGE = 34;
    /** Radius of the glacier bowl, and grid half-width. */
    public static final int BOWL = 146, HALF = 158, UNDER = 0;

    /** Reserved origin in the run dimension (docs/layers/NEW_WORLD.md §1). */
    public static final BlockPos ORIGIN = new BlockPos(0, 48, -2048);

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces, int ax, int ay, int az) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(ax, ay, az), Reach.PLAIN);
    }

    /** Every reserved place on the map (docs/layers/cold_storage/README.md §2). */
    public static final List<Plot> PLOTS = List.of(
            plot("entry", Kind.ENTRY, 0, 76, 130, 9, Direction.NORTH, 0, 77, 121),
            plot("combat_shrine", Kind.SHRINE, 40, 71, 112, 11, Direction.WEST, 28, 72, 112),
            plot("cocoa_hut", Kind.SHOP, -32, 69, 108, 5, Direction.EAST, -27, 70, 108),
            plot("shop", Kind.SHOP, -56, LAKE, 40, 8, Direction.EAST, -47, LAKE + 1, 40),
            plot("lost_and_warm", Kind.SHOP, -19, 64, 94, 6, Direction.SOUTH, -19, 65, 101),
            plot("wide_spot", Kind.BRANCH, 74, 62, -14, 8, Direction.WEST, 64, 63, -14),
            plot("tall_spot", Kind.BRANCH, -100, 66, -34, 24, Direction.EAST, -75, 67, -34),
            plot("door_west", Kind.BRANCH, -104, 66, 56, 10, Direction.EAST, -93, 67, 56),
            plot("door_east", Kind.BRANCH, 104, 66, 66, 10, Direction.WEST, 94, 67, 66),
            plot("mountain_shrine", Kind.SHRINE, 42, LAKE, 38, 5, Direction.WEST, 36, LAKE + 1, 38),
            plot("reroll_shrine", Kind.SHRINE, -26, LAKE, 60, 4, Direction.EAST, -21, LAKE + 1, 60));

    /** Where a playground walk can start: at the entry, on the lake, by the ship, on the mountain. */
    public static final Map<String, Site.Arrival> VISITS = Map.of(
            "in", new Site.Arrival("in", new Vec3(0.5, 77, 130.5), 180),
            "lake", new Site.Arrival("lake", new Vec3(0.5, LAKE + 1, 24.5), 180),
            "ship", new Site.Arrival("ship", new Vec3(0.5, LAKE + 1, -34.5), 180),
            "peak", new Site.Arrival("peak", new Vec3(107.5, HarborLand.HEAD_TOP + 1, -46.5), 90));

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    public static Site build() {
        return build(false);
    }

    /** @param bare without stand-ins on the plots, to check the flat ground every builder gets */
    public static Site build(boolean bare) {
        Site site = new Site("cold_storage", ORIGIN, 0xC01D570L);
        site.biome = Biomes.ICE_SPIKES;
        Sculpt s = site.sculpt;
        Land land = HarborLand.shape();
        land.build(s, Frost.HARBOR);
        if (bare) site.plots.addAll(PLOTS);
        else {
            HotelShell.build(s);
            IceHotel.build(site, s);
            HotelShell.clad(s);
            ColdPlaces.build(site, s);
            ColdDoors.build(site, s, List.of("door_west", "door_east"));
            HarborTown.build(s, land);
            ColdPlaces.curioShop(site, s, land);
            // Both well out from the harbor, on opposite sides.
            ShrineNooks.icehouse(site, s, -54, 61, -37, Direction.EAST);
            GroveNooks.frost(site, s, 39, 61, -97, Direction.SOUTH);
            Slide.build(site, s, land);
            Lighthouse.build(site, s);
            ColdDetails.build(site, s, land);
            ColdMassing.claudeSnowman(site, s, land);
            ColdMassing.grokSnowmen(site, s, land);
            ColdArena.build(site, s);
            ColdSecrets.build(site);
            ColdFinds.build(site, land);
            Flurries.build(site, s);
            Curling.build(site, s);
            ColdQuests.build(site, s, land);
        }
        Plot entry = plot("entry");
        site.arrival("in", entry.x() + 0.5, entry.y() + 1, entry.z() + 0.5, 180);
        if (!bare) s.chat(entry.x() - 7, land.top(entry.x() - 7, 110) + 1, 110, "killclaude.sign.cold_storage.request");
        site.pits.add(box(-400, -48, -400, 400, 12, 400));
        cameras(site);
        return site;
    }

    private static void cameras(Site site) {
        // Every shop and shrine from where its customers come from, and from the side.
        for (Plot p : PLOTS) {
            if (p.kind() != Kind.SHOP && p.kind() != Kind.SHRINE) continue;
            Direction f = p.faces(), side = f.getClockWise();
            site.camera("place_" + p.id(), p.x() + f.getStepX() * 17 + side.getStepX() * 5, p.y() + 7, p.z() + f.getStepZ() * 17 + side.getStepZ() * 5, p.x(), p.y() + 2, p.z());
            site.camera("place_" + p.id() + "_side", p.x() + f.getStepX() * 6 - side.getStepX() * 20, p.y() + 12, p.z() + f.getStepZ() * 6 - side.getStepZ() * 20, p.x(), p.y() + 1, p.z());
        }
        site.camera("map_above", 0, 290, 115, 0, 60, 0);
        site.camera("quest_dragon", -8, 105, 70, -4, 70, 112);
        site.camera("quest_dragon_street", -30, 76, 112, 10, 71, 111);
        site.camera("quest_dragon_fort", 62, 84, 82, 30, 71, 106);
        site.camera("quest_storm", -20, 100, -20, 0, 88, -60);
        site.camera("quest_storm_climb", -46, 96, -90, -20, 86, -62);
        site.camera("quest_storm_deck", 14, 80, -40, -2, 72, -60);
        site.camera("map_corner", -215, 220, 230, 0, 60, 0);
        site.camera("arrive", 0.5, 79.5, 128.5, 0, 72, 0);
        site.camera("town", 34, 92, 30, -14, 66, 104);
        site.camera("harbor", -66, 84, 58, 40, 70, -40);
        site.camera("street", 2, 66, 78, -3, 72, 120);
        site.camera("head", 20, 104, 40, 96, 112, -60);
        site.camera("slide_top", 118, 172, -57, 60, 142, -64);
        site.camera("slide_jump", 62, 168, -20, 48, 138, -64);
        site.camera("slide_harbor", 40, 66, 30, -10, 118, -90);
        site.camera("slide_sea", -96, 142, -170, 10, 104, -110);
        site.camera("slide_north", 60, 128, -176, 104, 94, -96);
        site.camera("slide_east", 157, 140, 40, 128, 78, -46);
        site.camera("slide_gully", 152, 100, -56, 134, 76, -28);
        site.camera("slide_above", 60, 330, -60, 58, 60, -76);
        site.camera("slide_mouth", 40, 70, -10, 70, 62, -34);
        site.camera("warehouse", 44, 68, 22, 66, 68, 31);
        site.camera("warehouses", -40, 66, 32, -66, 67, 20);
        site.camera("houses", -8, 72, 100, 14, 70, 112);
        site.camera("igloo", -46, 70, -62, -61, 63, -75);
        site.camera("steeple", -10, 74, 84, -56, 84, 100);
        site.camera("whaler", -30, 70, -22, 6, 82, -60);
        site.camera("hero", -28, 86, 118, 0, 72, -20);
        site.camera("ship", 14, 78, -14, 0, 76, -60);
        site.camera("globe", 44, 82, 26, 92, 82, -14);
        site.camera("hotel", -44, 88, 12, -100, 88, -34);
        site.camera("arena", 24, 92, 46, 0, 62, -6);
        site.camera("glacier", 56, 108, -28, 98, 92, -90);
        site.camera("snowmen", -14, 76, 10, -42, 70, -22);
        site.camera("grok", 14, 70, 66, 24, 65, 47);
    }
}
