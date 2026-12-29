package com.killclaude.rooms.content.frontier;

import com.killclaude.director.LootRolls;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a run finds on the land besides its branches (README §3, §4): the general store, a chuck wagon for food, the shrines, the
 * big chest at the camp, places for chests and for a lost Subagent, and what Claude stops to look at.
 *
 * <p>A first cut: everything a run needs is here and works, and most of it is a pad of boards with the thing on it.
 */
final class Places {
    private Places() {}

    private static final int F = Frontier.FLOOR;

    private static final Canteen.Look WAGON = new Canteen.Look(Blocks.SPRUCE_PLANKS.defaultBlockState(), Sculpt.slab(Blocks.DARK_OAK_SLAB, true), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(),
            Blocks.SPRUCE_FENCE.defaultBlockState(), Blocks.WHITE_WOOL, Blocks.RED_TERRACOTTA, Blocks.SPRUCE_PLANKS);

    /** Where a chest can stand: {x, z, which way it faces (0 south, 1 west, 2 north, 3 east), how far off the way it is (0 plain, 1 a detour, 2 hidden)}. */
    private static final int[][] CHESTS = {
            // Behind the street, both sides.
            {-30, 150, 3, 0}, {28, 150, 1, 0}, {-30, 104, 3, 0}, {30, 112, 1, 0}, {-28, 70, 3, 0}, {26, 66, 1, 0}, {-12, 40, 0, 0}, {12, 36, 0, 0},
            // Round the station, along the line, by the camp and the corral.
            {-30, -28, 0, 0}, {40, -14, 1, 0}, {-40, 14, 3, 0}, {-60, 12, 0, 1}, {-120, -12, 0, 1}, {-170, 14, 0, 1}, {-78, 48, 3, 0}, {-104, 134, 3, 0}, {-60, 120, 0, 0},
            // Boot Hill, the mine, the tall spot, the Long Hall and the Squeeze.
            {-140, 58, 3, 1}, {-112, -98, 0, 1}, {-48, -58, 0, 1}, {4, -100, 0, 1}, {36, -122, 0, 2}, {48, -190, 0, 2},
            // Down the riverbed and out east and south.
            {70, -62, 0, 1}, {120, -42, 0, 1}, {170, -18, 1, 2}, {60, 20, 0, 0}, {100, 152, 1, 1}, {150, 150, 1, 2}, {40, 172, 1, 0}, {-50, 172, 3, 0}, {-150, 150, 3, 2},
            {-190, 80, 3, 2}, {190, -60, 1, 2}};
    private static final Direction[] FACES = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
    /** Quiet corners: {x, z, x of the letterbox, z of the letterbox}. */
    private static final int[][] LOST = {{-64, 150, -60, 150}, {64, 132, 60, 132}, {-100, 60, -96, 60}, {60, -30, 56, -30}, {-30, -70, -26, -70}};

    static void build(Site site, Sculpt s, Land land) {
        store(site, s);
        wagon(site, s);
        shrines(site, s, land);
        camp(site, s, land);
        chests(site, s, land);
        site.sights.put("stop", new Vec3(-3.5, F + 1, 164.5));
        site.sights.put("mast", new Vec3(11.5, Frontier.YARD + 1, 31.5));
    }

