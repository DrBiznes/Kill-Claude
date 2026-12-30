package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.items.worn.Worn;
import com.killclaude.items.fx.ItemFx;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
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
        /** Backport: HP a second, and for how long. */
        double mend;
        int mendTicks;
        int hotTicks;
        int sparedUntil = Integer.MIN_VALUE;
        /** Backoff Anklet: hits in a row that made the next one smaller. */
        int backoff;
        // Circuit Breaker and Failover Necklace: when they work again, whether that is still to be announced, and how long the shield lasts.
        int breakerReadyAt = Integer.MIN_VALUE;
        boolean breakerWaits;
        int failoverReadyAt = Integer.MIN_VALUE;
        boolean failoverWaits;
        int shieldTicks;
        int lastHurt = Integer.MIN_VALUE / 2;
        int heartbeatTicks;
        int hits;
        int fineTarget = -1;
        int fineHits;
        int fineTick;
        /** Quick Draw: when they last hit something themselves, and whether that tick's hits are the quick one. */
        int drawTick = Integer.MIN_VALUE / 2;
        boolean drawn;
        // Attention Head: whom it has been looking at, how many shots in a row, when last, and ticks until it looks again.
        int gazeTarget = -1;
        int gazeShots;
        int gazeTick;
        int gazeWait;
        /** Positive Feedback: crits in a row that count, and until when. */
        int feedback;
        int feedbackTicks;
        /** When the HUD may be told of each item again: {@link ProcFeed}. */
        final int[] showAgainAt = new int[KINDS];
        /** Backprop: what the next hit gives back. */
        double stored;
        /** The two bands: when each works again. Broadcast Storm: until when it goes on, and until when it rests. */
        int warmReadyAt = Integer.MIN_VALUE;
        int coldReadyAt = Integer.MIN_VALUE;
        int stormUntil = Integer.MIN_VALUE;
        int stormRestsUntil = Integer.MIN_VALUE;
        // The first wave of items 2.0 (Wave): own hits counted for Static Charge, when Unit Test heals again, how long Cache Hit's
        // hearts stay, and whether Exception Handler and Hang Time are on.
        int staticHits;
        int testReadyAt = Integer.MIN_VALUE;
        int cacheTicks;
        boolean low;
        boolean hanging;
        // The second wave (Wave2). Last Token: until when the last shot is still in the air, and the tick it struck in. Recursion:
        // until when hits are a spell's that casts again. Swings counted for Follow-Through. Under Load: enemies near, as last
        // applied. Package Manager: the most different items they have had, -1 before the first look.
        int tokenUntil = Integer.MIN_VALUE;
        int tokenTick = -1;
        int recurUntil = Integer.MIN_VALUE;
        int swings;
        /** When Critical Path's starburst may show again. */
        int critFxAt = Integer.MIN_VALUE;
        int cherryFxAt = Integer.MIN_VALUE;
        /** For the signs of luck and crits: who the last rolls were about, when, and when each may show again. */
        LivingEntity rollOn;
        int rollAt = Integer.MIN_VALUE;
        final int[] momentAt = new int[Passive.values().length];
        int load = -1;
        int kindsMost = -1;
        /** Blast Radius: when its ring may be drawn again. */
        int blastRingAt = Integer.MIN_VALUE;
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
        boolean fresh = fresh(player, s);
        PackRules.tidy(player);
        scan(player, s, fresh);
        if (!player.isAlive()) return;

        if (s.healToFullTicks > 0) {
            s.healToFullTicks--;
            Combat.api().heal(player, player.getMaxHealth() - player.getHealth(), "heart_container");
        }
        if (!player.isSpectator()) Hotfix.takeIn(player);
        HotfixPassives.tick(player, s);
        PassiveTriggers.tick(player, s);
        Specials.tick(player, s);
        if (!player.isSpectator()) Tokens.collectNear(player);
        ToolServer.tick(player);
    }

    /** @return whether this is another body than last time, which has nothing of ours on it yet */
    private static boolean fresh(ServerPlayer player, State s) {
        if (s.body == player) return false;
        s.body = player;
        s.airborne = false;
        s.peakY = player.getY();
        Hearts.apply(player);
        Tokens.sync(player);
        return true;
    }

    /** What is in the inventory works at once, max health included, instead of over the next two ticks. */
    static void applyNow(ServerPlayer player) {
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        fresh(player, s);
        scan(player, s, true);
        Combat.api().syncMaxHealth(player);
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
            if (passive == Passive.EXCEPTION_HANDLER) s.low = false;
            if (passive == Passive.HANG_TIME) s.hanging = false;
            if (passive == Passive.UNDER_LOAD) s.load = -1;
        }
        // The chance to save a round is an attribute on the player, so luck has to be worked into it again.
        if (force || counts[Passive.LUCKY_SEED.ordinal()] != s.counts[Passive.LUCKY_SEED.ordinal()] || counts[Passive.CHERRY_PICK.ordinal()] != s.counts[Passive.CHERRY_PICK.ordinal()]) Passive.RETRY.apply(player, counts[Passive.RETRY.ordinal()]);
        s.counts = counts;
        Worn.set(player, counts);
    }

    /** Undoes every modifier and drops the state. */
    static void forget(ServerPlayer player) {
        if (STATES.remove(player.getUUID()) == null) return;
        for (Passive passive : Passive.values()) passive.apply(player, 0);
        Worn.clear(player);
        ItemFx.aura(player, false, false);
    }

    static void clear() {
        STATES.clear();
    }
}
