package com.killclaude.physics;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Test props for the playground's physics yard: each one stamps a few blocks and hands them to Sable.
 * Stand-ins until the room kit's physics pieces exist (ROOM_KIT §5a).
 */
public enum PhysicsProps {
    /** One loose block. */
    CRATE,
    /** One iron block, to compare weight against the crate. */
    WEIGHT,
    /** A 2x2x2 body. */
    BIG_CRATE,
    /** Three crates dropped as a stack. */
    STACK,
    /** A 5-long beam. */
    BEAM,
    /** A 4x3 wall of single-block bodies, to knock down. */
    WALL,
    /** A 7-long plank hinged to the world on a pin. */
    SEESAW;

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String SEESAW_NAME = "kc_seesaw";

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * @param drop   where loose props appear (the lowest block of the prop)
     * @param ground a ground-level block for props that are built in place
     * @param owner  who the bodies belong to in {@link PhysicsRegistry}
     * @return how many bodies were made
     */
    public int spawn(ServerLevel level, BlockPos drop, BlockPos ground, String owner) {
        return switch (this) {
            case CRATE -> box(level, drop, 1, 1, 1, com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get().defaultBlockState(), owner);
            case WEIGHT -> box(level, drop, 1, 1, 1, Blocks.IRON_BLOCK.defaultBlockState(), owner);
            case BIG_CRATE -> box(level, drop, 2, 2, 2, Blocks.SPRUCE_PLANKS.defaultBlockState(), owner);
            case BEAM -> box(level, drop, 5, 1, 1, Blocks.STRIPPED_OAK_LOG.defaultBlockState(), owner);
            case STACK -> {
                int made = 0;
                for (int i = 0; i < 3; i++) made += box(level, drop.above(i * 2), 1, 1, 1, com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get().defaultBlockState(), owner);
                yield made;
            }
            case WALL -> {
                int made = 0;
                for (int y = 0; y < 3; y++) {
                    for (int x = 0; x < 4; x++) made += box(level, ground.offset(x, y, 0), 1, 1, 1, Blocks.BRICKS.defaultBlockState(), owner);
                }
                yield made;
            }
            case SEESAW -> seesaw(level, ground, owner + "/seesaw");
        };
    }

    private static int box(ServerLevel level, BlockPos min, int sx, int sy, int sz, BlockState state, String owner) {
        BlockPos max = min.offset(sx - 1, sy - 1, sz - 1);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, state, FLAGS);
        return PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, null)) != null ? 1 : 0;
    }

    /** A pin on the ground with a plank across it; pressing the button again replaces the old one. */
    private static int seesaw(ServerLevel level, BlockPos ground, String owner) {
        PhysicsRegistry.remove(level, owner);
        // A thin pin, so the plank can tilt without grinding on its support.
        level.setBlock(ground, Blocks.LIGHTNING_ROD.defaultBlockState(), FLAGS);
        BlockPos pivot = ground.above();
        BlockPos min = pivot.west(3);
        BlockPos max = pivot.east(3);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), FLAGS);
        return PhysicsRegistry.track(level, owner, SableBridge.assembleHinged(level, min, max, pivot, new Vec3(0, 0, 1), SEESAW_NAME)) != null ? 1 : 0;
    }
}
