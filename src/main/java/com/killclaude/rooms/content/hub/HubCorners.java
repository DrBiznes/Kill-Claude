package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.layout.Wings;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The smaller places of the hub (docs/HUB.md §2): the campfire where the gossip is, the monument with a slot for each
 * branch in the game, and the beacon that makes everybody a little faster.
 */
public final class HubCorners {
    private HubCorners() {}

    private static final Plot MONUMENT = Homestead.plot("hub_monument");
    /** How many blocks from the middle the monument's wall stands, and how many niches it has in each of its two rows. */
    private static final int ROUND = 5, ROW = 9;

    /** The niches wool goes into, in the order the branches came into the game: lower row first, from the south end. */
    public static final List<BlockPos> SLOTS = slots();

    private static List<BlockPos> slots() {
        List<BlockPos> out = new ArrayList<>();
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < ROW; i++) {
                double a = Math.PI / 2 * 1.12 - i * Math.PI * 1.12 / (ROW - 1);
                out.add(new BlockPos((int) Math.round(MONUMENT.x() + Math.cos(a) * ROUND), MONUMENT.y() + 2 + row * 2, (int) Math.round(MONUMENT.z() + Math.sin(a) * ROUND)));
            }
        }
        return List.copyOf(out);
    }

    static void build(Site site, boolean before) {
        campfire(site, site.sculpt, before);
        monument(site, site.sculpt, before);
        beacon(site, site.sculpt, before);
    }

    private static void campfire(Site site, Sculpt s, boolean before) {
        Plot p = Homestead.plot("campfire");
        int x = p.x(), z = p.z(), g = p.y(), f = g + 1;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 4.6) s.set(x + dx, g, z + dz, Mix.patches(Blocks.COARSE_DIRT, 3, Blocks.PACKED_MUD, 2, Blocks.ROOTED_DIRT, 1));
                if (d < 1.9 && d > 0.9) s.set(x + dx, f, z + dz, slab(Blocks.COBBLESTONE_SLAB, false));
            }
        }
        s.set(x, g, z, Blocks.HAY_BLOCK);
        s.set(x, f, z, Blocks.CAMPFIRE);
        // A pot over the fire on three legs that meet.
        for (int d : new int[] {-2, 2}) s.box(x, f, z + d, x, f + 3, z + d, Blocks.SPRUCE_FENCE);
        s.box(x, f + 4, z - 2, x, f + 4, z + 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        s.set(x, f + 3, z, Blocks.CHAIN);
        s.set(x, f + 2, z, Blocks.CAULDRON);
        // Logs to sit on, one shorter than the others.
        BlockState along = Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), across = Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        s.box(x + 2, f, z - 4, x + 3, f, z - 4, along);
        s.box(x - 2, f, z - 4, x - 1, f, z - 4, along);
        s.box(x - 1, f, z + 4, x + 1, f, z + 4, along);
        s.box(x + 4, f, z - 1, x + 4, f, z + (before ? 0 : 1), across);
        // The tent of whoever is new, open to the fire.
        for (int k = 0; k < 3; k++) {
            for (int dx = -6; dx <= -4; dx++) {
                for (int side : new int[] {-1, 1}) s.set(x + dx, f + k, z + side * (2 - k), dx % 2 == 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
            }
        }
        s.set(x - 6, f, z, Blocks.WHITE_WOOL);
        s.set(x - 6, f + 1, z, Blocks.WHITE_WOOL);
        s.set(x - 5, f, z, Blocks.ORANGE_CARPET);
        s.set(x - 4, f + 1, z, Lodge.HANGING);
        s.set(x + 3, f, z + 4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(x + 3, f + 1, z + 4, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        Lodge.lawn(s, p, (px, pz) -> Math.hypot(px - x, pz - z) < 4.6);
        // Where whoever is here for the gossip sits.
        site.labels.put("fire_1", Site.mid(x, f, z - 4));
        site.labels.put("fire_2", Site.mid(x + 3, f, z + 3));
        site.labels.put("fire_3", Site.mid(x - 3, f, z + 3));
        site.camera("fire_out", x + 9, f + 5, z + 7, x - 1, f + 1, z).camera("fire_in", x + 4.5, f + 1.8, z + 1, x - 5, f + 1, z);
    }

    /** Half a ring of stone that opens to the yard: two rows of niches, and room for more when there are more worlds. */
    private static void monument(Site site, Sculpt s, boolean before) {
        int x = MONUMENT.x(), z = MONUMENT.z(), g = MONUMENT.y(), f = g + 1;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double d = Math.hypot(dx, dz), a = Math.atan2(dz, dx);
                if (d < 6.9) s.set(x + dx, g, z + dz, d > 3.4 && d < 4.4 ? Mix.of(Blocks.WAXED_CUT_COPPER) : Lodge.BRICK);
                boolean wall = d > 4.4 && d < 6.5 && Math.abs(a) < Math.PI / 2 * 1.24;
                if (!wall) continue;
                int top = f + 4 + (int) Math.round(1.6 * Math.cos(a * 0.8));
                s.box(x + dx, f, z + dz, x + dx, top, z + dz, Lodge.BRICK);
                s.set(x + dx, top + 1, z + dz, d > 5.6 ? Mix.of(slab(Blocks.STONE_BRICK_SLAB, false)) : Mix.of(slab(Blocks.WAXED_CUT_COPPER_SLAB, false)));
            }
        }
        // A branch that is in the game has an open niche with its color in front. The others are still shut.
        List<Wings.Wing> wings = Wings.all();
        for (int i = 0; i < SLOTS.size(); i++) {
            BlockPos slot = SLOTS.get(i);
            Vec3 in = new Vec3(x - slot.getX(), 0, z - slot.getZ()).normalize();
            int nx = (int) Math.round(slot.getX() + in.x), nz = (int) Math.round(slot.getZ() + in.z);
            s.clear(nx, slot.getY() - 1, nz, nx, slot.getY() + 1, nz);
            if (i >= wings.size()) {
                s.set(slot.getX(), slot.getY(), slot.getZ(), Blocks.CHISELED_STONE_BRICKS);
                continue;
            }
            s.set(slot.getX(), slot.getY(), slot.getZ(), Sculpt.AIR);
            s.set(slot.getX(), slot.getY() - 1, slot.getZ(), tile(wings.get(i).wool()));
            s.set(slot.getX(), slot.getY() + 1, slot.getZ(), Blocks.WAXED_COPPER_BLOCK);
        }
        // Behind the niches it stays closed.
        for (int dx = 0; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 5.6 && d < 6.5) for (int y = f; y <= f + 4; y++) if (s.v.isAir(x + dx, y, z + dz) && !SLOTS.contains(new BlockPos(x + dx, y, z + dz))) s.set(x + dx, y, z + dz, Lodge.BRICK);
        }
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.6, f, f), Mix.of(Blocks.SMOOTH_STONE));
        s.set(x, f + 1, z, before ? Blocks.CRACKED_STONE_BRICKS : Blocks.CHISELED_STONE_BRICKS);
        s.set(x, f + 2, z, Blocks.LANTERN);
        s.sign(x - 5, f, z + 3, Direction.WEST, "killclaude.hub.sign.monument", 4);
        Lodge.lawn(s, MONUMENT);
        site.camera("mono_front", x - 10, f + 4, z + 2, x + 2, f + 2, z).camera("mono_near", x - 2, f + 1.7, z, x + 5, f + 2, z + 1);
    }

    /** Glazed tile in the color of a wool. */
    private static Block tile(Block wool) {
        return BuiltInRegistries.BLOCK.get(BuiltInRegistries.BLOCK.getKey(wool).withPath(path -> path.replace("_wool", "_glazed_terracotta")));
    }

    /** A full pyramid, block by block. The beacon on it is a real one, so its light is seen from the whole island. */
    private static void beacon(Site site, Sculpt s, boolean before) {
        Plot p = Homestead.plot("beacon");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double d = Math.max(Math.abs(dx), Math.abs(dz));
                if (Math.hypot(dx, dz) < 8.3) s.set(x + dx, f - 1, z + dz, Lodge.BRICK);
                if (d <= 5) s.set(x + dx, f - 1, z + dz, Blocks.POLISHED_ANDESITE);
            }
        }
        for (int layer = 0; layer < 4; layer++) {
            int r = 4 - layer;
            // What he had: iron, and gold for the corners.
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) s.set(x + dx, f + layer, z + dz, Math.abs(dx) == r && Math.abs(dz) == r ? Blocks.GOLD_BLOCK : Blocks.IRON_BLOCK);
        }
        s.set(x + 4, f, z + 1, Blocks.DIAMOND_BLOCK);
        s.set(x + 3, f + 1, z - 2, Blocks.EMERALD_BLOCK);
        // The lowest layer with a hole in it still leaves three.
        if (before) s.set(x + 4, f, z - 3, Blocks.LIGHT_GRAY_CONCRETE);
        s.set(x, f + 4, z, Blocks.BEACON);
        s.set(x, f + 5, z, Blocks.ORANGE_STAINED_GLASS);
        for (int dx : new int[] {-6, 6}) for (int dz : new int[] {-5, 5}) {
            s.box(x + dx, f, z + dz, x + dx, f + 2, z + dz, Blocks.STONE_BRICK_WALL);
            s.set(x + dx, f + 3, z + dz, Blocks.LANTERN);
        }
        s.set(x + 6, f, z - 3, Blocks.CRAFTING_TABLE);
        s.set(x + 6, f, z - 2, facing(Blocks.CHEST, Direction.EAST));
        s.sign(x + 7, f, z + 3, Direction.EAST, "killclaude.hub." + (before ? "before" : "after") + ".sign.beacon", 4);
        Lodge.bench(s, x - 7, f, z, Direction.WEST);
        site.labels.put("stargazer", Site.mid(x + 6, f, z + 1));
        Lodge.lawn(s, p);
        site.camera("beacon_out", x + 17, f + 8, z + 13, x, f + 2, z).camera("beacon_far", 4, 124, 40, x - 5, f + 6, z);
    }
}
