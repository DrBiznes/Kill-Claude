package com.killclaude.world.hub.opening;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How much of the opening a player has had. It never comes twice.
 *
 * @param met     Claude has said hello at the landing, so the letter has done its work
 * @param walked  they have been to the gate with him
 * @param arrived in the first world
 */
public record Seen(boolean met, boolean walked, boolean arrived) {
    public static final Seen NONE = new Seen(false, false, false), ALL = new Seen(true, true, true);

    public static final ProfilePart<Seen> PART = new ProfilePart<>("opening", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("met", false).forGetter(Seen::met),
            Codec.BOOL.optionalFieldOf("walked", false).forGetter(Seen::walked),
            Codec.BOOL.optionalFieldOf("arrived", false).forGetter(Seen::arrived)).apply(i, Seen::new)), NONE);

    Seen withMet() {
        return new Seen(true, walked, arrived);
    }

    Seen withWalked() {
        return new Seen(true, true, arrived);
    }

    Seen withArrived() {
        return new Seen(met, walked, true);
    }
}
