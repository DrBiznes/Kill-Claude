package com.killclaude.ranch.life;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The animations that only pets at home have. They are written by {@code art/scripts/subagents.py}. A loop needs no line here:
 * float, swim, dance, dance_spin, sing, stir, pour, knead, fish, steer, sit, haul, cheer, guard, flail, roll, doze, hide, march, climb, balance, sneak, and
 * idle, move, fly, ride of every Subagent.
 */
public final class Moves {
    private Moves() {}

    /** Those played once, for {@link HomePet#act}, besides the ones every Subagent has: wave, spin, shoot, launch, cast, give, up, hurt, ready, no, and one named after each kind. */
    public static final List<String> ONCE = List.of("flip", "backflip", "twist", "punch", "duck", "knocked", "bow", "throw", "heave",
            "whistle", "shake", "clap", "laugh", "trip", "point", "shrug", "gulp");

    static final Map<String, RawAnimation> LOOPS = new ConcurrentHashMap<>();
}
