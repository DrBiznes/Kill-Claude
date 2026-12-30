package com.killclaude.rooms.content.onboarding;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.onboarding.built.clock.ClockTower;
import com.killclaude.rooms.content.onboarding.built.playhouse.Playhouse;
import com.killclaude.rooms.content.onboarding.hidden.containment.Containment;
import com.killclaude.rooms.content.onboarding.hidden.firework.FireworkShed;
import com.killclaude.rooms.content.onboarding.hidden.line_of_sight.LineOfSight;
import com.killclaude.rooms.content.onboarding.hidden.load_test.LoadTest;
import com.killclaude.rooms.content.onboarding.hidden.moving_parts.MovingParts;
import com.killclaude.rooms.level.Levels;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Layer 1, The Terraces (docs/layers/onboarding/README.md). A new branch also needs its front on the map ({@link BranchFronts}) and its text. */
public final class Onboarding {
    private Onboarding() {}

    public static final Layer LAYER = new Layer("terraces",
            List.of(new Spot("tower", List.of("drop_tower", ClockTower.ID)), new Spot("house", List.of("greenhouse", Playhouse.ID))),
            Terraces::build,
            List.of(
                    new Wing("moving_parts", MovingParts::build, KcIds.STATIONMASTER, Blocks.LIGHT_BLUE_WOOL, 0x7FC8F0,
                            "A garden railway. Decks, lifts and a turntable that keep moving over a drop. Boss: the Stationmaster, hit from behind."),
                    new Wing("containment", Containment::build, KcIds.HALL_MONITOR, Blocks.PINK_WOOL, 0xF29AB8,
                            "A walled playground. Locked rooms full of enemies, little jumping. Boss: the Hall Monitor, who runs into posts."),
                    new Wing("load_test", LoadTest::build, KcIds.DOCKHAND, Blocks.YELLOW_WOOL, 0xF7D04A,
                            "A quay warehouse. Push heavy crates onto plates. Boss: the Dockhand, who throws crates."),
                    new Wing("line_of_sight", LineOfSight::build, KcIds.STARGAZER, Blocks.PURPLE_WOOL, 0xA66BE0,
                            "An observatory in a cliff. Swing over gaps with the Hookshot. Boss: the Stargazer, hooked by its handles."),
                    new Wing("drop_tower", null, KcIds.HIGH_STRIKER, Blocks.CYAN_WOOL, 0x35B5B5,
                            "A fairground ride. Climb it, then drop on things. Boss: the High Striker, beaten by falling on its pad."),
                    ClockTower.WING,
                    new Wing("greenhouse", null, KcIds.GARDENER, Blocks.LIME_WOOL, 0x86D43A,
                            "A dome with a round garden in a pond. Valves flood it, and you swim up to thirsty flowers. Boss: the Gardener, hit while it drinks."),
                    Playhouse.WING,
                    // Made from a set's rooms, anew for every run (Layouts).
                    new Wing(FireworkShed.SET.id(), () -> Levels.get(FireworkShed.SET.id()).join(), KcIds.id("party_popper"), Blocks.ORANGE_WOOL, 0xF2913D, FireworkShed.SET.says())),
            List.of(new FinalBoss(KcIds.TUTORIAL, true, (boss, floor, branches) -> TutorialArena.enter((TutorialEntity) boss, floor, branches))),
            Onboarding::mixed);

    /** At least one of the buildings on the map: the tower or the house (docs/ROOMS_AND_PUZZLES.md §3b). */
    private static boolean mixed(Collection<String> dealt) {
        return LAYER.spots().stream().anyMatch(spot -> spot.buildings().stream().anyMatch(dealt::contains));
    }
}
