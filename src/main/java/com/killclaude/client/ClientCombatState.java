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

    /** 0..1 while a hold-to-charge action is charging (Repeater secondary), else 0. Set by the kit client. */
    public static float chargeProgress;
    /** Air jumps the local player has left before landing. Set by the kit client. */
    public static int airJumpsLeft;
    /** Blade combo step last performed (0 = none, 1..3). Set by the kit client for the HUD pips. */
    public static int comboStep;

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
        chargeProgress = 0f;
        airJumpsLeft = 0;
        comboStep = 0;
    }
}
