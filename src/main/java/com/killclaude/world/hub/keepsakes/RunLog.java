package com.killclaude.world.hub.keepsakes;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The lighthouse keeper's log: a line for each run that is over, the newest first.
 *
 * @param total every run there ever was. Only the last {@value #KEPT} are kept in full
 */
public record RunLog(int total, List<Entry> entries) {
    static final int KEPT = 40;
    private static final int MOST = 1_000_000;

    public enum End { WON, LOST, LEFT }

    /**
     * @param world    the id of the last world it got to
     * @param layer    which one that was, from 1
     * @param by       the enemy or thing that brought this player down most often, or empty
     * @param finished as in {@link System#currentTimeMillis}
     */
    public record Entry(String world, int layer, End end, int seconds, int kills, int downs, String by, int party, long finished) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("world").forGetter(Entry::world),
                Codec.INT.optionalFieldOf("layer", 1).forGetter(Entry::layer),
                Codec.INT.fieldOf("end").xmap(n -> End.values()[Math.clamp(n, 0, End.values().length - 1)], End::ordinal).forGetter(Entry::end),
                Codec.INT.optionalFieldOf("seconds", 0).forGetter(Entry::seconds),
                Codec.INT.optionalFieldOf("kills", 0).forGetter(Entry::kills),
                Codec.INT.optionalFieldOf("downs", 0).forGetter(Entry::downs),
                Codec.STRING.optionalFieldOf("by", "").forGetter(Entry::by),
                Codec.INT.optionalFieldOf("party", 1).forGetter(Entry::party),
                Codec.LONG.optionalFieldOf("finished", 0L).forGetter(Entry::finished)).apply(i, Entry::new));

        public Entry {
            layer = Math.clamp(layer, 1, 99);
            seconds = Math.clamp(seconds, 0, MOST);
            kills = Math.clamp(kills, 0, MOST);
            downs = Math.clamp(downs, 0, MOST);
            if (!ProfilePart.isId(by)) by = "";
            party = Math.clamp(party, 1, 99);
            finished = Math.max(0, finished);
        }
    }

    public static final RunLog NONE = new RunLog(0, List.of());

    public static final ProfilePart<RunLog> PART = new ProfilePart<>("run_log", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("total").forGetter(RunLog::total),
            Entry.CODEC.listOf().fieldOf("entries").forGetter(RunLog::entries)).apply(i, RunLog::new)), NONE);

    public RunLog {
        entries = entries.stream().filter(e -> ProfilePart.isId(e.world())).limit(KEPT).toList();
        total = Math.clamp(total, entries.size(), MOST);
    }

    public RunLog with(Entry entry) {
        List<Entry> next = new ArrayList<>(entries);
        next.addFirst(entry);
        return new RunLog(total + 1, next);
    }

    /** On the server. */
    static void write(UUID player, Entry entry) {
        Profiles.change(player, PART, log -> log.with(entry));
    }
}
