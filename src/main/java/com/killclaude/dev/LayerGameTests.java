package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunChoices;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a seed picks from a layer, and how one layer follows another. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LayerGameTests {
    private LayerGameTests() {}

    private static final String BATCH = "layers";

    /** Two spots with two buildings each are four maps, and each says what stands on it. The first goes by the layer's own name. */
    @GameTest(template = "empty", batch = BATCH)
    public static void everyCombinationIsAMap(GameTestHelper helper) {
        Layer first = Layers.ALL.getFirst();
        List<List<String>> built = new ArrayList<>();
        Layer two = new Layer("two", List.of(new Layer.Spot("a", List.of("drop_tower", "clock")), new Layer.Spot("b", List.of("greenhouse", "playhouse"))),
                (map, buildings) -> {
                    built.add(buildings);
                    return null;
                }, first.branches(), first.finals());
        helper.assertTrue(two.maps().equals(List.of("two", "two.drop_tower.playhouse", "two.clock.greenhouse", "two.clock.playhouse")), "maps: " + two.maps());
        two.maps().forEach(two::build);
        helper.assertTrue(built.equals(List.of(List.of("drop_tower", "greenhouse"), List.of("drop_tower", "playhouse"), List.of("clock", "greenhouse"), List.of("clock", "playhouse"))),
                "built: " + built);
        Set<String> picked = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) picked.add(two.map(seed));
        helper.assertTrue(picked.size() == 4, "the seed only ever picks " + picked);
        helper.succeed();
    }

    /** The map a run is on is the level it gets, and every name in a layer is a real one. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyLayerIsWhole(GameTestHelper helper) {
        for (List<String> worlds : Layers.ROUTE) for (String id : worlds) helper.assertTrue(Layers.find(id) != null, "no layer " + id);
        for (Layer layer : Layers.ALL) {
            for (Layer.Spot spot : layer.spots()) for (String building : spot.buildings()) {
                helper.assertTrue(Wings.exists(building) && Wings.get(building).building(), layer.id() + ": " + building + " is no building");
            }
            for (Wings.Wing wing : layer.branches()) helper.assertTrue(Wings.get(wing.id()) == wing, wing.id() + " is not in the list of branches");
            Set<Object> wools = new HashSet<>();
            for (Wings.Wing wing : layer.branches()) {
                // Everything a won branch lights up is one of the sixteen dyes (rooms/level/show/Dyed), and a socket is told by its colour.
                helper.assertTrue(wing.wool().defaultBlockState().is(BlockTags.WOOL), wing.id() + "'s wool is " + wing.wool());
                helper.assertTrue(wools.add(wing.wool()), wing.id() + " has the wool of another branch of " + layer.id());
            }
            for (String map : layer.maps()) {
                helper.assertTrue(Layers.ofMap(map) == layer, map + " belongs to two layers");
                helper.assertTrue(Levels.get(map).join().id.equals(map), map + " calls itself " + Levels.get(map).join().id);
                Site site = Levels.get(map).join();
                for (String building : layer.buildings(map)) {
                    helper.assertTrue(site.buildings.containsKey(building) && site.arrivals.containsKey("in_" + building) && site.arrivals.containsKey("gate_" + building), map + ": nobody can get into " + building);
                }
            }
        }
        helper.succeed();
    }

    /** One world for each layer, every world sometimes, and the ending after them. More worlds on one layer change nothing on another. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theSeedPicksTheRoute(GameTestHelper helper) {
        List<List<String>> worlds = List.of(List.of("one"), List.of("two"), List.of("three_a", "three_b")), more = List.of(List.of("one", "other"), List.of("two"), List.of("three_a", "three_b"));
        int first = 0;
        for (long seed = 0; seed < 1000; seed++) {
            List<String> route = Layers.draw(worlds, seed);
            helper.assertTrue(route.size() == 3 && route.equals(Layers.draw(worlds, seed)), "seed " + seed + " draws " + route);
            for (int i = 0; i < 3; i++) helper.assertTrue(worlds.get(i).contains(route.get(i)), "seed " + seed + " draws " + route);
            helper.assertTrue(Layers.draw(more, seed).get(2).equals(route.get(2)), "a new world on layer 1 changes layer 3");
            if (route.get(2).equals("three_a")) first++;
        }
        helper.assertTrue(first > 400 && first < 600, "of 1000 seeds, " + first + " pick the first of two worlds");

        List<String> ending = Layers.ENDING.stream().map(Layer::id).toList();
        RunChoices at = RunChoices.start(Layers.route(5), 5);
        for (int step = 1; step <= Layers.ROUTE.size() + ending.size(); step++) {
            boolean stage = step > Layers.ROUTE.size();
            helper.assertTrue(at.exists() && at.world().stage() == stage && (at.boss() == null) == stage, "wrong step " + at);
            helper.assertTrue(at.depth() == Math.min(step, Layers.ROUTE.size()) && at.lastLayer() == (step == Layers.ROUTE.size()), "step " + step + " is as deep as " + at.depth());
            helper.assertTrue(at.last() == (step == Layers.ROUTE.size() + ending.size()), "the run ends in the wrong place: " + at);
            if (!at.last()) at = at.next();
        }
        Layer stage = Layer.stage("some_stage", () -> null);
        helper.assertTrue(stage.stage() && stage.maps().equals(List.of("some_stage")) && stage.deal(List.of(), 3).isEmpty(), "a stage is no plain level: " + stage.maps());
        helper.succeed();
    }

    /** The first layer is drawn from the run's own seed, the next from another; one that was chosen by hand stays. */
    @GameTest(template = "empty", batch = BATCH)
    public static void choicesFollowTheSeed(GameTestHelper helper) {
        String id = Layers.ALL.getFirst().id();
        RunChoices first = RunChoices.start(List.of(id, id), 4711);
        helper.assertTrue(first.equals(RunChoices.start(List.of(id, id), 4711)), "one seed, two runs");
        helper.assertTrue(first.seed() == 4711 && !first.last() && first.exists(), "wrong first layer " + first);
        RunChoices next = first.deal(Map.of("tower", "drop_tower")).next();
        helper.assertTrue(next.layer() == 2 && next.last() && next.dealt().isEmpty(), "wrong next layer " + next);
        helper.assertTrue(next.runSeed() == 4711 && next.seed() != first.seed(), "wrong seeds " + next);
        helper.assertTrue(!first.onMap("gone").exists() && !first.deal(Map.of("west", "gone")).exists(), "a map or branch that is gone is taken for real");
        try {
            next.next();
        } catch (IllegalArgumentException e) {
            helper.succeed();
            return;
        }
        helper.fail("there is a layer after the last");
    }
}
