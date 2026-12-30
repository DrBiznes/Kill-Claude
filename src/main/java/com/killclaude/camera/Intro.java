package com.killclaude.camera;

import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.FinalBossEntity;
import java.util.Map;

/**
 * How long a boss's film is, in ticks, on both sides (docs/CAMERA.md §4a).
 *
 * @param lead the place without it, while the camera leaves the player
 * @param up   it gets up: its {@code spawn} animation
 * @param hold it stands there, with its name
 */
public record Intro(int lead, int up, int hold) {
    /** Anything else that is filmed gets a branch boss's times. */
    public static Intro of(Filmed filmed) {
        return filmed instanceof BossEntity boss ? of(boss) : new Intro(26, filmed.getUpTicks(), 18);
    }

    public static Intro of(BossEntity boss) {
        return boss instanceof FinalBossEntity ? new Intro(36, boss.getUpTicks(), 24) : new Intro(26, boss.getUpTicks(), 18);
    }

    /** The wind-up each boss is known for, where that isn't its first attack. */
    private static final Map<String, String> POSES = Map.ofEntries(
            Map.entry("stationmaster", "telegraph_whistle"), Map.entry("dockhand", "telegraph_swing"), Map.entry("catherine_wheel", "telegraph_turn"),
            Map.entry("egg_timer", "telegraph_tick"), Map.entry("skipper", "telegraph_anchor"), Map.entry("jack", "telegraph_glove"),
            Map.entry("castle_king", "telegraph_bow"), Map.entry("goalkeeper", "telegraph_slam"), Map.entry("boiler", "telegraph_steam"),
            Map.entry("skater", "telegraph_jump"), Map.entry("concierge", "telegraph_service"), Map.entry("tutorial", "telegraph_pointer"));

    /** The animation it holds while its name is up. */
    public static String pose(BossEntity boss) {
        String named = POSES.get(boss.getType().builtInRegistryHolder().key().location().getPath());
        return named != null ? named : boss.entrancePose();
    }

    public int ticks() {
        return lead + up + hold;
    }
}
