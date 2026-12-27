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

    /** A run's cast is needed by fights in several levels. It isn't saved: after a break, meeting an enemy gently once more does no harm. */
    private static final Map<Object, Cast> OF_RUN = new WeakHashMap<>();

    private final int layer;
    private final List<Enemy<?>> members;
    private final Set<Enemy<?>> met = new HashSet<>();

    private Cast(int layer, List<Enemy<?>> members) {
        this.layer = layer;
        this.members = members;
        members.stream().filter(Enemy::isFirst).forEach(met::add);
    }

    /** The same one for every fight of a run's layer. */
    public static Cast of(Object run, int layer, long seed) {
        Cast had = OF_RUN.get(run);
        if (had == null || had.layer != layer) {
            Cast now = draw(EnemyEntities.forSale(), layer, seed);
            if (had != null) now.met.addAll(had.met);
            OF_RUN.put(run, now);
            return now;
        }
        return had;
    }

    /** Everyone this layer allows, and nobody has met them. */
    public static Cast everyone(int layer) {
        return new Cast(layer, EnemyEntities.forSale().stream().filter(e -> e.isOn(layer)).toList());
    }

    /** At least two fodder, one of them on the ground and one flying; one shooter; one that makes you move; from layer 2
     * one heavy, and the Cursor or the Spinner: without them hardly anything there makes you dodge. */
    public static Cast draw(Collection<Enemy<?>> from, int layer, long seed) {
        List<Enemy<?>> allowed = new ArrayList<>(from.stream().filter(e -> e.isOn(layer)).toList());
        int size = allowed.stream().anyMatch(Enemy::isOwn) ? WITH_OWN : layer > 1 ? LATER_SIZE : SIZE;
        if (allowed.size() <= size) return new Cast(layer, List.copyOf(allowed));
        List<Enemy<?>> order = new ArrayList<>(allowed);
        Collections.shuffle(order, new Random(seed ^ 0xCA57L * layer));
        // What is new on this layer comes first, or most of a layer would be the last one's.
        order.sort((a, b) -> Boolean.compare(b.isNewOn(layer), a.isNewOn(layer)));
        // What lives only in this world is always there.
        Set<Enemy<?>> in = new LinkedHashSet<>(order.stream().filter(Enemy::isOwn).toList());
        need(in, order, e -> e.has(Tag.FODDER) && e.has(Tag.GROUND));
        need(in, order, e -> e.has(Tag.FODDER) && e.has(Tag.FLYING));
        need(in, order, e -> !e.has(Tag.FODDER) && e.has(Tag.SHOOTER));
        need(in, order, e -> !e.has(Tag.FODDER) && (e.has(Tag.CHARGER) || e.has(Tag.LOBBER) || e.has(Tag.BURSTER)));
        if (layer > 1) {
            need(in, order, e -> e.has(Tag.HEAVY));
            need(in, order, e -> e.isFirst() && !e.has(Tag.FODDER));
        }
        for (Enemy<?> enemy : order) if (in.size() < size) in.add(enemy);
        return new Cast(layer, allowed.stream().filter(in::contains).toList());
    }

    private static void need(Set<Enemy<?>> in, List<Enemy<?>> order, Predicate<Enemy<?>> what) {
        if (in.stream().noneMatch(what)) order.stream().filter(what).findFirst().ifPresent(in::add);
    }

    public int layer() {
        return layer;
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
