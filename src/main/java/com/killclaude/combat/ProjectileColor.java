package com.killclaude.combat;

/** The colour language (COMBAT_AND_ITEMS §1.3). Never broken. Ordinals are synced; append only. */
public enum ProjectileColor {
    /** Move out of the way. */
    ORANGE(0xFF8A1E),
    /** Ground wave, jump it. */
    BLUE(0x2E9BFF),
    /** Can be reflected or parried. */
    PURPLE(0xB44DFF),
    /** Floor outline: this area is about to be hit. Telegraphs only, never a projectile. */
    WHITE(0xFFFFFF);

    public final int rgb;

    ProjectileColor(int rgb) {
        this.rgb = rgb;
    }
}
