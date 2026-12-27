package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * The Cache, layer 2 alternate world (docs/layers/cache/README.md): "sunken treasure but I can breathe".
 * Settled coordinates and constants shared by terrain, massing, walk, and tests.
 */
public final class Cache {
    private Cache() {}

    public static final String ID = "cache";
    public static final BlockPos ORIGIN = new BlockPos(0, 48, -3072);

    public static final int GROTTO = 26;
    public static final int LAGOON_FLOOR = 38;
    public static final int LAGOON_WATER = 39;
    public static final int SAND = 44;
    public static final int DOOR_FLOOR = 46;
    public static final int MOUND = 48;
    public static final int ENTRY = 58;
    public static final int SHELF = 78;

    public static final int CAVERN_RADIUS = 140;
    public static final int HOLE_RADIUS = 38;
    public static final int LAGOON_IN = 46;
    public static final int LAGOON_OUT = 57;

    /** Where a walk visit from the playground can start. */
    static final Map<String, Site.Arrival> VISITS = Map.of(
            "in", new Site.Arrival("in", new Vec3(0.5, ENTRY + 1, 126.5), 180),
            "lagoon", new Site.Arrival("lagoon", new Vec3(0.5, SAND + 1, 66.5), 180),
            "shelf", new Site.Arrival("shelf", new Vec3(84.5, SHELF + 1, -84.5), 135),
            "grotto", new Site.Arrival("grotto", new Vec3(68.5, GROTTO + 1, -112.5), -45));

    public static final List<Plot> PLOTS = List.of();

    public static Site build() {
        return build(false, false);
    }

    public static Site build(boolean bare) {
        return build(bare, false);
    }

    public static Site build(boolean bare, boolean openRoof) {
        return new Site(ID, ORIGIN, 0xCAC4E001L);
    }
}
