package com.killclaude.rooms.content.sandbox;

import com.killclaude.KcIds;
import com.killclaude.director.LootRolls;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The bucket, as big as a house, on its side at the rim and pouring into the canyon. The shop is inside (docs/layers/sandbox/PLACES.md
 * §2): in by the west side, the counter at its closed end, a view of the canyon out of its mouth. It rings when you hit it.
 *
 * <p>All of it goes by the plot's middle, but it always lies north to south: its mouth has to hang over the canyon.
 */
public final class BucketShop {
    private BucketShop() {}

    private static final Block PAINT = Blocks.LIGHT_BLUE_CONCRETE, RIM = Blocks.WHITE_CONCRETE;
    /** Feet inside, over the plot's ground block. */
    private static final int FLOOR = 5;
    private static final Vec3 DIR = new Vec3(0.1, -0.12, 1).normalize();

    public static void init() {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
            if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) ring(event);
        });
    }

    /** The closed end, in the middle of the bottom. */
    private static Vec3 from(Plot p) {
        return new Vec3(p.x() - 1, p.y() + 12, p.z() - 12);
    }

    static void build(Site site, Sculpt s) {
        Plot p = Sandbox.plot("bucket");
        shell(s, p);
        way(s, p);
        inside(site, s, p);
        int f = p.y() + FLOOR;
        site.mapInsides.add(new AABB(p.x() - 9, f - 1, p.z() - 11, p.x() + 11, f + 14, p.z() + 12));
        site.camera("shop", p.x() - 21, p.y() + 6, p.z() - 8, p.x() - 6, p.y() + 7, p.z() + 4).camera("shop_in", p.x() - 5, f + 2.2, p.z() + 9, p.x() + 1, f + 1.2, p.z() - 6)
                .camera("shop_view", p.x() - 1, f + 2, p.z() - 1, p.x() + 3, f - 4, p.z() + 40).camera("shop_far", p.x() - 32, p.y() + 24, p.z() + 34, p.x(), p.y() + 9, p.z());
    }

    /** A cone or a pipe along any axis: how far along, how far out. */
    private static Sdf along(Vec3 from, double length, double r0, double r1) {
        double r = Math.max(r0, r1) + 1;
        Vec3 to = from.add(DIR.scale(length));
        return Sdf.of(new double[] {Math.min(from.x, to.x) - r, Math.min(from.y, to.y) - r, Math.min(from.z, to.z) - r, Math.max(from.x, to.x) + r, Math.max(from.y, to.y) + r, Math.max(from.z, to.z) + r}, (x, y, z) -> {
            Vec3 q = new Vec3(x, y, z).subtract(from);
            double t = q.dot(DIR), out = q.subtract(DIR.scale(t)).length();
            return Math.max(out - (r0 + (r1 - r0) * t / length), Math.max(-t, t - length));
        });
    }

    private static void shell(Sculpt s, Plot p) {
        Vec3 from = from(p);
        s.fill(along(from, 27, 9, 13), Mix.of(PAINT));
        // Two ribs, as every bucket has.
        s.fill(along(from.add(DIR.scale(8)), 1.6, 10.9, 11.1), Mix.of(RIM));
        s.fill(along(from.add(DIR.scale(24)), 3, 14, 14.4), Mix.of(RIM));
        Sdf hollow = along(from.add(DIR.scale(1.6)), 28, 7.4, 11.6);
        s.carve(hollow);
        Vec3 mouth = from.add(DIR.scale(27));
        int f = p.y() + FLOOR;
        // Sand lying in it, running out over the lip and down.
        s.fillAir(hollow.and(Sdf.box(p.x() - 24, p.y() - 14, p.z() - 16, p.x() + 26, f - 1, p.z() + 20)), Beach.SOIL);
        int mx = p.x() + 1, floor = Sandbox.CANYON + 1;
        for (int x = mx - 8; x <= mx + 8; x++) {
            int z = (int) mouth.z + 1;
            for (int k = 0; k < 4 - (x - mx) * (x - mx) / 18; k++) {
                int top = p.y() + 3 - k * 2 - Math.abs(x - mx) / 3;
                for (int y = top; y > floor && (s.v.isAir(x, y, z + k) || k < 2); y--) s.set(x, y, z + k, Blocks.SAND);
            }
        }
        s.fill(Sdf.cone(mx, mouth.z + 6, 15, 3, Sandbox.CANYON, Sandbox.CANYON + 9), Beach.SAND);
        // The handle, fallen to one side.
        Vec3[] arc = new Vec3[13];
        for (int i = 0; i <= 12; i++) {
            double a = Math.PI * i / 12;
            arc[i] = from.add(DIR.scale(24)).add(-Math.cos(a) * 14.5, Math.sin(a) * 9 + 1, -Math.sin(a) * 13);
        }
        s.fill(Sdf.tube(0.9, arc), Mix.of(RIM));
    }

    /** A landing of lolly sticks along its west side, steps down to the road, and a door cut in the wall. */
    private static void way(Sculpt s, Plot p) {
        int g = p.y(), f = g + FLOOR, x0 = p.x() - 13, x1 = p.x() - 7, z0 = p.z() + 3, z1 = p.z() + 7;
        // The door: a round hole with a white lip.
        for (int z = z0 - 1; z <= z1 + 1; z++) for (int y = f; y <= f + 5; y++) for (int x = x0 + 1; x <= x1 + 1; x++) {
            double d = Math.hypot(z - (z0 + 2), Math.max(0, y - f - 2) * 1.1);
            if (d < 2.6 && y < f + 5) s.set(x, y, z, Sculpt.AIR);
            else if (d < 3.9 && s.v.at(x, y, z).is(PAINT)) s.set(x, y, z, RIM);
        }
        for (int x = x0; x <= x1 + 1; x++) for (int z = z0; z <= z1; z++) {
            if (s.v.isFull(x, f - 1, z) && !s.v.at(x, f - 1, z).is(PAINT)) continue;
            s.set(x, f - 1, z, z % 4 == 0 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
        }
        for (int x : new int[] {x0, x0 + 3}) for (int z : new int[] {z0, z1}) {
            for (int y = f - 2; y > Sandbox.CANYON && s.v.isAir(x, y, z); y--) s.set(x, y, z, Blocks.STRIPPED_ACACIA_LOG);
        }
        // Down along the wall to where the road ends, one block a step.
        for (int i = 0; i < FLOOR - 1; i++) for (int x = x0; x <= x0 + 3; x++) {
            int y = f - 1 - i, z = z0 - 1 - i;
            s.clear(x, y + 1, z, x, y + 4, z);
            s.set(x, y, z, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.SOUTH, false));
            for (int under = y - 1; under > g; under--) s.set(x, under, z, Blocks.STRIPPED_BIRCH_WOOD);
        }
        for (int z = z0; z <= z1; z++) if (z != z0) s.set(x0, f, z, Blocks.ACACIA_FENCE);
        for (int x = x0; x <= x0 + 3; x++) s.set(x, f, z1, Blocks.ACACIA_FENCE);
        // An awning over it all, so that it reads as a shop and not as a hole.
        for (int z = z0 - 1; z <= z1 + 1; z++) for (int i = 0; i < 4; i++) {
            BlockState cloth = (Math.floorMod(z, 2) == 0 ? Blocks.WHITE_WOOL : Blocks.ORANGE_TERRACOTTA).defaultBlockState();
            int x = x1 - 2 - i;
            if (s.v.isAir(x, f + 6 - (i + 1) / 2, z)) s.set(x, f + 6 - (i + 1) / 2, z, cloth);
        }
        for (int z : new int[] {z0 - 1, z1 + 1}) for (int y = f - 1; y <= f + 3; y++) s.set(x1 - 5, y, z, Blocks.ACACIA_FENCE);
        for (int z : new int[] {z0 - 1, z1 + 1}) for (int y = f - 2; y > g - 8 && s.v.isAir(x1 - 5, y, z); y--) s.set(x1 - 5, y, z, Blocks.ACACIA_FENCE);
        s.set(x0, f + 1, z1, Blocks.LANTERN);
    }

    private static void inside(Site site, Sculpt s, Plot p) {
        int f = p.y() + FLOOR, cx = p.x();
        Sdf hollow = along(from(p).add(DIR.scale(1.6)), 28, 7.4, 11.6);
        // Planks laid on the sand as far as somebody got with them.
        for (int x = cx - 12; x <= cx + 13; x++) for (int z = p.z() - 11; z <= p.z() + 12; z++) {
            if (hollow.at(x + 0.5, f - 0.5, z + 0.5) > 0) continue;
            boolean bare = z > p.z() + 8 && s.roll(x, f, z, 61) < (z - p.z() - 8) * 0.28;
            s.set(x, f - 1, z, bare ? Blocks.SMOOTH_SANDSTONE : Math.floorMod(x, 4) == 0 ? Blocks.STRIPPED_ACACIA_WOOD : Blocks.ACACIA_PLANKS);
        }
        // A rail before the edge.
        for (int x = cx - 12; x <= cx + 13; x++) if (hollow.at(x + 0.5, f + 0.5, p.z() + 12.5) < 0) {
            s.set(x, f - 1, p.z() + 12, Blocks.STRIPPED_BIRCH_WOOD);
            s.set(x, f, p.z() + 12, Blocks.ACACIA_FENCE);
        }
        // Three upturned moulds for what is on sale, the counter behind them, and shelves against the bucket's bottom.
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ITEM};
        for (int i = 0; i < 3; i++) {
            int x = cx - 4 + i * 4, z = p.z() - 2;
            s.set(x, f, z, Blocks.CHISELED_SANDSTONE);
            s.set(x, f - 1, z, Blocks.CUT_RED_SANDSTONE);
            site.goods("shop_" + kinds[i].name().toLowerCase(Locale.ROOT) + (i == 2 ? "_2" : ""), x, f + 1, z, kinds[i]);
        }
        int bar = p.z() - 5;
        for (int x = cx - 3; x <= cx + 3; x++) s.set(x, f, bar, Math.abs(x - cx) == 3 ? Blocks.STRIPPED_ACACIA_LOG.defaultBlockState() : Sculpt.slab(Blocks.BIRCH_SLAB, true));
        s.set(cx - 3, f + 1, bar, Blocks.LANTERN);
        s.set(cx + 3, f + 1, bar, Blocks.BELL);
        // Beside the middle stand, where nothing hides his face.
        site.clerk(Site.Trade.SHOP, cx + 1, f, bar - 1, Direction.SOUTH, 1);
        for (int x = cx - 5; x <= cx + 5; x++) for (int h = 0; h < 4; h++) {
            int z = p.z() - 9;
            if (hollow.at(x + 0.5, f + h + 0.5, z + 0.5) > 0) continue;
            double k = s.roll(x, h, 7, 62);
            s.set(x, f + h, z, Math.floorMod(x - cx, 3) == 0 ? Blocks.STRIPPED_ACACIA_LOG.defaultBlockState() : k < 0.45 || h == 0 ? Sculpt.facing(Blocks.BARREL, Direction.SOUTH) : Sculpt.slab(Blocks.BIRCH_SLAB, true));
        }
        // Light on a stick laid across from wall to wall.
        for (int x = cx - 12; x <= cx + 13; x++) if (hollow.at(x + 0.5, f + 6.5, p.z() + 1.5) < 0.8) s.set(x, f + 6, p.z() + 1, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int x : new int[] {cx - 4, cx + 1, cx + 6}) s.set(x, f + 5, p.z() + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.sign(cx + 6, f, p.z() + 5, Direction.WEST, "killclaude.sign.sandbox.shop", 4);
    }

    /** Hollow and as big as a house: it rings, deeper the further towards the mouth. In a run and out of one. */
    private static void ring(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide() || event.getLevel().dimension() != KcIds.RUN) return;
        BlockPos at = event.getPos();
        BlockState hit = event.getLevel().getBlockState(at);
        if (!hit.is(PAINT) && !hit.is(RIM)) return;
        Site site = Levels.at(KcIds.RUN, Vec3.atCenterOf(at));
        if (site == null || !com.killclaude.layout.Layer.of(site.id).equals("sandbox")) return;
        Vec3 from = from(Sandbox.plot("bucket")), local = Vec3.atCenterOf(at.subtract(site.origin)).subtract(from);
        double t = local.dot(DIR);
        if (t < -1 || t > 30 || local.length() > 34) return;
        event.getLevel().playSound(null, at, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.5f, (float) (0.75 - t / 27 * 0.25));
    }
}
