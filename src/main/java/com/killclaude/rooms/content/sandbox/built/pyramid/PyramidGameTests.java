package com.killclaude.rooms.content.sandbox.built.pyramid;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Buried Pyramid: the map it stands on, its locks, and that nobody can shut themselves in. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PyramidGameTests {
    private PyramidGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void pyramidStandsOnItsMap(GameTestHelper helper) {
        String map = Layers.get("sandbox").maps().stream().filter(m -> m.contains(Pyramid.ID)).findFirst().orElseThrow();
        Site site = Levels.get(map).join();
        List<String> problems = new ArrayList<>(LevelChecks.run(site));
        problems.addAll(LevelChecks.unguarded(site));
        for (KeyGate gate : Pyramid.GATES) {
            if (!site.doors.containsKey(gate.id())) problems.add("no door " + gate.id());
            else if (site.doors.get(gate.id()).startsShut() == gate.red()) problems.add(gate.id() + " starts the wrong way round");
            gate.faces().stream().filter(face -> site.authored(face) != Pyramid.EMPTY).forEach(face -> problems.add("the lock of " + gate.id() + " is built over at " + face));
        }
        Pyramid.GREAT.stream().filter(face -> site.authored(face) != Pyramid.EMPTY).forEach(face -> problems.add("the great lock is built over at " + face));
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.assertTrue(site.buildings.containsKey(Pyramid.ID) && !site.buildings.containsKey("toy_boat"), "it has " + site.buildings.keySet());
        helper.succeed();
    }

    /** Wherever somebody alone ends up, there is a way on. */
    @GameTest(template = "empty")
    public static void pyramidShutsNobodyIn(GameTestHelper helper) {
        Map<KeyMaze.State, Set<KeyMaze.State>> all = KeyMaze.all();
        Map<KeyMaze.State, Set<KeyMaze.State>> back = new HashMap<>();
        all.forEach((from, tos) -> tos.forEach(to -> back.computeIfAbsent(to, k -> new HashSet<>()).add(from)));
        Set<KeyMaze.State> good = new HashSet<>();
        ArrayDeque<KeyMaze.State> queue = new ArrayDeque<>(all.keySet().stream().filter(KeyMaze.State::solved).toList());
        while (!queue.isEmpty()) {
            KeyMaze.State s = queue.poll();
            if (good.add(s)) queue.addAll(back.getOrDefault(s, Set.of()));
        }
        List<KeyMaze.State> stuck = all.keySet().stream().filter(s -> !good.contains(s)).toList();
        helper.assertTrue(stuck.isEmpty(), stuck.size() + " of " + all.size() + " states have no way on, one is " + (stuck.isEmpty() ? "" : stuck.getFirst()));
        long turns = KeyMaze.solution().stream().filter(step -> step.gate() != null).count();
        helper.assertTrue(turns >= 10 && turns <= 20, "it takes " + turns + " turns of a key");
        helper.succeed();
    }
}
