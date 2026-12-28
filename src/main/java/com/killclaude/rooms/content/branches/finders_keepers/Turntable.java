package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.combat.belt.Belts;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The turning floor round the treasure (docs/layers/cache/README.md §7c): a ring of belts that carries players, thieves and whatever they drop. A
 * lever on either side turns it the other way, so a thief that was nearly at a hole is carried off from it. Server thread only.
 */
final class Turntable {
    private Turntable() {}

    private static final double INNER = 2.3, OUTER = 8.3;

    static void build(Site site, Sculpt s, BlockPos middle) {
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > OUTER && d <= OUTER + 1) s.set(middle.getX() + dx, middle.getY() - 1, middle.getZ() + dz, BuildingBlocks.PANEL_BRASS.get());
        }
        belts(middle, true, (at, block) -> s.set(at.getX(), at.getY(), at.getZ(), block));
        for (int side : new int[] {-1, 1}) {
            BlockPos lever = middle.offset(0, 1, 11 * side);
            s.set(lever.getX(), lever.getY() - 1, lever.getZ(), BuildingBlocks.PANEL_BRASS.get());
            s.set(lever.getX(), lever.getY(), lever.getZ(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            site.interacts.add(new Site.Interact("turntable_" + (side < 0 ? "north" : "south"), lever, (live, player) -> turn(live, middle)));
        }
    }

    static boolean clockwise(LiveSite live) {
        return !Boolean.FALSE.equals(live.memory().get("turntable"));
    }

    private static void turn(LiveSite live, BlockPos middle) {
        boolean now = !clockwise(live);
        live.memory().put("turntable", now);
        belts(middle, now, live::set);
        live.sound(middle, SoundEvents.PISTON_CONTRACT, 2, 0.6f);
    }

    private static void belts(BlockPos middle, boolean clockwise, BiConsumer<BlockPos, BlockState> put) {
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            double d = Math.hypot(dx, dz);
            if (d < INNER || d > OUTER) continue;
            // Seen from above, x to the right and z down.
            Direction way = Math.abs(dx) > Math.abs(dz) || dx == dz ? dx > 0 ? Direction.SOUTH : Direction.NORTH : dz > 0 ? Direction.WEST : Direction.EAST;
            put.accept(middle.offset(dx, -1, dz), Belts.BELT.get().defaultBlockState().setValue(BeltBlock.FACING, clockwise ? way : way.getOpposite()));
        }
    }
}
