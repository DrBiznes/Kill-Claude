package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The four round copper hatch doors of The Cache (docs/layers/cache/README.md §2, NEW_WORLD §0).
 * Open slots have a working lift chamber, portal, arrival, and label; shut doors are grown over
 * with coral and are NOT added to {@code site.slots}.
 */
public final class CacheDoors {
    private CacheDoors() {}

    static final List<String> ALL_DOORS = List.of("door_west", "door_east", "door_north", "door_high");
    /** Active sealed-branch slots. Must not exceed the number of sealed branches in CacheLayer. */
    static final List<String> OPEN_SLOTS = List.of("door_west", "door_east");

    private static final BlockState HATCH_DOOR = Blocks.WAXED_CUT_COPPER.defaultBlockState();

    private static final Look CAR = new Look() {
        {
            dark = roof = Mix.of(Blocks.WAXED_WEATHERED_COPPER);
            deck = Onb.DECK;
            deckRim = Mix.of(Blocks.WAXED_CUT_COPPER);
            stand = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        }
    };

    static void build(Site site, Sculpt s) {
        for (String id : ALL_DOORS) {
            if (OPEN_SLOTS.contains(id)) openHatch(site, s, id);
            else shutHatch(s, id);
        }
    }

    /** Working copper hatch with a lift chamber behind it, registered as a branch slot. */
    private static void openHatch(Site site, Sculpt s, String id) {
        Plot p = Cache.plot(id);
        Direction face = p.faces();
        Direction back = face.getOpposite();
        Direction side = face.getClockWise();
        int f = p.y() + 1;
        String gate = "gate_" + id;

        // Lift car centered at the plot's middle, facing out into the cavern.
        Look before = s.look;
        s.look = CAR;
        Halls.car(s, p.x(), p.z(), f - 1, face);
        s.look = before;

        // Round copper hatch ring framing the doorway at offset +5 toward the cavern.
        int hx = p.x() + face.getStepX() * 5;
        int hz = p.z() + face.getStepZ() * 5;
        int hy = f + 3;
        for (int u = -6; u <= 6; u++) {
            for (int v = -4; v <= 6; v++) {
                double d = Math.hypot(u, v);
                if (d > 6.2) continue;
                int x = hx + side.getStepX() * u;
                int y = hy + v;
                int z = hz + side.getStepZ() * u;
                if (y < f) continue;
                boolean doorway = Math.abs(u) <= 2 && y <= f + 3;
                if (doorway) {
                    s.set(x, y, z, Sculpt.AIR);
                    s.set(x + back.getStepX(), y, z + back.getStepZ(), Sculpt.AIR);
                } else if (d > 4.4) {
                    s.set(x, y, z, (u + v) % 3 == 0 ? Blocks.PRISMARINE : Blocks.STONE);
                } else {
                    s.set(x, y, z, d > 3.4 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_EXPOSED_COPPER);
                }
            }
        }
        // Clear corridor from doorway into the lift car and ensure flat floor.
        for (int t = 1; t <= 7; t++) {
            for (int u = -2; u <= 2; u++) {
                int x = p.x() + face.getStepX() * t + side.getStepX() * u;
                int z = p.z() + face.getStepZ() * t + side.getStepZ() * u;
                s.set(x, f - 1, z, Blocks.SMOOTH_SANDSTONE);
                for (int y = f; y <= f + 3; y++) s.set(x, y, z, Sculpt.AIR);
            }
        }
        // Lanterns flanking the hatch.
        for (int k : new int[] {-3, 3}) {
            int lx = hx + face.getStepX() + side.getStepX() * k;
            int lz = hz + face.getStepZ() + side.getStepZ() * k;
            s.set(lx, f, lz, Blocks.WAXED_CUT_COPPER);
            s.set(lx, f + 1, lz, Blocks.LANTERN);
        }

        // Door cells right in the hatch opening (start closed; Run opens dealt slots).
        int ax = hx + side.getStepX() * -2, az = hz + side.getStepZ() * -2;
        int bx = hx + side.getStepX() * 2, bz = hz + side.getStepZ() * 2;
        site.door(gate, Math.min(ax, bx), f, Math.min(az, bz), Math.max(ax, bx), f + 3, Math.max(az, bz), HATCH_DOOR, true);
        site.slots.add(id);
        site.portals.add(new Site.Portal(gate, box(p.x() - 2, f, p.z() - 2, p.x() + 2, f + 2, p.z() + 2), true, "wing:" + id));
        BlockPos in = p.approach();
        site.arrival(gate, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, face.toYRot());
        site.labels.put(gate, new Vec3(hx + face.getStepX() * 1.6 + 0.5, f + 5.4, hz + face.getStepZ() * 1.6 + 0.5));
    }

    /** Shut copper hatch grown over with dry-safe coral/prismarine (not a slot). */
    private static void shutHatch(Sculpt s, String id) {
        Plot p = Cache.plot(id);
        Direction face = p.faces();
        Direction back = face.getOpposite();
        Direction side = face.getClockWise();
        int hx = p.x() + back.getStepX() * 5;
        int hy = p.y() + 6;
        int hz = p.z() + back.getStepZ() * 5;

        for (int u = -7; u <= 7; u++) {
            for (int v = -6; v <= 7; v++) {
                double d = Math.hypot(u, v);
                if (d > 6.8) continue;
                int x = hx + side.getStepX() * u;
                int y = hy + v;
                int z = hz + side.getStepZ() * u;
                if (y <= p.y()) continue;
                if (d > 4.6) {
                    for (int t = 0; t <= 1; t++) {
                        s.set(x + back.getStepX() * t, y, z + back.getStepZ() * t, (u + v) % 3 == 0 ? Blocks.PRISMARINE : Blocks.STONE);
                    }
                } else {
                    s.set(x + back.getStepX(), y, z + back.getStepZ(), Blocks.WAXED_CUT_COPPER);
                    boolean coral = Math.floorMod(u * 3 + v * 5, 7) < 2;
                    s.set(x, y, z, coral ? Blocks.DEAD_BRAIN_CORAL_BLOCK : d > 3.5 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_WEATHERED_COPPER);
                    boolean wheel = (Math.abs(u) <= 2 && v == 0) || (Math.abs(v) <= 2 && u == 0);
                    if (wheel) s.set(x + face.getStepX(), y, z + face.getStepZ(), Blocks.DEEPSLATE_BRICKS);
                }
            }
        }
        s.set(hx + face.getStepX(), hy + 6, hz + face.getStepZ(), Blocks.LANTERN);
    }
}
