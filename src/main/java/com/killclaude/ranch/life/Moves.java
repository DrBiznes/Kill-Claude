package com.killclaude.ranch.life;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import software.bernie.geckolib.animation.RawAnimation;

/** The animations that only pets at home have. They are written by {@code art/scripts/subagents.py}. A loop needs no line here. */
final class Moves {
    private Moves() {}

    /** Those played once, for {@link HomePet#act}. */
    static final List<String> ONCE = List.of();

    static final Map<String, RawAnimation> LOOPS = new ConcurrentHashMap<>();
}
