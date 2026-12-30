package com.killclaude.enemy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * What a fight wants, by tags instead of names (docs/ENEMIES.md §2), so that a new enemy turns up in old fights by itself.
 * A fight that asks for nothing gets a mix.
 *
 * @param waves   the slots of each wave. With fewer than the fight has waves, the last one repeats
 * @param without tags no enemy of this fight may have
 * @param only    the only enemies that may come, by id, whatever the layer's cast is; empty for no such limit
 * @param last    one enemy by id that the last wave ends with, whatever it costs and whoever else may come; or null
 */
public record Asks(List<List<Slot>> waves, Set<Tag> without, Set<String> only, @org.jetbrains.annotations.Nullable String last) {
    public static final Asks NOTHING = new Asks(List.of(), Set.of(), Set.of(), null);

    public Asks endingWith(String enemy) {
        return new Asks(waves, without, only, enemy);
    }

    /**
     * One kind of enemy in a wave: whichever fits is picked, and all of the slot are of that kind.
     *
     * @param count how many, or 0 for as many as what is left of the wave's budget buys
     */
    public record Slot(int count, Set<Tag> tags) {}

    public static Slot one(Tag... tags) {
        return some(1, tags);
    }

    public static Slot two(Tag... tags) {
        return some(2, tags);
    }

    public static Slot some(int count, Tag... tags) {
        return new Slot(count, Set.of(tags));
    }

    /** Bought last, with what the others leave of the budget. At least one comes. */
    public static Slot many(Tag... tags) {
        return some(0, tags);
    }

    public Asks wave(Slot... slots) {
        List<List<Slot>> next = new ArrayList<>(waves);
        next.add(List.of(slots));
        return new Asks(List.copyOf(next), without, only, last);
    }

    public Asks leavingOut(Tag... tags) {
        Set<Tag> next = EnumSet.noneOf(Tag.class);
        next.addAll(without);
        next.addAll(List.of(tags));
        return new Asks(waves, Set.copyOf(next), only, last);
    }

    public Asks just(String... ids) {
        return new Asks(waves, without, Set.of(ids), last);
    }

    /** The slots of wave {@code i}, from 0; empty for a mix. */
    public List<Slot> of(int i) {
        return waves.isEmpty() ? List.of() : waves.get(Math.min(i, waves.size() - 1));
    }
}
