package com.killclaude.rooms.level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a branch would tell somebody who is stuck in it, step by step (docs/ROOMS_AND_PUZZLES.md §4b). The branch lists its steps in the order
 * they are done, each with a check that it is still to do; the first such step is where the party is. Its goal is on everybody's screen, under
 * the minimap (docs/HUD_AND_UI.md §2u). Claude says the hint when he is asked.
 *
 * <pre>{@code
 * site.hints(ID)
 *         .step("tree", live -> !live.facts().has(ID, "tree"))
 *         .step("strips", live -> !live.facts().has(ID, "strips"), live -> new Object[] {nextRope(live)});
 * }</pre>
 *
 * <p>The words are {@code killclaude.hint.<place>.<step>.1}, {@code .2} and so on: first a nudge, then plainer, the last one the answer.
 * Somebody who asks again gets the next. At least two, 140 characters at most, {@code %s} for what the step hands over.
 *
 * <p>The goal is {@code killclaude.hint.<place>.<step>.goal}: what to do, never how. One for every step, {@link #GOAL_LENGTH} characters at most, without
 * a capital or a full stop, as the pause screen says it after "Next:". It gets the same {@code %s}. A game test reads them all.
 */
public final class Hints {
    /**
     * @param todo whether this step is still to do. It is only asked while every step before it is done
     * @param with what the lines' {@code %s} stand for right now: strings, or translatable components
     */
    public record Step(String id, Predicate<LiveSite> todo, @Nullable Function<LiveSite, Object[]> with) {}

    /** Where a party is. */
    public record Now(String place, String step, Object[] with) {
        /** How many lines this step has. */
        public int lines() {
            return Hints.lines(place, step);
        }

        /**
         * @param asked how often they have asked about this step, from 1
         * @return the line for that, in English; the last one again for whoever keeps asking. Null if nobody wrote any
         */
        public @Nullable String line(int asked) {
            int lines = lines();
            return lines == 0 ? null : Component.translatable(key(place, step, Math.clamp(asked, 1, lines)), with).getString();
        }

        /** What this step asks for, for the line under the minimap. Null if nobody wrote it. */
        public @Nullable Component goal() {
            String key = goalKey(place, step);
            return Language.getInstance().has(key) ? Component.translatable(key, with) : null;
        }
    }

    /** A goal has two rows under the minimap at most. */
    public static final int GOAL_LENGTH = 34;

    private static final Object[] NOTHING = {};

    public final String place;
    private final List<Step> steps = new ArrayList<>();
    private final List<AABB> within = new ArrayList<>();

    Hints(String place) {
        this.place = place;
    }

    public Hints step(String id, Predicate<LiveSite> todo) {
        steps.add(new Step(id, todo, null));
        return this;
    }

    public Hints step(String id, Predicate<LiveSite> todo, Function<LiveSite, Object[]> with) {
        steps.add(new Step(id, todo, with));
        return this;
    }

    /**
     * For a branch that is played on the open land and is no {@link Site.Building}: its steps count in these boxes only, in the level's own
     * coordinates, and while the party plays it ({@code Run.building}).
     */
    public Hints within(AABB... boxes) {
        within.addAll(List.of(boxes));
        return this;
    }

    public List<Step> steps() {
        return List.copyOf(steps);
    }

    /** The step they are at, or null once all are done. */
    public @Nullable Now now(LiveSite live) {
        for (Step step : steps) {
            if (step.todo.test(live)) return new Now(place, step.id, step.with == null ? NOTHING : step.with.apply(live));
        }
        return null;
    }

    public static String key(String place, String step, int nth) {
        return "killclaude.hint." + place + "." + step + "." + nth;
    }

    public static String goalKey(String place, String step) {
        return "killclaude.hint." + place + "." + step + ".goal";
    }

    public static int lines(String place, String step) {
        int n = 0;
        while (Language.getInstance().has(key(place, step, n + 1))) n++;
        return n;
    }

    /**
     * The step of the puzzle this player stands in, or null. Hints for a building count inside it, those with boxes of their own
     * ({@link #within}) in them, all others in the whole level.
     * Nothing for a branch whose wool is taken.
     */
    public static @Nullable Now at(LiveSite live, ServerPlayer player) {
        Vec3 local = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
        for (Hints hints : live.site.hints.values()) {
            Site.Building building = live.site.buildings.get(hints.place);
            if (building != null && building.inside().stream().noneMatch(box -> box.contains(local))) continue;
            if (!hints.within.isEmpty() && !hints.place.equals(live.run.building()) && hints.within.stream().noneMatch(box -> box.contains(local))) continue;
            if (live.run.woolTaken(hints.place)) continue;
            Now now = hints.now(live);
            if (now != null) return now;
        }
        return null;
    }
}
