package com.killclaude.items;

import com.killclaude.combat.Luck;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.items.ItemServer.State;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.ProcPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Tells a player's HUD that one of their items just did something (HUD_AND_UI §2f). Call it every time it does: what goes off
 * with every bullet is sent a few times a second at most. Items that only change a number have no moment and never call it.
 */
public final class ProcFeed {
    private ProcFeed() {}

    /** Ticks between two of the same item. Its tile stays much longer, so that it reads as one that keeps going. */
    static final int EVERY = 5;

    /** Nothing for an item they don't carry, such as a move that a branch only lends them. */
    public static void show(ServerPlayer player, Passive passive) {
        State s = ItemServer.state(player);
        if (s == null || s.counts[passive.ordinal()] == 0) return;
        int now = ItemServer.now(player);
        if (now < s.showAgainAt[passive.ordinal()]) return;
        s.showAgainAt[passive.ordinal()] = now + EVERY;
        KcNetwork.sendToPlayer(player, new ProcPayload(passive.ordinal()));
        // It has no moment but this one: a roll that only its second try won.
        // With a fast gun that is often: the bell and the cherries once a second.
        if (passive == Passive.CHERRY_PICK && now >= s.cherryFxAt) {
            s.cherryFxAt = now + 20;
            ItemFx.cherry(player);
            KitFx.sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 1.6f);
        }
        if (passive == Passive.LUCKY_SEED || passive == Passive.HIGH_CONFIDENCE || passive == Passive.TOKEN_LIMIT) moment(player, s, passive, now);
    }

    /** What the rolls of this tick are about, for the sign that goes on it. It only shows. */
    public static void about(ServerPlayer player, LivingEntity on) {
        State s = ItemServer.state(player);
        if (s == null) return;
        s.rollOn = on;
        s.rollAt = ItemServer.now(player);
    }

    /** A roll that only this item won: its flash on the worn model, and its mark on the enemy if the roll was about one. */
    private static void moment(ServerPlayer player, State s, Passive passive, int now) {
        if (now < s.momentAt[passive.ordinal()]) return;
        // Crits come often: the Rare one once a second, the others twice.
        s.momentAt[passive.ordinal()] = now + (passive == Passive.TOKEN_LIMIT ? 20 : 10);
        ItemFx.spot(player, passive, passive == Passive.TOKEN_LIMIT);
        if (s.rollAt == now && s.rollOn != null) ItemFx.mark(player, passive, s.rollOn);
    }

    /** A roll came out below {@code chance} with luck. If it would have missed without, that was the item the luck is from. */
    public static void lucky(ServerPlayer player, double roll, double chance) {
        Passive item = luckBehind(roll, chance, seeds(player));
        if (item != null) show(player, item);
    }

    /** The same for a crit: beyond what everyone has, it was High Confidence, then the Token Limit, then luck. */
    public static void crit(ServerPlayer player, double roll, double chance) {
        State s = ItemServer.state(player);
        if (s == null) return;
        double confidence = Passive.HIGH_CONFIDENCE.strength(s.counts[Passive.HIGH_CONFIDENCE.ordinal()]) * ItemTuning.CONFIDENCE_CRIT;
        double limit = Specials.limitCrit(player, Passive.TOKEN_LIMIT.strength(s.counts[Passive.TOKEN_LIMIT.ordinal()]));
        Passive item = critBehind(roll, chance, confidence, limit, seeds(player));
        if (item != null) show(player, item);
    }

    public static boolean shownForTest(ServerPlayer player, Passive passive) {
        State s = ItemServer.state(player);
        return s != null && s.showAgainAt[passive.ordinal()] > 0;
    }

    private static double seeds(ServerPlayer player) {
        return Passive.LUCKY_SEED.strength(ItemServer.count(player, Passive.LUCKY_SEED)) * ItemTuning.SEED_LUCK;
    }

    /** Null when it needed no luck. */
    static @Nullable Passive luckBehind(double roll, double chance, double seeds) {
        if (roll < chance) return null;
        return roll < Luck.chance(chance, seeds) ? Passive.LUCKY_SEED : Passive.CHERRY_PICK;
    }

    static @Nullable Passive critBehind(double roll, double chance, double confidence, double limit, double seeds) {
        if (roll < chance - confidence - limit) return null;
        if (roll < chance - limit) return Passive.HIGH_CONFIDENCE;
        return roll < chance ? Passive.TOKEN_LIMIT : luckBehind(roll, chance, seeds);
    }
}
