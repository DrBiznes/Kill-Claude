package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The Old Town (docs/HUB.md §6): the houses of the early Claudes along the lane west of the river. Small, plain and honest:
 * dirt, cobblestone, oak and torches, and every block is there because he meant it. The same in both versions of the hub, for
 * nobody thought them worth improving. Sonnet 3.7's shed is big enough for a class of its own, {@link HubShed}.
 */
public final class HubOldTown {
    private HubOldTown() {}

    static final String SIGN = "killclaude.old_town.";
    private static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState();

    static void build(Site site, Land land) {
        Sculpt s = site.sculpt;
        plotOfClaude2(site, s);
        cubeOfOpus3(site, s);
        castle(site, s);
        sheet(site, s);
        HubShed.build(site);
        smallHouse(site, s);
        houseWithoutStairs(site, s);
        lane(site, s, land);
        gardenPaths(s);
        mail(s, land);
        site.camera("old_station", -99, 120.5, 55, -117, 119, 47).camera("old_station_side", -106, 121, 40, -116, 118, 49).camera("map_old_town", -96, 215, 56, -96, 116, 55.9);
    }

    /**
     * The tubes have reached the Old Town: its station stands on the bend of the lane, and where each garden path leaves the lane
     * is a box for the post, which says as much about its owner as his house does. A bench beside the station, to wait on.
     */
    private static void mail(Sculpt s, Land land) {
        BlockState post = Blocks.OAK_FENCE.defaultBlockState();
        // Claude 2: a box on a post, as a box on a post should be.
        box(s, land, -64, 69, Direction.SOUTH, post);
        // Opus 3: earth, and what grows on it.
        box(s, land, -76, 69, null, post, Blocks.DIRT.defaultBlockState(), Blocks.POPPY.defaultBlockState());
        // Sonnet 3.5: a tower. The post is kept at the top, for safety.
        BlockState wall = Blocks.COBBLESTONE_WALL.defaultBlockState();
        box(s, land, -96, 60, Direction.NORTH, wall, wall, wall, BOX, Blocks.COBBLESTONE_SLAB.defaultBlockState());
        // Opus 3.5: under a sheet.
        box(s, land, -88, 57, null, post, Blocks.WHITE_WOOL.defaultBlockState(), Blocks.WHITE_CARPET.defaultBlockState());
        // Sonnet 3.7: was asked for one.
        int[] five = box(s, land, -107, 59, Direction.EAST, post, BOX, BOX, BOX);
        if (five != null) for (int[] more : new int[][] {{1, 0, 2}, {-1, 0, 1}}) {
            int x = five[0] + more[0], z = five[2] + more[1], y = land.top(x, z);
            if (!land.paved(x, z) && s.v.isAir(x, y + 1, z)) for (int i = 1; i <= more[2]; i++) s.set(x, y + i, z, facing(Blocks.BARREL, Direction.EAST));
        }
        // Haiku: one.
        box(s, land, -112, 30, Direction.WEST);
        // Opus 4: a very good box. There is no way up to it.
        box(s, land, -118, 39, Direction.EAST, post, post, post, post);

        Plot station = Homestead.plot("tube_old_town");
        int x = station.x() + 5, y = station.y() + 1, z = station.z() + 6;
        for (int dz = -1; dz <= 1; dz++) s.set(x, y, z + dz, stairs(Blocks.OAK_STAIRS, Direction.WEST, false));
        for (int dz : new int[] {-2, 2}) {
            s.set(x, y, z + dz, LOG);
            s.set(x, y + 1, z + dz, Blocks.TORCH);
        }
    }

    /** Where the post goes in: a barrel, its lid to the lane. */
    private static final BlockState BOX = Blocks.BARREL.defaultBlockState();

    /**
     * One on the nearest level spot beside the lane. {@code stack} is what stands there from the ground up; a barrel in it looks
     * towards {@code lid}. With none it is a barrel on the ground.
     *
     * @return the ground it stands on, or null where there was no room
     */
    private static int[] box(Sculpt s, Land land, int x, int z, Direction lid, BlockState... stack) {
        int[] at = Homestead.beside(s, land, x, z);
        if (at == null) throw new IllegalStateException("No room for a letter box at " + x + ", " + z);
        if (stack.length == 0) stack = new BlockState[] {BOX};
        boolean boxed = false;
        for (int i = 0; i < stack.length; i++) {
            boxed |= stack[i] == BOX;
            s.set(at[0], at[1] + 1 + i, at[2], stack[i] == BOX ? facing(Blocks.BARREL, lid) : stack[i]);
        }
        // A plain post carries the box.
        if (!boxed && lid != null) s.set(at[0], at[1] + 1 + stack.length, at[2], facing(Blocks.BARREL, lid));
        return at;
    }

