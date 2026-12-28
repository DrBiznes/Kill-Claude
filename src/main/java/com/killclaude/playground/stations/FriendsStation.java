package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** For several in one playground. The host lets friends in from the pause menu (docs/LOBBY.md §1b). */
@PlaygroundStation
public final class FriendsStation extends BasicStation {
    public FriendsStation() {
        super("friends", "FRIENDS", District.PLAZA, 45, Blocks.PINK_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("go", "Go to a friend", "again: the next one", FriendsStation::go),
                StationButton.action("bring", "Bring everyone", "to where you stand", FriendsStation::bring));
    }

    /** Whoever is in a run or in the hub stays there. */
    private static List<ServerPlayer> others(ServerPlayer player) {
        List<ServerPlayer> others = player.serverLevel().players().stream().filter(p -> p != player).toList();
        if (others.isEmpty()) player.displayClientMessage(Component.translatable("killclaude.playground.friends.none"), true);
        return others;
    }

    private static void go(ServerPlayer player) {
        List<ServerPlayer> others = others(player);
        if (others.isEmpty()) return;
        // The one after whoever you are standing with.
        int with = -1;
        for (int i = 0; i < others.size(); i++) if (others.get(i).distanceTo(player) < 3) with = i;
        ServerPlayer next = others.get((with + 1) % others.size());
        PlaygroundBuilder.put(player, next.position(), next.getYRot());
    }

    private static void bring(ServerPlayer player) {
        for (ServerPlayer other : others(player)) PlaygroundBuilder.put(other, player.position(), player.getYRot());
    }
}
