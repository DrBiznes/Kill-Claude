package com.killclaude.rooms.content.cache;

import com.killclaude.director.LootRolls;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Canteen;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The interactive places of The Cache's main area (docs/layers/cache/README.md §2, §3):
 * galley food stand, upturned-boat shop, combat/mountain/reroll shrines, big chest, tide wheel,
 * loot chest spots, and lost-Subagent corners.
 */
final class CachePlaces {
    private CachePlaces() {}

    private static final Canteen.Look GALLEY = new Canteen.Look(
            Blocks.DARK_OAK_PLANKS.defaultBlockState(),
            Sculpt.slab(Blocks.SPRUCE_SLAB, true),
            Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),
            Blocks.DARK_OAK_FENCE.defaultBlockState(),
            Blocks.WHITE_WOOL,
            Blocks.WAXED_WEATHERED_COPPER,
            Blocks.SPRUCE_PLANKS);

    private record ChestSpot(String id, int x, int z, Direction facing, Site.Reach reach) {}

    /** Flat, open-ground chest spots distributed around the cavern (~3x what one run spawns). */
    private static final List<ChestSpot> CHEST_SPOTS = List.of(
            new ChestSpot("entry_east", 16, 114, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("entry_west", -16, 114, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("shrine_south", 52, 112, Direction.NORTH, Site.Reach.PLAIN),
            new ChestSpot("shrine_east", 64, 96, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("galley_west", -46, 108, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("galley_south", -36, 116, Direction.NORTH, Site.Reach.PLAIN),
            new ChestSpot("causeway_west", -12, 76, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("causeway_east", 28, 82, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("shop_south", 78, 78, Direction.NORTH, Site.Reach.PLAIN),
            new ChestSpot("shop_north", 78, 48, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("mountain_south", -48, 76, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("mountain_west", -64, 62, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("west_door_south", -92, 68, Direction.NORTH, Site.Reach.PLAIN),
            new ChestSpot("west_door_north", -92, 34, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("east_door_south", 96, 72, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("east_door_north", 96, 36, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("west_sand_mid", -72, 16, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("west_sand_rim", -116, 2, Direction.EAST, Site.Reach.DETOUR),
            new ChestSpot("under_wreck_south", -86, -8, Direction.SOUTH, Site.Reach.PLAIN),
            new ChestSpot("under_wreck_mid", -96, -34, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("under_wreck_north", -86, -58, Direction.NORTH, Site.Reach.DETOUR),
            new ChestSpot("pump_south", 74, 14, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("pump_west", 68, -28, Direction.WEST, Site.Reach.PLAIN),
            new ChestSpot("nw_sand", -56, -78, Direction.EAST, Site.Reach.DETOUR),
            new ChestSpot("nw_rim", -94, -84, Direction.SOUTH, Site.Reach.HIDDEN),
            new ChestSpot("north_west", -28, -88, Direction.SOUTH, Site.Reach.PLAIN),
            new ChestSpot("north_east", 24, -88, Direction.SOUTH, Site.Reach.PLAIN),
            new ChestSpot("north_door_west", -22, -112, Direction.EAST, Site.Reach.DETOUR),
            new ChestSpot("north_door_east", 22, -113, Direction.WEST, Site.Reach.DETOUR),
            new ChestSpot("bell_west", 36, -76, Direction.EAST, Site.Reach.PLAIN),
            new ChestSpot("sw_rim", -104, 88, Direction.EAST, Site.Reach.HIDDEN),
            new ChestSpot("se_rim", 104, 92, Direction.WEST, Site.Reach.HIDDEN));

    /** Quiet corners for a lost Subagent: x and z of its feet, and of its letterbox. */
    private static final int[][] LOST = {{-76, 96, -88, 88}, {82, 102, 94, 94}, {-70, -76, -82, -84}, {34, -104, 46, -100}, {-104, 29, -114, 24}};

    /** Level ground: x, z and how far round it. The plots and the roads see to themselves. */
    static List<int[]> kept() {
        return KEPT;
    }

    private static final List<int[]> KEPT = keep();

    private static List<int[]> keep() {
        List<int[]> out = new ArrayList<>();
        for (ChestSpot spot : CHEST_SPOTS) out.add(new int[] {spot.x, spot.z, 5});
        for (int[] at : LOST) {
            out.add(new int[] {at[0], at[1], 5});
            out.add(new int[] {at[2], at[3], 4});
        }
        // The big chest, the way into the grotto, the walk of the locals, and the cage under the wreck.
        out.addAll(List.of(new int[] {20, 86, 5}, new int[] {36, -112, 7}, new int[] {8, 84, 7}, new int[] {-66, -33, 9}));
        out.addAll(CacheFinds.KEPT);
        out.addAll(CacheWorks.KEPT);
        out.addAll(CacheWhale.KEPT);
        out.addAll(CacheTubes.KEPT);
        return List.copyOf(out);
    }

    static void build(Site site, Sculpt s, Land land) {
        food(site, s);
        shop(site, s);
        combatShrine(site, s);
        mountainShrine(site, s);
        rerollShrine(site, s);
        bigChest(site, s);
        tideWheel(site, s);
        chestsAndLost(site, s, land);
        // The request, beside the entry ledge looking straight toward the giant chest.
        Plot entry = Cache.plot("entry");
        s.chat(entry.x() - 4, entry.y() + 2, entry.z() - 6, "killclaude.sign.cache.request");
        site.sights.put("treasure", new Vec3(entry.x() - 3.5, entry.y() + 1, entry.z() - 4.5));
    }

    /** Galley stove under a sail at plot "food" (-30, 44, 102), facing east. */
    private static void food(Site site, Sculpt s) {
        Plot p = Cache.plot("food");
        int f = p.y() + 1;
        Canteen.build(site, s, p.x(), f, p.z(), p.faces(), GALLEY);
        // Galley stove & copper chimney behind the counter.
        int sx = p.x() - 3, sz = p.z();
        s.box(sx - 1, f, sz - 1, sx, f + 1, sz + 1, Blocks.DEEPSLATE_BRICKS);
        s.set(sx, f + 1, sz, Blocks.BLAST_FURNACE);
        s.box(sx - 1, f + 2, sz, sx - 1, f + 6, sz, Blocks.WAXED_CUT_COPPER);
    }

    /** Shop under an upturned rowing boat at plot "shop" (66, 44, 64), facing west. */
    private static void shop(Site site, Sculpt s) {
        Plot p = Cache.plot("shop");
        int px = p.x(), g = p.y(), f = g + 1, pz = p.z();
        // Plank deck floor under the boat.
        s.box(px - 6, g, pz - 7, px + 6, g, pz + 7, Blocks.SPRUCE_PLANKS);
        s.clear(px - 6, f, pz - 6, px + 5, f + 5, pz + 6);

        // Upturned dark-oak hull canopy overhead (y = f+4..f+8), open on the west (approach) side.
        for (int dz = -7; dz <= 7; dz++) {
            double nz = dz / 7.0;
            int halfW = (int) Math.round(5.5 * Math.sqrt(Math.max(0.1, 1.0 - nz * nz * 0.75)));
            for (int dx = -halfW; dx <= halfW; dx++) {
                double nx = halfW == 0 ? 0 : dx / (double) halfW;
                int roofY = f + 4 + (int) Math.round(3.5 * Math.sqrt(Math.max(0.0, 1.0 - nx * nx)));
                s.set(px + dx, roofY, pz + dz, (Math.abs(dz) == 7 || Math.abs(dx) == halfW) ? Blocks.DARK_OAK_LOG : Blocks.DARK_OAK_PLANKS);
            }
            // Keel ridge along the top.
            s.set(px, f + 8, pz + dz, Blocks.DARK_OAK_LOG);
        }
        // Corner support posts & hanging lanterns.
        for (int dx : new int[] {-5, 5}) for (int dz : new int[] {-5, 5}) {
            s.box(px + dx, f, pz + dz, px + dx, f + 4, pz + dz, Blocks.STRIPPED_DARK_OAK_LOG);
        }
        s.set(px - 4, f + 4, pz - 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.set(px - 4, f + 4, pz + 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.set(px + 2, f + 6, pz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Three goods pedestals on the west side of the deck.
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ITEM};
        for (int i = 0; i < 3; i++) {
            int z = pz - 3 + i * 3;
            s.set(px - 2, f, z, Blocks.WAXED_CUT_COPPER);
            site.goods("shop_" + kinds[i].name().toLowerCase(Locale.ROOT) + (i == 2 ? "_2" : ""), px - 2, f + 1, z, kinds[i]);
        }

        // Counter + clerk on the east side, facing west toward the customer.
        for (int z = pz - 3; z <= pz + 3; z++) {
            s.set(px + 1, f, z, Math.abs(z - pz) == 3 ? Blocks.DARK_OAK_LOG.defaultBlockState() : Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        }
        s.set(px + 1, f + 1, pz - 3, Blocks.LANTERN);
        s.set(px + 1, f + 1, pz + 3, Blocks.BELL);
        site.clerk(Site.Trade.SHOP, px + 3, f, pz, Direction.WEST, 1);

        site.mapInsides.add(new AABB(px - 6, f - 1, pz - 7, px + 6, f + 8, pz + 7));
    }

    /** Combat shrine in a ring of old cannons at (40, 44, 106). */
    private static void combatShrine(Site site, Sculpt s) {
        Plot p = Cache.plot("combat_shrine");
        int px = p.x(), g = p.y(), f = g + 1, pz = p.z();
        // Low stone paving ring around the shrine.
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 3.2) s.set(px + dx, g, pz + dz, Blocks.SMOOTH_SANDSTONE);
            else if (d >= 9.0 && d <= 10.2) s.set(px + dx, g, pz + dz, Blocks.STONE_BRICKS);
        }
        // Six old dark-iron/deepslate cannons around the perimeter (open on the west approach).
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0 + 0.5;
            if (Math.cos(a) < -0.65) continue;
            int cx = px + (int) Math.round(Math.cos(a) * 11);
            int cz = pz + (int) Math.round(Math.sin(a) * 11);
            s.set(cx, f, cz, Blocks.DARK_OAK_PLANKS);
            s.set(cx, f + 1, cz, Blocks.DEEPSLATE_BRICKS);
            s.set(cx - (int) Math.signum(Math.cos(a)), f + 1, cz - (int) Math.signum(Math.sin(a)), Blocks.DEEPSLATE_BRICKS);
        }
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0 + 0.3;
            int x = px + (int) Math.round(Math.cos(a) * 8);
            int z = pz + (int) Math.round(Math.sin(a) * 8);
            spawns.add(i % 4 == 3 ? Site.air(x, g + 6, z) : Site.ground(x, f, z));
        }
        site.combatShrine("combat", px, f, pz, p.faces(), spawns);
    }

    /** Mountain shrine at (-34, 44, 64), in view of the chest lock. */
    private static void mountainShrine(Site site, Sculpt s) {
        Plot p = Cache.plot("mountain_shrine");
        int px = p.x(), g = p.y(), f = g + 1, pz = p.z();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.hypot(dx, dz) <= 3.2) s.set(px + dx, g, pz + dz, Blocks.SMOOTH_SANDSTONE);
        }
        // Small cairn of prismarine and copper behind the shrine.
        s.box(px - 3, f, pz - 1, px - 2, f + 3, pz + 1, Blocks.PRISMARINE_BRICKS);
        s.set(px - 3, f + 4, pz, Blocks.WAXED_CUT_COPPER);
        s.set(px - 3, f + 5, pz, Blocks.LANTERN);
        site.mountainShrine("mountain", px, f, pz, p.faces());
    }

    /** The weapon shrine in the grotto at (74, 26, -112), facing west toward the grotto stairs. */
    private static void rerollShrine(Site site, Sculpt s) {
        Plot p = Cache.plot("reroll_shrine");
        int px = p.x(), g = p.y(), f = g + 1, pz = p.z();
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            if (Math.hypot(dx, dz) <= 4.4) s.set(px + dx, g, pz + dz, Blocks.SMOOTH_SANDSTONE);
        }
        Halls.weaponShrine(site, s, px, f, pz, p.faces(), Blocks.WAXED_CUT_COPPER);
        s.sign(px - 1, f, pz + 4, Direction.WEST, "killclaude.sign.shrine", 3);
    }

    /** Free big chest once the first wool is in, on flat sand at (20, 44, 86). */
    private static void bigChest(Site site, Sculpt s) {
        int px = 20, g = Cache.SAND, f = g + 1, pz = 86;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            s.set(px + dx, g, pz + dz, Math.abs(dx) == Math.abs(dz) ? Blocks.WAXED_CUT_COPPER : Blocks.SMOOTH_SANDSTONE);
        }
        s.box(px - 1, f, pz - 1, px + 1, f, pz + 1, Blocks.DARK_OAK_PLANKS);
        s.set(px, f + 1, pz, Sculpt.facing(Blocks.ENDER_CHEST, Direction.WEST));
        site.bigChest = new BlockPos(px, f + 1, pz);
    }

    /** Ship's wheel on a copper pump at (16, 44, 74) that toggles the cavern's tide. */
    private static void tideWheel(Site site, Sculpt s) {
        Plot p = Cache.plot("tide_wheel");
        int px = p.x(), g = p.y(), f = g + 1, pz = p.z();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.hypot(dx, dz) <= 2.3) s.set(px + dx, g, pz + dz, Blocks.STONE_BRICKS);
        }
        s.box(px, f, pz, px, f + 2, pz, Blocks.WAXED_CUT_COPPER);
        s.set(px, f + 3, pz, Blocks.LANTERN);
        site.sights.put("tide_wheel", new Vec3(px - 0.5, f, pz + 0.5));
        BlockPos wheelPos = new BlockPos(px - 1, f + 1, pz);
        s.set(wheelPos.getX(), wheelPos.getY(), wheelPos.getZ(),
                Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        site.interacts.add(new Site.Interact("tide_wheel", wheelPos, (live, player) -> CacheTide.of(live).turn()));
    }

    private static void chestsAndLost(Site site, Sculpt s, Land land) {
        for (ChestSpot spot : CHEST_SPOTS) {
            int y = land.top(spot.x, spot.z);
            if (y == Land.NONE) y = Cache.SAND;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                s.set(spot.x + dx, y, spot.z + dz, Blocks.SMOOTH_SANDSTONE);
                s.clear(spot.x + dx, y + 1, spot.z + dz, spot.x + dx, y + 3, spot.z + dz);
            }
            Halls.chestFront(s, spot.x, y + 1, spot.z, spot.facing);
            site.lootChest(spot.id, spot.x, y + 1, spot.z, spot.facing, spot.reach);
        }
        String[] lostIds = {"south_west", "south_east", "north_west", "north_east", "west_rim"};
        for (int i = 0; i < lostIds.length; i++) {
            int x0 = LOST[i][0], z0 = LOST[i][1], x1 = LOST[i][2], z1 = LOST[i][3];
            int y0 = Math.max(Cache.SAND, land.top(x0, z0));
            int y1 = Math.max(Cache.SAND, land.top(x1, z1));
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                s.set(x0 + dx, y0, z0 + dz, Blocks.SMOOTH_SANDSTONE);
                s.clear(x0 + dx, y0 + 1, z0 + dz, x0 + dx, y0 + 3, z0 + dz);
                s.set(x1 + dx, y1, z1 + dz, Blocks.SMOOTH_SANDSTONE);
                s.clear(x1 + dx, y1 + 1, z1 + dz, x1 + dx, y1 + 3, z1 + dz);
            }
            site.lost(lostIds[i], x0, y0 + 1, z0, x1, y1 + 1, z1);
        }
    }
}
