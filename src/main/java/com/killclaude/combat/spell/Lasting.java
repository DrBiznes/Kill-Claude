package com.killclaude.combat.spell;

import com.killclaude.combat.arsenal.DelayedHits;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * What a spell leaves standing in the room: a sigil, a rod, a field. Each does its tick until its time is up, its caster dies or
 * leaves, or newer ones of the same kind push it out. Server thread only.
 */
public final class Lasting {
    private Lasting() {}

    /** One thing left in the room. */
    private static final class Thing {
        private final Vec3 at;
        private boolean gone;

        private Thing(Vec3 at) {
            this.at = at;
        }
    }

    public interface Tick {
        /** @param age ticks it has stood, from 0 */
        void tick(Vec3 at, int age);
    }

    private static final Map<ServerPlayer, Map<String, Deque<Thing>>> OUT = new WeakHashMap<>();

    /**
     * Leaves something at a place.
     *
     * @param kind a name of the spell's own
     * @param most of this kind that one caster has; the oldest goes
     */
    public static void add(ServerPlayer owner, String kind, int most, int ticks, Vec3 at, Tick tick) {
        ServerLevel level = owner.serverLevel();
        Deque<Thing> mine = OUT.computeIfAbsent(owner, p -> new HashMap<>()).computeIfAbsent(kind, k -> new ArrayDeque<>());
        Thing thing = new Thing(at);
        mine.addLast(thing);
        while (mine.size() > most) mine.removeFirst().gone = true;
        DelayedHits.repeat(1, ticks, i -> {
            if (thing.gone) return false;
            if (Magic.gone(owner, level)) {
                remove(owner, kind, thing);
                return false;
            }
            tick.tick(thing.at, i);
            if (i == ticks - 1) remove(owner, kind, thing);
            return true;
        });
    }

    /** Where this caster's things of a kind stand, oldest first. */
    public static List<Vec3> places(ServerPlayer owner, String kind) {
        List<Vec3> out = new ArrayList<>();
        for (Thing thing : OUT.getOrDefault(owner, Map.of()).getOrDefault(kind, new ArrayDeque<>())) out.add(thing.at);
        return out;
    }

    /** Takes them all away. @return where they stood */
    public static List<Vec3> take(ServerPlayer owner, String kind) {
        List<Vec3> out = places(owner, kind);
        Deque<Thing> mine = OUT.getOrDefault(owner, Map.of()).get(kind);
        if (mine != null) {
            mine.forEach(thing -> thing.gone = true);
            mine.clear();
        }
        return out;
    }

    private static void remove(ServerPlayer owner, String kind, Thing thing) {
        thing.gone = true;
        Deque<Thing> mine = OUT.getOrDefault(owner, Map.of()).get(kind);
        if (mine != null) mine.remove(thing);
    }
}
