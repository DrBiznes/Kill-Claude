package com.killclaude.ranch.life;

/** What Fork, Rocket, Storm, Dragon and Black Hole do with their abilities at home, harmless to people and blocks (docs/RANCH.md §9). */
final class Talents {
    private Talents() {}

    static void init() {
        Ideas.group("talents", "their abilities, at play", new ForkTwins(), new RocketRide(), new StormShower(), new DragonMarshmallow(), new BlackHoleTidy());
    }
}
