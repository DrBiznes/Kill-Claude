package com.killclaude.combat.thrown;

/** Numbers for the weapons one throws. Mirrored in docs/m1b/arsenal.md §4c; change both together. */
public final class ThrownTuning {
    private ThrownTuning() {}

    // Cherry Picks: many small ones that stay where they hit, and all of them back at once.
    public static final double PICK_DAMAGE = 9, PICK_BACK_DAMAGE = 5;
    public static final double PICK_SPEED = 2.2, PICK_GRAVITY = 0.012, PICK_BACK_SPEED = 1.7, PICK_WIDE = 0.25, PICK_BACK_WIDE = 0.45;
    public static final int PICK_COOLDOWN = 6, PICK_BACK_COOLDOWN = 10;
    /** So many are out at most: one more and the oldest is gone. They lie there for so long. */
    public static final int PICKS = 12, PICK_LIFE = 400;

    // Throw Exception, a javelin: the longer you aim, the farther and harder.
    public static final double JAVELIN_DAMAGE = 20, JAVELIN_FULL_DAMAGE = 54;
    public static final double JAVELIN_SPEED = 1.7, JAVELIN_FULL_FASTER = 1.75, JAVELIN_GRAVITY = 0.025, JAVELIN_WIDE = 0.35;
    public static final int JAVELIN_AIM = 20, JAVELIN_COOLDOWN = 12, JAVELIN_STAYS = 50;
    /** Up and back, and three in a fan from up there. */
    public static final double VAULT_BACK = 0.75, VAULT_UP = 0.72, VAULT_FAN = 11;
    public static final int VAULT_THROWS = 6, VAULT_RECHARGE = 160;
}
