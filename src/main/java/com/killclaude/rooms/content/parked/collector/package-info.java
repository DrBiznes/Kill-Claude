/**
 * Parked: The Collector, the final boss of The Cache, kept for a later world of the sea (docs/ROADMAP.md §3c, docs/BOSSES.md §42 and §43).
 *
 * <p>The Cache left the game in 0.2.2 (james, 2026-12-30), and its last boss went with it at first. Claude designed and built it, model,
 * arms and fight, and james said "You can park the collector too": so it is back, beside the squid and the elevator
 * ({@link com.killclaude.rooms.content.parked.kraken}). An octopus of copper with a diving helmet for a head sits sunk in the floor, and
 * its arms come up round it, each with something it took. Make every hand let go and it heaves itself up, open.
 *
 * <p>No run meets it. It is in no layer's finale, no draw, no unlock, not in the museum or the hub, and the director is told nothing
 * about it ({@code Enemy.parked()}). {@link com.killclaude.rooms.content.parked.collector.CollectorCourt} is the least stage it needs, a
 * bare deck, and the playground starts the fight (WORLDS, THE COLLECTOR). The arena it had, the inside of The Cache's sea chest, was not
 * kept, and neither is its machine to drive in the ending.
 *
 * <p>Where the rest lives, because a boss is registered with the others: the entity and its arm are
 * {@code enemy/boss/CollectorEntity} and {@code CollectorArmEntity} (registered in {@code EnemyEntities}), their renderers
 * {@code enemy/client/CollectorRenderer} and {@code CollectorArmRenderer}, its barrage in {@code enemy/boss/Barrage}, its film in
 * {@code camera/client/Storyboards}, its words in {@code lang/en_us/parked/collector.json}, its models' sources in
 * {@code art/models/collector.bbmodel} and {@code collector_arm.bbmodel}. Two game tests ({@code LastBossGameTests}) and a robot
 * ({@code runRunSelfTest -Pboss=finale/trial_0/trial_1/collector}) keep it working. A world that takes it over names
 * {@link com.killclaude.rooms.content.parked.collector.CollectorCourt#COLLECTOR} in its own {@code finals}, drops {@code parked()} from
 * its entry and the court from {@link com.killclaude.layout.Layers#PARKED}, and gives it a song, a trophy and a keeper's line.
 */
package com.killclaude.rooms.content.parked.collector;
