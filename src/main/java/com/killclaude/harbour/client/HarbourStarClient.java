package com.killclaude.harbour.client;

import com.killclaude.harbour.HarbourStar;
import com.killclaude.harbour.HarbourStarPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Draws the harbour stars and presses them. */
public final class HarbourStarClient {
    private HarbourStarClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(HarbourStar.ENTITY.get(), context -> new HarbourStarRenderer()));
        // Before the weapons, which would swing or shoot instead.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, HarbourStarClient::onClick);
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.level == null || mc.player.isSpectator()) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (!mc.level.getBlockState(hit.getBlockPos()).is(HarbourStar.BLOCK.get())) return;
        event.setCanceled(true);
        event.setSwingHand(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        PacketDistributor.sendToServer(new HarbourStarPayload(hit.getBlockPos().immutable()));
    }
}
