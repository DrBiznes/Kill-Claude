package com.killclaude.items.worn.client;

import com.killclaude.items.worn.Worn;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Moves a player's name up while something tall stands on their head. The name is the last thing a player's renderer
 * draws, so its event may move the pose for it; it is moved back right after, before the shadow is drawn.
 */
final class WornNameTag {
    private WornNameTag() {}

    private static float lifted;

    static void register() {
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre event) -> lifted = 0);
        NeoForge.EVENT_BUS.addListener((RenderNameTagEvent event) -> {
            if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
            lifted = lift(Worn.of(player)) / 16;
            event.getPoseStack().translate(0, lifted, 0);
        });
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Post event) -> {
            event.getPoseStack().translate(0, -lifted, 0);
            lifted = 0;
        });
    }

    private static float lift(List<Integer> counts) {
        float most = 0;
        for (int i = 0, n = Math.min(counts.size(), WornClient.worn.size()); i < n; i++) {
            if (counts.get(i) > 0) most = Math.max(most, WornClient.worn.get(i).nameLift());
        }
        return most;
    }
}
