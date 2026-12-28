package com.killclaude.playground;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.ArenaSpawner;
import com.killclaude.world.Playground;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Builds the playground: the fixed ground ({@link Yards}), then every {@link Station}'s board and plot where
 * {@link BoardLayout} puts them. A world that exists is built again by itself when anything about that changed.
 */
public final class PlaygroundBuilder {
    private PlaygroundBuilder() {}

    /** Bump when {@link Yards} changes. Boards and plots are noticed without it. */
    private static final int GROUND_VERSION = 2;

    private static final String DATA_NAME = "killclaude_playground";

    /** Owners in {@link PhysicsRegistry}: everything the playground makes sits under {@link #OWNER}. */
    public static final String OWNER = "playground";
    public static final String OWNER_PROPS = OWNER + "/props";
    public static final String OWNER_PLATFORMS = OWNER + "/platforms";

    /** The server whose leftover bodies we already swept; see {@link #ensureBuilt}. */
    private static WeakReference<MinecraftServer> swept = new WeakReference<>(null);
    private static @Nullable BoardLayout layout;

    /** Where everything is. Worked out again at every rebuild. */
    public static BoardLayout layout() {
        if (layout == null) layout = BoardLayout.of(Stations.all());
        return layout;
    }

    public static List<PlacedButton> placedButtons() {
        return layout().buttons();
    }

    /** A station's own ground, for its buttons. Null if it has none. */
    public static @Nullable Plot plot(Station station) {
        return layout().boards().stream().filter(b -> b.station().id().equals(station.id())).findFirst().map(Board::plot).orElse(null);
    }

    /** Takes a player to a part of the playground. */
    public static void arrive(ServerPlayer player, District district) {
        put(player, arrival(district), district.yaw);
    }

    public static Vec3 arrival(District district) {
        if (district.arrive != null) return district.arrive;
        return layout().streets().stream().filter(s -> s.district() == district && s.first()).findFirst().map(BoardLayout.Street::arrive).orElse(Playground.SPAWN);
    }

    /** Takes a player in front of a board. */
    public static void toBoard(ServerPlayer player, String station) {
        layout().boards().stream().filter(b -> b.station().id().equals(station)).findFirst().ifPresent(board -> {
            Vec3 at = Vec3.atBottomCenterOf(board.first().above()).add(Vec3.atLowerCornerOf(board.along().getNormal()).scale((board.width() - 1) / 2.0))
                    .add(Vec3.atLowerCornerOf(board.facing().getNormal()).scale(4));
            put(player, at, board.facing().getOpposite().toYRot());
        });
    }

    public static void ensureBuilt(ServerLevel level) {
        if (state(level).version != version()) {
            rebuild(level);
        } else if (swept.get() != level.getServer()) {
            // Sable saves bodies with the world, but who owned them and which were platforms is
            // memory only: after a restart they are strays, and a platform would be a loose deck.
            int strays = SableBridge.removeAll(level);
            if (strays > 0) KillClaude.LOGGER.info("Removed {} physics bodies left in the playground by an earlier session", strays);
            // A switch is back at its default after a restart.
            refresh(level);
        }
        swept = new WeakReference<>(level.getServer());
    }

    /** Changes with every board, button and plot, so nobody has to remember a number when they add one. */
    private static int version() {
        StringBuilder all = new StringBuilder().append(GROUND_VERSION);
        for (Board board : layout().boards()) {
            Station station = board.station();
            all.append('|').append(station.id()).append(station.title()).append(station.version()).append(board.first()).append(board.rows())
                    .append(station.colour().getDescriptionId()).append(board.plot());
            for (PlacedButton b : board.buttons()) {
                all.append(',').append(b.button().label()).append(b.button().sub()).append(b.command());
            }
        }
        return all.toString().hashCode();
    }

