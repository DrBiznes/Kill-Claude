package com.killclaude.ranch.food;

import com.killclaude.meta.ProfilePart;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.Receipt;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * A player's food, a part of their profile: how much they have of each {@link Ingredient}, what is ripe in their garden, and what is cooked and
 * waiting. It is all in one part, so that picking, cooking and eating are one change each, and nothing is ever lost or doubled in between.
 *
 * @param all   picked, by id. One of another build stays in here
 * @param ripe  still on its bed, by id
 * @param grown how often the garden has ever grown, which says what comes next
 * @param meal  for the player's next run
 * @param treat for their pet's
 * @param runs  the last few runs, the newest last
 * @param wild  which wild nodes the last run has given this player food from
 */
public record Pantry(Map<String, Integer> all, Map<String, Integer> ripe, int grown, Optional<Plate> meal, Optional<Plate> treat, List<RunNote> runs, Receipt wild) {
    private static final int MOST = 999, KEYS = 32, RUNS = 6;

    /** What a garden has before its first run: one of each, so that the first visit has something to pick and cook. */
    private static final Map<String, Integer> FIRST = first();

    public static final Pantry NONE = new Pantry(Map.of(), FIRST, 0, Optional.empty(), Optional.empty(), List.of(), Receipt.NONE);

    public static final ProfilePart<Pantry> PART = new ProfilePart<>("ranch_pantry", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("all", Map.of()).forGetter(Pantry::all),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("ripe", FIRST).forGetter(Pantry::ripe),
            Codec.INT.optionalFieldOf("grown", 0).forGetter(Pantry::grown),
            Plate.CODEC.optionalFieldOf("meal").forGetter(Pantry::meal),
            Plate.CODEC.optionalFieldOf("treat").forGetter(Pantry::treat),
            RunNote.CODEC.listOf().optionalFieldOf("runs", List.of()).forGetter(Pantry::runs),
            Receipt.CODEC.optionalFieldOf("wild", Receipt.NONE).forGetter(Pantry::wild)).apply(i, Pantry::new)), NONE);

    private static Map<String, Integer> first() {
        Map<String, Integer> out = new HashMap<>();
        for (Ingredient one : Ingredient.grown()) out.put(one.id(), 1);
        return Map.copyOf(out);
    }

    public Pantry {
        all = fine(all);
        ripe = fine(ripe);
        grown = Math.max(0, grown);
        runs = List.copyOf(runs.subList(Math.max(0, runs.size() - RUNS), runs.size()));
    }

    private static Map<String, Integer> fine(Map<String, Integer> some) {
        Map<String, Integer> fine = new HashMap<>();
        some.forEach((id, n) -> {
            if (ProfilePart.isId(id) && n > 0 && fine.size() < KEYS) fine.put(id, Math.min(n, MOST));
        });
        return Map.copyOf(fine);
    }

    private static Map<String, Integer> plus(Map<String, Integer> to, Ingredient ingredient, int more) {
        Map<String, Integer> next = new HashMap<>(to);
        next.merge(ingredient.id(), more, Integer::sum);
        return next;
    }

    public int count(Ingredient ingredient) {
        return all.getOrDefault(ingredient.id(), 0);
    }

    /** How much of it waits to be picked. */
    public int ripe(Ingredient ingredient) {
        return ripe.getOrDefault(ingredient.id(), 0);
    }

    /** @param more below zero to use some up. It never goes below nothing, so look at {@link #count} in the same change first */
    public Pantry plus(Ingredient ingredient, int more) {
        return new Pantry(plus(all, ingredient, more), ripe, grown, meal, treat, runs, wild);
    }

    /** What a wild node gave. Unchanged if this run has had that node already. */
    public Pantry found(UUID run, String what, Ingredient ingredient, int n) {
        return wild.has(run, what) ? this : new Pantry(plus(all, ingredient, n), ripe, grown, meal, treat, runs, wild.with(run, what));
    }

    // ---- The garden ----------------------------------------------------------------------------------

    /** The garden grows once. What comes takes turns, so that every run of two branches brings one of everything. */
    public Pantry grow() {
        Map<String, Integer> next = ripe;
        for (Ingredient one : RanchTuning.GROWS.get(grown % RanchTuning.GROWS.size())) next = plus(next, one, 1);
        return new Pantry(all, next, grown + 1, meal, treat, runs, wild);
    }

    /** All that is ripe of it, into the pantry. */
    public Pantry pick(Ingredient ingredient) {
        int n = ripe(ingredient);
        return n == 0 ? this : new Pantry(plus(all, ingredient, n), plus(ripe, ingredient, -n), grown, meal, treat, runs, wild);
    }

    // ---- The kitchen ---------------------------------------------------------------------------------

    /** Whether there is enough for it. What kitchen it needs is not asked here. */
    public boolean affords(Dish dish) {
        return dish.needs().entrySet().stream().allMatch(need -> count(need.getKey()) >= need.getValue());
    }

    /** The dish that waits for the next run, for the player or for their pet. */
    public Optional<Plate> waiting(boolean forPet) {
        return forPet ? treat : meal;
    }

    /** Cooked for a friend, or to be waited for: the ingredients alone. Unchanged if there are too few. */
    public Pantry spend(Dish dish) {
        return affords(dish) ? each(dish, -1) : this;
    }

    private Pantry each(Dish dish, int times) {
        Pantry next = this;
        for (Map.Entry<Ingredient, Integer> need : dish.needs().entrySet()) next = next.plus(need.getKey(), need.getValue() * times);
        return next;
    }

    /** Cooked and put on the player's own table, in the place of what stood there. Unchanged if there is too little for it. */
    public Pantry cook(Plate plate) {
        Dish dish = plate.isA();
        if (dish == null) return this;
        // What the old dish was made of counts too.
        Pantry next = clear(dish.treat());
        return next.affords(dish) ? next.spend(dish).put(plate) : this;
    }

    /** On the table, whoever paid for it. What stood there goes back into the pantry as what it was made of. */
    public Pantry serve(Plate plate) {
        Dish dish = plate.isA();
        return dish == null ? this : clear(dish.treat()).put(plate);
    }

    /** Nothing waits there any more, and what it was made of is in the pantry again: nothing is ever lost by thinking again. */
    public Pantry clear(boolean forPet) {
        Plate was = waiting(forPet).orElse(null);
        if (was == null) return this;
        Pantry next = new Pantry(all, ripe, grown, forPet ? meal : Optional.empty(), forPet ? Optional.empty() : treat, runs, wild);
        return was.isA() == null ? next : next.each(was.isA(), 1);
    }

    private Pantry put(Plate plate) {
        boolean forPet = plate.isA() != null && plate.isA().treat();
        return new Pantry(all, ripe, grown, forPet ? meal : Optional.of(plate), forPet ? Optional.of(plate) : treat, runs, wild);
    }

    // ---- Runs ----------------------------------------------------------------------------------------

    /** Never null: one that nothing is known of has done nothing. */
    public RunNote run(UUID id) {
        return runs.stream().filter(note -> note.run().equals(id)).findFirst().orElse(RunNote.of(id));
    }

    private Pantry note(UUID id, UnaryOperator<RunNote> how) {
        List<RunNote> next = new ArrayList<>(runs);
        for (int i = 0; i < next.size(); i++) {
            if (!next.get(i).run().equals(id)) continue;
            next.set(i, how.apply(next.get(i)));
            return new Pantry(all, ripe, grown, meal, treat, next, wild);
        }
        next.add(how.apply(RunNote.of(id)));
        return new Pantry(all, ripe, grown, meal, treat, next, wild);
    }

    /** That branch is done. The garden grows once the run is over. @param branch with its world, so that two layers never mean the same one */
    public Pantry finished(UUID run, String branch) {
        return note(run, note -> note.finished(branch));
    }

    /** The run is over: the garden grows once for each branch in it, up to three times, and never twice for the same. */
    public Pantry over(UUID run) {
        int due = run(run).due();
        if (due == 0) return this;
        Pantry next = note(run, RunNote::paid);
        for (int i = 0; i < due; i++) next = next.grow();
        return next;
    }

    /**
     * A run that counts begins for this player: what waits on the table is theirs for as long as it lasts, see {@link #run}. Asked again with the same
     * run, nothing more is used up. Any earlier run is settled here: one that was left and never went on lets the garden grow after all, and
     * one that broke down before it was ever saved gives its dishes back.
     *
     * @param pet whether one comes along. A treat with nobody to eat it stays where it is
     */
    public Pantry begin(UUID run, boolean pet) {
        if (run(run).served()) return this;
        Pantry next = this;
        for (RunNote other : runs) if (!other.run().equals(run)) next = next.over(other.run()).back(other.run());
        Optional<Plate> eats = next.meal, feeds = pet ? next.treat : Optional.empty();
        return new Pantry(next.all, next.ripe, next.grown, Optional.empty(), pet ? Optional.empty() : next.treat, next.runs, next.wild).note(run, note -> note.serve(eats, feeds));
    }

    private Pantry back(UUID run) {
        RunNote note = run(run);
        if (!note.served() || note.kept()) return this;
        Pantry next = note(run, RunNote::unserved);
        for (Plate plate : Stream.concat(note.meal().stream(), note.treat().stream()).filter(plate -> plate.isA() != null).toList()) {
            // Something newer may stand there already.
            next = next.waiting(plate.isA().treat()).isEmpty() ? next.put(plate) : next.each(plate.isA(), 1);
        }
        return next;
    }

    /** There is a save of that run now, so its dishes are really eaten. */
    public Pantry kept(UUID run) {
        return !run(run).served() || run(run).kept() ? this : note(run, RunNote::saved);
    }

    // ---- For the playground and tests --------------------------------------------------------------------

    /** With that much on every bed. */
    public Pantry ripened(int each) {
        Map<String, Integer> next = new HashMap<>();
        for (Ingredient one : Ingredient.grown()) next.put(one.id(), each);
        return new Pantry(all, next, grown, meal, treat, runs, wild);
    }
}
