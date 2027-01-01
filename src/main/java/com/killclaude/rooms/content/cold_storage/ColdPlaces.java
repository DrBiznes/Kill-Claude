package com.killclaude.rooms.content.cold_storage;

import com.killclaude.director.LootRolls;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.style.Colonial;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Canteen;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Playable main-area places of Cold Storage (docs/layers/cold_storage/README.md §2):
 * the cocoa hut (food), the fishing hut (shop), the snowball fort (combat shrine),
 * the mountain and reroll shrines, the big chest, and the gangway onto the icebreaker.
 */
final class ColdPlaces {
    private ColdPlaces() {}

    private static final BlockState HANGING_LANTERN =
            Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    private static final Canteen.Look COCOA = new Canteen.Look(
            Blocks.SPRUCE_PLANKS.defaultBlockState(),
            Sculpt.slab(Blocks.SPRUCE_SLAB, true),
            Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_FENCE.defaultBlockState(),
            Blocks.WHITE_WOOL,
            Blocks.RED_WOOL,
            Blocks.SPRUCE_PLANKS);

    static void build(Site site, Sculpt s) {
        cocoaHut(site, s);
        fishingHut(site, s);
        combatShrine(site, s);
        mountainShrine(site, s);
        rerollShrine(site, s);
        bigChest(site, s);
        shipGangway(s);
    }

    /** Cocoa hut at {@code cocoa_hut} (-32, 64, 108), serving three hot meals facing east. */
    private static void cocoaHut(Site site, Sculpt s) {
        Plot p = ColdStorage.plot("cocoa_hut");
        int cx = p.x(), cy = p.y(), cz = p.z();
        int feet = cy + 1;
        Canteen.build(site, s, cx, feet, cz, p.faces(), COCOA);

        // Snowy gable roof over the canteen awning and a cozy brick chimney at the back.
        for (int step = 0; step <= 3; step++) {
            s.box(cx - 3 + step / 2, feet + 5 + step, cz - 4 + step,
                    cx + 1 - step / 2, feet + 5 + step, cz + 4 - step, Blocks.SNOW_BLOCK);
        }
        s.box(cx - 3, feet, cz - 2, cx - 3, feet + 9, cz - 1, Blocks.BRICKS);
        s.set(cx - 3, feet + 10, cz - 2, Blocks.SNOW_BLOCK);
        s.set(cx - 3, feet + 10, cz - 1, Blocks.SNOW_BLOCK);
    }

