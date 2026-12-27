package com.killclaude.rooms.content.onboarding;

import com.killclaude.director.LootRolls;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Canteen;
import com.killclaude.rooms.style.Cottage;
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Halls;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The small places of The Terraces that belong to no branch (docs/layers/onboarding/SITES.md): where you arrive, the arch over
 * the road, the clearings round the shrines, the shop, and the two chairlifts. The shrines and chests are placed by
 * their own code; this builds what stands round them.
 */
final class Grounds {
    private Grounds() {}

    /** Where the shop's three goods float: the empty block over each display. */
    static final List<BlockPos> SHOP_DISPLAYS = List.of(new BlockPos(56, 58, 8), new BlockPos(56, 58, 12), new BlockPos(56, 58, 16));

    /** Everything on the map that belongs to no branch: these, the {@link HostTower} and the {@link Traces}. Before the chests and shrines. */
    static void build(Site site, Sculpt s) {
        HostTower.build(site, s);
        Plot in = Terraces.plot("entry"), free = Terraces.plot("big_chest");
        StartingPedestals.place(site, s, in.x() - 7, in.y() + 1, in.z() + 1, 7);
        entry(s);
        arch(s);
        practice(s);
        mountain(s);
        reroll(site, s);
        shop(site, s);
        Plot food = Terraces.plot("canteen");
        Canteen.build(site, s, food.x(), food.y() + 1, food.z(), food.faces(), Canteen.GARDEN);
        // Down to the road, so that nothing grows where the queue stands.
        s.clear(food.x() - 3, food.y() + 1, food.z() + 3, food.x() + 3, food.y() + 2, food.z() + 5);
        s.box(food.x() - 3, food.y(), food.z() + 3, food.x() + 3, food.y(), food.z() + 5, Cottage.PAVING);
        Cottage.lawn(s, food.x(), food.z(), food.radius(), food.y(), Blocks.OXEYE_DAISY);
        keeperWalk(s);
        Finds.big(site, s, free.x(), free.z(), free.y() + 1, free.faces(), Finds.GARDEN);
        Cottage.lawn(s, free.x(), free.z(), free.radius(), free.y(), Blocks.CORNFLOWER);
        lift(site, s, "gust_west", -62, -84, Direction.EAST);
        lift(site, s, "gust_east", 56, -90, Direction.WEST);
        Traces.build(site, s);
        site.camera("landing", 10, 46, 111, 10, 40, 135).camera("welcom", 2, 49, 101, -0.5, 52, 84).camera("shop", 41, 60, 16, 57, 59.5, 12).camera("canteen", -7, 48.7, 76, -9, 48.4, 69).camera("canteen_far", 2, 48.7, 90, -8, 48, 69).camera("ring", 17, 53, 102, 32, 47, 88);
    }

    // ---- The way in ----------------------------------------------------------------------------

