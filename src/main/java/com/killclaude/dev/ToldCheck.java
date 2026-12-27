package com.killclaude.dev;

import com.killclaude.layout.Wings;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** For the robot: writes down what a run announces, and compares it with how the run really went. */
final class ToldCheck {
    private ToldCheck() {}

    /** For each layer of a run. */
    private static final Map<Run, List<RunEvent>> TOLD = new HashMap<>();

    static void init() {
        RunEvents.listen((run, event) -> {
            synchronized (TOLD) {
                if (event instanceof RunEvent.Began && run.layer() == 1) TOLD.clear();
                TOLD.computeIfAbsent(run, k -> new ArrayList<>()).add(event);
            }
        });
    }

    private static <T extends RunEvent> List<T> all(List<RunEvent> told, Class<T> type) {
        return told.stream().filter(type::isInstance).map(type::cast).toList();
    }

    /** @param whole played from the start, not only its finale */
    static List<String> problems(Run run, boolean whole) {
        List<String> out = new ArrayList<>();
        List<RunEvent> told;
        synchronized (TOLD) {
            if (!TOLD.containsKey(run)) return List.of("the run announced nothing");
            told = List.copyOf(TOLD.get(run));
        }
        if (!(told.getFirst() instanceof RunEvent.Began)) out.add("the first event was " + told.getFirst());
        if (!(told.getLast() instanceof RunEvent.Over over) || over.outcome() != run.outcome()) out.add("the last event was " + told.getLast());
        if (all(told, RunEvent.Began.class).size() != 1 || all(told, RunEvent.Over.class).size() != 1) out.add("the run began or ended more than once");
        Set<String> on = new HashSet<>();
        for (RunEvent event : told) {
            if (event instanceof RunEvent.FightBegan fight && !on.add(fight.place() + "/" + fight.fight())) out.add("began twice: " + fight);
            if (event instanceof RunEvent.FightOver fight && !on.remove(fight.place() + "/" + fight.fight())) out.add("over, but never began there: " + fight);
        }
        boolean won = run.outcome() == Run.Outcome.WON || run.outcome() == Run.Outcome.NEXT;
        if (won && !on.isEmpty()) out.add("fights that never ended: " + on);
        if (won && all(told, RunEvent.FinaleBegan.class).size() != 1) out.add("the finale was not announced once");
        if (whole) {
            if (all(told, RunEvent.WoolPlaced.class).size() != run.woolsPlaced()) out.add("the wools placed were not all announced");
            for (RunEvent.WoolTaken wool : all(told, RunEvent.WoolTaken.class)) {
                if (all(told, RunEvent.Entered.class).stream().noneMatch(e -> e.place().equals(wool.branch()))) out.add("nobody was announced in " + wool.branch());
                if (Wings.get(wool.branch()).boss() != null && all(told, RunEvent.FightOver.class).stream().noneMatch(f -> f.won() && f.boss() && f.place().equals(wool.branch()))) out.add("no boss was announced in " + wool.branch());
            }
            if (won && all(told, RunEvent.Got.class).stream().map(RunEvent.Got::source).distinct().count() < 6) out.add("too few kinds of loot were announced: " + all(told, RunEvent.Got.class));
        }
        com.killclaude.KillClaude.LOGGER.info("[runtest]   {} events: {}", told.size(), told);
        return out;
    }
}
