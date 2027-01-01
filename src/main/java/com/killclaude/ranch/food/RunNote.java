package com.killclaude.ranch.food;

import com.killclaude.ranch.RanchTuning;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * What one run has to do with one player's food, in their {@link Pantry}, so that every change and the note of it are one.
 *
 * @param branches what they finished in it, over all its layers: the first ones, as many as count
 * @param grown    how often their garden has grown for it already
 * @param served   whether it has been asked for their dishes. It gets the same ones each time it asks again
 * @param kept     whether there was a save of it after that. A run that broke down before has eaten nothing
 */
public record RunNote(UUID run, List<String> branches, int grown, boolean served, boolean kept, Optional<Plate> meal, Optional<Plate> treat) {
    private static final int LONGEST = 80;

    static final Codec<RunNote> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("run").forGetter(RunNote::run),
            Codec.STRING.listOf().optionalFieldOf("branches", List.of()).forGetter(RunNote::branches),
            Codec.INT.optionalFieldOf("grown", 0).forGetter(RunNote::grown),
            Codec.BOOL.optionalFieldOf("served", false).forGetter(RunNote::served),
            Codec.BOOL.optionalFieldOf("kept", false).forGetter(RunNote::kept),
            Plate.CODEC.optionalFieldOf("meal").forGetter(RunNote::meal),
            Plate.CODEC.optionalFieldOf("treat").forGetter(RunNote::treat)).apply(i, RunNote::new));

    public RunNote {
        branches = branches.stream().filter(one -> one.length() <= LONGEST).distinct().limit(RanchTuning.GROWS_MOST).toList();
        grown = Math.clamp(grown, 0, RanchTuning.GROWS_MOST);
    }

    static RunNote of(UUID run) {
        return new RunNote(run, List.of(), 0, false, false, Optional.empty(), Optional.empty());
    }

    RunNote finished(String branch) {
        List<String> next = new ArrayList<>(branches);
        next.add(branch);
        return new RunNote(run, next, grown, served, kept, meal, treat);
    }

    /** How often the garden still has to grow for it. */
    int due() {
        return Math.max(0, branches.size() - grown);
    }

    RunNote paid() {
        return new RunNote(run, branches, Math.max(grown, branches.size()), served, kept, meal, treat);
    }

    RunNote serve(Optional<Plate> meal, Optional<Plate> treat) {
        return new RunNote(run, branches, grown, true, kept, meal, treat);
    }

    RunNote saved() {
        return new RunNote(run, branches, grown, served, true, meal, treat);
    }

    /** As if it had never asked. */
    RunNote unserved() {
        return new RunNote(run, branches, grown, false, false, Optional.empty(), Optional.empty());
    }
}