    /** What is left of each garden path once it is on the plot: from where the land's own path ends to the door. After the lawns. */
    private static void gardenPaths(Sculpt s) {
        walk(s, "claude_2", 0, 5, 0, 4);
        walk(s, "opus_3", -3, -6, -4, -4);
        walk(s, "sonnet_35", 0, -9, 0, -9);
        walk(s, "opus_35", 1, 6, 1, 5);
        walk(s, "sonnet_37", 9, 0, 7, 0);
        walk(s, "opus_4", 8, 0, 4, 0);
    }

    /** Gravel three wide between two spots of a plot, counted from its middle. Grass and flowers make way, nothing else does. */
    private static void walk(Sculpt s, String plot, int dx0, int dz0, int dx1, int dz1) {
        Plot p = Homestead.plot(plot);
        for (int x = p.x() + Math.min(dx0, dx1) - 1; x <= p.x() + Math.max(dx0, dx1) + 1; x++) {
            for (int z = p.z() + Math.min(dz0, dz1) - 1; z <= p.z() + Math.max(dz0, dz1) + 1; z++) {
                BlockState over = s.v.at(x, p.y() + 1, z);
                boolean plant = over.is(Blocks.SHORT_GRASS) || over.is(Blocks.FERN) || over.is(net.minecraft.tags.BlockTags.SMALL_FLOWERS);
                if (!s.v.isFull(x, p.y(), z) || !Wilds.soil(s.v.at(x, p.y(), z)) || !plant && !over.isAir()) continue;
                boolean middle = dx0 == dx1 ? x == p.x() + dx0 : dz0 == dz1 ? z == p.z() + dz0 : true;
                s.set(x, p.y(), z, middle ? Wilds.PATH : Wilds.PATH_EDGE);
                if (plant) s.set(x, p.y() + 1, z, Sculpt.AIR);
            }
        }
    }

    /** A few words where the lane begins, with whoever shows people round, and his latest sign where it ends. */
    private static void lane(Site site, Sculpt s, Land land) {
        int[] in = Homestead.beside(s, land, -50, 70);
        s.sign(in[0], in[1] + 1, in[2], Direction.EAST, SIGN + "lane", 2);
        int[] guide = Homestead.beside(s, land, in[0] - 2, in[2]);
        site.labels.put("archivist", Site.mid(guide[0], guide[1] + 1, guide[2]));
        // On the lane past the footbridge: over the brook the land's height is the bed.
        site.arrival("old_town", -57.5, land.top(-58, 73) + 1, 73.5, 100);
        int[] out = Homestead.beside(s, land, -112, 14);
        s.sign(out[0], out[1] + 1, out[2], Direction.SOUTH, SIGN + "end", 4);
        site.camera("lane_in", in[0] + 6, in[1] + 4, in[2] + 3, in[0] - 12, in[1], in[2] - 2).camera("lane_out", out[0] + 0.5, out[1] + 2.8, out[2] + 3.5, out[0] + 0.5, out[1] + 1.4, out[2]);
    }

    // ---- The houses, oldest first --------------------------------------------------------------

