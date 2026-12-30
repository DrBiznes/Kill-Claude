package com.killclaude.world.miniature;

import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The worktables in the hub's workshop as a player finds them at each point. On the playground's copy, which every button starts anew. */
@PlaygroundStation
public final class MiniatureStation extends BasicStation {
    public MiniatureStation() {
        super("miniatures", "MINIATURE WORLDS", District.HUB, 25, Blocks.SPRUCE_PLANKS);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                button("covered", "Nothing yet", "a new player", 0, 0, true),
                button("visited", "After a visit", "half finished", 1, 0, true),
                button("beaten", "After a win", "finished", 1, 1, true),
                button("both", "Two worlds won", "The Sandbox too", 2, 2, true),
                button("all", "Everything won", "all worlds", MiniWorld.ALL.size(), MiniWorld.ALL.size(), true),
                button("renovated", "After a visit", "the hub before", 1, 0, false));
    }

    private static StationButton button(String id, String label, String sub, int visited, int beaten, boolean after) {
        return StationButton.action(id, label, sub, player -> {
            set(player, visited, beaten);
            WorldTables.visit(player, after);
        });
    }

    private static void set(ServerPlayer player, int visited, int beaten) {
        if (!Profiles.clearCopy(player)) return;
        for (int i = 0; i < visited; i++) {
            String world = MiniWorld.ALL.get(i).id();
            Worlds.visit(player.getUUID(), world, UUID.randomUUID());
            Worlds.played(player.getUUID(), world, 47 * 60 + 12);
            if (i >= beaten) continue;
            Worlds.beaten(player.getUUID(), world);
            Worlds.played(player.getUUID(), world, 3 * 3600);
        }
    }
}
