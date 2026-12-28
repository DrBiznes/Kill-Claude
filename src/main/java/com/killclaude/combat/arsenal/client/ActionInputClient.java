package com.killclaude.combat.arsenal.client;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * While an {@link ActionItem} is in the main hand in a combat zone, LMB (and RMB, if the item has a
 * secondary) belong to it: vanilla attack/use are swallowed and press/release edges go to the server.
 * Same edge and weapon-swap rules as the Blade's input (docs/m1/player-kit.md "Input flow").
 */
final class ActionInputClient {
    private ActionInputClient() {}

    private static boolean sentPrimary;
    private static boolean sentSecondary;
    private static @Nullable Item held;
    private static int heldSlot = -1;
    private static boolean switchPending;
    /** RMB was down when the item was drawn; it must come up before it counts. */
    private static boolean secondaryStale;
    private static boolean secondaryLast;

    /** Whether RMB is what the weapon last heard; it goes before LMB while it is held. */
    static boolean secondaryLast() {
        return secondaryLast;
    }

    static void reset() {
        sentPrimary = false;
        sentSecondary = false;
        held = null;
        heldSlot = -1;
        switchPending = false;
        secondaryStale = false;
    }

    private static @Nullable ActionItem active(@Nullable LocalPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator() || !CombatZones.isCombatZone(player)) return null;
        return player.getMainHandItem().getItem() instanceof ActionItem a ? a : null;
    }

    static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        ActionItem item = active(Minecraft.getInstance().player);
        if (item == null) return;
        if (event.isAttack() || (event.isUseItem() && item.hasSecondary())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    static void postTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            reset();
            return;
        }
        ActionItem item = active(player);
        int slot = player.getInventory().selected;
        boolean useDown = mc.options.keyUse.isDown();
        if (item != held || slot != heldSlot) {
            // As with the Blade: say nothing on the swap tick, so the hotbar packet reaches the server first.
            held = item;
            heldSlot = slot;
            switchPending = true;
            secondaryStale = useDown;
            return;
        }
        if (switchPending) {
            switchPending = false;
            sendPrimary(false);
            sendSecondary(false);
        }
        if (!useDown) secondaryStale = false;
        boolean armed = item != null && mc.screen == null;
        sendPrimary(armed && mc.options.keyAttack.isDown());
        sendSecondary(armed && item.hasSecondary() && useDown && !secondaryStale);
    }

    private static void sendPrimary(boolean down) {
        if (sentPrimary == down) return;
        sentPrimary = down;
        if (down) secondaryLast = sentSecondary;
        PacketDistributor.sendToServer(new ArsenalInputPayload(false, down));
    }

    private static void sendSecondary(boolean down) {
        if (sentSecondary == down) return;
        sentSecondary = down;
        if (down) secondaryLast = true;
        PacketDistributor.sendToServer(new ArsenalInputPayload(true, down));
    }
}
