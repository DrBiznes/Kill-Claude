package com.killclaude.enemy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * Which enemies one layer of one run is played with (docs/ENEMIES.md §3), and which of them the party has met. The seed draws
 * it from those allowed on the layer, so a layer has its own feel and two runs differ. Server thread only.
 */
public final class Cast {
    /** This many kinds, one more from layer 2, which has a heavy one, and one more in a world with enemies of its own. A layer that allows no more has them all. */
    private static final int SIZE = 6, LATER_SIZE = 7, WITH_OWN = 8;

    /**
     * Where a fight takes place: which layer of the run it is, and the id of its world.
     *
     * @param world empty where nobody has built one yet
     */
    public record Home(int layer, String world) {
        /** The layer with its first world. */
        public static Home of(int layer) {
            return HOMES.stream().filter(home -> home.layer == layer).findFirst().orElse(new Home(layer, ""));
        }

        /** Whether it may come here. A world with a list of its own goes by that, any other by the layer. */
        public boolean has(Enemy<?> enemy) {
            if (enemy.ownWorld() != null) return enemy.ownWorld().equals(world);
            Set<String> list = LISTS.get(world);
            return list == null ? enemy.isOn(layer) : list.contains(enemy.id().getPath());
        }
    }

    /** Every world there is, or that is being built. */
    public static final List<Home> HOMES = List.of(new Home(1, "terraces"), new Home(2, "sandbox"), new Home(3, "cold_storage"), new Home(3, "cache"), new Home(3, "fine_print"), new Home(2, "frontier"));

    /** Worlds that pick from everybody, whatever layer they are at home on (docs/ENEMIES.md §4). Their own come on top. */
    private static final Map<String, Set<String>> LISTS = Map.of(
            "cold_storage", Set.of("token", "ping", "cursor", "scraper", "race_condition", "guardrail", "daemon", "legacy"),
            "cache", Set.of("token", "pop_up", "speculator", "broadcaster", "crawler", "captcha", "daemon", "legacy"),
            "fine_print", Set.of("token", "pop_up", "cursor", "linter", "daemon", "legacy", "broadcaster", "captcha"),
            // docs/layers/frontier/README.md §6d: no Uploader, Fork, Crawler, Digger or Bucket, so that it and The Sandbox don't feel alike.
            "frontier", Set.of("token", "cursor", "ping", "spinner", "speculator", "linter", "daemon", "legacy"));

    /** A run's cast is needed by fights in several levels. It isn't saved: after a break, meeting an enemy gently once more does no harm. */
    private static final Map<Object, Cast> OF_RUN = new WeakHashMap<>();

    private final Home home;
    private final List<Enemy<?>> members;
    private final Set<Enemy<?>> met = new HashSet<>();

    private Cast(Home home, List<Enemy<?>> members) {
        this.home = home;
        this.members = members;
        members.stream().filter(Enemy::isFirst).forEach(met::add);
    }

    /** The same one for every fight of a run's layer. */
    public static Cast of(Object run, Home home, long seed) {
        Cast had = OF_RUN.get(run);
        if (had == null || !had.home.equals(home)) {
            Cast now = draw(EnemyEntities.forSale(), home, seed);
            if (had != null) now.met.addAll(had.met);
            OF_RUN.put(run, now);
            return now;
        }
        return had;
    }

    /** Everyone who may come there, and nobody has met them. */
    public static Cast everyone(Home home) {
        return new Cast(home, EnemyEntities.forSale().stream().filter(home::has).toList());
    }

    /** At least two fodder, one of them on the ground and one flying; one shooter; one that makes you move; from layer 2
     * one heavy, and the Cursor or one that fills the air with shots: without them hardly anything there makes you dodge. */
    public static Cast draw(Collection<Enemy<?>> from, Home home, long seed) {
        int layer = home.layer;
        List<Enemy<?>> allowed = new ArrayList<>(from.stream().filter(home::has).toList());
        int size = allowed.stream().anyMatch(e -> e.ownWorld() != null) ? WITH_OWN : layer > 1 ? LATER_SIZE : SIZE;
        if (allowed.size() <= size) return new Cast(home, List.copyOf(allowed));
        List<Enemy<?>> order = new ArrayList<>(allowed);
        Collections.shuffle(order, new Random(seed ^ 0xCA57L * layer));
        // What is new on this layer comes first, or most of a layer would be the last one's. A world with a list is different already.
        if (!LISTS.containsKey(home.world)) order.sort((a, b) -> Boolean.compare(b.isNewOn(layer), a.isNewOn(layer)));
        // What lives only in this world is always there.
        Set<Enemy<?>> in = new LinkedHashSet<>(order.stream().filter(e -> e.ownWorld() != null).toList());
        need(in, order, e -> e.has(Tag.FODDER) && e.has(Tag.GROUND));
        need(in, order, e -> e.has(Tag.FODDER) && e.has(Tag.FLYING));
        need(in, order, e -> !e.has(Tag.FODDER) && e.has(Tag.SHOOTER));
        need(in, order, e -> !e.has(Tag.FODDER) && (e.has(Tag.CHARGER) || e.has(Tag.LOBBER) || e.has(Tag.BURSTER)));
        if (layer > 1) {
            need(in, order, e -> e.has(Tag.HEAVY));
            need(in, order, Cast::makesYouDodge);
        }
        for (Enemy<?> enemy : order) if (in.size() < size) in.add(enemy);
        return new Cast(home, allowed.stream().filter(in::contains).toList());
    }

    /** The Cursor, the Spinner, or who takes over from it. */
    public static boolean makesYouDodge(Enemy<?> enemy) {
        return enemy.isFirst() && !enemy.has(Tag.FODDER) || enemy.has(Tag.BULLET_HELL);
    }

    private static void need(Set<Enemy<?>> in, List<Enemy<?>> order, Predicate<Enemy<?>> what) {
        if (in.stream().noneMatch(what)) order.stream().filter(what).findFirst().ifPresent(in::add);
    }

    public Home home() {
        return home;
    }

    /** In the order of {@link EnemyEntities}. */
    public List<Enemy<?>> members() {
        return members;
    }

    public boolean hasMet(Enemy<?> enemy) {
        return met.contains(enemy);
    }

    public void meet(Enemy<?> enemy) {
        met.add(enemy);
    }
}
