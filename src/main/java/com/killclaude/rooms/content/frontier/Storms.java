package com.killclaude.rooms.content.frontier;

import com.killclaude.net.KcNetwork;
import com.killclaude.net.StormHoldPayload;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.run.Run;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * Rule 2 of the layer (README §1): a dust storm never comes into a fight, a race or a round. The storms themselves follow from the
 * world's clock on every client ({@code client.sky.FrontierScene}); here the server only says when they have to wait.
 */
final class Storms {
    private Storms() {}

    /** Often enough for somebody who has just come. */
    private static final int EVERY = 40;
    private static int ticks;

    static void tick(Run run, List<ServerPlayer> here) {
        if (++ticks % EVERY != 0 || here.isEmpty()) return;
        boolean held = Derby.phase() != Derby.Phase.IDLE && Derby.phase() != Derby.Phase.OVER || FewShot.phase() != FewShot.Phase.IDLE && FewShot.phase() != FewShot.Phase.OVER
                || run != null && run.hub() != null && run.hub().fighting();
        for (ServerPlayer player : here) KcNetwork.sendToPlayer(player, new StormHoldPayload(held));
    }
}
