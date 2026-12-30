package com.killclaude.physics.turtle;

import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestModule;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The turtle asleep: its blocks sunk into the sand, a dune over them that can be walked over, and a red cross where the chest is. Only blocks of the world. */
final class Hill {
    /** How deep its belly lies. */
    static final int SUNK = 3;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Half the ground the dune may take. */
    private static final int WIDE = 20, LONG = 24;

    /** Height of the dune over each column, counted from the belly. */
    private static final Map<Long, Integer> DUNE = dune();

    /** The block its belly's middle is in while it sleeps. */
    private final BlockPos belly, sign;
    /** From its own coordinates, where its head is south, to how it lies. */
    private final Rotation turn;
    /** The world as it is without the turtle. */
    private final Function<BlockPos, BlockState> ground;
    /** The turtle's own blocks, where they lie. */
    private final Map<BlockPos, BlockState> turtle = new LinkedHashMap<>();
    /** What lies over it, what runs off first in front. */
    private final Deque<Map.Entry<BlockPos, BlockState>> cover = new ArrayDeque<>();
    private final int all;
    /** Every place below the sand that is opened, layer by layer from its belly up. */
    private final List<List<BlockPos>> pit = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private final List<FallingBlockEntity> falling = new ArrayList<>();

    /** @param head which way it looks */
    Hill(BlockPos belly, Direction head, Function<BlockPos, BlockState> ground) {
        this.belly = belly.immutable();
        this.ground = ground;
        turn = turn(head);
        turtle.putAll(turtle(TurtleShape.BODY, 0));
        for (TurtleShape.Flipper flipper : TurtleShape.FLIPPERS) turtle.putAll(turtle(flipper.blocks(), 0));
        Map<BlockPos, BlockState> over = new HashMap<>();
        DUNE.forEach((column, high) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            // From below the sand's own height, in case the ground dips here: sand over a hole would fall in.
            for (int y = high > SUNK ? 0 : SUNK; y < high; y++) {
                BlockPos at = place(x, y, z);
                BlockState there = ground.apply(at);
                if (turtle.containsKey(at) || !there.isAir() && !(there.getBlock() instanceof SlabBlock)) continue;
                int dx = Math.abs(x - TurtleShape.CHEST.getX()), dz = Math.abs(z - TurtleShape.CHEST.getZ());
                over.put(at, (y < high - 1 ? Blocks.SANDSTONE : dx == dz && dx <= 2 ? Blocks.RED_TERRACOTTA : Blocks.SAND).defaultBlockState());
            }
        });
        // Half a step at the foot of every step, so that it lies like drifted sand and not like a stair.
        DUNE.forEach((column, high) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            if (high <= SUNK || x == 3 && z == 0) return;
            boolean foot = false;
            for (Direction way : Direction.Plane.HORIZONTAL) foot |= surface(x + way.getStepX(), z + way.getStepZ()) == high + 1;
            BlockPos at = place(x, high, z);
            if (foot && !turtle.containsKey(at) && ground.apply(at).isAir()) over.put(at, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
        });
        // What of the ground itself lies on its flippers, its neck and the edge of its shell.
        for (BlockPos part : turtle.keySet()) {
            for (BlockPos up = part.above(); up.getY() < belly.getY() + SUNK; up = up.above()) if (!turtle.containsKey(up)) over.putIfAbsent(up, ground.apply(up));
        }
        for (Collection<BlockPos> some : List.of(turtle.keySet(), over.keySet())) for (BlockPos at : some) if (at.getY() < belly.getY() + SUNK) pit.get(at.getY() - belly.getY()).add(at);
        BlockPos top = place(TurtleShape.CHEST);
        List<Map.Entry<BlockPos, BlockState>> order = new ArrayList<>(over.entrySet());
        order.sort(Comparator.<Map.Entry<BlockPos, BlockState>>comparingInt(e -> -e.getKey().getY()).thenComparingDouble(e -> e.getKey().distSqr(top)));
        cover.addAll(order);
        all = cover.size();
        sign = place(3, surface(3, 0), 0);
    }

    private static Rotation turn(Direction head) {
        for (Rotation turn : Rotation.values()) if (turn.rotate(Direction.SOUTH) == head) return turn;
        throw new IllegalArgumentException("It can't lie towards " + head);
    }

    Rotation turn() {
        return turn;
    }

    /** Where a block of its own coordinates lies. */
    private BlockPos place(int x, int y, int z) {
        return belly.offset(new BlockPos(x, y, z).rotate(turn));
    }

    BlockPos place(BlockPos own) {
        return place(own.getX(), own.getY(), own.getZ());
    }

    /** Some of its blocks as they lie, this much higher than in the hill. */
    Map<BlockPos, BlockState> turtle(Map<BlockPos, BlockState> some, int up) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        some.forEach((at, state) -> {
            if (!state.hasProperty(ChestBlock.FACING)) out.put(place(at).above(up), state.rotate(turn));
        });
        if (!some.containsKey(TurtleShape.CHEST)) return out;
        // The cells round a chest know which one they are, so they are laid anew and not turned.
        BlockPos chest = place(TurtleShape.CHEST).above(up);
        Direction looks = turn.rotate(TurtleShape.CHEST_LOOKS);
        out.put(chest, ChestModule.block(ChestKind.BIG).defaultBlockState().setValue(ChestBlock.FACING, looks));
        ChestModule.PART.get().around(ChestKind.BIG, looks).forEach((by, part) -> out.put(chest.offset(by), part));
        return out;
    }

    /** Every place that is not as it is without the turtle, at any time until it is a body. */
    Set<BlockPos> places() {
        Set<BlockPos> out = new HashSet<>(turtle.keySet());
        cover.forEach(e -> out.add(e.getKey()));
        out.add(sign);
        out.addAll(turtle(TurtleShape.BODY, SUNK).keySet());
        for (TurtleShape.Flipper flipper : TurtleShape.FLIPPERS) out.addAll(turtle(flipper.blocks(), SUNK).keySet());
        return out;
    }

    /** A dune over the whole of it: high enough to hide every block, and nowhere steeper than one. */
    private static Map<Long, Integer> dune() {
        Map<Long, Integer> out = new HashMap<>();
        // The chest is three blocks high, and there is sand on it.
        int peak = TurtleShape.CHEST.getY() + 4;
        for (int x = -WIDE; x <= WIDE; x++) for (int z = -LONG; z <= LONG; z++) {
            // Not a round heap: drawn out to one side into a long gentle back, short on the other, and its foot wavers as a dune's does.
            double turn = Math.atan2(z - 2, x), wave = 1 + 0.1 * Math.sin(3 * turn + 1.7) + 0.07 * Math.sin(5 * turn - 0.6);
            double r = Math.min(1, Math.hypot(x / (x < 0 ? 17.5 : 13.0), (z - 2 + 0.18 * x) / 18.5) / wave);
            int high = SUNK + (int) Math.round((peak - SUNK) * (1 + Math.cos(Math.PI * r)) / 2);
            out.put(Rut.column(x, z), Math.abs(x) <= 3 && Math.abs(z - 2) <= 2 ? peak : high);
        }
        TurtleShape.BODY.keySet().forEach(at -> out.merge(Rut.column(at.getX(), at.getZ()), at.getY() + 2, Math::max));
        for (boolean again = true; again;) {
            again = false;
            for (int x = 1 - WIDE; x < WIDE; x++) for (int z = 1 - LONG; z < LONG; z++) {
                int least = 0;
                for (Direction way : Direction.Plane.HORIZONTAL) least = Math.max(least, out.get(Rut.column(x + way.getStepX(), z + way.getStepZ())) - 1);
                if (out.get(Rut.column(x, z)) >= least) continue;
                out.put(Rut.column(x, z), least);
                again = true;
            }
        }
        return out;
    }

    /** Where feet go in this column, counted from its belly, or 0 beside the hill. */
    static int surface(int x, int z) {
        return DUNE.getOrDefault(Rut.column(x, z), 0);
    }

    BlockPos belly() {
        return belly;
    }

    void build(ServerLevel level) {
        clear(level);
        lay((at, state) -> level.setBlock(at, state, FLAGS));
        if (level.getBlockEntity(sign) instanceof SignBlockEntity board) {
            board.updateText(text -> text.setMessage(1, Component.literal("NO DIGING")), true);
            board.setWaxed(true);
        }
    }

    /** All of its blocks. The words on the sign, at {@link #sign}, are up to whoever sets them. */
    void lay(BiConsumer<BlockPos, BlockState> set) {
        turtle.forEach(set);
        // From below, so that no sand ever hangs in the air.
        cover.descendingIterator().forEachRemaining(e -> set.accept(e.getKey(), e.getValue()));
        // Towards whoever comes up from behind it.
        set.accept(sign, Blocks.ACACIA_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8).rotate(turn));
    }

    BlockPos sign() {
        return sign;
    }

    /** The world without it, whatever was going on here. */
    void clear(ServerLevel level) {
        falling.forEach(FallingBlockEntity::discard);
        falling.clear();
        put(level, sign);
        DUNE.forEach((column, high) -> {
            for (int y = Math.max(high, TurtleShape.TOP + 3); y >= SUNK; y--) put(level, place((int) (column >> 32), y, (int) (long) column));
        });
        for (int y = 0; y < SUNK; y++) fill(level, y);
    }

    private void put(ServerLevel level, BlockPos at) {
        BlockState want = ground.apply(at);
        if (level.getBlockState(at) != want) level.setBlock(at, want, FLAGS);
    }

    /** The ground again where it lay, in this layer. */
    void fill(ServerLevel level, int y) {
        for (BlockPos at : pit.get(y)) put(level, at);
    }

    /** Lets sand run off until this share of it is left, from the top down. */
    void pour(ServerLevel level, double share) {
        if (level.getBlockState(sign).is(Blocks.ACACIA_SIGN)) level.setBlock(sign, Blocks.AIR.defaultBlockState(), FLAGS);
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        while (cover.size() > all * share) {
            BlockPos at = cover.poll().getKey();
            int i = cover.size();
            if (i % 6 == 0) level.sendParticles(sand, at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 12, 0.5, 0.2, 0.5, 0.15);
            level.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
            if (i % TurtleTuning.FALLS != 0 || at.getY() < belly.getY() + SUNK) continue;
            // Only for show: it is gone when it lands.
            FallingBlockEntity block = FallingBlockEntity.fall(level, at, Blocks.SAND.defaultBlockState());
            block.disableDrop();
            block.setDeltaMovement((at.getX() - belly.getX()) * 0.03, 0.25, (at.getZ() - belly.getZ()) * 0.03);
            block.hurtMarked = true;
            falling.add(block);
        }
    }

    /** The places here that are not as they are without the turtle, counted from its belly. For tests. */
    List<String> left(ServerLevel level) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : DUNE.entrySet()) {
            for (int y = 0; y <= Math.max(e.getValue(), TurtleShape.TOP + 3); y++) {
                BlockPos at = place((int) (e.getKey() >> 32), y, (int) (long) e.getKey());
                if (level.getBlockState(at) != ground.apply(at)) out.add(at.subtract(belly).toShortString() + " " + level.getBlockState(at) + " for " + ground.apply(at));
            }
        }
        return out;
    }
}