    /**
     * Fishing hut shop on the ice at {@code shop} (-56, 60, 40), open east doorway,
     * safe ice fishing hole in the floor, three goods pedestals, and a shopkeeper behind the counter.
     */
    private static void fishingHut(Site site, Sculpt s) {
        Plot p = ColdStorage.plot("shop");
        int cx = p.x(), cy = p.y(), cz = p.z();
        int feet = cy + 1;

        // Generous snow apron outside the east doorway so sliding isn't forced.
        s.box(cx - 6, cy, cz - 6, cx + 8, cy, cz + 6, Blocks.SNOW_BLOCK);
        s.box(cx - 6, cy, cz - 5, cx + 6, cy, cz + 5, Blocks.SPRUCE_PLANKS);
        s.clear(cx - 6, feet, cz - 5, cx + 8, feet + 8, cz + 5);

        // Timber walls (x: cx-6..cx+6, z: cx-5..cx+5, y: feet..feet+4)
        s.box(cx - 6, feet, cz - 5, cx + 6, feet + 4, cz + 5, Frost.TIMBER);
        s.clear(cx - 5, feet, cz - 4, cx + 5, feet + 4, cz + 4);

        // Wide open east doorway (x = cx + 6, z = cz-2..cz+2, y = feet..feet+3)
        s.clear(cx + 6, feet, cz - 2, cx + 6, feet + 3, cz + 2);
        Frost.lamp(s, cx + 7, feet, cz - 4);
        Frost.lamp(s, cx + 7, feet, cz + 4);

        // Warm lit windows on north and south walls
        s.box(cx - 3, feet + 1, cz + 5, cx + 3, feet + 2, cz + 5, Blocks.OCHRE_FROGLIGHT);
        s.box(cx - 3, feet + 1, cz - 5, cx + 3, feet + 2, cz - 5, Blocks.OCHRE_FROGLIGHT);

        // Safe 1-block-deep ice fishing hole in the south-east floor corner, away from goods and clerk.
        s.box(cx + 1, cy - 2, cz + 2, cx + 2, cy - 2, cz + 3, Blocks.BLACK_CONCRETE);
        s.box(cx + 1, cy - 1, cz + 2, cx + 2, cy, cz + 3, Blocks.WATER);
        s.box(cx + 3, feet, cz + 3, cx + 3, feet + 2, cz + 3, Blocks.SPRUCE_FENCE);
        s.set(cx + 2, feet + 2, cz + 3, Blocks.SPRUCE_SLAB);
        s.box(cx + 2, feet, cz + 3, cx + 2, feet + 1, cz + 3, Blocks.CHAIN);

        // Three goods pedestals facing east (ITEM, WEAPON, ITEM) — never hardcode prices (NEW_WORLD §0).
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ITEM};
        int[] gz = {cz - 3, cz, cz + 3};
        for (int i = 0; i < 3; i++) {
            int gx = cx - 1;
            s.set(gx, feet, gz[i], Blocks.SMOOTH_QUARTZ);
            site.goods("shop_" + kinds[i].name().toLowerCase(Locale.ROOT) + (i == 2 ? "_2" : ""), gx, feet + 1, gz[i], kinds[i]);
        }

