package com.killclaude.rooms.content.parked.kraken;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/**
 * The squid and the elevator, on the least stage they need: a drum of sea rock with a landing on top, the blue hole through it, and
 * the deep below. No run goes here. The playground starts it as a stage of its own ({@link com.killclaude.layout.Layers#PARKED}),
 * so that it has a run to move its bodies.
 *
 * <p>x is east, z is south. The numbers are still The Cache's, where the elevator stood at (56, -88) of a cavern with its middle at (0, 0).
 */
public final class KrakenDeep {
    private KrakenDeep() {}

    public static final String ID = "kraken_deep";
    public static final Layer STAGE = Layer.stage(ID, KrakenDeep::build);
    /** Where The Cache stood. */
    public static final BlockPos ORIGIN = new BlockPos(0, 48, -3072);

    /** The landing's floor, and the floor of the well that the water falls into. */
    static final int TOP = 44, WELL = 26;
    /** How wide the drum is at its foot, and the landing on it, from the elevator's middle. */
    private static final double DRUM = 21, LANDING = 15;

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0xCAC4E001L);
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        drum(s);
        Deep.build(site, s);
        Elevator.build(site, s);
        site.arrival("in", Elevator.X + 0.5, TOP + 1, Elevator.Z - 10.5, 0);
        site.arrival("deep", Elevator.X + 1.5, Deep.FLOOR + 1, Elevator.Z - 10.5, 30);
        // Round the drum and under the deep: nobody gets there, and if they do they come back.
        site.pits.add(box(-300, -80, -300, 300, Deep.FLOOR - 8, 300));
        return site;
    }

    /** Rock from the deep's roof up to the landing, with a rail and lamps round it. */
    private static void drum(Sculpt s) {
        int x0 = Elevator.X, z0 = Elevator.Z, reach = (int) DRUM + 1;
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
            double r = Math.hypot(dx, dz);
            if (r > DRUM) continue;
            int x = x0 + dx, z = z0 + dz;
            // Narrower towards the top, as a rock in the sea would be.
            double wide = LANDING + 1.5;
            for (int y = Deep.ROOF; y < TOP; y++) if (r <= wide + (DRUM - wide) * (TOP - y) / (double) (TOP - Deep.ROOF)) s.set(x, y, z, SeaRock.ROCK);
            if (r > LANDING + 1) continue;
            s.set(x, TOP, z, r > LANDING ? Blocks.WAXED_CUT_COPPER : Blocks.SMOOTH_SANDSTONE);
            if (r > LANDING) s.set(x, TOP + 1, z, Blocks.DARK_OAK_FENCE);
        }
        // Lamps in the floor, so that nothing stands in the way.
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            s.set(x0 + (int) Math.round(Math.cos(a) * (LANDING - 3)), TOP, z0 + (int) Math.round(Math.sin(a) * (LANDING - 3)), Blocks.SEA_LANTERN);
        }
    }

    /** Water falling from a spring at {@code top}. Where water flows (not in the run world, StillWaterMixin) a fall without one dries up, and a spring runs into every gap beside it: so it sits in rock. */
    static void fall(Sculpt s, int x, int bottom, int top, int z) {
        for (int y = bottom; y < top; y++) s.set(x, y, z, Land.FALLING);
        s.set(x, top, z, Blocks.WATER);
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
            if (!s.v.isFull(nx, top, nz) && !s.v.at(nx, top, nz).is(Blocks.WATER)) s.set(nx, top, nz, SeaRock.ROCK);
        }
        if (s.v.isAir(x, top + 1, z)) s.set(x, top + 1, z, SeaRock.ROCK);
    }
}