    private static void entry(Sculpt s) {
        Plot p = Terraces.plot("entry");
        int x = p.x(), z = p.z(), g = p.y(), f = g + 1;
        double cx = x + 0.5, cz = z + 0.5;
        s.fill(Sdf.cylinder(cx, cz, 10.6, g, g), Cottage.PAVING);
        Cottage.ring(s, cx, cz, 9.6, 10.7, g, Mix.of(Blocks.CUT_SANDSTONE));
        Cottage.ring(s, cx, cz, 3.6, 4.5, g, Mix.of(Blocks.MUD_BRICKS));
        s.box(x - 3, g, z - 12, x + 3, g, z - 9, Garden.PATH);
        // The plain pedestals become part of the place.
        for (int px : new int[] {x - 7, x, x + 7}) for (int pz = z - 5; pz <= z + 6; pz++) {
            BlockState there = s.v.at(px, f, pz);
            if (there.is(Blocks.CHISELED_QUARTZ_BLOCK) || there.is(Blocks.GRAY_CONCRETE)) s.set(px, f, pz, Blocks.CHISELED_SANDSTONE);
        }
        // A low hedge behind them, and a rail where the ground ends in clouds.
        s.ringRail(cx, cz, 10.6, f, Cottage.leaves(Blocks.AZALEA_LEAVES), a -> Math.sin(a) < -0.45 || Math.sin(a) > 0.62);
        s.ringRail(cx, cz, 10.6, f, Blocks.BIRCH_FENCE.defaultBlockState(), a -> Math.sin(a) < 0.62);
        // The round gate you came through. It shows only sky.
        for (int side = -1; side <= 1; side += 2) Cottage.pillar(s, x + side * 5, f, z + 8, 4);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -4; dy <= 5; dy++) {
                double d = Math.hypot(dx, dy);
                int y = f + 3 + dy;
                if (d < 3.4 || d > 5 || y < g) continue;
                for (int dz = 0; dz <= 1; dz++) s.set(x + dx, y, z + 8 + dz, d < 4.2 ? Cottage.TRIM : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }
        for (int dx = -5; dx <= 5; dx++) s.set(x + dx, f + 8, z + 8, Math.abs(dx) < 3 ? Blocks.TERRACOTTA.defaultBlockState() : Math.abs(dx) == 3 ? Sculpt.slab(Blocks.BRICK_SLAB, false) : s.v.at(x + dx, f + 8, z + 8));
        Cottage.hang(s, x, f + 5, z + 8, 0);
        for (int side = -1; side <= 1; side += 2) {
            s.set(x + side * 9, f, z + 4, Blocks.CUT_SANDSTONE);
            s.set(x + side * 9, f + 1, z + 4, Blocks.LANTERN);
        }

        // The request: what this whole world is the answer to.
        int bx = x - 7, bz = z - 10;
        for (int side = -2; side <= 2; side += 4) s.box(bx + side, f, bz, bx + side, f + 3, bz, Blocks.STRIPPED_BIRCH_LOG);
        s.box(bx - 1, f + 1, bz, bx + 1, f + 3, bz, Blocks.BIRCH_PLANKS);
        for (int dx = -3; dx <= 3; dx++) {
            s.set(bx + dx, f + 4, bz, Blocks.TERRACOTTA);
            for (int dz = -1; dz <= 1; dz += 2) s.set(bx + dx, f + 4, bz + dz, Sculpt.stairs(Blocks.BRICK_STAIRS, dz < 0 ? Direction.SOUTH : Direction.NORTH, false));
        }
        s.wallSign(bx, f + 2, bz + 1, Direction.SOUTH, "killclaude.sign.request", 4);
        for (int side = -1; side <= 1; side += 2) Cottage.hang(s, bx + side * 3, f + 3, bz, 0);

        // Two tidy beds. One was in somebody's way.
        Cottage.bed(s, x - 8, g, z - 7, x - 4, z - 4, Blocks.WHITE_TULIP);
        Cottage.bed(s, x + 4, g, z - 7, x + 9, z - 4, Blocks.PINK_TULIP);
        Cottage.slab(s, x + 6, f, z - 8, x + 9, f, z - 3);
        s.set(x + 9, f + 1, z - 8, Blocks.SEA_LANTERN);
        s.set(x + 6, f, z - 3, Blocks.PINK_TULIP);
        s.set(x + 6, g, z - 3, Blocks.MOSS_BLOCK);
        s.set(x + 6, f, z - 8, Blocks.SMOOTH_STONE_SLAB);
        s.sign(x + 7, f + 1, z - 5, Direction.SOUTH, "killclaude.sign.order.flowers", 4);
        Cottage.lawn(s, x, z, p.radius(), g, Blocks.LILY_OF_THE_VALLEY);
    }

