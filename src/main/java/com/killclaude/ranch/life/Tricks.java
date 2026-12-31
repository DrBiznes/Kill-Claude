package com.killclaude.ranch.life;

/** What Delivery, Sawblade, Parry, Sprout and Search do with their abilities at home, harmless to people and blocks (docs/RANCH.md §9). */
final class Tricks {
    private Tricks() {}

    static void init() {
        Ideas.group("talents", "their abilities, at play", new Firewood(), new Serves(), new HideAndSeek(), new PondMachine(), new FlowerNap());
    }
}
