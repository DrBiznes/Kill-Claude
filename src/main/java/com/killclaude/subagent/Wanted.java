package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** The kind a player is after, picked at the ranch (docs/SUBAGENTS.md §4), or empty. */
public record Wanted(String kind) {
    public static final Wanted NONE = new Wanted("");

    public static final ProfilePart<Wanted> PART = new ProfilePart<>("subagent_wanted", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("kind", "").forGetter(Wanted::kind)).apply(i, Wanted::new)), NONE);
}
