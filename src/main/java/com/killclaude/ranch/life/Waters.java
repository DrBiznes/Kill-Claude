package com.killclaude.ranch.life;

/** What they do in and round the pool, and on the train (docs/RANCH.md §9). */
final class Waters {
    private Waters() {}

    static void init() {
        Ideas.group("play", "on the play things", new Floating(), new WaterFight(), new Cannonball(), new PoolSlide(), new Train());
    }
}
