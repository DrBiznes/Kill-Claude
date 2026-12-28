package com.killclaude.client;

import com.killclaude.net.ClickPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.block.ClickBlock;
import com.killclaude.rooms.block.ValveBlock;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Clicks on a {@link ClickBlock} or a {@link ValveBlock} or on something floating in a level that can be used, and the fireworks that follow. */
final class ClickClient {
    private ClickClient() {}

    static void init() {
        // Before the weapons, which would swing or shoot instead.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClickClient::onClick);
        KcNetwork.onFirework = p -> {
            var level = Minecraft.getInstance().level;
            if (level != null) level.createFireworks(p.x(), p.y(), p.z(), 0, 0, 0, List.of(p.explosion()));
        };
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() && !event.isUseItem() || mc.level == null || mc.player == null || mc.player.isSpectator()) return;
        if (event.isUseItem() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Interaction thing) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (event.getHand() != InteractionHand.MAIN_HAND) return;
            event.getKeyMapping().setDown(false);
            mc.player.swing(InteractionHand.MAIN_HAND);
            mc.gameMode.interact(mc.player, thing, InteractionHand.MAIN_HAND);
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult hit)) return;
        BlockPos pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !(mc.level.getBlockState(pos).getBlock() instanceof ClickBlock block)) {
            pos = ValveBlock.aimedAt(mc.level, mc.player.getEyePosition(), hit.getLocation());
            if (pos == null) return;
        } else if (event.isAttack() && !block.takesHits()) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        PacketDistributor.sendToServer(new ClickPayload(pos));
    }
}
