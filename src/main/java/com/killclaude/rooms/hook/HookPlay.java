package com.killclaude.rooms.hook;

import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Trying a hidden branch from the playground: a run whose only aim it is, from its door or from its boss. Server thread only. */
public final class HookPlay {
    private HookPlay() {}

    private static @Nullable String branch;
    private static boolean started;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> branch = null);
    }

    /** Everyone goes to the door of this branch. A run that is on is left first. */
    public static void fromDoor(String id) {
        if (branch != null) return;
        branch = id;
        started = false;
        if (RunManager.busy()) RunManager.quit();
    }

    private static void tick(MinecraftServer server) {
        if (branch == null) return;
        if (!started) {
            if (RunManager.busy()) return;
            started = true;
            List<ServerPlayer> players = server.getPlayerList().getPlayers().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
            Component problem = RunManager.start(server, players, "terraces", null, null, branch);
            if (problem == null) return;
            server.getPlayerList().broadcastSystemMessage(problem, false);
            branch = null;
            return;
        }
        Run run = RunManager.current();
        if (run != null) {
            // It started before the boss, as every run that asks for one branch does.
            String id = branch, slot = run.dealt().entrySet().stream().filter(e -> e.getValue().equals(id)).findFirst().orElseThrow().getKey();
            run.travel(run.hub(), "wing:" + slot, run.party());
            branch = null;
        } else if (!RunManager.busy()) {
            branch = null;
        }
    }
}
