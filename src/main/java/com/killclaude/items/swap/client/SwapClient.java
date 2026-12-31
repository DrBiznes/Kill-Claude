package com.killclaude.items.swap.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.KcIds;
import com.killclaude.client.hud.ItemLine;
import com.killclaude.items.ItemKind;
import com.killclaude.items.PackRules;
import com.killclaude.items.swap.SwapChoicePayload;
import com.killclaude.items.swap.SwapGroundPayload;
import com.killclaude.items.swap.SwapPayload;
import com.killclaude.items.swap.SwapStatsPayload;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.menu.client.MenuClient;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Opens the swap window, and lets a click on an item that has no room ask for it. */
public final class SwapClient {
    private SwapClient() {}

    private static final double REACH = 5;

    /** The item on the ground we look at, if the pack has no room for it. */
    private static @Nullable ItemEntity pointed;

    /** The last numbers the server sent: the window takes them if they are about its offer. */
    private static @Nullable SwapStatsPayload stats;

    static @Nullable SwapStatsPayload stats() {
        return stats;
    }

    public static void init(IEventBus modBus) {
        SwapPayload.onReceive = SwapClient::hear;
        SwapStatsPayload.onReceive = payload -> stats = payload;
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, KcIds.id("swap_line"), SwapClient::line));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> pointed = look());
        // Before the weapons, as for chests.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SwapClient::onClick);
        com.killclaude.camera.client.CameraClient.pull(SwapClient::lookFor);
    }

    private static void hear(SwapPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.id() == SwapPayload.CLOSE) {
            if (mc.screen instanceof SwapScreen) mc.setScreen(null);
        } else if (mc.screen == null || mc.screen instanceof SwapScreen || MenuClient.isMenu(mc.screen)) {
            mc.setScreen(new SwapScreen(payload));
        } else {
            // They are in the middle of something else.
            PacketDistributor.sendToServer(new SwapChoicePayload(payload.id(), SwapChoicePayload.LEAVE, payload.stack().getItem()));
        }
    }

    private static @Nullable ItemEntity look() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.player.isSpectator() || !PackRules.apply(mc.player)) return null;
        Vec3 eye = mc.player.getEyePosition(1), to = eye.add(mc.player.getViewVector(1).scale(REACH));
        double best = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK ? SableBridge.toWorld(mc.level, mc.hitResult.getLocation()).distanceTo(eye) + 0.3 : REACH;
        ItemEntity out = null;
        for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(REACH))) {
            if (ItemKind.of(item.getItem()) != ItemKind.PASSIVE || PackRules.hasRoom(mc.player.getInventory(), item.getItem())) continue;
            Optional<Vec3> on = item.getBoundingBox().inflate(0.3).clip(eye, to);
            if (on.isEmpty() || on.get().distanceTo(eye) > best) continue;
            best = on.get().distanceTo(eye);
            out = item;
        }
        return out;
    }

    /** Seen from behind: the item on the ground there is no room for that the middle of the picture is on, for the player to look at (docs/CAMERA.md §3). */
    private static @Nullable Vec3 lookFor(net.minecraft.client.player.LocalPlayer player, Vec3 camera, Vec3 way, @Nullable net.minecraft.core.BlockPos on, boolean somebody, double far) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.screen != null || player.isSpectator() || !PackRules.apply(player)) return null;
        double best = far + 0.3;
        Vec3 out = null;
        for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(REACH))) {
            if (ItemKind.of(item.getItem()) != ItemKind.PASSIVE || PackRules.hasRoom(player.getInventory(), item.getItem())) continue;
            Vec3 in = com.killclaude.camera.client.CameraClient.into(item.getBoundingBox().inflate(0.3), camera, way, best);
            if (in == null || in.distanceTo(camera) > best) continue;
            best = in.distanceTo(camera);
            out = in;
        }
        return out;
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.isCanceled()) return;
        pointed = look();
        if (pointed == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        PacketDistributor.sendToServer(new SwapGroundPayload(pointed.getId()));
    }

    private static void line(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || pointed == null || !pointed.isAlive()) return;
        ItemLine.draw(g, pointed.getItem(), pointed.getItem().getCount(), Component.translatable("killclaude.swap.hint", KeyCaps.of(mc.options.keyUse)));
    }
}
