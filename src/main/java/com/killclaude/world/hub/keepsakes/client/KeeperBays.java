package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.content.hub.HubKeepers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.study.client.Holo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What stands in a bay of the Keepers' corner (docs/HUB.md §4d): a piece of the world its Keeper came from, in that world's own
 * blocks. Each is four wide and three high, in the row at the back that {@code HubKeepers} shuts off, and lays its world's ground
 * over the two rows of floor in front. A world to come is one more entry in {@link #SCENES} and a bay in {@code HubKeepers.BAYS}.
 */
final class KeeperBays {
    private KeeperBays() {}

    /** How high the ground lies on the floor: enough to be seen, too little to be felt. */
    private static final float GROUND = 0.04f;

    private record Piece(int u, int y, BlockState state) {}

    /** @param ground laid over the floor in front, or null for the bare boards */
    static final class Scene {
        private final @Nullable BlockState ground;
        private final List<Piece> pieces = new ArrayList<>();

        private Scene(@Nullable Block ground) {
            this.ground = ground == null ? null : ground.defaultBlockState();
        }

        /** A stack at {@code u} from the left, from the floor up, as somebody in the court sees a bay on the north side. Null leaves a gap. */
        private Scene stack(int u, Object... up) {
            for (int y = 0; y < up.length && y < HubKeepers.HIGH; y++) {
                if (up[y] instanceof Block block) pieces.add(new Piece(u, y, block.defaultBlockState()));
                else if (up[y] instanceof BlockState state) pieces.add(new Piece(u, y, state));
            }
            return this;
        }
    }

    /** Still in boxes, under a sheet. */
    static final Scene BOXES = new Scene(null).stack(0, Blocks.BARREL, up(Blocks.BARREL), Blocks.WHITE_CARPET).stack(1, up(Blocks.BARREL), Blocks.WHITE_CARPET).stack(3, Blocks.CRAFTING_TABLE);

    private static final Map<String, Scene> SCENES = new HashMap<>();

    static {
        // A terrace bed stepping down, and the desk with the cup of tea that has gone cold.
        SCENES.put("terraces", new Scene(Blocks.MOSS_BLOCK)
                .stack(0, Blocks.CALCITE, Blocks.CALCITE, Blocks.FLOWERING_AZALEA)
                .stack(1, Blocks.CALCITE, Blocks.MOSS_BLOCK, Blocks.PINK_TULIP)
                .stack(2, Blocks.MOSS_BLOCK, Blocks.ALLIUM)
                .stack(3, Blocks.BIRCH_PLANKS, Blocks.FLOWER_POT));
        // A sand table with a small castle on it, and the bucket.
        SCENES.put("sandbox", new Scene(Blocks.SAND)
                .stack(0, Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_WALL)
                .stack(1, Blocks.SANDSTONE, Blocks.SANDSTONE_SLAB)
                .stack(2, Blocks.SAND, Blocks.DEAD_BUSH)
                .stack(3, Blocks.SAND, Blocks.CAULDRON));
        // A front of the harbor town with a lamp in its window, and some of the snow that will not thaw.
        Block clapboard = BuildingBlocks.CLAPBOARD_SLATE.get();
        SCENES.put("cold_storage", new Scene(Blocks.SNOW_BLOCK)
                .stack(0, Blocks.SNOW_BLOCK, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 3))
                .stack(1, clapboard, clapboard, Blocks.SPRUCE_SLAB)
                .stack(2, clapboard, Blocks.LANTERN, Blocks.SPRUCE_SLAB)
                .stack(3, clapboard, clapboard, Blocks.SPRUCE_SLAB));
        // The chest, open, between two bits of reef.
        SCENES.put("cache", new Scene(Blocks.DARK_PRISMARINE)
                .stack(0, Blocks.PRISMARINE_BRICKS, Blocks.TUBE_CORAL_BLOCK, Blocks.TUBE_CORAL)
                .stack(1, Blocks.DARK_OAK_PLANKS, up(Blocks.BARREL).setValue(BlockStateProperties.OPEN, true))
                .stack(2, Blocks.DARK_OAK_PLANKS, Blocks.GOLD_BLOCK)
                .stack(3, Blocks.PRISMARINE_BRICKS, Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.PICKLES, 3).setValue(BlockStateProperties.WATERLOGGED, false)));
        // A desk with the book open on it, the lamp left on, and a shelf to sleep on.
        SCENES.put("fine_print", new Scene(Blocks.SMOOTH_SANDSTONE)
                .stack(0, Blocks.BOOKSHELF, Blocks.BOOKSHELF, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true))
                .stack(1, Blocks.BIRCH_PLANKS, Blocks.WHITE_CARPET)
                .stack(2, Blocks.BIRCH_PLANKS, Blocks.WHITE_CARPET)
                .stack(3, Blocks.BIRCH_PLANKS, Blocks.LANTERN));
        // The water tower, a length of rail and one cactus.
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, RailShape.EAST_WEST);
        SCENES.put("frontier", new Scene(Blocks.RED_SAND)
                .stack(0, Blocks.STRIPPED_SPRUCE_LOG, up(Blocks.BARREL), Blocks.SPRUCE_SLAB)
                .stack(1, Blocks.RED_SANDSTONE, rail)
                .stack(2, Blocks.RED_SANDSTONE, rail)
                .stack(3, Blocks.RED_SAND, Blocks.CACTUS));
    }

    private static BlockState up(Block barrel) {
        return barrel.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
    }

    /** A world's own, or null while nobody has made one for it. */
    static @Nullable Scene of(String world) {
        return SCENES.get(world);
    }

    static void draw(Holo h, MultiBufferSource buffers, HubKeepers.Bay bay, Scene scene) {
        for (Piece piece : scene.pieces) {
            BlockPos at = HubLayout.LAND.world(bay.cell(piece.u(), piece.y(), 0));
            KeepsakesClient.block(h, buffers, piece.state().rotate(bay.turn()), Vec3.atBottomCenterOf(at), 1, 1, KeepsakesClient.light(at));
        }
        if (scene.ground == null) return;
        for (int u = 0; u < HubKeepers.WIDE; u++) {
            for (int v = 1; v <= 2; v++) {
                BlockPos at = HubLayout.LAND.world(bay.cell(u, 0, v));
                KeepsakesClient.block(h, buffers, scene.ground, Vec3.atBottomCenterOf(at), 1, GROUND, KeepsakesClient.light(at));
            }
        }
    }
}
