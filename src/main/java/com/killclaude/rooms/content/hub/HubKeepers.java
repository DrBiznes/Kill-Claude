package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Keepers' corner (docs/HUB.md §2): where every Keeper you free moves in. Until then it is a courtyard with a roof
 * along its edge, swept, a table laid in the middle and a kettle on. The roof runs round without a break, so nobody can count
 * for how many it is meant.
 *
 * <p>In the wrong version one of the seats is higher than the others.
 */
public final class HubKeepers {
    private static final Plot PLOT = Homestead.plot("spare_yard");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z(), ROOF = F + 5;
    /** The courtyard opens this far to each side of east, in radians. */
    private static final double OPEN = Math.toRadians(42);

    /** Where a Keeper sets up, each player seeing their own ({@code world/hub/keepsakes/client}), from the opening round by the south: the middle of three blocks of floor under the roof. */
    public static final List<BlockPos> SPOTS = spots();

    private static List<BlockPos> spots() {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            double a = Math.toRadians(62 + i * 236 / 8.0);
            out.add(new BlockPos((int) Math.round(CX + Math.cos(a) * 5.8), F + 1, (int) Math.round(CZ + Math.sin(a) * 5.8)));
        }
        return List.copyOf(out);
    }

    /** The middle of the courtyard. */
    public static final BlockPos MIDDLE = new BlockPos(CX, F + 1, CZ);

    private HubKeepers() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz), a = Math.atan2(dz, dx);
                int x = CX + dx, z = CZ + dz;
                boolean open = Math.abs(a) < OPEN;
                if (d > 8.2) continue;
                if (d < 7.6) s.set(x, F, z, d > 4.4 && !open ? Lodge.BOARDS : d > 3.4 && d <= 4.4 ? Mix.of(Blocks.STONE_BRICKS) : Mix.patches(Blocks.PACKED_MUD, 2, Blocks.MUD_BRICKS, 3, Blocks.PACKED_MUD, 1));
                if (open) continue;
                // The back: a low wall with a rail of planks, so whoever sits here still sees the land.
                if (d >= 6.7 && d < 7.6) {
                    s.set(x, F + 1, z, Lodge.BRICK);
                    s.set(x, F + 2, z, slab(Blocks.SPRUCE_SLAB, false));
                }
                if (d > 3.6) s.set(x, d > 7.6 ? ROOF - 1 : d > 6.2 ? ROOF : d > 4.8 ? ROOF + 1 : ROOF, z, d > 7.6 || d <= 6.2 && d > 4.8 ? Mix.of(slab(Blocks.WAXED_CUT_COPPER_SLAB, d > 7.6)) : d > 6.2 ? Mix.of(slab(Blocks.WAXED_CUT_COPPER_SLAB, true)) : Mix.of(slab(Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, true)));
            }
        }
        // Posts outside and in, and a lamp on each inner one.
        for (int i = 0; i <= 8; i++) {
            double a = OPEN + 0.06 + i * (Math.PI * 2 - 2 * OPEN - 0.12) / 8;
            int ox = (int) Math.round(CX + Math.cos(a) * 7.1), oz = (int) Math.round(CZ + Math.sin(a) * 7.1), ix = (int) Math.round(CX + Math.cos(a) * 4.4), iz = (int) Math.round(CZ + Math.sin(a) * 4.4);
            s.box(ox, F + 1, oz, ox, ROOF - 1, oz, Lodge.POST);
            if (i % 2 == 0) {
                s.box(ix, F + 1, iz, ix, ROOF - 1, iz, Blocks.SPRUCE_FENCE);
                s.set(ix, F + 1, iz, Blocks.STRIPPED_SPRUCE_LOG);
            } else s.set(ix, ROOF - 1, iz, Lodge.HANGING);
        }
        table(s, before);
        // Somebody has carried boxes here already, in case.
        Lodge.clutter(s, CX - 1, F + 1, CZ - 6, Direction.SOUTH);
        s.set(CX - 6, F + 1, CZ + 1, Blocks.COMPOSTER);
        s.set(CX - 6, F + 2, CZ + 1, Blocks.ORANGE_TULIP);
        s.sign(CX + 3, F + 1, CZ - 5, Direction.SOUTH, "killclaude.hub.keepers.note", 4);
        Lodge.path(s, CX + 8.5, CZ + 0.5, CX + PLOT.radius() + 5, CZ + 2.5, F, 1.8);
        Lodge.lawn(s, PLOT);
        site.arrival("keepers", CX + 8.5, F + 1, CZ + 0.5, 90);
        site.camera("keep_out", CX + 14, F + 7, CZ + 9, CX, F + 2, CZ).camera("keep_in", CX + 6, F + 3, CZ + 0.5, CX - 4, F + 2, CZ + 0.5).camera("keep_under", CX - 1, F + 2.7, CZ + 5.5, CX - 5, F + 2, CZ - 4).camera("keep_top", CX + 9, F + 17, CZ + 9, CX, F, CZ);
    }

    /** A round table, seats for whoever comes, and a kettle that is always on. */
    private static void table(Sculpt s, boolean before) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) s.set(CX + dx, F + 1, CZ + dz, slab(Blocks.SPRUCE_SLAB, true));
        s.set(CX, F + 1, CZ, Blocks.STRIPPED_SPRUCE_LOG);
        s.set(CX, F + 2, CZ, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        s.set(CX - 1, F + 2, CZ - 1, Blocks.FLOWER_POT);
        s.set(CX + 1, F + 2, CZ + 1, Blocks.POTTED_AZURE_BLUET);
        s.set(CX - 1, F + 2, CZ + 1, Blocks.CAKE);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction side = d.getClockWise();
            for (int k : new int[] {-1, 1}) s.set(CX + d.getStepX() * 3 + side.getStepX() * k, F + 1, CZ + d.getStepZ() * 3 + side.getStepZ() * k, stairs(Blocks.SPRUCE_STAIRS, d, false));
        }
        if (before) {
            s.set(CX + 1, F + 2, CZ + 3, s.v.at(CX + 1, F + 1, CZ + 3));
            s.set(CX + 1, F + 1, CZ + 3, Blocks.SPRUCE_PLANKS);
        }
        s.set(CX + 3, F + 1, CZ + 3, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(CX + 3, F + 2, CZ + 3, Blocks.CAULDRON);
    }
}
