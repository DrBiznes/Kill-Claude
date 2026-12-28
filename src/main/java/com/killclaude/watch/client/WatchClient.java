package com.killclaude.watch.client;

import com.killclaude.rooms.content.hub.HubGate;
import com.killclaude.rooms.content.hub.HubLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Lets a click on the bench through, whatever is in the hand. */
public final class WatchClient {
    private WatchClient() {}

    public static void init() {
        // Before the weapons, which would shoot instead.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, WatchClient::onClick);
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.player.isSpectator() || HubLayout.of(mc.level) != HubLayout.LAND) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !HubLayout.LAND.world(HubGate.BENCH).isInside(hit.getBlockPos())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }
}
