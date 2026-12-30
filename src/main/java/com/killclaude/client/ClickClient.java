package com.killclaude.client;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.net.ClickPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.block.ClickBlock;
import com.killclaude.rooms.block.ValveBlock;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Clicks on a {@link ClickBlock} or a {@link ValveBlock} or on something floating in a level that can be used, clicks on buttons and levers with a weapon in hand, and the fireworks that follow. */
final class ClickClient {
    private ClickClient() {}

    /** Vanilla blocks our levels use to be clicked. They get the use button before a weapon does. */
    private static final TagKey<Block> CLICKED = TagKey.create(Registries.BLOCK, KcIds.id("clicked_in_a_fight"));

    /** Blocks of the level this player is in that take a click, whatever they are made of. */
    private static Set<BlockPos> spots = Set.of();

    static void init() {
        KcNetwork.onClickSpots = p -> spots = p.spots();
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> spots = Set.of());
        // Seen from the side, these are looked at for real when the pointer is on them (docs/CAMERA.md §3b).
        com.killclaude.camera.client.CameraClient.clicked((level, pos) -> spots.contains(pos) || level.getBlockState(pos).is(CLICKED) || level.getBlockState(pos).getBlock() instanceof ClickBlock);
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
            if (pos == null) {
                clickThrough(mc, event, hit);
                return;
            }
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

    /**
     * Buttons, levers, bells and whatever else a level wants clicked, with something in hand that takes the use button for itself, as melee weapons and spells
     * do. It is a click as vanilla sends it, so whoever listens for {@code RightClickBlock} gets it, and one press is one click.
     */
    private static void clickThrough(Minecraft mc, InputEvent.InteractionKeyMappingTriggered event, BlockHitResult hit) {
        if (!event.isUseItem() || !CombatZones.isCombatZone(mc.player) || mc.player.getMainHandItem().isEmpty()) return;
        if (hit.getType() != HitResult.Type.BLOCK || !spots.contains(hit.getBlockPos()) && !mc.level.getBlockState(hit.getBlockPos()).is(CLICKED)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }
}
