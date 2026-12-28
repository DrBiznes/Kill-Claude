package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Pump House, a building branch standing on The Cache's tall spot (docs/layers/cache/README.md §7b).
 *
 * <p>Built inside the copper pump tower at (98, 46, -14): a cellar with a pouring puzzle ({@link PumpTanks}), a raft that
 * rises with the water ({@link PumpRaft}) past a gallery with a fight, up to The Siphon's basin and a south wool balcony
 * with a zip-line back to the cavern sand.
 */
public final class PumpHouse {
    private PumpHouse() {}

    public static final String ID = "pump_house";

    public static final Wings.Wing WING = new Wings.Wing(
            ID,
            null,
            EnemyEntities.SIPHON.id(),
            Blocks.CYAN_WOOL,
            0x3BA3A8,
            "A tall copper pump tower full of water. In the cellar three glass tanks have to be poured until two of them hold four. Then the pump lifts the water, and a raft with the party on it, twice: flyers come through the portholes, and burst pipes have to be shut together before it goes on. Half way up walkers fight from a ring gallery round the raft. Boss: The Siphon, clogged by feeding it a barrel while it breathes in.");

    private static final int FLOOR1 = 47; // the cellar
    private static final int FLOOR2 = FLOOR1 + PumpRaft.RISE; // the gallery
    private static final int BOSS_Y = FLOOR2 + PumpRaft.RISE; // top basin (The Siphon)
    private static final int CEIL_Y = 90;

    /** For fights that something else starts. */
    private static final AABB NOWHERE = box(-999, FLOOR1, -999, -998, FLOOR1, -998);

    static void build(Site site, Sculpt s) {
        Plot p = Cache.plot("tall_spot");
        int cx = p.x(), cz = p.z(); // 98, -14

        // Carve clean interior shaft inside the existing pump tower (r <= 12, y = 46..89).
        for (int y = FLOOR1 - 1; y <= CEIL_Y; y++) {
            for (int dx = -12; dx <= 12; dx++) {
                for (int dz = -12; dz <= 12; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= 12.2) {
                        s.set(cx + dx, y, cz + dz, Sculpt.AIR);
                    }
                }
            }
        }
        lining(s, cx, cz);
        crown(s, cx, cz);

        // The cellar, the gallery half way up and the basin. The raft goes from one to the next.
        raftFloor(s, cx, cz, FLOOR1, true);
        PumpTanks.build(site, s, new BlockPos(cx, FLOOR1, cz));
        raftFloor(s, cx, cz, FLOOR2, false);
        bossBasin(s, cx, cz, BOSS_Y);
        PumpRaft.build(site, s, cx, cz);
        site.link(cx - 10, FLOOR1, cz, cx - 10, FLOOR2, cz).link(cx - 10, FLOOR2, cz, cx - 10, BOSS_Y, cz);

        // West entrance doorway & gate (slot "pump_house").
        for (int x = cx - 17; x <= cx - 11; x++) {
            for (int dz = -2; dz <= 2; dz++) {
                s.set(x, FLOOR1 - 1, cz + dz, Blocks.SMOOTH_SANDSTONE);
                for (int y = FLOOR1; y <= FLOOR1 + 4; y++) s.set(x, y, cz + dz, Sculpt.AIR);
            }
        }
        BlockState copperDoor = Blocks.WAXED_CUT_COPPER.defaultBlockState();
        site.door("gate_" + ID, cx - 14, FLOOR1, cz - 2, cx - 14, FLOOR1 + 4, cz + 2, copperDoor, true);
        site.slots.add(ID);
        site.arrival("branch/" + ID, cx - 22.5, FLOOR1, cz + 0.5, -90);
        site.arrival("gate_" + ID, cx - 19.5, FLOOR1, cz + 0.5, 90);
        site.arrival("in_" + ID, cx - 10.5, FLOOR1, cz + 0.5, -90);
        site.buildings.put(ID, new Site.Building(ID,
                List.of(box(cx - 13, FLOOR1 - 1, cz - 13, cx + 13, CEIL_Y + 12, cz + 13), box(cx - 5, BOSS_Y - 1, cz + 12, cx + 5, BOSS_Y + 8, cz + 22)),
                box(cx - 17, FLOOR1, cz - 2, cx - 15, FLOOR1 + 2, cz + 2)));
        site.arrival("boss_" + ID, cx + 0.5, BOSS_Y, cz - 9.5, 0);
        site.labels.put("gate_" + ID, new Vec3(cx - 16.5, FLOOR1 + 5.5, cz + 0.5));

        site.supply("pump_keeper", cx + 10, FLOOR2, cz + 2, Direction.WEST);
        site.supply("pump_book", cx + 10, FLOOR2, cz - 2, Direction.WEST);

