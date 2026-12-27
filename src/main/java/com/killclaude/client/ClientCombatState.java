package com.killclaude.client;

import com.killclaude.combat.ActionSlot;

/**
 * Client mirror of the local player's combat state. Written by payload handlers and the kit's
 * client code, read by the HUD. Client thread only. Health is NOT here: read
 * {@code player.getHealth()/getMaxHealth()}, which the combat core keeps equal to combat HP.
 */
public final class ClientCombatState {
    private ClientCombatState() {}

    private static final int SLOTS = ActionSlot.values().length;
    private static final int[] cooldownTotal = new int[SLOTS];
    private static final int[] cooldownRemaining = new int[SLOTS];

    /** Air jumps the local player has left before landing. Set by the kit client. */
    public static int airJumpsLeft;
    /** Blade combo step last performed (0 = none, 1..3). Set by the kit client for the HUD pips. */
    public static int comboStep;

    // ---- Movement (server-synced ownership; context computed each tick by the kit client) ----
    /** Air jumps per airtime, from the server's Stat.AIR_JUMPS. */
    public static int airJumpsMax = 1;
    /** A jump press this tick already went into something else (off a Hookshot rope). Cleared by the kit client. */
    public static boolean jumpTaken;
    /** On a Hookshot rope or gliding off one: the Hookshot decides the speed, the double jump's momentum stays out. */
    public static boolean roped;
    /** Tail Calls carried ({@code combat/Momentum}). */
    public static int tailCalls;
    /** The moves this player has, from an item or lent by a branch: {@code Move.bit()} mask. */
    public static int moveMask;
    /** True on the ticks where pressing the move's input would perform it. */
    public static boolean wallKickReady;
    public static boolean slamReady;
    public static boolean leapReady;
    /** Blocks between the feet and the floor while airborne (capped), 0 on the ground. */
    public static double heightAboveFloor;
    /** Leap cooldown, 0 = ready, 1 = just used. */
    public static float leapCooldown;
    /** Ticks a Leap takes to come back; fewer with more copies. */
    public static int leapCooldownTicks = 1;

    public static void setMoves(int mask, int airJumps, int tails, int leapTicks) {
        leapCooldownTicks = Math.max(1, leapTicks);
        tailCalls = tails;
        moveMask = mask;
        airJumpsMax = Math.max(0, airJumps);
    }

    public static void setCooldown(ActionSlot slot, int totalTicks, int remainingTicks) {
        cooldownTotal[slot.ordinal()] = Math.max(totalTicks, 0);
        cooldownRemaining[slot.ordinal()] = Math.max(remainingTicks, 0);
    }

    /** 0 = ready, 1 = just started. */
    public static float cooldownFraction(ActionSlot slot, float partialTick) {
        int total = cooldownTotal[slot.ordinal()];
        int remaining = cooldownRemaining[slot.ordinal()];
        if (total <= 0 || remaining <= 0) return 0f;
        return Math.min(1f, Math.max(0f, (remaining - partialTick) / total));
    }

    public static int cooldownRemainingTicks(ActionSlot slot) {
        return cooldownRemaining[slot.ordinal()];
    }

    /** Called once per client tick by KillClaudeClient. */
    public static void tick() {
        for (int i = 0; i < SLOTS; i++) {
            if (cooldownRemaining[i] > 0) cooldownRemaining[i]--;
        }
    }

    public static void reset() {
        for (int i = 0; i < SLOTS; i++) {
            cooldownTotal[i] = 0;
            cooldownRemaining[i] = 0;
        }
        airJumpsLeft = 0;
        comboStep = 0;
        airJumpsMax = 1;
        moveMask = 0;
        wallKickReady = false;
        slamReady = false;
        leapReady = false;
        roped = false;
        tailCalls = 0;
        heightAboveFloor = 0;
        leapCooldown = 0;
    }
}