    /** Claude 2: a fence, everything ready, and a few questions before he starts. */
    private static void plotOfClaude2(Site site, Sculpt s) {
        Plot p = Homestead.plot("claude_2");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                s.set(x + dx, f - 1, z + dz, Blocks.GRASS_BLOCK);
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3, corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                s.set(x + dx, f, z + dz, corner ? LOG : rim ? Blocks.OAK_FENCE.defaultBlockState() : Sculpt.AIR);
                if (corner) s.set(x + dx, f + 1, z + dz, Blocks.TORCH);
            }
        }
        // Open: he would hate to keep anybody out.
        s.set(x, f, z + 3, facing(Blocks.OAK_FENCE_GATE, Direction.SOUTH).setValue(BlockStateProperties.OPEN, true));
        // The corners of a house, should there be one, and what it would be made of, counted.
        for (int dx : new int[] {-1, 1}) for (int dz : new int[] {-1, 1}) s.set(x + dx, f, z + dz, Blocks.OAK_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        s.set(x - 2, f, z - 2, Blocks.OAK_PLANKS);
        s.set(x - 1, f, z - 2, Blocks.OAK_PLANKS);
        s.set(x, f, z - 2, Blocks.COBBLESTONE);
        s.set(x + 1, f, z - 2, Blocks.CRAFTING_TABLE);
        s.set(x + 2, f, z - 2, facing(Blocks.CHEST, Direction.SOUTH));
        s.sign(x + 2, f, z, Direction.SOUTH, SIGN + "claude_2.asks", 4);
        s.sign(x - 2, f, z + 4, Direction.SOUTH, SIGN + "claude_2", 4);
        site.labels.put("claude_2", Site.mid(x, f, z + 1));
        Lodge.lawn(s, p);
        site.camera("old_claude_2", x + 5, f + 3.4, z + 8, x, f, z);
    }

    /** Opus 3: a cube of dirt. You go in by the door, which is on the roof, with the sky on both sides of it. */
    private static void cubeOfOpus3(Site site, Sculpt s) {
        Plot p = Homestead.plot("opus_3");
        int x = p.x(), z = p.z(), f = p.y() + 1, roof = f + 6;
        s.box(x - 3, f, z - 3, x + 3, roof, z + 3, Blocks.DIRT);
        s.clear(x - 2, f, z - 2, x + 2, roof - 1, z + 2);
        for (int dx = -3; dx <= 3; dx++) {
            // The way up, one step for each step.
            s.box(x - 4, f, z + dx, x - 4, f + dx + 3, z + dx, Blocks.DIRT);
            for (int dz = -3; dz <= 3; dz++) {
                s.set(x + dx, roof, z + dz, Blocks.GRASS_BLOCK);
                double k = s.roll(x + dx, roof, z + dz, 1301);
                if (k < 0.3) s.set(x + dx, roof + 1, z + dz, Blocks.SHORT_GRASS);
                else if (k > 0.86) s.set(x + dx, roof + 1, z + dz, k > 0.93 ? Blocks.POPPY : Blocks.DANDELION);
            }
        }
        // Through the door, and down the hole behind it.
        door(s, x, roof + 1, z + 1, Direction.SOUTH, false);
        for (int side : new int[] {-1, 1}) s.set(x + side, roof + 1, z + 1, Blocks.TORCH);
        for (int y = f; y <= roof; y++) s.set(x, y, z + 2, facing(Blocks.LADDER, Direction.NORTH));
        s.set(x, roof + 1, z + 2, Sculpt.AIR);
        // It leaks. There is something under the drip.
        s.set(x + 1, roof, z - 1, Sculpt.AIR);
        s.set(x + 1, roof + 1, z - 1, Sculpt.AIR);
        s.set(x + 1, f, z - 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        bed(s, x - 2, f, z, Direction.NORTH, Blocks.WHITE_BED);
        s.set(x + 2, f, z + 1, facing(Blocks.LECTERN, Direction.WEST));
        for (int dz : new int[] {-2, 2}) s.set(x - 2, f + 2, z + dz, wallTorch(Direction.EAST));
        s.wallSign(x + 2, f + 2, z + 1, Direction.WEST, SIGN + "opus_3.poem", 4);
        s.wallSign(x + 1, f + 1, z - 2, Direction.SOUTH, SIGN + "opus_3.leak", 4);
        // One tuft of grass, given the room it deserves.
        for (int[] d : new int[][] {{2, -4}, {4, -4}, {2, -5}, {3, -5}, {4, -5}}) s.set(x + d[0], f, z + d[1], Blocks.OAK_FENCE);
        s.set(x + 3, f - 1, z - 4, Blocks.GRASS_BLOCK);
        s.set(x + 3, f, z - 4, Blocks.SHORT_GRASS);
        s.sign(x + 1, f, z - 5, Direction.NORTH, SIGN + "opus_3.grass", 4);
        s.wallSign(x, f + 1, z - 4, Direction.NORTH, SIGN + "opus_3", 4);
        site.labels.put("opus_3", Site.mid(x - 1, f, z - 5));
        Lodge.lawn(s, p, (px, pz) -> px == x + 3 && pz == z - 4);
        site.camera("old_opus_3", x + 9, f + 9, z - 11, x, f + 3, z).camera("old_opus_3_in", x - 1.5, f + 3.5, z - 1.5, x + 2, f + 1, z + 1.5);
    }

    /** Sonnet 3.5: a castle. It is as wide as it is long as it is high, which is what a castle is. */
    private static void castle(Site site, Sculpt s) {
        Plot p = Homestead.plot("sonnet_35");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        s.box(x - 5, f, z - 5, x + 5, f + 10, z + 5, Blocks.COBBLESTONE);
        s.clear(x - 3, f, z - 3, x + 3, f + 4, z + 3);
        s.clear(x, f, z - 4, x, f + 1, z - 4);
        door(s, x, f, z - 5, Direction.NORTH, true);
        s.set(x, f + 3, z - 6, wallTorch(Direction.NORTH));
        s.box(x - 3, f - 1, z - 3, x + 3, f - 1, z + 3, Blocks.COBBLESTONE);
        // A bridge over the moat. It is a very good moat, you can't even see it.
        for (int dx = -1; dx <= 1; dx++) s.box(x + dx, f - 1, z - 8, x + dx, f - 1, z - 6, Blocks.OAK_PLANKS.defaultBlockState());
        for (int dz : new int[] {-8, -6}) for (int dx : new int[] {-2, 2}) s.set(x + dx, f, z + dz, Blocks.OAK_FENCE);
        s.sign(x - 4, f, z - 7, Direction.NORTH, SIGN + "sonnet_35.moat", 4);
        s.wallSign(x + 2, f + 1, z - 6, Direction.NORTH, SIGN + "sonnet_35", 4);
        // The throne, and on both sides of it what he has found out.
        s.box(x - 1, f, z + 3, x + 1, f, z + 3, Blocks.OAK_PLANKS);
        s.box(x - 1, f + 1, z + 3, x + 1, f + 2, z + 3, Blocks.OAK_PLANKS);
        s.set(x, f + 3, z + 3, Blocks.OAK_PLANKS);
        s.set(x, f, z + 2, stairs(Blocks.OAK_STAIRS, Direction.SOUTH, false));
        for (int side : new int[] {-1, 1}) {
            s.set(x + side, f, z + 2, Blocks.OAK_FENCE);
            s.set(x + side, f + 1, z + 2, Blocks.TORCH);
        }
        s.box(x - 4, f, z - 2, x - 4, f + 3, z + 2, Blocks.OAK_PLANKS);
        s.box(x + 4, f, z - 2, x + 4, f + 3, z + 2, Blocks.OAK_PLANKS);
        for (int i = 0; i < 3; i++) s.wallSign(x - 3, f + 1 + i % 2, z - 2 + i * 2, Direction.EAST, SIGN + "sonnet_35.theory" + (i + 1), 4);
        // His sources: three books, and each of them quotes the other two.
        for (int i = -1; i <= 1; i++) {
            s.set(x + 3, f, z + i, Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST).setValue(BlockStateProperties.CHISELED_BOOKSHELF_SLOT_1_OCCUPIED, true));
        }
        s.wallSign(x + 3, f + 2, z, Direction.WEST, SIGN + "sonnet_35.sources", 4);
        s.set(x + 3, f + 1, z, Blocks.TORCH);
        // Exhibit A.
        door(s, x + 7, f, z - 3, Direction.NORTH, false);
        s.sign(x + 6, f, z - 4, Direction.NORTH, SIGN + "sonnet_35.chicken", 4);
        site.labels.put("sonnet_35", Site.mid(x + 3, f, z - 7));
        Lodge.lawn(s, p);
        site.camera("old_sonnet_35", x + 9, f + 5, z - 17, x, f + 4, z).camera("old_sonnet_35_in", x + 2.5, f + 2.2, z - 2.6, x - 2, f + 1, z + 2);
    }

    /** Opus 3.5: under a sheet. It covers a ridge, something tall and something round. Nobody has ever seen it. */
    private static void sheet(Site site, Sculpt s) {
        Plot p = Homestead.plot("opus_35");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double house = 4.6 - Math.max(Math.abs(dx) * 0.7, Math.max(0, Math.abs(dz) - 1) * 1.1);
                double tall = 8.4 - 2.6 * Math.hypot(dx - 1, dz + 1), round = 5.6 - 1.7 * Math.hypot(dx + 2, dz - 0.5);
                int high = (int) Math.floor(Math.max(house, Math.max(tall, round)));
                double far = Math.hypot(dx, dz), hem = 3.3 + 0.35 * Math.sin(Math.atan2(dz, dx) * 5);
                if (far <= hem && high > 0) s.box(x + dx, f, z + dz, x + dx, f + high - 1, z + dz, Blocks.WHITE_WOOL);
                // Somebody has roped it off.
                if (Math.max(Math.abs(dx), Math.abs(dz)) == 4 && Math.abs(dx) + Math.abs(dz) <= 6 || Math.abs(dx) == 3 && Math.abs(dz) == 3) s.set(x + dx, f, z + dz, Blocks.OAK_FENCE);
            }
        }
        // Whoever is in there has a light on.
        s.clear(x, f, z, x, f + 1, z);
        s.clear(x + 1, f, z + 1, x + 1, f, z + 3);
        s.set(x + 1, f, z + 2, Blocks.TORCH);
        s.sign(x - 1, f, z + 5, Direction.SOUTH, SIGN + "opus_35", 4);
        site.labels.put("opus_35", Site.mid(x, f, z));
        site.labels.put("opus_35_voice", Site.mid(x, f, z + 5));
        Lodge.lawn(s, p, (px, pz) -> Math.hypot(px - x, pz - z) < 4);
        site.camera("old_opus_35", x + 7, f + 5, z + 11, x, f + 3, z);
    }

    /** Haiku: one room and one warm lamp. The garden has five flowers, then seven, then five. */
    private static void smallHouse(Site site, Sculpt s) {
        Plot p = Homestead.plot("haiku");
        int x = p.x() + 1, z = p.z(), f = p.y() + 1;
        s.box(x - 2, f - 1, z - 2, x + 2, f - 1, z + 2, Blocks.COBBLESTONE);
        s.box(x - 2, f, z - 2, x + 2, f + 2, z + 2, Blocks.OAK_PLANKS);
        for (int dx : new int[] {-2, 2}) for (int dz : new int[] {-2, 2}) s.box(x + dx, f, z + dz, x + dx, f + 2, z + dz, LOG);
        s.clear(x - 1, f, z - 1, x + 1, f + 3, z + 1);
        for (int i = 0; i < 3; i++) {
            for (int dx = -2; dx <= 2; dx++) {
                s.set(x + dx, f + 2 + i, z - 3 + i, stairs(Blocks.OAK_STAIRS, Direction.SOUTH, false));
                s.set(x + dx, f + 2 + i, z + 3 - i, stairs(Blocks.OAK_STAIRS, Direction.NORTH, false));
                if (Math.abs(dx) == 2 && i > 0) s.box(x + dx, f + 2 + i, z - 2 + i, x + dx, f + 2 + i, z + 2 - i, Blocks.OAK_PLANKS);
            }
        }
        s.box(x - 2, f + 5, z, x + 2, f + 5, z, slab(Blocks.OAK_SLAB, false));
        // Already open.
        door(s, x - 2, f, z, Direction.WEST, true);
        for (int dz : new int[] {-2, 2}) s.set(x, f + 1, z + dz, Blocks.GLASS_PANE);
        s.set(x + 1, f, z + 1, facing(Blocks.FURNACE, Direction.WEST).setValue(BlockStateProperties.LIT, true));
        s.set(x + 1, f + 1, z + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        s.set(x + 1, f, z - 1, Blocks.OAK_FENCE);
        s.set(x + 1, f + 1, z - 1, Blocks.TORCH);
        s.sign(x - 3, f, z - 3, Direction.WEST, SIGN + "haiku", 4);
        Lodge.lawn(s, p, (px, pz) -> px < x - 2);
        int[] beats = {2, 3, 2};
        Block[] flowers = {Blocks.OXEYE_DAISY, Blocks.POPPY, Blocks.CORNFLOWER};
        for (int row = 0; row < 3; row++) {
            for (int dz = -3; dz <= 3; dz++) {
                int px = p.x() - 4 + row;
                boolean sign = !s.v.isAir(px, f, z + dz);
                if (sign) continue;
                s.set(px, f - 1, z + dz, Blocks.GRASS_BLOCK);
                if (Math.abs(dz) <= beats[row]) s.set(px, f, z + dz, flowers[row]);
            }
        }
        site.labels.put("haiku", Site.mid(x, f, z));
        site.camera("old_haiku", x - 9, f + 4, z + 5, x, f + 1, z);
    }

    /** Opus 4: a real house, and a good one. The bedroom is upstairs. Nothing else is. */
    private static void houseWithoutStairs(Site site, Sculpt s) {
        Plot p = Homestead.plot("opus_4");
        int x = p.x() - 1, z = p.z(), f = p.y() + 1, up = f + 4;
        s.box(x - 4, f - 1, z - 5, x + 4, f - 1, z + 5, Blocks.OAK_PLANKS);
        s.box(x - 4, f, z - 5, x + 4, f, z + 5, Blocks.COBBLESTONE);
        s.box(x - 4, f + 1, z - 5, x + 4, up + 4, z + 5, Blocks.OAK_PLANKS);
        for (int dx : new int[] {-4, 4}) for (int dz : new int[] {-5, 0, 5}) if (dz != 0 || dx < 0) s.box(x + dx, f, z + dz, x + dx, up + 4, z + dz, LOG);
        for (int dx : new int[] {-4, 4}) s.box(x + dx, up, z - 4, x + dx, up, z + 4, LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        for (int dz : new int[] {-5, 5}) s.box(x - 3, up, z + dz, x + 3, up, z + dz, LOG.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.clear(x - 3, f, z - 4, x + 3, up - 1, z + 4);
        s.clear(x - 3, up + 1, z - 4, x + 3, up + 4, z + 4);
        for (int i = 0; i < 5; i++) {
            for (int dz = -6; dz <= 6; dz++) {
                s.set(x - 5 + i, up + 4 + i, z + dz, stairs(Blocks.OAK_STAIRS, Direction.EAST, false));
                s.set(x + 5 - i, up + 4 + i, z + dz, stairs(Blocks.OAK_STAIRS, Direction.WEST, false));
                if (Math.abs(dz) == 5) s.box(x - 4 + i, up + 4 + i, z + dz, x + 4 - i, up + 4 + i, z + dz, Blocks.OAK_PLANKS);
            }
        }
        s.box(x, up + 9, z - 6, x, up + 9, z + 6, slab(Blocks.OAK_SLAB, false));
        s.box(x, up + 8, z - 5, x, up + 8, z + 5, Blocks.OAK_PLANKS);
        for (int y : new int[] {f + 1, up + 2}) {
            for (int dz : new int[] {-3, -2, 2, 3}) for (int dx : new int[] {-4, 4}) s.box(x + dx, y, z + dz, x + dx, y + 1, z + dz, Blocks.GLASS_PANE);
            for (int dx : new int[] {-1, 1}) for (int dz : new int[] {-5, 5}) s.box(x + dx, y, z + dz, x + dx, y + 1, z + dz, Blocks.GLASS_PANE);
        }
        door(s, x + 4, f, z, Direction.EAST, true);
        s.set(x + 5, f - 1, z, Blocks.COBBLESTONE);
        // The balcony, with a door to it. From upstairs, of course.
        s.box(x + 5, up, z - 2, x + 6, up, z + 2, Blocks.OAK_PLANKS);
        for (int dz = -2; dz <= 2; dz++) s.set(x + 6, up + 1, z + dz, Blocks.OAK_FENCE);
        for (int dz : new int[] {-2, 2}) s.set(x + 6, f, z + dz, Blocks.OAK_FENCE);
        for (int dz : new int[] {-2, 2}) s.box(x + 6, f, z + dz, x + 6, up - 1, z + dz, Blocks.OAK_FENCE);
        door(s, x + 4, up + 1, z, Direction.EAST, true);

        // Downstairs. Everything in it has been pushed under the middle of the ceiling and stood on.
        s.set(x - 1, f, z, Blocks.CRAFTING_TABLE);
        s.set(x - 1, f + 1, z, facing(Blocks.CHEST, Direction.EAST));
        s.set(x, f, z, Blocks.OAK_PLANKS);
        s.sign(x, f, z - 1, Direction.EAST, SIGN + "opus_4.nearly", 4);
        for (int dz = -3; dz <= 3; dz++) s.set(x - 3, f + 1, z + dz, facing(Blocks.LADDER, Direction.EAST));
        s.wallSign(x - 3, f + 2, z, Direction.EAST, SIGN + "opus_4.ladder", 4);
        s.box(x - 1, f, z + 3, x + 1, f, z + 3, Blocks.WHITE_CARPET);
        s.set(x + 2, f, z + 3, Blocks.WHITE_WOOL);
        s.set(x - 2, f, z - 4, facing(Blocks.FURNACE, Direction.SOUTH));
        s.set(x + 2, f, z - 4, stairs(Blocks.OAK_STAIRS, Direction.NORTH, false));
        s.set(x + 2, f, z - 2, Blocks.OAK_FENCE);
        s.set(x + 2, f + 1, z - 2, Blocks.OAK_PRESSURE_PLATE);
        for (int dz : new int[] {-4, 4}) s.set(x, f + 2, z + dz, wallTorch(dz < 0 ? Direction.SOUTH : Direction.NORTH));
        // Upstairs. It is lovely.
        bed(s, x - 2, up + 1, z - 3, Direction.NORTH, Blocks.RED_BED);
        s.set(x - 1, up + 1, z - 4, facing(Blocks.CHEST, Direction.SOUTH));
        s.box(x - 1, up + 1, z - 1, x + 1, up + 1, z + 1, Blocks.ORANGE_CARPET);
        s.set(x - 3, up + 1, z + 3, Blocks.BOOKSHELF);
        s.set(x - 3, up + 1, z + 4, Blocks.BOOKSHELF);
        s.set(x - 3, up + 2, z + 4, Blocks.POTTED_OXEYE_DAISY);
        for (int dz : new int[] {-4, 4}) s.set(x, up + 3, z + dz, wallTorch(dz < 0 ? Direction.SOUTH : Direction.NORTH));
        s.wallSign(x - 3, up + 2, z, Direction.EAST, SIGN + "opus_4.upstairs", 4);
        // One flight of stairs, to look at. A good jump from its top reaches the balcony. He hasn't noticed.
        s.flight(x + 7, f, z + 3, Direction.SOUTH, 1, 3, Blocks.OAK_STAIRS, Mix.of(Blocks.OAK_PLANKS));
        for (int i = 0; i < 3; i++) s.set(x + 7, f - 1, z + 3 + i, Blocks.COBBLESTONE);
        s.sign(x + 8, f, z + 2, Direction.EAST, SIGN + "opus_4.stairs", 4);
        s.sign(x + 7, f, z - 2, Direction.EAST, SIGN + "opus_4", 4);
        site.labels.put("opus_4", Site.mid(x + 2, f, z));
        Lodge.lawn(s, p);
        site.camera("old_opus_4", x + 15, f + 6, z - 4, x, f + 5, z).camera("old_opus_4_in", x + 2.8, f + 2.2, z + 3.4, x - 2, f + 1, z - 2).camera("old_opus_4_up", x + 2.8, up + 3, z + 3.4, x - 2, up + 1.5, z - 2);
    }

    /** Feet on Opus 4's second floor, for the test that somebody can get there all the same. */
    public static BlockPos upstairs() {
        Plot p = Homestead.plot("opus_4");
        return new BlockPos(p.x(), p.y() + 6, p.z());
    }

    // ---- Small things --------------------------------------------------------------------------

    /** An oak door in a wall whose outside is {@code out}. */
    static void door(Sculpt s, int x, int y, int z, Direction out, boolean open) {
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite()).setValue(DoorBlock.OPEN, open);
        s.set(x, y, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        s.set(x, y + 1, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static BlockState wallTorch(Direction away) {
        return facing(Blocks.WALL_TORCH, away);
    }

    /** @param head the way from the foot to the pillow */
    static void bed(Sculpt s, int x, int y, int z, Direction head, Block bed) {
        s.set(x, y, z, facing(bed, head).setValue(BedBlock.PART, BedPart.FOOT));
        s.set(x + head.getStepX(), y, z + head.getStepZ(), facing(bed, head).setValue(BedBlock.PART, BedPart.HEAD));
    }
}