    /** WELCOM. The last letter is in the bushes. */
    private static void arch(Sculpt s) {
        Plot p = Terraces.plot("welcome_arch");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        for (int side = -1; side <= 1; side += 2) {
            s.box(x + side * 5, f, z - 1, x + side * 6, f, z + 1, Blocks.CUT_SANDSTONE);
            s.box(x + side * 5, f + 1, z, x + side * 6, f + 3, z, Blocks.SMOOTH_SANDSTONE);
            // Round shoulders under the beam.
            s.set(x + side * 4, f + 3, z, Sculpt.stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, true));
            Cottage.hang(s, x + side * 3, f + 3, z, 0);
            s.set(x + side * 4, f, z + 1, Cottage.leaves(Blocks.FLOWERING_AZALEA_LEAVES));
        }
        // Low on purpose: over it you have to see the tower's face.
        s.box(x - 7, f + 4, z, x + 7, f + 6, z, Blocks.SMOOTH_SANDSTONE);
        for (int side = -1; side <= 1; side += 2) s.box(x + side * 7, f + 4, z, x + side * 7, f + 6, z, Cottage.TRIM);
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -1; dz <= 1; dz++) s.set(x + dx, f + 7, z + dz, dz == 0 ? Blocks.TERRACOTTA.defaultBlockState() : Sculpt.stairs(Blocks.BRICK_STAIRS, dz < 0 ? Direction.SOUTH : Direction.NORTH, false));
        }
        String word = "WELCOM";
        for (int i = 0; i < word.length(); i++) banner(s, new BlockPos(x - 6 + i * 2, f + 6, z + 1), Blocks.WHITE_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, Direction.SOUTH), word.charAt(i));
        banner(s, new BlockPos(x + 9, f, z + 3), Blocks.WHITE_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, 1), 'E');
        // The beam is timber below, and the opening is round.
        for (int dx = -7; dx <= 7; dx++) if (Math.abs(dx) > 2) s.set(x + dx, f + 4, z, Cottage.TRIM);
        for (int dx = -1; dx <= 1; dx++) s.set(x + dx, f + 4, z, Sculpt.AIR);
        for (int side = -1; side <= 1; side += 2) {
            Direction out = side > 0 ? Direction.EAST : Direction.WEST;
            s.set(x + side * 2, f + 4, z, Sculpt.stairs(Blocks.BIRCH_STAIRS, out, true));
            // Feet and heads like every pillar here, and something growing up the good side.
            for (int dz = -1; dz <= 1; dz += 2) for (int dx = 5; dx <= 6; dx++) if (side < 0 || dz < 0) s.set(x + side * dx, f + 3, z + dz, Sculpt.stairs(Blocks.BIRCH_STAIRS, dz > 0 ? Direction.NORTH : Direction.SOUTH, true));
            for (int dz = -1; dz <= 1; dz += 2) s.set(x + side * 7, f, z + dz, Cottage.leaves(dz > 0 ? Blocks.AZALEA_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES));
        }
        for (int h = 0; h < 6; h++) s.set(x - 8, f + h, z, Cottage.leaves(h % 3 == 1 ? Blocks.AZALEA_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES));
        for (int dx = -8; dx <= -3; dx++) if (s.roll(x + dx, f, z, 961) < 0.7) s.set(x + dx, f + 8, z, Cottage.leaves(dx % 2 == 0 ? Blocks.AZALEA_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES));
        // Where it hung.
        s.box(x + 6, f + 4, z + 1, x + 6, f + 6, z + 1, Blocks.LIGHT_GRAY_CONCRETE);
        s.set(x + 7, f + 6, z + 1, Blocks.SEA_LANTERN);
        Cottage.scaffold(s, x + 7, f, z + 1, x + 7, f + 5, z + 1);
        Cottage.workOrder(s, x + 5, f + 2, z + 1, Direction.SOUTH, "arch");
        Cottage.lawn(s, x, z, p.radius(), p.y(), Blocks.OXEYE_DAISY);
    }

    /** A letter, sewn on a banner. */
    private static void banner(Sculpt s, BlockPos at, BlockState state, char letter) {
        String[] parts = switch (letter) {
            case 'W' -> new String[] {"triangle_bottom:brown", "triangles_bottom:white", "stripe_left:brown", "stripe_right:brown"};
            case 'M' -> new String[] {"triangle_top:brown", "triangles_top:white", "stripe_left:brown", "stripe_right:brown"};
            case 'E' -> new String[] {"stripe_left:brown", "stripe_top:brown", "stripe_middle:brown", "stripe_bottom:brown"};
            case 'L' -> new String[] {"stripe_left:brown", "stripe_bottom:brown"};
            case 'C' -> new String[] {"stripe_left:brown", "stripe_top:brown", "stripe_bottom:brown"};
            case 'O' -> new String[] {"stripe_left:brown", "stripe_right:brown", "stripe_top:brown", "stripe_bottom:brown"};
            default -> throw new IllegalArgumentException("No banner for " + letter);
        };
        ListTag patterns = new ListTag();
        for (String part : parts) patterns.add(pattern(part));
        patterns.add(pattern("border:white"));
        CompoundTag tag = new CompoundTag();
        tag.put("patterns", patterns);
        s.set(at.getX(), at.getY(), at.getZ(), state);
        s.v.blockEntity(at.getX(), at.getY(), at.getZ(), tag);
    }

    private static CompoundTag pattern(String part) {
        String[] split = part.split(":");
        CompoundTag tag = new CompoundTag();
        tag.putString("pattern", "minecraft:" + split[0]);
        tag.putString("color", split[1]);
        return tag;
    }

    // ---- Clearings -----------------------------------------------------------------------------

    /** Round the Shrine of Combat: the practice ring of the first lesson, open enough to move in, with stones to duck behind. */
    private static void practice(Sculpt s) {
        Plot p = Terraces.plot("combat_shrine");
        int x = p.x(), z = p.z(), g = p.y(), f = g + 1;
        double cx = x + 0.5, cz = z + 0.5;
        s.fill(Sdf.cylinder(cx, cz, 10.4, g, g), Garden.PATH);
        Cottage.ring(s, cx, cz, 9.5, 10.5, g, Mix.of(Blocks.CUT_SANDSTONE));
        Cottage.ring(s, cx, cz, 5.2, 6, g, Mix.of(Blocks.CALCITE));
        // Two starting marks, as on a court.
        for (int side = -1; side <= 1; side += 2) s.box(x + side * 7, g, z - 1, x + side * 7, g, z + 1, Blocks.CALCITE);
        double[] angles = {0.5, 1.75, 2.5, 3.85, 4.6, 5.75};
        for (int i = 0; i < angles.length; i++) {
            int px = (int) Math.floor(cx + Math.cos(angles[i]) * 6.9), pz = (int) Math.floor(cz + Math.sin(angles[i]) * 6.9), high = 2 + i % 2;
            boolean along = Math.abs(Math.cos(angles[i])) > 0.7;
            for (int w = 0; w <= 1; w++) {
                int sx = px + (along ? 0 : w), sz = pz + (along ? w : 0);
                s.box(sx, f, sz, sx, f + high - 1 - w, sz, w == 0 ? Blocks.CALCITE : Blocks.WHITE_TERRACOTTA);
                s.set(sx, f + high - w, sz, Blocks.MOSS_CARPET);
            }
        }
        int sx = x - 10, sz = z + 4;
        s.sign(sx, f, sz, Direction.WEST, "killclaude.sign.practice", 4);
        for (int i = 0; i < 2; i++) Cottage.bench(s, x - 2 + i * 6, f, z - 11, Direction.SOUTH);
        Cottage.lawn(s, x, z, p.radius(), g, Blocks.DANDELION);
    }

    /** Behind the Challenge of the Mountain stands the mountain, one to twelve. */
    private static void mountain(Sculpt s) {
        Plot p = Terraces.plot("mountain_shrine");
        int x = p.x() - 4, z = p.z(), f = p.y() + 1;
        Vec3[] spine = {new Vec3(x, f, z - 2), new Vec3(x - 0.2, f + 4, z - 2.6), new Vec3(x, f + 7.5, z - 1.6), new Vec3(x + 0.3, f + 9.4, z + 1), new Vec3(x + 0.5, f + 8.2, z + 3.6)};
        Sdf horn = Sdf.capsule(spine[0], spine[1], 2.4).blend(Sdf.capsule(spine[1], spine[2], 1.7), 1).blend(Sdf.capsule(spine[2], spine[3], 1.3), 1).union(Sdf.capsule(spine[3], spine[4], 0.9));
        s.fillAir(horn.union(Sdf.ellipsoid(x, f, z - 1, 2.6, 1.6, 4)), Mix.patches(Blocks.CALCITE, 3, Blocks.WHITE_TERRACOTTA, 2));
        s.paintTops(x - 4, f, z - 6, x + 4, f + 3, z + 4, 0.6, 941, Mix.of(Blocks.MOSS_BLOCK));
        // Whoever made it to the top left a stone.
        for (int[] c : new int[][] {{1, -4, 2}, {1, 4, 1}}) {
            s.box(p.x() + c[0], f, z + c[1], p.x() + c[0], f + c[2] - 1, z + c[1], Blocks.CALCITE);
            s.set(p.x() + c[0], f + c[2], z + c[1], Sculpt.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
        }
        s.set(p.x() + 1, f, z + 3, Blocks.LANTERN);
        Cottage.lawn(s, p.x(), p.z(), p.radius(), p.y(), Blocks.WHITE_TULIP);
    }

    /** The Reroll Shrine, under a round roof. It is still not ours. */
    private static void reroll(Site site, Sculpt s) {
        Plot p = Terraces.plot("reroll_shrine");
        int x = p.x(), z = p.z(), g = p.y(), f = g + 1;
        double cx = x + 0.5, cz = z + 0.5;
        s.fill(Sdf.cylinder(cx, cz, 4.4, g, g), Cottage.PAVING);
        Cottage.ring(s, cx, cz, 3.5, 4.5, g, Mix.of(Blocks.CUT_SANDSTONE));
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) Cottage.pillar(s, x + dx * 3, f, z + dz * 3, 4);
        Cottage.roof(s, Sdf.cylinder(cx, cz, 5.4, 0, 100), f + 5, Cottage.slope(5.4, 4, 1.4));
        s.set(x, f + 9, z, Blocks.TERRACOTTA);
        s.set(x, f + 10, z, Blocks.LIGHTNING_ROD);
        Cottage.hang(s, x, s.v.isAir(x, f + 8, z) ? f + 8 : f + 7, z, 2);
        s.set(x, f, z, Blocks.CHISELED_SANDSTONE);
        site.shrine = new BlockPos(x, f + 1, z);
        s.set(x, f + 1, z, Halls.shrine());
        s.sign(x - 2, f, z - 1, Direction.WEST, "killclaude.sign.shrine", 3);
        for (int dz = -1; dz <= 1; dz++) s.set(x + 3, f, z + dz, dz == 0 ? Cottage.leaves(Blocks.FLOWERING_AZALEA_LEAVES) : Cottage.leaves(Blocks.AZALEA_LEAVES));
    }

    // ---- The shop ------------------------------------------------------------------------------

    private static void shop(Site site, Sculpt s) {
        Plot p = Terraces.plot("shop");
        int g = p.y(), f = g + 1, x0 = p.x() - 3, x1 = p.x() + 6, z0 = p.z() - 6, z1 = p.z() + 6, cz = p.z();
        s.fill(Sdf.slabRound(x0 - 4, g, z0, x0, g, z1, 2), Mix.of(Blocks.SMOOTH_SANDSTONE));
        Sdf out = Sdf.slabRound(x0, g, z0, x1, f + 5, z1, 2), in = Sdf.slabRound(x0 + 1, f, z0 + 1, x1 - 1, f + 5, z1 - 1, 1);
        s.fill(out, (x, y, z, seed, depth) -> y == g || y == f ? Blocks.CUT_SANDSTONE.defaultBlockState() : y == f + 5 ? Cottage.TRIM : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        s.carve(in);
        s.fill(Sdf.slabRound(x0 + 1, g, z0 + 1, x1 - 1, g, z1 - 1, 1), Cottage.FLOOR);
        Cottage.roof(s, Sdf.slabRound(x0 - 2, 0, z0 - 2, x1 + 2, 100, z1 + 2, 3), f + 6, Cottage.slope(7, 7, 1.15));
        // Open to the path: the whole front is one wide arch.
        for (int z = cz - 5; z <= cz + 5; z++) {
            for (int y = f; y <= f + 4; y++) {
                int a = Math.abs(z - cz);
                boolean open = a <= 4 && (y < f + 3 || a <= 3 && y < f + 4 || a <= 2);
                s.set(x0, y, z, open ? Sculpt.AIR : a == 5 || y >= f + 3 ? Cottage.TRIM : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }
        // A striped awning on two posts.
        for (int z = cz - 5; z <= cz + 5; z++) {
            BlockState cloth = (Math.floorMod(z - cz, 2) == 0 ? Blocks.WHITE_WOOL : Blocks.TERRACOTTA).defaultBlockState();
            s.set(x0 - 1, f + 4, z, cloth);
            s.set(x0 - 2, f + 4, z, cloth);
            s.set(x0 - 3, f + 3, z, cloth);
        }
        for (int side = -1; side <= 1; side += 2) s.box(x0 - 3, f, cz + side * 5, x0 - 3, f + 2, cz + side * 5, Blocks.BIRCH_FENCE);
        // Round windows on the other three sides.
        for (int w = -2; w <= 2; w++) for (int h = -2; h <= 2; h++) {
            double d = Math.hypot(w, h);
            if (d > 2.4) continue;
            BlockState pane = d > 1.5 ? Cottage.TRIM : w == 0 || h == 0 ? Blocks.BIRCH_PLANKS.defaultBlockState() : Blocks.WHITE_STAINED_GLASS.defaultBlockState();
            for (int z : new int[] {z0, z1}) s.set(p.x() + 1 + w, f + 2 + h, z, pane);
        }
        // Three stands for what is on sale, a counter, and shelves that have not been stocked.
        for (BlockPos d : SHOP_DISPLAYS) {
            s.set(d.getX(), f, d.getZ(), Blocks.CHISELED_SANDSTONE);
            s.set(d.getX(), g, d.getZ(), Blocks.CUT_SANDSTONE);
        }
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ACCESSORY};
        for (int i = 0; i < kinds.length; i++) {
            BlockPos d = SHOP_DISPLAYS.get(i);
            site.goods("shop_" + (i + 1), d.getX(), d.getY(), d.getZ(), kinds[i]);
        }
        int bar = x1 - 3;
        for (int z = cz - 3; z <= cz + 3; z++) s.set(bar, f, z, Math.abs(z - cz) == 3 ? Cottage.TRIM : Sculpt.slab(Blocks.BIRCH_SLAB, true));
        s.set(bar, f + 1, cz + 2, Blocks.LANTERN);
        s.set(bar, f + 1, cz - 2, Blocks.BELL);
        s.wallSign(bar - 1, f, cz, Direction.WEST, "killclaude.sign.shop", 4);
        for (int z = cz - 4; z <= cz + 4; z++) {
            for (int h = 0; h < 4; h++) {
                double k = s.roll(z, h, 0, 951);
                s.set(x1 - 1, f + h, z, Math.floorMod(z - cz, 4) == 0 ? Blocks.STRIPPED_BIRCH_LOG.defaultBlockState() : k < 0.3 ? Sculpt.facing(Blocks.BARREL, Direction.WEST) : h == 0 ? Blocks.BARREL.defaultBlockState() : Sculpt.slab(Blocks.BIRCH_SLAB, true));
            }
        }
        for (int side = -1; side <= 1; side += 2) Cottage.hang(s, p.x() + 1, f + 6, cz + side * 3, 1);
        s.box(p.x() + 1, f + 6, cz - 4, p.x() + 1, f + 6, cz + 4, Cottage.TRIM);
        for (int side = -1; side <= 1; side += 2) Cottage.hang(s, p.x() + 1, f + 5, cz + side * 3, 1);
        // Chimney, with somebody's kettle still on.
        s.box(x1 - 1, f + 6, z0 + 2, x1, f + 13, z0 + 3, Blocks.BRICKS);
        s.set(x1, f + 14, z0 + 2, Blocks.CAMPFIRE);
        // The upstairs window became a door. There is no upstairs.
        s.box(p.x() + 3, f, z1 + 1, p.x() + 5, f + 4, z1 + 1, Blocks.LIGHT_GRAY_CONCRETE);
        HostTower.door(s, p.x() + 4, f + 2, z1 + 1, Direction.NORTH);
        Cottage.lawn(s, p.x(), p.z(), p.radius(), g, Blocks.CORNFLOWER);
    }

    // ---- Paths ---------------------------------------------------------------------------------

    /** Where the Keeper will stand when it is let out. */
    private static void keeperWalk(Sculpt s) {
        Plot p = Terraces.plot("keeper_walk");
        s.fill(Sdf.cylinder(p.x() + 0.5, p.z() + 0.5, 3.3, p.y(), p.y()), Cottage.PAVING);
        Cottage.ring(s, p.x() + 0.5, p.z() + 0.5, 1.2, 2.3, p.y(), Mix.of(Cottage.TRIM));
        int y = s.top(6, -45, p.y() + 3, p.y() - 2);
        s.clear(4, y + 1, -46, 9, y + 3, -44);
        Cottage.bench(s, 7, y + 1, -45, Direction.SOUTH);
    }

    /** A chairlift: a post to hold on to below and above, and a rope between them. It goes both ways. */
    private static void lift(Site site, Sculpt s, String plot, int x1, int z1, Direction side) {
        Plot p = Terraces.plot(plot);
        int top = s.top(x1, z1, 110, 60);
        // Ground to land on.
        s.fill(Sdf.cylinder(x1 + 0.5, z1 + 0.5, 3.4, top - 2, top), Cottage.PAVING);
        Cottage.ring(s, x1 + 0.5, z1 + 0.5, 2.6, 3.5, top, Mix.of(Blocks.CUT_SANDSTONE));
        s.carve(Sdf.cylinder(x1 + 0.5, z1 + 0.5, 3.4, top + 1, top + 6));
        s.fill(Sdf.cylinder(p.x() + 0.5, p.z() + 0.5, 2.4, p.y(), p.y()), Cottage.PAVING);
        Vec3 low = new Vec3(p.x() + 0.5, p.y() + 1, p.z() + 0.5), high = new Vec3(x1 + 0.5, top + 1, z1 + 0.5);
        // You ride well off the ground and are let go two blocks up. Branches and rims in the way are cut back.
        Vec3 up = new Vec3(0, 2.4, 0);
        s.carve(Sdf.capsule(low.add(up).add(0, 0.9, 0), high.add(up).add(0, 0.9, 0), 1.7));
        for (double d = 0; d <= 1; d += 0.02) {
            Vec3 at = low.lerp(high, d);
            for (int x = (int) at.x - 3; x <= at.x + 3; x++) for (int z = (int) at.z - 3; z <= at.z + 3; z++) {
                int y = s.top(x, z, (int) at.y + 5, (int) at.y - 2);
                if (y != Integer.MIN_VALUE && s.v.at(x, y, z).is(Blocks.ROOTED_DIRT)) s.set(x, y, z, Garden.GROUND);
            }
        }
        BlockPos below = post(s, p.x(), p.y() + 1, p.z(), side), above = post(s, x1, top + 1, z1, side);
        s.cable(low.add(0, 6.5, 0), high.add(0, 6.5, 0), 0, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z));
        // The rope comes back down on the other side of the masts, with a chair on it that never stops for long.
        Vec3 back = new Vec3(-side.getStepX() * 5, 0, 0), run = high.subtract(low);
        s.carve(Sdf.capsule(low.add(back).add(0, 4, -3.5), high.add(back).add(0, 4, -3.5), 2.3));
        s.cable(low.add(back).add(0, 6.5, 0), high.add(back).add(0, 6.5, 0), 0, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z));
        int cx = p.x() - side.getStepX() * 5, cy = p.y() + 4;
        for (int i = 0; i <= 1; i++) {
            s.set(cx, cy, p.z() - 3 - i, Sculpt.stairs(Blocks.BIRCH_STAIRS, side.getOpposite(), false));
            s.set(cx, cy + 1, p.z() - 3 - i, Blocks.CHAIN);
        }
        site.body(new Site.Body("chair_" + plot, new BlockPos(cx, cy, p.z() - 4), new BlockPos(cx, cy + 1, p.z() - 3), 100, KinematicMover.shuttle(Vec3.ZERO, run.scale(0.92), 3.5, 5), null, null));
        site.zips.add(new Site.Zip(below, low.add(up), high.add(up)));
        site.zips.add(new Site.Zip(above, high.add(up), low.add(up)));
        site.link(p.x(), p.y() + 1, p.z(), x1, top + 1, z1);
        // The sign turns its back on the post, so you read it while you walk up.
        s.wallSign(below.getX() - side.getStepX() * -1, below.getY() + 1, below.getZ(), side, "killclaude.sign.lift", 3);
    }

    /** The mast stands two blocks beside the landing, with an arm over it. Returns the block to press. */
    private static BlockPos post(Sculpt s, int x, int y, int z, Direction side) {
        int px = x - side.getStepX() * 2;
        s.set(px, y, z, Blocks.LODESTONE);
        for (int i = 1; i <= 6; i++) s.set(px, y + i, z, Blocks.STRIPPED_BIRCH_LOG);
        for (int i = -4; i <= 3; i++) s.set(px + side.getStepX() * i, y + 7, z, Cottage.TRIM);
        for (int i = -4; i <= 3; i++) s.set(px + side.getStepX() * i, y + 8, z, Sculpt.slab(Blocks.BRICK_SLAB, false));
        for (int dz = -1; dz <= 1; dz += 2) s.set(px, y + 7, z + dz, Blocks.TERRACOTTA);
        s.set(px + side.getStepX() * 3, y + 6, z, Cottage.HANGING);
        return new BlockPos(px, y, z);
    }
}