    /** Ground at one height round a middle, and nothing over it. */
    private static int pad(Sculpt s, Land land, int x, int z, int r) {
        int g = land.top(x, z);
        if (g == Land.NONE) g = F;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.hypot(dx, dz) > r + 0.3) continue;
            s.box(x + dx, g - 3, z + dz, x + dx, g, z + dz, Mesa.EARTH);
            s.clear(x + dx, g + 1, z + dz, x + dx, g + 6, z + dz);
        }
        return g;
    }

    /** The general store: three stands, and the shopkeeper behind his counter at the back. */
    private static void store(Site site, Sculpt s) {
        int f = F + 1;
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ITEM};
        for (int i = 0; i < 3; i++) {
            int z = 118 + i * 4;
            s.set(-11, f, z, Blocks.STRIPPED_SPRUCE_LOG);
            site.goods("shop_" + kinds[i].name().toLowerCase(Locale.ROOT) + (i == 2 ? "_2" : ""), -11, f + 1, z, kinds[i]);
        }
        for (int z = 119; z <= 125; z++) s.set(-15, f, z, Math.abs(z - 122) == 3 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        s.set(-15, f + 1, 119, Blocks.LANTERN);
        s.set(-15, f + 1, 125, Blocks.BELL);
        for (int z : new int[] {118, 126}) s.set(-13, f + 4, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        site.clerk(Site.Trade.SHOP, -17, f, 122, Direction.EAST, 1);
        // Its door stands open, and there is light inside.
        s.clear(-7, f, 122, -7, f + 1, 122);
        for (int z : new int[] {118, 122, 126}) for (int x : new int[] {-16, -10}) s.set(x, F + 6, z, Blocks.OCHRE_FROGLIGHT);
        site.mapInsides.add(new AABB(-19, F, 115, -7, F + 7, 130));
    }

    /** Food from the back of a wagon, by the stage stop. */
    private static void wagon(Site site, Sculpt s) {
        int x = 16, z = 166;
        s.box(x - 5, F - 2, z - 6, x + 5, F, z + 6, Mesa.EARTH);
        s.clear(x - 5, F + 1, z - 6, x + 5, F + 7, z + 6);
        Canteen.build(site, s, x, F + 1, z, Direction.WEST, WAGON);
    }

    private static void shrines(Site site, Sculpt s, Land land) {
        // The combat shrine: the wanted board, out where there is room for who answers it.
        int x = -44, z = 60, g = pad(s, land, x, z, 11);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int sx = x + (int) Math.round(Math.cos(a) * 8), sz = z + (int) Math.round(Math.sin(a) * 8);
            spawns.add(i % 4 == 3 ? Site.air(sx, g + 6, sz) : Site.ground(sx, g + 1, sz));
        }
        s.box(x - 4, g + 1, z - 1, x - 4, g + 4, z + 1, Blocks.SPRUCE_PLANKS);
        s.box(x - 4, g + 1, z - 2, x - 4, g + 5, z - 2, Blocks.STRIPPED_SPRUCE_LOG);
        s.box(x - 4, g + 1, z + 2, x - 4, g + 5, z + 2, Blocks.STRIPPED_SPRUCE_LOG);
        site.combatShrine("combat", x, g + 1, z, Direction.EAST, spawns);
        // The mountain shrine, at the foot of Boot Hill.
        int hx = -134, hz = 44, hg = pad(s, land, hx, hz, 3);
        s.box(hx - 1, hg + 1, hz - 3, hx + 1, hg + 1, hz - 3, Blocks.COBBLESTONE_SLAB);
        s.set(hx, hg + 1, hz - 3, Blocks.MOSSY_COBBLESTONE);
        s.set(hx, hg + 2, hz - 3, Blocks.SPRUCE_FENCE);
        site.mountainShrine("mountain", hx, hg + 1, hz, Direction.SOUTH);
        // The weapon shrine, at the corral.
        int wx = -112, wz = 124, wg = pad(s, land, wx, wz, 6);
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (Math.hypot(dx, dz) <= 4.4) s.set(wx + dx, wg, wz + dz, Mesa.PLANKS);
        Halls.weaponShrine(site, s, wx, wg + 1, wz, Direction.EAST, Blocks.SPRUCE_PLANKS);
        s.sign(wx + 4, wg + 1, wz - 1, Direction.EAST, "killclaude.sign.shrine", 3);
    }

    /** The gang's camp keeps the big chest, free once the first wool is in. */
    private static void camp(Site site, Sculpt s, Land land) {
        int x = -72, z = 40, g = pad(s, land, x, z, 4);
        s.box(x - 1, g + 1, z - 1, x + 1, g + 1, z + 1, Blocks.SPRUCE_PLANKS);
        s.set(x, g + 2, z, Sculpt.facing(Blocks.ENDER_CHEST, Direction.EAST));
        site.bigChest = new BlockPos(x, g + 2, z);
        s.set(x + 4, g + 1, z + 3, Blocks.CAMPFIRE);
    }

    private static void chests(Site site, Sculpt s, Land land) {
        Site.Reach[] reach = Site.Reach.values();
        for (int i = 0; i < CHESTS.length; i++) {
            int[] at = CHESTS[i];
            int g = pad(s, land, at[0], at[1], 3);
            Direction faces = FACES[at[2]];
            Halls.chestFront(s, at[0], g + 1, at[1], faces);
            site.lootChest("chest_" + i, at[0], g + 1, at[1], faces, reach[at[3]]);
        }
        for (int i = 0; i < LOST.length; i++) {
            int[] at = LOST[i];
            int g = pad(s, land, at[0], at[1], 3), box = pad(s, land, at[2], at[3], 1);
            site.lost("lost_" + i, at[0], g + 1, at[1], at[2], box + 1, at[3]);
        }
    }
}
