package com.killclaude.physics.toys;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Puts a toy into the world, one call each. The blocks are set and become a Sable body at once, tracked in
 * {@link PhysicsRegistry} under the owner given. Each returns the body, or null if Sable built nothing.
 */
public final class Toys {
    private Toys() {}

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final double BARREL_MASS = 1.5, CRATE_MASS = 0.5, STONE_MASS = 16, SWING_MASS = 8;

    /** Between a hinge's corners and the block they turn against. The stone leans back by this until it stands on the ground. */
    private static final double GAP = 0.05;

    /** A barrel. It rolls across its axis: one that should roll along z lies along x. */
    public static @Nullable UUID barrel(ServerLevel level, BlockPos at, Direction.Axis axis, String owner) {
        return loose(level, at, ToysModule.BARREL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), BARREL_MASS, owner);
    }

    public static @Nullable UUID crate(ServerLevel level, BlockPos at, String owner) {
        return loose(level, at, com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get().defaultBlockState(), CRATE_MASS, owner);
    }

    private static @Nullable UUID loose(ServerLevel level, BlockPos at, BlockState block, double mass, String owner) {
        level.setBlock(at, block, FLAGS);
        return done(level, SableBridge.assemble(level, at, at, at, name(owner)), mass, owner);
    }

    /**
     * A standing stone, two wide and one thick, that tips over one way when somebody leans on it or something hits it. It
     * crushes what it lands on, and lies there as a bridge as long as it was high.
     *
     * @param base   the lower left block as seen from where it will fall to; the other is clockwise from {@code toward}
     * @param toward where it falls. It turns over the lower edge on that side
     */
    public static @Nullable UUID standingStone(ServerLevel level, BlockPos base, Direction toward, int height, BlockState block, String owner) {
        BlockPos top = base.relative(toward.getClockWise()).above(height - 1);
        for (BlockPos pos : BlockPos.betweenClosed(base, top)) level.setBlock(pos, block, FLAGS);
        Vec3 way = Vec3.atLowerCornerOf(toward.getNormal());
        Vec3 edge = Vec3.atBottomCenterOf(base).add(way.scale(0.5)).add(Vec3.atLowerCornerOf(toward.getClockWise().getNormal()).scale(0.5));
        Vec3 axis = Vec3.atLowerCornerOf(toward.getClockWise().getNormal());
        UUID id = done(level, SableBridge.assembleHinged(level, base, top, base, edge, new Vec3(0, GAP, 0), axis, name(owner)), STONE_MASS, owner);
        if (id != null) Pillars.add(level, id, toward, edge, height);
        return id;
    }

    /**
     * A swing for two on two chains. Hang a beam on the block above {@code seat.above(rope)}.
     *
     * @param seat the middle one of the seat's three blocks
     * @param way  the axis it swings along; the seat lies across it
     * @param rope blocks of chain
     */
    public static @Nullable UUID swing(ServerLevel level, BlockPos seat, Direction.Axis way, int rope, String owner) {
        Direction side = way == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
        BlockPos a = seat.relative(side.getOpposite()), b = seat.relative(side);
        for (BlockPos pos : BlockPos.betweenClosed(a, b)) level.setBlock(pos, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), FLAGS);
        for (int y = 1; y <= rope; y++) {
            for (BlockPos end : new BlockPos[] {a, b}) level.setBlock(end.above(y), Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y), FLAGS);
        }
        Vec3 axis = Vec3.atLowerCornerOf(side.getNormal());
        // Turns in the middle of the top links, so that their upper ends stay clear of the beam.
        Vec3 hinge = Vec3.atCenterOf(seat.above(rope));
        // The anchor has to be a block: the nearest one is a chain's top link.
        UUID id = done(level, SableBridge.assembleHinged(level, a, b.above(rope), a.above(rope), hinge, new Vec3(0, -GAP, 0), axis, name(owner)), SWING_MASS, owner);
        if (id != null) Swings.add(level, id, seat, side, hinge);
        return id;
    }

    /** What the bodies of an owner are called, so that ones an unloaded chunk brings back can be told apart and removed. */
    public static String name(String owner) {
        return "kc_toy_" + owner;
    }

    private static @Nullable UUID done(ServerLevel level, @Nullable UUID id, double mass, String owner) {
        if (id == null) return null;
        SableBridge.setMass(level, id, mass);
        return PhysicsRegistry.track(level, owner, id);
    }
}