    public static void rebuild(ServerLevel level) {
        long start = System.nanoTime();
        layout = null;
        BuildState state = state(level);
        ArenaSpawner.clear(level);
        PhysicsRegistry.remove(level, OWNER);
        // Then whatever we never tracked: Sable's own jenga, bodies left by an earlier session.
        SableBridge.removeAll(level);
        PlaygroundMarkers.clear(level);
        PlaygroundEntities.clear(level);
        state.build++;

        for (String problem : layout().check(Yards.taken())) KillClaude.LOGGER.error("Playground layout: {}", problem);
        BoundingBox box = layout().extent(Yards.EXTENT);
        flatten(level, state.box == null ? box : BoundingBox.encapsulatingBoxes(List.of(box, state.box)).orElse(box));
        Yards.build(level);
        Yards.streets(level, layout().streets());
        for (Board board : layout().boards()) {
            Boards.build(level, board);
            if (board.plot() == null) continue;
            try {
                board.station().build(level, board.plot());
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("The playground station {} could not build its plot", board.station().id(), e);
            }
        }
        state.version = version();
        state.box = box;
        state.setDirty();
        KillClaude.LOGGER.info("Built the playground, {} boards with {} buttons, in {} ms", layout().boards().size(), placedButtons().size(),
                (System.nanoTime() - start) / 1_000_000);
    }

    /** Back to flat grass. The layer under the surface is dirt again too. */
    private static void flatten(ServerLevel level, BoundingBox box) {
        BlockState air = Blocks.AIR.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = SectionPos.blockToSectionCoord(box.minX()); cx <= SectionPos.blockToSectionCoord(box.maxX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(box.minZ()); cz <= SectionPos.blockToSectionCoord(box.maxZ()); cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                int x0 = Math.max(box.minX(), cx << 4), x1 = Math.min(box.maxX(), (cx << 4) + 15);
                int z0 = Math.max(box.minZ(), cz << 4), z1 = Math.min(box.maxZ(), (cz << 4) + 15);
                for (int y = Playground.GROUND_Y - 1; y <= Math.max(box.maxY(), Playground.GROUND_Y + 40); y++) {
                    BlockState want = y > Playground.GROUND_Y ? air : y == Playground.GROUND_Y ? grass : dirt;
                    // Nearly all of it is empty sky: skip that a section at a time.
                    if (want == air && chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) {
                        y |= 15;
                        continue;
                    }
                    for (int x = x0; x <= x1; x++) {
                        for (int z = z0; z <= z1; z++) {
                            if (chunk.getBlockState(pos.set(x, y, z)) != want) level.setBlock(pos, want, Yards.FLAGS);
                        }
                    }
                }
            }
        }
    }

    /** Signs that show the state of a switch, written again. */
    static void refresh(ServerLevel level) {
        for (PlacedButton placed : placedButtons()) {
            if (placed.button().state() != null) Boards.write(level, placed);
        }
    }

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel level = server.getLevel(com.killclaude.KcIds.PLAYGROUND);
        if (level == null || level.players().isEmpty() || state(level).version == 0) return;
        for (Board board : layout().boards()) {
            if (board.plot() == null || !level.isPositionEntityTicking(board.plot().at(board.plot().size().getX() / 2, 0, board.plot().size().getZ() / 2))) continue;
            try {
                board.station().keep(level, board.plot());
            } catch (RuntimeException e) {
                if (server.getTickCount() % 1200 == 0) KillClaude.LOGGER.error("The playground station {} failed", board.station().id(), e);
            }
        }
    }

    /** Moves a player on foot and stops them dead. */
    public static void put(ServerPlayer player, Vec3 at, float yaw) {
        player.stopRiding();
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), yaw, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    static BuildState state(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(BuildState.FACTORY, DATA_NAME);
    }

    /** What stands in this world. */
    static final class BuildState extends SavedData {
        static final SavedData.Factory<BuildState> FACTORY = new SavedData.Factory<>(BuildState::new, BuildState::load);

        int version;
        /** Goes up with every rebuild, see {@link PlaygroundEntities}. */
        int build;
        /** What the last build used, so that the next clears it even if it is smaller. */
        @Nullable BoundingBox box;

        static BuildState load(CompoundTag tag, HolderLookup.Provider registries) {
            BuildState state = new BuildState();
            state.version = tag.getInt("version");
            state.build = tag.getInt("build");
            int[] box = tag.getIntArray("box");
            if (box.length == 6) state.box = new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]);
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("version", version);
            tag.putInt("build", build);
            if (box != null) tag.putIntArray("box", new int[] {box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            return tag;
        }
    }
}