        // Counter behind the goods and the shopkeeper facing east.
        for (int z = cz - 3; z <= cz + 3; z++) {
            s.set(cx - 3, feet, z, Math.abs(z - cz) == 3
                    ? Blocks.SPRUCE_LOG.defaultBlockState()
                    : Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        }
        s.set(cx - 3, feet + 1, cz - 3, Blocks.LANTERN);
        s.set(cx - 3, feet + 1, cz + 3, Blocks.BELL);
        site.clerk(Site.Trade.SHOP, cx - 4, feet, cz + 1, Direction.EAST, 1);

        // Snowy pitched roof & brick chimney
        for (int step = 0; step <= 5; step++) {
            s.box(cx - 7, feet + 5 + step, cz - 6 + step, cx + 7, feet + 5 + step, cz + 6 - step,
                    step < 5 ? com.killclaude.rooms.building.BuildingBlocks.SHINGLES_SNOWY.block().get() : Blocks.SNOW_BLOCK);
            // The gable ends are boards, not roof.
            if (step > 0 && step < 5) for (int x : new int[] {cx - 6, cx + 6}) s.box(x, feet + 4 + step, cz - 5 + step, x, feet + 4 + step, cz + 5 - step, Frost.TIMBER);
        }
        for (int x : new int[] {cx - 6, cx + 6}) for (int z : new int[] {cz - 5, cz + 5}) s.box(x, feet, z, x, feet + 4, z, Blocks.STRIPPED_SPRUCE_LOG);
        // A striped awning over the door, a walk of boards out onto the ice, and the day's barrels beside it: a shop is seen from across the harbor.
        for (int z = cz - 3; z <= cz + 3; z++) s.box(cx + 7, feet + 4, z, cx + 8, feet + 4, z, Math.floorMod(z, 2) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        for (int z : new int[] {cz - 3, cz + 3}) s.box(cx + 8, feet, z, cx + 8, feet + 3, z, Blocks.SPRUCE_FENCE);
        s.box(cx + 7, cy, cz - 2, cx + 15, cy, cz + 2, Frost.DECK);
        s.box(cx + 9, feet, cz + 5, cx + 10, feet, cz + 5, Blocks.BARREL);
        s.set(cx + 9, feet + 1, cz + 5, Blocks.BARREL);
        s.set(cx + 9, feet, cz - 5, Blocks.BARREL);
        for (int z : new int[] {cz - 3, cz + 3}) Frost.lamp(s, cx + 15, feet, z);
        s.box(cx - 5, feet + 5, cz - 4, cx - 4, feet + 11, cz - 3, Blocks.RED_TERRACOTTA);

        // Warm hanging lanterns inside
        s.set(cx + 2, feet + 4, cz - 2, HANGING_LANTERN);
        s.set(cx + 2, feet + 4, cz + 2, HANGING_LANTERN);
        s.set(cx - 2, feet + 4, cz, HANGING_LANTERN);

        s.sign(cx + 7, feet, cz - 3, Direction.EAST, "killclaude.sign.cold_storage.shop", 4);
        site.mapInsides.add(new AABB(cx - 6, feet - 1, cz - 5, cx + 6, feet + 10, cz + 5));
    }

    /** Snowball fort at {@code combat_shrine} (40, 64, 112) with an active combat shrine and 8 spawns. */
    /** The ground the curio shop stands on, which {@link HarborTown} leaves to it: x0, z0, x1, z1. */
    static final int[] CURIO_LOT = {8, 96, 20, 108};

    /**
     * One of the harbor town's houses, the first on the right as you walk up from where you arrive, is a curio shop: the one door
     * that stands open, with the world's shrine spot facing it (docs/LOOT.md, "Shrines").
     */
    static void curioShop(Site site, Sculpt s, Land land) {
        // Level with the road, so that you walk straight in.
        int x = 10, z = 102, y = land.top(3, z);
        Colonial.House h = new Colonial.House(x, y, z, Direction.WEST, 5, 9, 1, Colonial.Roof.GABLE, Colonial.RED);
        s.clear(x - 1, y + 1, z - 6, x + 10, y + 20, z + 6);
        Colonial.house(s, h, true);
        int f = y + 1;
        s.clear(x, f, z, x, f + 1, z);
        // A boardwalk from the road to the door, cut through the drift.
        for (int px = 4; px < x; px++) for (int pz = z - 1; pz <= z + 1; pz++) {
            s.box(px, y - 3, pz, px, y, pz, Blocks.SPRUCE_PLANKS);
            s.clear(px, f, pz, px, f + 3, pz);
        }
        site.shrineSpot(h.wx(0, 6), f, h.wz(0, 6), Direction.WEST);
        // A rug of sea-green stone under the spot, and out to where you stand.
        for (int a = -2; a <= 2; a++) for (int back = 3; back <= 7; back++) s.set(h.wx(a, back), y, h.wz(a, back), Math.abs(a) == 2 || back == 3 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS);
        // Behind it, what somebody dug out of the ice, each piece under its own lamp.
        for (int a = -4; a <= 4; a++) {
            s.set(h.wx(a, 8), f, h.wz(a, 8), a % 2 == 0 ? Blocks.BLUE_ICE : Blocks.BARREL);
            if (a % 2 == 0) s.set(h.wx(a, 8), f + 1, h.wz(a, 8), Blocks.PACKED_ICE);
            else s.set(h.wx(a, 8), f + 1, h.wz(a, 8), Blocks.SOUL_LANTERN);
        }
        // The counter to one side of the door, and a case of odds and ends to the other.
        for (int back = 2; back <= 4; back++) s.set(h.wx(-3, back), f, h.wz(-3, back), Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        s.set(h.wx(-3, 2), f + 1, h.wz(-3, 2), Blocks.LANTERN);
        s.set(h.wx(-3, 4), f + 1, h.wz(-3, 4), Blocks.SEA_PICKLE);
        s.set(h.wx(4, 2), f, h.wz(4, 2), Blocks.CHISELED_BOOKSHELF);
        s.set(h.wx(4, 3), f, h.wz(4, 3), Blocks.BARREL);
        s.set(h.wx(4, 3), f + 1, h.wz(4, 3), Blocks.SOUL_LANTERN);
        s.wallSign(x - 1, f + 1, h.wz(2, 0), Direction.WEST, "killclaude.sign.shrine_spot", 3);
        site.mapInsides.add(new AABB(x, y, z - 5, x + 10, y + 9, z + 6));
        site.camera("shrine_spot", x - 9, f + 3, z - 6, x, f + 2, z).camera("shrine_spot_in", x + 1.3, f + 2.6, z + 2.5, x + 6.5, f + 0.8, z);
    }

    private static void combatShrine(Site site, Sculpt s) {
        Plot p = ColdStorage.plot("combat_shrine");
        int cx = p.x(), cy = p.y(), cz = p.z();
        int feet = cy + 1;

        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 9.2, cy, cy), Frost.SNOW);
        s.clear(cx - 9, feet, cz - 9, cx + 9, feet + 6, cz + 9);

        // Circular crenellated snow walls (outer r=9, inner r=7.2)
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 9.0, feet, feet + 3)
                .cut(Sdf.cylinder(cx + 0.5, cz + 0.5, 7.2, cy, feet + 5)), Frost.SNOW);
        for (int x = cx - 9; x <= cx + 9; x++) {
            for (int z = cz - 9; z <= cz + 9; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d >= 7.3 && d <= 9.0) {
                    int seg = (int) Math.floor(Math.atan2(z - cz, x - cx) * 6.0);
                    if (Math.floorMod(seg, 2) == 0) s.set(x, feet + 4, z, Blocks.SNOW_BLOCK);
                }
            }
        }
        // Wide open west entrance facing approach (28, 65, 112)
        s.clear(cx - 10, feet, cz - 3, cx - 6, feet + 5, cz + 3);
        s.set(cx - 8, feet + 4, cz - 4, Blocks.LANTERN);
        s.set(cx - 8, feet + 4, cz + 4, Blocks.LANTERN);
        s.set(cx + 8, feet + 4, cz, Blocks.LANTERN);
        // Warm flush floor lights so the fort stays well-lit
        for (int[] off : new int[][] {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}}) {
            s.set(cx + off[0], cy, cz + off[1], Blocks.OCHRE_FROGLIGHT);
        }

        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int sx = cx + (int) Math.round(Math.cos(a) * 5.2);
            int sz = cz + (int) Math.round(Math.sin(a) * 5.2);
            spawns.add(i % 4 == 3 ? Site.air(sx, cy + 6, sz) : Site.ground(sx, feet, sz));
        }
        site.combatShrine("combat", cx, feet, cz, p.faces(), spawns);
    }

    /** Mountain shrine at {@code mountain_shrine} (42, 60, 38) on a snow apron on the ice. */
    private static void mountainShrine(Site site, Sculpt s) {
        Plot p = ColdStorage.plot("mountain_shrine");
        int cx = p.x(), cy = p.y(), cz = p.z();
        int feet = cy + 1;

        s.clear(cx - 4, feet, cz - 4, cx + 4, feet + 5, cz + 4);
        pavilion(s, cx, cy, cz, p.faces());
        site.mountainShrine("mountain", cx, feet, cz, p.faces());
    }

    /** The weapon shrine at {@code reroll_shrine} (-26, 60, 60) on a snow apron on the ice. */
    private static void rerollShrine(Site site, Sculpt s) {
        Plot p = ColdStorage.plot("reroll_shrine");
        int cx = p.x(), cy = p.y(), cz = p.z();
        int feet = cy + 1;

        s.clear(cx - 3, feet, cz - 3, cx + 3, feet + 5, cz + 3);
        pavilion(s, cx, cy, cz, p.faces());
        Halls.weaponShrine(site, s, cx, feet, cz, p.faces(), Blocks.SMOOTH_QUARTZ);
        s.sign(cx + p.faces().getStepX() * 5 + 2, feet, cz + p.faces().getStepZ() * 5 + 2, p.faces(), "killclaude.sign.shrine", 3);
    }

    /**
     * A shrine on the ice gets what the harbor gives everything that stands on it: a deck of boards, four posts, a snowy roof
     * with lanterns under it, and a walk of boards out to where people come from. Seen from the shore it is a place, not a thing left on the ice.
     */
    private static void pavilion(Sculpt s, int cx, int cy, int cz, Direction faces) {
        int feet = cy + 1;
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 4.8, cy, cy), Frost.DECK);
        for (int x : new int[] {cx - 3, cx + 3}) for (int z : new int[] {cz - 3, cz + 3}) {
            s.box(x, feet, z, x, feet + 4, z, Blocks.STRIPPED_SPRUCE_LOG);
            s.set(x - Integer.signum(x - cx), feet + 4, z - Integer.signum(z - cz), HANGING_LANTERN);
        }
        for (int step = 0; step <= 2; step++) {
            s.box(cx - 4 + step, feet + 5 + step, cz - 4 + step, cx + 4 - step, feet + 5 + step, cz + 4 - step,
                    step < 2 ? com.killclaude.rooms.building.BuildingBlocks.SHINGLES_SNOWY.block().get() : Blocks.SNOW_BLOCK);
        }
        // The walk out, three wide, with a lamp on each side of its end.
        Direction side = faces.getClockWise();
        for (int out = 5; out <= 10; out++) for (int w = -1; w <= 1; w++) {
            s.box(cx + faces.getStepX() * out + side.getStepX() * w, cy, cz + faces.getStepZ() * out + side.getStepZ() * w,
                    cx + faces.getStepX() * out + side.getStepX() * w, cy, cz + faces.getStepZ() * out + side.getStepZ() * w, Frost.DECK);
        }
        for (int w : new int[] {-2, 2}) Frost.lamp(s, cx + faces.getStepX() * 10 + side.getStepX() * w, feet, cz + faces.getStepZ() * 10 + side.getStepZ() * w);
    }

    /** Big chest unlocked once the first wool is placed, standing on snow between the arena and the icebreaker. */
    private static void bigChest(Site site, Sculpt s) {
        int cx = 0, cy = ColdStorage.LAKE, cz = -38;
        int feet = cy + 1;
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 3.8, cy, cy), Frost.SNOW);
        s.clear(cx - 3, feet, cz - 3, cx + 3, feet + 4, cz + 3);
        s.box(cx - 1, feet, cz - 1, cx + 1, feet, cz + 1, Blocks.SMOOTH_QUARTZ);
        s.set(cx, feet + 1, cz, Sculpt.facing(Blocks.ENDER_CHEST, Direction.SOUTH));
        site.bigChest = new BlockPos(cx, feet + 1, cz);
        s.set(cx - 2, feet, cz - 1, Blocks.LANTERN);
        s.set(cx + 2, feet, cz - 1, Blocks.LANTERN);
    }

    /**
     * Gentle snow-and-spruce gangway from the lake ice at (0, 60, -40) up onto the low port deck
     * of the tilted icebreaker so players can walk aboard the deck and view the bridge (§2).
     */
    private static void shipGangway(Sculpt s) {
        // Bridge over the broken water lead (z = -41..-49) rising from y = 60 to y = 67 at the port deck rail.
        for (int i = 0; i <= 8; i++) {
            int z = -41 - i;
            int y = ColdStorage.LAKE + (i * 7) / 8;
            for (int x = -1; x <= 1; x++) {
                s.set(x, y, z, Blocks.SPRUCE_PLANKS);
                s.clear(x, y + 1, z, x, y + 4, z);
            }
            if (i % 3 == 0) {
                s.set(-2, y + 1, z, Blocks.SPRUCE_FENCE);
                s.set(2, y + 1, z, Blocks.SPRUCE_FENCE);
            }
        }
        // Clear a 3-wide gap through the port bulwark rail right where the gangway lands.
        s.clear(-1, ColdStorage.LAKE + 7, -51, 1, ColdStorage.LAKE + 11, -48);
    }
}
