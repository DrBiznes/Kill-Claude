package com.killclaude.stats;

import com.killclaude.combat.DamageEvent;
import com.killclaude.run.save.Saved;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** What one player did in a run, place by place. */
public final class PlayerStats {
    static final String AIR = "air";

    /** P1 to P4, in the order they came. The only name they have in a file. */
    @Saved(RunStats.PART)
    public final String tag;
    /** By layer and place, as in {@code 1/greenhouse}. */
    @Saved(RunStats.PART)
    final Map<String, Tally> places = new LinkedHashMap<>();

    PlayerStats(String tag) {
        this.tag = tag;
    }

    Tally at(String place) {
        return places.computeIfAbsent(place, p -> new Tally());
    }

    /** Over all places, by name. */
    public Map<String, Double> of(Measure measure) {
        Map<String, Double> out = new TreeMap<>();
        for (Tally tally : places.values()) tally.of(measure).forEach((name, much) -> out.merge(name, much, Double::sum));
        return out;
    }

    public double sum(Measure measure) {
        double sum = 0;
        for (Tally tally : places.values()) sum += tally.sum(measure);
        return sum;
    }

    public int kills(DamageEvent.Kind kind) {
        return killsBy(kind.name().toLowerCase(Locale.ROOT));
    }

    /** Enemies killed while off the ground. */
    public int airKills() {
        return killsBy(AIR);
    }

    public int allKills() {
        return (int) sum(Measure.KILLS);
    }

    public int downs() {
        return (int) sum(Measure.DOWNS);
    }

    private int killsBy(String name) {
        double sum = 0;
        for (Tally tally : places.values()) sum += tally.of(Measure.KILLS_BY).getOrDefault(name, 0.0);
        return (int) sum;
    }
}
