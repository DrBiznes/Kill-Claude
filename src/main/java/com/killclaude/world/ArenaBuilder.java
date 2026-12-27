package com.killclaude.world;

import com.killclaude.KillClaude;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** Stamps the arena into the arena level. Idempotent; rebuilds when {@link ArenaLayout#BUILD_VERSION} changes. */
public final class ArenaBuilder {
    private ArenaBuilder() {}

    private static final String DATA_NAME = "killclaude_arena";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState GREY = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState WALL_LOW = Blocks.QUARTZ_BRICKS.defaultBlockState();
    private static final BlockState WALL_TOP = Blocks.QUARTZ_BLOCK.defaultBlockState();
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState();
    private static final BlockState GLASS = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
    private static final BlockState BARRIER = Blocks.BARRIER.defaultBlockState();

    /** Builds the arena if this level has none or an outdated one. */
    public static void ensureBuilt(ServerLevel arena) {
        if (state(arena).version != ArenaLayout.BUILD_VERSION) rebuild(arena);
    }

    public static void rebuild(ServerLevel arena) {
        BuildState state = state(arena);
        long start = System.nanoTime();
        if (state.version != 0) clear(arena);
        build(arena, true);
        state.version = ArenaLayout.BUILD_VERSION;
        state.setDirty();
        KillClaude.LOGGER.info("Built test arena v{} in {} ms", ArenaLayout.BUILD_VERSION, (System.nanoTime() - start) / 1_000_000);
    }

    private static BuildState state(ServerLevel arena) {
        return arena.getDataStorage().computeIfAbsent(BuildState.FACTORY, DATA_NAME);
    }

    private static void clear(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = ArenaLayout.WALL_MIN - 2; x <= ArenaLayout.WALL_MAX + 2; x++) {
            for (int z = ArenaLayout.WALL_MIN - 2; z <= ArenaLayout.WALL_MAX + 2; z++) {
                for (int y = ArenaLayout.FLOOR_Y - 4; y <= ArenaLayout.BARRIER_TOP_Y + 4; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) level.setBlock(pos, AIR, FLAGS);
                }
            }
        }
    }

    /**
     * Stamps the arena floor and cover with no boundary wall, for the playground: same coordinates,
     * so {@link ArenaSpawner} works there unchanged. The caller owns clearing and versioning.
     */
    public static void stampOpen(ServerLevel level) {
        build(level, false);
    }

    private static void build(ServerLevel level, boolean walls) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int floorY = ArenaLayout.FLOOR_Y;

        // Floor: a single flat layer so ground telegraphs read cleanly.
        for (int x = ArenaLayout.MIN; x <= ArenaLayout.MAX; x++) {
            for (int z = ArenaLayout.MIN; z <= ArenaLayout.MAX; z++) {
                level.setBlock(pos.set(x, floorY, z), floorState(x, z), FLAGS);
            }
        }

        // Boundary: visible low wall, barriers above it so no jump clears it.
        for (int x = ArenaLayout.WALL_MIN; walls && x <= ArenaLayout.WALL_MAX; x++) {
            for (int z = ArenaLayout.WALL_MIN; z <= ArenaLayout.WALL_MAX; z++) {
                boolean onX = x == ArenaLayout.WALL_MIN || x == ArenaLayout.WALL_MAX;
                boolean onZ = z == ArenaLayout.WALL_MIN || z == ArenaLayout.WALL_MAX;
                if (!onX && !onZ) continue;
                int along = onX ? z : x;
                // Lanterns every 6 blocks, mirrored through the centre.
                boolean lantern = Math.floorMod(along >= 0 ? along : -1 - along, 6) == 2;
                level.setBlock(pos.set(x, floorY, z), GREY, FLAGS);
                level.setBlock(pos.set(x, floorY + 1, z), WALL_LOW, FLAGS);
                level.setBlock(pos.set(x, floorY + 2, z), lantern ? LANTERN : WALL_TOP, FLAGS);
                for (int y = floorY + ArenaLayout.WALL_HEIGHT + 1; y <= ArenaLayout.BARRIER_TOP_Y; y++) {
                    level.setBlock(pos.set(x, y, z), BARRIER, FLAGS);
                }
            }
        }

        // Tall 2x2 pillars near the centre: full cover, too high to climb with a double jump.
        mirrored(level, 6, 7, 6, 7, 1, 4, PILLAR);
        // Outer 2x2 corner blocks: grey base with a glass top (cover you can see through).
        mirrored(level, 16, 17, 16, 17, 1, 1, GREY);
        mirrored(level, 16, 17, 16, 17, 2, 2, GLASS);
        // Low one-block walls on the four axes: cover from ground-level shots, can be jumped.
        mirrored(level, 0, 1, 10, 10, 1, 1, GREY);
        mirrored(level, 10, 10, 0, 1, 1, 1, GREY);
    }

    /**
     * Fills x0..x1, z0..z1 (given for the +x/+z quadrant) from floor+h0 to floor+h1, and its three
     * mirror images. Block b mirrors to -1 - b because the centre is on a block corner.
     */
    private static void mirrored(ServerLevel level, int x0, int x1, int z0, int z1, int h0, int h1, BlockState state) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int h = h0; h <= h1; h++) {
                    int y = ArenaLayout.FLOOR_Y + h;
                    level.setBlock(pos.set(x, y, z), state, FLAGS);
                    level.setBlock(pos.set(-1 - x, y, z), state, FLAGS);
                    level.setBlock(pos.set(x, y, -1 - z), state, FLAGS);
                    level.setBlock(pos.set(-1 - x, y, -1 - z), state, FLAGS);
                }
            }
        }
    }

    private static BlockState floorState(int x, int z) {
        double cx = x + 0.5 - ArenaLayout.CENTER_X;
        double cz = z + 0.5 - ArenaLayout.CENTER_Z;
        double dist = Math.sqrt(cx * cx + cz * cz);
        // Centre mark: 2x2 lanterns inside a grey ring.
        if (dist < 1.0) return LANTERN;
        if (Math.abs(dist - 3.0) < 0.5) return GREY;
        // Spawn ring: grey line with lanterns at every spawn slot.
        if (Math.abs(dist - ArenaLayout.SPAWN_RING_RADIUS) < 1.5) {
            for (int i = 0; i < ArenaLayout.SPAWN_RING_SLOTS; i++) {
                Vec3 slot = ArenaLayout.ringSlot(ArenaLayout.SPAWN_RING_RADIUS, i, 0);
                double dx = x + 0.5 - slot.x;
                double dz = z + 0.5 - slot.z;
                if (dx * dx + dz * dz < 0.75 * 0.75) return LANTERN;
            }
        }
        if (Math.abs(dist - ArenaLayout.SPAWN_RING_RADIUS) < 0.5) return GREY;
        // Lab tiles: 4x4 checker, white on off-white, as a distance reference.
        boolean even = ((Math.floorDiv(x, 4) + Math.floorDiv(z, 4)) & 1) == 0;
        return even ? WHITE : QUARTZ;
    }

    /** Remembers which arena version is stamped into this level. */
    static final class BuildState extends SavedData {
        static final SavedData.Factory<BuildState> FACTORY = new SavedData.Factory<>(BuildState::new, BuildState::load);

        int version;

        static BuildState load(CompoundTag tag, HolderLookup.Provider registries) {
            BuildState state = new BuildState();
            state.version = tag.getInt("version");
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("version", version);
            return tag;
        }
    }
}
