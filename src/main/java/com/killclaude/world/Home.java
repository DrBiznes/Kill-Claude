package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The game's own world (docs/TECH_ARCHITECTURE.md §4). Kill Claude is a total conversion: it keeps one
 * save, which the main menu makes and opens, and nobody ever plays in its overworld. Everyone who logs in
 * is sent through a {@link Door}: the hub, or the invite lobby when the host came in by Multiplayer.
 * The hub and the lobby each register what happens behind their door.
 *
 * <p>A world made without the mod is never touched: players are turned away at login.
 */
public final class Home {
    private Home() {}

    /** Save folder of the game's one world. */
    public static final String SAVE_ID = "kill_claude";
    /** Name of the saved data, {@code <save>/data/<name>.dat}; the menu reads it without opening the world. */
    public static final String DATA_NAME = "killclaude_home";
    public static final String CLAUDE_SAVED = "ClaudeSaved";

    /** Empty overworld, no Nether or End. */
    public static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(Registries.WORLD_PRESET, KcIds.id("home"));

    /** Where a login leads. */
    public enum Door { HUB, LOBBY }

    /** Puts a player in their place behind a door, building it first if needed. Server thread. */
    @FunctionalInterface
    public interface Arrival {
        /** @return true once the player is there */
        boolean arrive(ServerPlayer player);
    }

    private static final Map<Door, Arrival> ARRIVALS = new EnumMap<>(Door.class);
    /** Set on the client thread before the world opens, read on the server thread. */
    private static volatile Door door = Door.HUB;

    /** One handler per door; a later call replaces it. Call from a module's init. */
    public static void onArrive(Door where, Arrival arrival) {
        ARRIVALS.put(where, arrival);
    }

    public static Door door() {
        return door;
    }

    /** The menu sets it before opening the world; the lobby sets it back to HUB when the party moves on. */
    public static void setDoor(Door to) {
        door = to;
    }

    public static boolean toHub(ServerPlayer player) {
        return send(player, Door.HUB);
    }

    public static boolean isHome(MinecraftServer server) {
        return data(server) != null;
    }

    /** Has anyone in this save beaten the game? Decides which hub and which menu you get. */
    public static boolean claudeSaved(MinecraftServer server) {
        State state = data(server);
        return state != null && state.claudeSaved;
    }

    /** Call when a run is won. */
    public static void saveClaude(MinecraftServer server) {
        State state = data(server);
        if (state == null || state.claudeSaved) return;
        state.claudeSaved = true;
        state.setDirty();
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(Home::onServerStarted);
        // LOWEST, and registered after ArenaEvents: whatever a run changed is undone before we move anyone.
        gameBus.addListener(EventPriority.LOWEST, Home::onLoggedIn);
    }

    private static boolean ignores(MinecraftServer server) {
        return Playground.DEV_MODE || server instanceof GameTestServer;
    }

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        if (ignores(server)) return;
        if (data(server) == null && server.getWorldData().overworldData().getGameTime() == 0) {
            State state = new State();
            state.setDirty();
            server.overworld().getDataStorage().set(DATA_NAME, state);
        }
        // Our datapack dimensions make vanilla ask "experimental settings, proceed?" on every open; answer once, for good.
        if (isHome(server) && server.getWorldData() instanceof PrimaryLevelData data) data.withConfirmedWarning(true);
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || ignores(player.server)) return;
        if (isHome(player.server)) {
            send(player, door);
        } else if (FMLEnvironment.production) {
            player.connection.disconnect(Component.translatable("killclaude.home.foreign_world"));
        } else {
            KillClaude.LOGGER.warn("This world was not made by Kill Claude; a released build would turn players away");
        }
    }

    private static boolean send(ServerPlayer player, Door to) {
        Arrival arrival = ARRIVALS.get(to);
        if (arrival != null && arrival.arrive(player)) return true;
        if (to != Door.HUB) return send(player, Door.HUB);
        KillClaude.LOGGER.warn("No hub to send {} to; using the bare pad", player.getGameProfile().getName());
        return pad(player);
    }

    /** Something to stand on in the empty overworld, for when there is no hub. */
    private static boolean pad(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        for (BlockPos pos : BlockPos.betweenClosed(-4, 63, -4, 4, 63, 4)) level.setBlockAndUpdate(pos, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        player.stopRiding();
        player.teleportTo(level, 0.5, 64, 0.5, Set.of(), 0, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.setGameMode(GameType.ADVENTURE);
        player.setRespawnPosition(level.dimension(), new BlockPos(0, 64, 0), 0, true, false);
        return true;
    }

    private static @Nullable State data(MinecraftServer server) {
        return server.overworld().getDataStorage().get(new SavedData.Factory<>(State::new, State::load), DATA_NAME);
    }

    /** Its presence is what marks a world as ours. */
    private static final class State extends SavedData {
        boolean claudeSaved;

        static State load(CompoundTag tag, HolderLookup.Provider registries) {
            State state = new State();
            state.claudeSaved = tag.getBoolean(CLAUDE_SAVED);
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean(CLAUDE_SAVED, claudeSaved);
            return tag;
        }
    }
}
