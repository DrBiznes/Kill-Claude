package com.killclaude.combat.arsenal;

import com.killclaude.combat.CombatZones;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Server side of the action-item input path. Per-player state is transient. Server thread only. */
public final class ActionServer {
    private ActionServer() {}

    private static final class State {
        @Nullable ActionItem item;
        int slot = -1;
        int primaryTicks;
        int secondaryTicks;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && CombatZones.isCombatZone(player)
                && !com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity.isDriving(player);
    }

    /** Public for game tests: feeds an input edge exactly like the client payload does. */
    public static void onInput(ArsenalInputPayload payload, ServerPlayer player) {
        if (!canAct(player)) {
            forget(player);
            return;
        }
        State s = sync(player);
        if (s.item == null) return;
        ItemStack stack = player.getMainHandItem();
        if (payload.secondary() && !s.item.hasSecondary()) return;
        if (payload.pressed()) {
            if (payload.secondary()) {
                if (s.secondaryTicks > 0) return;
                s.secondaryTicks = 1;
            } else {
                if (s.primaryTicks > 0) return;
                s.primaryTicks = 1;
            }
            s.item.press(player, stack, payload.secondary());
        } else {
            int held = payload.secondary() ? s.secondaryTicks : s.primaryTicks;
            if (held == 0) return;
            if (payload.secondary()) s.secondaryTicks = 0;
            else s.primaryTicks = 0;
            s.item.release(player, stack, payload.secondary(), held);
        }
    }

    static void tick(ServerPlayer player) {
        if (!canAct(player)) {
            if (STATES.containsKey(player.getUUID())) forget(player);
            return;
        }
        State s = sync(player);
        if (s.item == null) return;
        s.item.heldTick(player, player.getMainHandItem(), s.primaryTicks, s.secondaryTicks);
        if (s.primaryTicks > 0) s.primaryTicks++;
        if (s.secondaryTicks > 0) s.secondaryTicks++;
    }

    /** Re-reads the held item; a change drops held buttons and tells the old item. */
    private static State sync(ServerPlayer player) {
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        Item held = player.getMainHandItem().getItem();
        ActionItem now = held instanceof ActionItem a ? a : null;
        int slot = player.getInventory().selected;
        if (now != s.item || slot != s.slot) {
            if (s.item != null) s.item.deselected(player);
            s.item = now;
            s.slot = slot;
            s.primaryTicks = 0;
            s.secondaryTicks = 0;
        }
        return s;
    }

    static void forget(ServerPlayer player) {
        State s = STATES.remove(player.getUUID());
        if (s != null && s.item != null) s.item.deselected(player);
    }

    static void clear() {
        STATES.clear();
    }
}