        // What comes through the portholes while the raft goes up. PumpRaft starts them.
        site.fights.add(new Site.Fight("pump_rise1", NOWHERE, List.of(), List.of(), portholes(cx, FLOOR1 + 9, cz), 4, 1, false, null, null)
                .wave(Asks.many(Tag.FLYING, Tag.FODDER)));

        // Walkers keep to the gallery, and the raft lies in the middle of them.
        site.fights.add(new Site.Fight("pump_gallery", box(cx - 11, FLOOR2, cz - 11, cx + 11, FLOOR2 + 6, cz + 11),
                List.of(), List.of(),
                gallery(cx, FLOOR2, cz),
                7, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.FLYING, Tag.BURSTER)));

        site.fights.add(new Site.Fight("pump_rise2", NOWHERE, List.of(), List.of(), portholes(cx, FLOOR2 + 9, cz), 4, 1, false, null, null)
                .wave(Asks.many(Tag.FLYING, Tag.FODDER)));

        // Boss Fight (Top Basin: The Siphon).
        site.fights.add(new Site.Fight("pump_boss", box(cx - 11, BOSS_Y, cz - 11, cx + 11, BOSS_Y + 8, cz + 11),
                List.of(), List.of("cage_" + ID, "off_" + ID),
                ringSpawns(cx, BOSS_Y, cz),
                0, 1, true, null, null));
        SiphonArena.build(site, "pump_boss", new Vec3(cx + 0.5, BOSS_Y, cz + 0.5), 10.5);

        // South wool balcony at BOSS_Y with zip-line down to the sand.
        woolBalcony(site, s, cx, cz);

        site.mapInsides.add(new AABB(cx - 13, FLOOR1 - 1, cz - 13, cx + 13, CEIL_Y + 12, cz + 13));
        site.camera("pump_gallery", cx - 9, FLOOR2 + 5, cz - 3, cx + 6, FLOOR2 + 3, cz + 3)
                .camera("pump_shaft", cx + 3, FLOOR1 + 2, cz + 3, cx - 4, FLOOR1 + 12, cz - 5)
                .camera("pump_crown", cx - 8, BOSS_Y + 2, cz - 5, cx + 1, BOSS_Y + 13, cz + 1);
        site.camera("pump_inside", cx - 10, FLOOR1 + 5, cz - 4, cx + 2, FLOOR1 + 1, cz + 2)
                .camera("pump_boss", cx - 9, BOSS_Y + 7, cz - 8, cx + 1, BOSS_Y + 2, cz + 2);
    }

    /**
     * What you see of the wall on the way up: riveted plates between brass ribs, a band of the world's trim where a floor's wall ends,
     * and round windows where the lamps of the tower's portholes are.
     */
    private static void lining(Sculpt s, int cx, int cz) {
        for (int dx = -13; dx <= 13; dx++) for (int dz = -13; dz <= 13; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 12.2 || d > 13.2) continue;
            double angle = Math.atan2(dz, dx) + Math.PI;
            double rib = Math.abs(angle % (Math.PI / 6) - Math.PI / 12) * d;
            for (int y = FLOOR1; y < CEIL_Y; y++) {
                // From outside it stays copper, also where the shell is one block thick.
                BlockState shell = s.v.at(cx + dx, y, cz + dz);
                int ox = dx + Integer.signum(dx), oz = dz + Integer.signum(dz);
                if (s.v.at(cx + ox, y, cz + dz).isAir()) s.set(cx + ox, y, cz + dz, shell);
                if (s.v.at(cx + dx, y, cz + oz).isAir()) s.set(cx + dx, y, cz + oz, shell);
                int up = Math.floorMod(y - FLOOR1, PumpRaft.RISE);
                // The tower's own portholes sit in the middle of six sectors, ten blocks apart.
                double wide = Math.abs(angle % (Math.PI / 3) - Math.PI / 6) * d, high = Math.floorMod(y - FLOOR1 - 11 + 5, 10) - 5.5;
                double hole = y > FLOOR1 + 8 && y < CEIL_Y - 4 ? Math.hypot(wide, high) : 99;
                Block block = hole < 1.6 && shell.is(Blocks.OCHRE_FROGLIGHT) ? BuildingBlocks.SEA_GLASS.get()
                        : hole < 2.8 ? BuildingBlocks.PANEL_BRASS.get()
                        : rib < 0.6 ? BuildingBlocks.PANEL_BRASS.get()
                        : up == PumpRaft.RISE - 1 || up == 0 ? BuildingBlocks.HULL_PLATE.get()
                        : BuildingBlocks.PANEL_VERDIGRIS.get();
                BlockState state = up == 6 && hole >= 2.8 && rib >= 0.6
                        ? BuildingBlocks.CACHE.along(Math.abs(dx) > Math.abs(dz) ? Direction.Axis.Z : Direction.Axis.X)
                        : block.defaultBlockState();
                s.set(cx + dx, y, cz + dz, state);
            }
        }
        // Four mains from the cellar to under the basin, with a flange every few blocks. The raft passes between them.
        for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) for (int y = FLOOR1; y < BOSS_Y - 1; y++) {
            boolean flange = Math.floorMod(y - FLOOR1, 7) == 3;
            s.set(cx + sx * 8, y, cz + sz * 8, flange ? BuildingBlocks.PANEL_BRASS.get() : Blocks.WAXED_COPPER_BLOCK);
            if (flange) {
                s.set(cx + sx * 9, y, cz + sz * 8, BuildingBlocks.PANEL_BRASS.get());
                s.set(cx + sx * 8, y, cz + sz * 9, BuildingBlocks.PANEL_BRASS.get());
            }
        }
    }

    /** Over the basin the tower is open up to the lantern in its roof, with a ring of lamps hung from it. */
    private static void crown(Sculpt s, int cx, int cz) {
        for (int dx = -13; dx <= 13; dx++) for (int dz = -13; dz <= 13; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 11 && d <= 13.2) s.set(cx + dx, CEIL_Y, cz + dz, BuildingBlocks.PANEL_BRASS.get());
            if (d > 4.5 && d <= 5.6) s.set(cx + dx, CEIL_Y + 1, cz + dz, Math.min(Math.abs(dx), Math.abs(dz)) == 3 ? Blocks.OCHRE_FROGLIGHT : BuildingBlocks.PANEL_BRASS.get());
        }
        for (Direction way : Direction.Plane.HORIZONTAL) {
            int x = cx + way.getStepX() * 5, z = cz + way.getStepZ() * 5;
            for (int y = CEIL_Y + 2; y < CEIL_Y + 14 && s.v.at(x, y, z).isAir(); y++) s.set(x, y, z, Blocks.CHAIN);
        }
    }

    /** A ring gallery round the shaft. In the cellar the raft lies in shallow water with planks across to it. */
    private static void raftFloor(Sculpt s, int cx, int cz, int feet, boolean cellar) {
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 12.2) continue;
                int x = cx + dx, z = cz + dz;
                if (cellar) s.set(x, feet - 2, z, Blocks.STONE_BRICKS);
                if (d >= 8.5) s.set(x, feet - 1, z, d < 9.4 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE);
                else if (cellar) s.set(x, feet - 1, z, (Math.abs(dx) == 3 || Math.abs(dz) == 3) && d > 6.5 && !PumpRaft.raft(dx, dz) ? Blocks.OAK_PLANKS : Blocks.WATER);
            }
        }
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2.0 + Math.PI / 4.0;
            int lx = cx + (int) Math.round(Math.cos(a) * 10.5);
            int lz = cz + (int) Math.round(Math.sin(a) * 10.5);
            // On brackets in the wall: nothing hangs in the raft's way.
            s.set(lx, feet + 5, lz, Blocks.OCHRE_FROGLIGHT);
            s.set(lx + (int) Math.signum(lx - cx), feet + 5, lz, BuildingBlocks.PANEL_BRASS.get());
        }
    }

    /** Top boss basin floor at BOSS_Y - 1 (plain oak planks + stone rim, no gold/teal/blue/red). */
    private static void bossBasin(Sculpt s, int cx, int cz, int feet) {
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 12.2) continue;
                int x = cx + dx, z = cz + dz;
                s.set(x, feet - 1, z, d > 10.6 ? Blocks.POLISHED_ANDESITE : d > 9.5 ? Blocks.POLISHED_DEEPSLATE : Blocks.OAK_PLANKS);
            }
        }
        // Four decorative barrels around the basin rim as visual cue for The Siphon's mechanic.
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2.0 + Math.PI / 4.0;
            int bx = cx + (int) Math.round(Math.cos(a) * 10.5);
            int bz = cz + (int) Math.round(Math.sin(a) * 10.5);
            s.set(bx, feet, bz, Blocks.BARREL);
        }
    }

    private static List<Site.Spawn> ringSpawns(int cx, int feet, int cz) {
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3.0 + 0.3;
            int sx = cx + (int) Math.round(Math.cos(a) * 5.0);
            int sz = cz + (int) Math.round(Math.sin(a) * 5.0);
            spawns.add(k % 3 == 2 ? air(sx, feet + 4, sz) : ground(sx, feet, sz));
        }
        return spawns;
    }

    private static List<Site.Spawn> gallery(int cx, int feet, int cz) {
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3.0 + 0.5;
            spawns.add(ground(cx + (int) Math.round(Math.cos(a) * 10), feet, cz + (int) Math.round(Math.sin(a) * 10)));
        }
        spawns.add(air(cx - 4, feet + 5, cz + 4));
        spawns.add(air(cx + 4, feet + 5, cz - 4));
        return spawns;
    }

    private static List<Site.Spawn> portholes(int cx, int y, int cz) {
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2.0 + Math.PI / 4.0;
            spawns.add(air(cx + (int) Math.round(Math.cos(a) * 9), y, cz + (int) Math.round(Math.sin(a) * 9)));
        }
        return spawns;
    }

    /** South wool balcony outside the top basin, enclosed under glass so no move skips the boss, with a gated zip-line down to the sand. */
    private static void woolBalcony(Site site, Sculpt s, int cx, int cz) {
        int z0 = cz + 12, z1 = cz + 22;
        // Solid floor & enclosed glass shell (y = BOSS_Y..BOSS_Y+7) so Leap/Wall Kick cannot enter from outside.
        s.box(cx - 5, BOSS_Y - 1, z0, cx + 5, BOSS_Y - 1, z1, Blocks.DARK_OAK_PLANKS);
        s.clear(cx - 4, BOSS_Y, z0 + 1, cx + 4, BOSS_Y + 6, z1 - 1);
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = BOSS_Y; y <= BOSS_Y + 7; y++) {
                    boolean shell = Math.abs(x - cx) == 5 || z == z1 || y == BOSS_Y + 7;
                    if (shell && Math.hypot(x - cx, z - cz) > 12.2) {
                        boolean frame = (Math.abs(x - cx) == 5 && (z == z0 || z == z1 || y == BOSS_Y + 7))
                                || (z == z1 && y == BOSS_Y + 7);
                        s.set(x, y, z, frame ? BuildingBlocks.PANEL_BRASS.get() : BuildingBlocks.SEA_GLASS.get());
                    }
                }
            }
        }
        // Opening through tower south wall + boss-clear gate.
        s.clear(cx - 2, BOSS_Y, z0 - 2, cx + 2, BOSS_Y + 3, z0 + 2);
        s.box(cx - 2, BOSS_Y - 1, z0 - 2, cx + 2, BOSS_Y - 1, z0 + 2, Blocks.DARK_OAK_PLANKS);
        // Nothing open over the gate, on either side of it.
        s.box(cx - 4, BOSS_Y + 4, z0, cx + 4, BOSS_Y + 6, z0 + 1, BuildingBlocks.PANEL_VERDIGRIS.get());
        Halls.gate(site, s, "cage_" + ID, cx, BOSS_Y, z0 + 1, Direction.SOUTH, true);
        WoolStand.build(site, s, ID, cx - 1, BOSS_Y, z1 - 3, Direction.NORTH);

        // Gated exit on the west glass wall leading onto the zip-line platform.
        s.box(cx - 8, BOSS_Y - 1, z1 - 5, cx - 5, BOSS_Y - 1, z1 - 1, Blocks.DARK_OAK_PLANKS);
        s.clear(cx - 8, BOSS_Y, z1 - 4, cx - 5, BOSS_Y + 3, z1 - 2);
        site.door("off_" + ID, cx - 5, BOSS_Y, z1 - 4, cx - 5, BOSS_Y + 3, z1 - 2, Blocks.WAXED_CUT_COPPER.defaultBlockState(), true);

        // Zip-line from the outside west landing down to flat sand at (76, 45, 8).
        BlockPos post = new BlockPos(cx - 8, BOSS_Y + 1, z1 - 3);
        s.set(post.getX(), BOSS_Y, post.getZ(), Blocks.DARK_OAK_FENCE);
        s.set(post.getX(), BOSS_Y + 1, post.getZ(), Blocks.GOLD_BLOCK);
        s.box(post.getX(), BOSS_Y + 2, post.getZ(), post.getX(), BOSS_Y + 4, post.getZ(), Blocks.DARK_OAK_FENCE);
        int ex = 76, ez = 8, ey = Cache.SAND + 1;
        Vec3 to = new Vec3(ex + 0.5, ey, ez + 0.5);
        s.box(ex - 1, ey, ez, ex - 1, ey + 4, ez, Blocks.DARK_OAK_LOG);
        s.cable(new Vec3(post.getX() + 0.5, BOSS_Y + 4.5, post.getZ() + 0.5), to.add(0, 4.3, 0), 0,
                Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X));
        site.zips.add(new Site.Zip(post, new Vec3(post.getX() + 0.5, BOSS_Y + 0.6, post.getZ() + 0.5), to));
        site.route(post.getX() + 1, BOSS_Y, post.getZ(), ex, ey, ez);
    }
}
