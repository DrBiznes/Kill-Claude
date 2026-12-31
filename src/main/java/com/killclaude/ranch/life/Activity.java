package com.killclaude.ranch.life;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * One thing that some pets are doing together, from the walk there to its end. Each pet has one or none. Whatever ends it (it is over, one of them
 * is taken along, a player leaves, something is built, the hub unloads), {@link #end} is called once, and then {@link Meadow} gives its places
 * back and lets everybody down.
 */
public abstract class Activity {
    protected final Meadow meadow;
    protected final RandomSource random;
    protected final List<HomePet> cast = new ArrayList<>();
    final Set<String> held = new HashSet<>();
    private final List<Prop> props = new ArrayList<>();
    Idea of;
    private boolean over;
    /** Ticks since it began. */
    protected int age;

    protected Activity(Meadow meadow) {
        this.meadow = meadow;
        this.random = meadow.random;
    }

    /** Once a tick, as long as it is on. @return false when it is over */
    protected abstract boolean tick();

    /** Undo here whatever isn't undone by itself: props, bodies, blocks. Pets are let down and places given back after it. */
    protected void end() {}

    /**
     * One of them has left (it is out of {@link #cast} already).
     *
     * @return whether the others go on. Without an answer it is over
     */
    protected boolean without(HomePet gone) {
        return false;
    }

    /** With this one. It must have nothing else to do. */
    protected final void join(HomePet pet) {
        if (pet.doing != null) throw new IllegalStateException(pet + " is busy with " + pet.doing);
        pet.stop();
        pet.doing = this;
        cast.add(pet);
    }

    /** This one has had enough, the others go on. */
    protected final void leave(HomePet pet) {
        if (cast.remove(pet)) Meadow.idle(pet);
    }

    /**
     * Takes these places for as long as it goes on: all of them, or none if one is taken. A place is any name, such as {@code "seesaw"}. Whatever
     * only one can use has one, so that two activities never meet there.
     */
    protected final boolean hold(String... places) {
        return meadow.hold(this, places);
    }

    /** Before its end. */
    protected final void release(String place) {
        meadow.release(this, place);
    }

    /**
     * A thing of this activity's, seen by everybody: say {@link Prop#block} or {@link Prop#item} next. It goes when the activity does, or before
     * with {@link Prop#discard}. A dozen at a time is plenty.
     *
     * @param middle in the world
     */
    protected final Prop prop(Vec3 middle) {
        props.removeIf(Prop::isRemoved);
        Prop prop = Prop.make(meadow, middle);
        props.add(prop);
        meadow.level.addFreshEntity(prop);
        return prop;
    }

    public final boolean over() {
        return over;
    }

    public final List<HomePet> cast() {
        return List.copyOf(cast);
    }

    /** What it is called: the id of its idea. */
    public final String id() {
        return of == null ? getClass().getSimpleName() : of.id();
    }

    final void close() {
        if (over) return;
        over = true;
        try {
            end();
        } finally {
            props.forEach(Prop::discard);
            props.clear();
        }
    }
}
