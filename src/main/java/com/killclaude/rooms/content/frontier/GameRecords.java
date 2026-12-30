package com.killclaude.rooms.content.frontier;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * A player's best in each heat of The Derby and each round of Few-Shot, kept for good in their profile (README §5, "Scores are
 * kept"; docs/dev/PROFILE.md). A heat's is a time in ticks, where less is better; a round's is a score, where more is.
 */
public record GameRecords(Map<String, Integer> best) {
    private static final int MAX = 32, MOST = 10_000_000;

    public static final GameRecords NONE = new GameRecords(Map.of());
    public static final ProfilePart<GameRecords> PART = new ProfilePart<>("frontier_records", 1, Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(GameRecords::new, GameRecords::best), NONE);

    public GameRecords {
        Map<String, Integer> fine = new TreeMap<>();
        best.forEach((id, value) -> {
            if (ProfilePart.isId(id) && fine.size() < MAX) fine.put(id, Math.clamp(value, 0, MOST));
        });
        best = Collections.unmodifiableMap(fine);
    }

    public static String heat(int heat) {
        return "derby_heat_" + heat;
    }

    public static String round(int round) {
        return "few_shot_round_" + round;
    }

    private static boolean lessWins(String id) {
        return id.startsWith("derby");
    }

    /** With this result, if it is better than what was there. */
    GameRecords with(String id, int value) {
        Integer was = best.get(id);
        if (was != null && (lessWins(id) ? was <= value : was >= value)) return this;
        Map<String, Integer> more = new TreeMap<>(best);
        more.put(id, value);
        return new GameRecords(more);
    }

    /** Somebody made this: into their profile, if it is their best. */
    public static void made(ServerPlayer player, String id, int value) {
        Profiles.change(player, PART, records -> records.with(id, value));
    }

    /** The best of those who are here. @return {name, value} or null if none of them has one */
    public static @Nullable Object[] bestOf(Collection<ServerPlayer> players, String id) {
        Object[] out = null;
        for (ServerPlayer player : players) {
            Integer value = Profiles.ready(player) ? Profiles.get(player, PART).best().get(id) : null;
            if (value != null && (out == null || (lessWins(id) ? value < (int) out[1] : value > (int) out[1]))) out = new Object[] {player.getGameProfile().getName(), value};
        }
        return out;
    }
}
