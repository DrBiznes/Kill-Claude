package com.killclaude.stats;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/** Sums, by measure and name. */
final class Tally {
    private final Map<Measure, Map<String, Double>> sums = new EnumMap<>(Measure.class);

    void add(Measure measure, String name, double much) {
        if (much != 0 && Double.isFinite(much)) sums.computeIfAbsent(measure, m -> new TreeMap<>()).merge(name, much, Double::sum);
    }

    Map<String, Double> of(Measure measure) {
        return sums.getOrDefault(measure, Map.of());
    }

    double sum(Measure measure) {
        double sum = 0;
        for (double much : of(measure).values()) sum += much;
        return sum;
    }

    JsonObject toJson() {
        JsonObject out = new JsonObject();
        sums.forEach((measure, names) -> {
            JsonObject one = new JsonObject();
            names.forEach((name, much) -> one.addProperty(name, Math.round(much * 10) / 10.0));
            out.add(measure.id, one);
        });
        return out;
    }

    CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        sums.forEach((measure, names) -> {
            CompoundTag one = new CompoundTag();
            names.forEach(one::putDouble);
            tag.put(measure.id, one);
        });
        return tag;
    }

    static Tally fromTag(CompoundTag tag) {
        Tally out = new Tally();
        for (Measure measure : Measure.values()) {
            CompoundTag one = tag.getCompound(measure.id);
            for (String name : one.getAllKeys()) out.add(measure, name, one.getDouble(name));
        }
        return out;
    }
}
