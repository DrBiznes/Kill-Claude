package com.killclaude.ranch.life;

/** What they do together, and the rare moments (docs/RANCH.md §9). */
final class Friends {
    private Friends() {}

    static void init() {
        Ideas.group("together", "together, and rare", new SideBySide(), new Copycat(), new March(), new Singalong(), new EverybodyDances(), new ThroughTheRoof());
    }
}
