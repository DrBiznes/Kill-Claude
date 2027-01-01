package com.killclaude.client.hud;

import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import com.killclaude.net.RunStatusPayload;
import java.util.List;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** What the server last said about the run, the party and your own numbers. Client thread only. */
public final class HudState {
    private HudState() {}

    private static final HudPayload NOTHING = new HudPayload(0, false, List.of(), List.of(), HudPayload.Stats.NORMAL);

    private static HudPayload hud = NOTHING;
    private static @Nullable RunStatusPayload run;
    private static long heard;
    private static List<BuildsPayload.Build> builds = List.of();

    static void accept(HudPayload payload) {
        hud = payload;
    }

    static void accept(BuildsPayload payload) {
        builds = payload.builds();
    }

    private static @Nullable Component errand;

    /** What a new player has to do next in the hub, where there is no run to say it (world/hub/opening). Null for nothing. */
    public static void errand(@Nullable Component next) {
        errand = next;
    }

    public static @Nullable Component errand() {
        return errand;
    }

    static void reset() {
        hud = NOTHING;
        builds = List.of();
        run = null;
    }

    static void accept(RunStatusPayload payload) {
        run = payload;
        heard = Util.getMillis();
    }

    /** How the run stands, or null while there is none. */
    static @Nullable RunStatusPayload run() {
        // It comes every second. A game that stands still sends nothing, and then it stays as it was.
        if (Minecraft.getInstance().isPaused()) heard = Util.getMillis();
        return Util.getMillis() - heard > 5000 ? null : run;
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
