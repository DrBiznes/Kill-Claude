package com.killclaude.ranch.life;

/** What they do on the trampolines and the sparring stage (docs/RANCH.md §9). */
final class Yards {
    private Yards() {}

    static void init() {
        Ideas.group("play", "on the play things", new Trampolining(), new Springboard(), new Bout());
    }
}
