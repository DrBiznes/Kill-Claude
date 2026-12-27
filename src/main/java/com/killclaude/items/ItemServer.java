package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.items.worn.Worn;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Per-player item state in a combat zone. Counts carried passives every tick and re-applies the ones
 * whose count changed, so any way an item enters or leaves the inventory is covered. Memory only:
 * after a relog the inventory is simply counted again. Server thread only.
 */
public final class ItemServer {
    private ItemServer() {}

    private static final int KINDS = Passive.values().length;

    record Hurt(int tick, double amount) {}

    static final class State {
        /** A respawn makes a new player object without our attribute modifiers: apply everything again. */
        ServerPlayer body;
        int[] counts = new int[KINDS];
        boolean airborne;
        double peakY;
        int healToFullTicks;
        int patchTicks;
        int lastHurt = Integer.MIN_VALUE / 2;
        int heartbeatTicks;
        int hits;
        int fineTarget = -1;
        int fineHits;
        int fineTick;
        // Attention Head: whom it has been looking at, how many shots in a row, when last, and ticks until it looks again.
        int gazeTarget = -1;
        int gazeShots;
        int gazeTick;
        int gazeWait;
        /** Backprop: what the next hit gives back. */
        double stored;
        /** Ensemble: when the weapon in each hotbar slot may play again. */
        final double[] alongReadyAt = new double[Inventory.getSelectionSize()];
        final ArrayDeque<Hurt> recentHurt = new ArrayDeque<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    static @Nullable State state(ServerPlayer player) {
        return STATES.get(player.getUUID());
    }

    static boolean has(ServerPlayer player) {
        return STATES.containsKey(player.getUUID());
    }

    /** Copies carried, as of the last tick. */
    public static int count(ServerPlayer player, Passive passive) {
        State s = state(player);
        return s == null ? 0 : s.counts[passive.ordinal()];
    }

    static int now(ServerPlayer player) {
        return player.server.getTickCount();
    }

    static void startPatch(ServerPlayer player) {
        State s = state(player);
        if (s != null) s.patchTicks += ItemTuning.PATCH_SECONDS * 20;
    }

    static void stopPatch(ServerPlayer player) {
        State s = state(player);
        if (s != null) s.patchTicks = 0;
    }

    /** Heals to the new maximum over the next two ticks, once the zone rules have raised it. */
    static void healToFull(ServerPlayer player) {
        State s = state(player);
        if (s != null) s.healToFullTicks = 2;
    }

    /** Public for game tests. Runs every server tick for every player. */
    public static void tick(ServerPlayer player) {
        if (!CombatZones.isCombatZone(player)) {
            if (RunItems.hasAny(player)) RunItems.reset(player);
            return;
        }
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        boolean fresh = s.body != player;
        if (fresh) {
            s.body = player;
            s.airborne = false;
            s.peakY = player.getY();
            Hearts.apply(player);
            Tokens.sync(player);
        }
        PackRules.tidy(player);
        scan(player, s, fresh);
        if (!player.isAlive()) return;

        if (s.healToFullTicks > 0) {
            s.healToFullTicks--;
            player.setHealth(player.getMaxHealth());
        }
        if (s.patchTicks > 0) {
            if (s.patchTicks-- % 20 == 0) {
                Combat.api().heal(player, 1);
                KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.position().add(0, 1, 0), 4, 0.3, 0);
            }
        }
        PassiveTriggers.tick(player, s);
        if (!player.isSpectator()) Tokens.collectNear(player);
        ToolServer.tick(player);
    }

    private static void scan(ServerPlayer player, State s, boolean force) {
        int[] counts = new int[KINDS];
        int pieces = 0;
        Inventory inv = player.getInventory();
        for (int i = 0, n = inv.getContainerSize(); i < n; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof PassiveItem item) {
                counts[item.passive().ordinal()] += stack.getCount();
            } else if (stack.is(ItemModule.HEART_PIECE.get())) {
                pieces += stack.getCount();
            } else if (stack.is(ItemModule.TOKEN_COIN.get())) {
                Tokens.add(player, stack.getCount());
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        Hearts.combinePieces(player, pieces);
        if (!force && Arrays.equals(counts, s.counts)) return;
        for (Passive passive : Passive.values()) {
            int k = passive.ordinal();
            if (!force && counts[k] == s.counts[k]) continue;
            passive.apply(player, counts[k]);
            // Air Gap sets its own modifiers; make the next tick do it again with the new count.
            if (passive == Passive.AIR_GAP) s.airborne = false;
        }
        s.counts = counts;
        Worn.set(player, counts);
    }

    /** Undoes every modifier and drops the state. */
    static void forget(ServerPlayer player) {
        if (STATES.remove(player.getUUID()) == null) return;
        for (Passive passive : Passive.values()) passive.apply(player, 0);
        Worn.clear(player);
        Ensemble.clear(player);
    }

    static void clear() {
        STATES.clear();
    }
}
