package com.killclaude.rooms.sets;

import com.killclaude.rooms.content.onboarding.hidden.firework.FireworkShed;
import com.killclaude.rooms.content.sandbox.hidden.sand.SandWorks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.Random;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;
import org.jetbrains.annotations.Nullable;

/** The sets there are, and the one layout of each that is held now. The one before is let go of. */
public final class Layouts {
    private Layouts() {}

    public static final List<RoomSet> SETS = List.of(FireworkShed.SET, SandWorks.SET);
    /** Short enough to read out and type in on a board. */
    public static final int SEEDS = 10_000;

    private record Held(Layout.Plan plan, CompletableFuture<Site> site) {}

    private static final Map<String, Held> HELD = new ConcurrentHashMap<>();

    /** @param id a set's, or a set's and a seed ({@code firework_shed:42}) for tools that look at one without holding it */
    public static boolean has(String id) {
        return SETS.stream().anyMatch(s -> s.id().equals(id.split(":")[0]));
    }

    public static CompletableFuture<Site> get(String id) {
        String[] parts = id.split(":");
        RoomSet set = set(parts[0]);
        if (parts.length > 1) return build(set, Layout.plan(set, Long.parseLong(parts[1]), null));
        return HELD.computeIfAbsent(set.id(), k -> hold(set, Layout.plan(set, 0, null))).site;
    }

    public static RoomSet set(String id) {
        return SETS.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
    }

    /** From now on this is the set's branch. Building it starts at once, off the server thread. */
    public static void prepare(RoomSet set, Layout.Plan plan) {
        HELD.compute(set.id(), (k, held) -> held != null && held.plan.equals(plan) && !held.site.isCompletedExceptionally() ? held : hold(set, plan));
    }

    public static @Nullable Layout.Plan held(RoomSet set) {
        Held held = HELD.get(set.id());
        return held == null ? null : held.plan;
    }

    /** The branches held now, some perhaps still being built. */
    public static List<CompletableFuture<Site>> sites() {
        return HELD.values().stream().map(Held::site).toList();
    }

    /** A plan nobody would take for the last one: other rooms first and last, and another boss if there is one. */
    public static Layout.Plan fresh(RoomSet set, RandomGenerator random) {
        Layout.Plan last = held(set), next = null;
        for (int i = 0; i < 200; i++) {
            next = Layout.plan(set, random.nextInt(SEEDS), null);
            if (last == null) return next;
            if (another(set, last, next)) return next;
        }
        return next;
    }

    private static boolean another(RoomSet set, Layout.Plan last, Layout.Plan next) {
        boolean fights = !next.fights().getFirst().equals(last.fights().getFirst()) && !next.fights().getLast().equals(last.fights().getLast());
        return fights && (set.bosses().size() == 1 || !next.boss().equals(last.boss()));
    }

    /** What a run with this seed gets. Its own draw, so nothing else in the run depends on what rooms a set has. */
    public static Layout.Plan ofRun(RoomSet set, long run) {
        return Layout.plan(set, new Random(run ^ 0x1A7E57).nextInt(SEEDS), null);
    }

    /**
     * A seed for a new run whose branches made from sets are not the ones that were played last. The seed is chosen and not
     * the layout, so that the same seed is the same run for everybody, and a save needs nothing but the seed.
     */
    public static long seedForRun(RandomGenerator random, int below) {
        long seed = random.nextInt(below);
        for (int i = 0; i < 200; i++, seed = random.nextInt(below)) {
            long run = seed;
            if (SETS.stream().allMatch(set -> held(set) == null || another(set, held(set), ofRun(set, run)))) break;
        }
        return seed;
    }

    private static Held hold(RoomSet set, Layout.Plan plan) {
        return new Held(plan, build(set, plan));
    }

    private static CompletableFuture<Site> build(RoomSet set, Layout.Plan plan) {
        return Levels.sculpt(set.id() + ":" + plan.seed(), () -> new Layout(set, plan).site);
    }
}
