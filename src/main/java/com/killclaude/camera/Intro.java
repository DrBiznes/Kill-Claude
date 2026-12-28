package com.killclaude.camera;

import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.FinalBossEntity;

/**
 * How long a boss's film is, in ticks, on both sides (docs/CAMERA.md §4a).
 *
 * @param lead the place without it, while the camera leaves the player
 * @param up   it gets up: its {@code spawn} animation
 * @param hold it stands there, with its name
 */
public record Intro(int lead, int up, int hold) {
    public static Intro of(BossEntity boss) {
        return boss instanceof FinalBossEntity ? new Intro(36, boss.getUpTicks(), 24) : new Intro(26, boss.getUpTicks(), 18);
    }

    public int ticks() {
        return lead + up + hold;
    }
}
