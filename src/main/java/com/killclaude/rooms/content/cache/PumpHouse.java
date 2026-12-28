package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Pump House, a building branch standing on The Cache's tall spot (docs/layers/cache/README.md §7b).
 *
 * <p>Built inside the copper pump tower at (98, 46, -14): three stacked raft-and-gallery levels
 * connected by interior copper stairs, topping out in The Siphon's basin and a south wool balcony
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
            "A tall copper pump tower. You fight on floating rafts and ring galleries as you climb from the boiler cellar to the top basin. Boss: The Siphon, clogged by feeding it a barrel while it breathes in.");

    private static final int FLOOR1 = 47; // entry & first fight
    private static final int FLOOR2 = 61; // keeper's gallery & second fight
    private static final int BOSS_Y = 75; // top basin (The Siphon)
    private static final int CEIL_Y = 90;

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
        // Solid roof ceiling at CEIL_Y with warm inset lanterns.
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 13.0) {
                    boolean lamp = (Math.abs(dx) == 5 && Math.abs(dz) == 5) || (dx == 0 && dz == 0);
                    s.set(cx + dx, CEIL_Y, cz + dz, lamp ? Blocks.OCHRE_FROGLIGHT : Blocks.WAXED_WEATHERED_COPPER);
                }
            }
        }

        // Build the three stacked floors (gallery + central raft + bridges + lighting).
        raftFloor(s, cx, cz, FLOOR1, true);
        raftFloor(s, cx, cz, FLOOR2, false);
        bossBasin(s, cx, cz, BOSS_Y);

        // Interior spiral stair along the inside wall (r = 9.5..11.5) from FLOOR1 -> FLOOR2 -> BOSS_Y.
        spiralStair(s, cx, cz, FLOOR1, FLOOR2, 0.25 * Math.PI, 1.35 * Math.PI);
        spiralStair(s, cx, cz, FLOOR2, BOSS_Y, 1.35 * Math.PI, 2.45 * Math.PI);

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
                List.of(box(cx - 13, FLOOR1 - 1, cz - 13, cx + 13, CEIL_Y, cz + 13), box(cx - 5, BOSS_Y - 1, cz + 12, cx + 5, BOSS_Y + 8, cz + 22)),
                box(cx - 17, FLOOR1, cz - 2, cx - 15, FLOOR1 + 2, cz + 2)));
        site.arrival("boss_" + ID, cx + 0.5, BOSS_Y, cz - 9.5, 0);
        site.labels.put("gate_" + ID, new Vec3(cx - 16.5, FLOOR1 + 5.5, cz + 0.5));

        // Interactive pump handles on Floor 1 and Floor 2 (sound + steam feedback).
        pumpHandle(site, s, "pump_handle_1", cx, FLOOR1, cz - 7);
        pumpHandle(site, s, "pump_handle_2", cx, FLOOR2, cz - 7);

        // A hatch over each stair until the floor's fight is won.
        hatch(site, s, "pump_stair1", cx, cz, FLOOR2 - 1, copperDoor);
        hatch(site, s, "pump_stair2", cx, cz, BOSS_Y - 1, copperDoor);

        // Keeper's breather supplies on Floor 2 raft edge.
        site.supply("pump_keeper", cx - 5, FLOOR2, cz, Direction.EAST);

        // Fight 1 (Floor 1: boiler cellar / first floor).
        site.fights.add(new Site.Fight("pump_floor1", box(cx - 11, FLOOR1, cz - 11, cx + 11, FLOOR1 + 6, cz + 11),
                List.of(), List.of("pump_stair1"),
                ringSpawns(cx, FLOOR1, cz),
                5, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.FLYING, Tag.BURSTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER)));

        // Fight 2 (Floor 2: rising / third floor).
        site.fights.add(new Site.Fight("pump_floor2", box(cx - 11, FLOOR2, cz - 11, cx + 11, FLOOR2 + 6, cz + 11),
                List.of(), List.of("pump_stair2"),
                ringSpawns(cx, FLOOR2, cz),
                7, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.FLYING, Tag.BURSTER)));

        // Boss Fight (Top Basin: The Siphon).
        site.fights.add(new Site.Fight("pump_boss", box(cx - 11, BOSS_Y, cz - 11, cx + 11, BOSS_Y + 8, cz + 11),
                List.of(), List.of("cage_" + ID, "off_" + ID),
                ringSpawns(cx, BOSS_Y, cz),
                0, 1, true, null, null));
        SiphonArena.build(site, "pump_boss", new Vec3(cx + 0.5, BOSS_Y, cz + 0.5), 10.5);

        // South wool balcony at BOSS_Y with zip-line down to the sand.
        woolBalcony(site, s, cx, cz);

        site.mapInsides.add(new AABB(cx - 13, FLOOR1 - 1, cz - 13, cx + 13, CEIL_Y, cz + 13));
        site.camera("pump_inside", cx - 10, FLOOR1 + 5, cz - 4, cx + 2, FLOOR1 + 1, cz + 2)
                .camera("pump_boss", cx - 9, BOSS_Y + 7, cz - 8, cx + 1, BOSS_Y + 2, cz + 2);
    }

    /** Ring gallery (r = 8.5..12) + central raft (r <= 6.5) connected by 4 plank gangways. */
    private static void raftFloor(Sculpt s, int cx, int cz, int feet, boolean shallowWater) {
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 12.2) continue;
                int x = cx + dx, z = cz + dz;
                boolean bridge = (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && d <= 9.2;
                if (d <= 6.5 || bridge) {
                    s.set(x, feet - 1, z, Blocks.OAK_PLANKS);
                } else if (d >= 8.5) {
                    s.set(x, feet - 1, z, (Math.floorMod(dx + dz, 4) == 0) ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
                } else {
                    // Shallow water basin between raft and gallery (1 block deep max, playable).
                    s.set(x, feet - 2, z, Blocks.STONE_BRICKS);
                    s.set(x, feet - 1, z, shallowWater ? Blocks.WATER : Blocks.OAK_SLAB);
                }
            }
        }
        // Hanging warm lanterns around the gallery.
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2.0 + Math.PI / 4.0;
            int lx = cx + (int) Math.round(Math.cos(a) * 9.5);
            int lz = cz + (int) Math.round(Math.sin(a) * 9.5);
            s.set(lx, feet + 5, lz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** Top boss basin floor at BOSS_Y - 1 (plain oak planks + stone rim, no gold/teal/blue/red). */
    private static void bossBasin(Sculpt s, int cx, int cz, int feet) {
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 12.2) continue;
                int x = cx + dx, z = cz + dz;
                s.set(x, feet - 1, z, d > 9.5 ? Blocks.SMOOTH_STONE : Blocks.OAK_PLANKS);
            }
        }
        // Four decorative barrels around the basin rim as visual cue for The Siphon's mechanic.
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2.0 + Math.PI / 4.0;
            int bx = cx + (int) Math.round(Math.cos(a) * 8.5);
            int bz = cz + (int) Math.round(Math.sin(a) * 8.5);
            s.set(bx, feet, bz, Blocks.BARREL);
        }
    }

    /** Wide interior spiral stair (width 3) climbing smoothly 1 block per step. */
    private static void spiralStair(Sculpt s, int cx, int cz, int y0, int y1, double a0, double a1) {
        int steps = y1 - y0;
        for (int i = 0; i <= steps; i++) {
            double t0 = i / (double) steps;
            double t1 = Math.min(1.0, (i + 1.4) / steps);
            int y = y0 + i;
            for (double a = a0 + (a1 - a0) * t0; a <= a0 + (a1 - a0) * t1; a += 0.04) {
                for (double r = 9.0; r <= 12.0; r += 0.5) {
                    int x = cx + (int) Math.round(Math.cos(a) * r);
                    int z = cz + (int) Math.round(Math.sin(a) * r);
                    s.set(x, y - 1, z, Blocks.SPRUCE_PLANKS);
                    for (int h = 0; h <= 4; h++) s.set(x, y + h, z, Sculpt.AIR);
                }
            }
        }
    }

    /** Shuts the hole a stair comes up through. A door on the stair itself would take its steps away when it opens. */
    private static void hatch(Site site, Sculpt s, String id, int cx, int cz, int y, BlockState closed) {
        List<BlockPos> cells = new ArrayList<>();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (Math.hypot(dx, dz) <= 12.2 && site.volume.isAir(cx + dx, y, cz + dz)) cells.add(new BlockPos(cx + dx, y, cz + dz));
            }
        }
        site.doors.put(id, new Site.Door(id, List.copyOf(cells), closed, true));
        for (BlockPos cell : cells) s.set(cell.getX(), y, cell.getZ(), closed);
    }

    private static void pumpHandle(Site site, Sculpt s, String id, int x, int feet, int z) {
        s.set(x, feet, z, Blocks.WAXED_CUT_COPPER);
        BlockPos pos = new BlockPos(x, feet + 1, z);
        s.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.LEVER);
        site.interacts.add(new Site.Interact(id, pos, (live, player) ->
                live.level.playSound(null, player.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0f, 0.8f)));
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
                        s.set(x, y, z, frame ? Blocks.DARK_OAK_LOG : Blocks.GLASS);
                    }
                }
            }
        }
        // Opening through tower south wall + boss-clear gate.
        s.clear(cx - 2, BOSS_Y, z0 - 2, cx + 2, BOSS_Y + 3, z0 + 2);
        s.box(cx - 2, BOSS_Y - 1, z0 - 2, cx + 2, BOSS_Y - 1, z0 + 2, Blocks.DARK_OAK_PLANKS);
        // Nothing open over the gate, on either side of it.
        s.box(cx - 4, BOSS_Y + 4, z0, cx + 4, BOSS_Y + 6, z0 + 1, Blocks.DARK_OAK_PLANKS);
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
