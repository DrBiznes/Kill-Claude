package com.killclaude.client.hud;

import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** What the server last said about the run, the party and your own numbers. Client thread only. */
public final class HudState {
    private HudState() {}

    private static final HudPayload NOTHING = new HudPayload(0, false, List.of(), List.of(), HudPayload.Stats.NORMAL);

    private static HudPayload hud = NOTHING;
    private static List<BuildsPayload.Build> builds = List.of();

    static void accept(HudPayload payload) {
        hud = payload;
    }

    static void accept(BuildsPayload payload) {
        builds = payload.builds();
    }

    static void reset() {
        hud = NOTHING;
        builds = List.of();
    }

    static HudPayload hud() {
        return hud;
    }

    public static HudPayload.Stats stats() {
        return hud.stats();
    }

    /** The round the boss is in, from 1, or 0 without a boss. */
    public static int bossRound() {
        for (HudPayload.Fight fight : hud.fights()) if (fight.boss()) return fight.round();
        return 0;
    }

    static @Nullable HudPayload.Fight fight(UUID bar) {
        for (HudPayload.Fight fight : hud.fights()) if (fight.bar().equals(bar)) return fight;
        return null;
    }

    static @Nullable BuildsPayload.Build build(UUID player) {
        for (BuildsPayload.Build build : builds) if (build.id().equals(player)) return build;
        return null;
    }
}
