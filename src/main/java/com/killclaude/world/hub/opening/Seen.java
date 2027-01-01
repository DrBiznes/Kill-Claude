package com.killclaude.world.hub.opening;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * How much of the opening a player has had. It never comes twice.
 *
 * @param met     Claude has said hello at the landing, so his message has done its work
 * @param walked  he has told them the plan at the gate: the walk through the hub is over
 * @param arrived in the first world, as saves before 0.2.3 have it
 * @param worlds  the worlds whose local has stopped him in front of them
 * @param briefed they have met him at the practice chest and been sent to the ranch
 */
public record Seen(boolean met, boolean walked, boolean arrived, List<String> worlds, boolean briefed) {
    public static final Seen NONE = new Seen(false, false, false, List.of(), false);

    public static final ProfilePart<Seen> PART = new ProfilePart<>("opening", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("met", false).forGetter(Seen::met),
            Codec.BOOL.optionalFieldOf("walked", false).forGetter(Seen::walked),
            Codec.BOOL.optionalFieldOf("arrived", false).forGetter(Seen::arrived),
            Codec.STRING.listOf().optionalFieldOf("worlds", List.of()).forGetter(Seen::worlds),
            Codec.BOOL.optionalFieldOf("briefed", false).forGetter(Seen::briefed)).apply(i, Seen::new)), NONE);

    /** Whether they have had the talk on first coming to this world. */
    public boolean arrived(String world) {
        return worlds.contains(world) || arrived && world.equals("terraces");
    }

    Seen withMet() {
        return new Seen(true, walked, arrived, worlds, briefed);
    }

    Seen withWalked() {
        return new Seen(true, true, arrived, worlds, true);
    }

    Seen withBriefed() {
        return new Seen(true, walked, arrived, worlds, true);
    }

    Seen withArrived(String world) {
        if (worlds.contains(world)) return this;
        List<String> all = new ArrayList<>(worlds);
        all.add(world);
        return new Seen(met, walked, arrived, List.copyOf(all), briefed);
    }
}
