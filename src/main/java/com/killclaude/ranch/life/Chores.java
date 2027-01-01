package com.killclaude.ranch.life;

/** The chores one can watch: watering, crates, the kitchen, the sewing room, fishing (docs/RANCH.md §9). */
final class Chores {
    private Chores() {}

    static void init() {
        Ideas.group("chores", "chores", new Watering(), new Crates(), new Cooking(), new Modelling(), new Fishing());
    }
}
