package com.killclaude.combat.melee.kit;

import com.killclaude.combat.CombatZones;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What a skill leaves in the world after the swing is over: a storm, a ring of blades, a mark that goes off later. It lives on whatever
 * the player holds, and ends by itself the moment they die, leave, change level or leave the fight. Server thread only.
 */
public final class Lingering {
    private Lingering() {}

    private static final class One {
        final UUID who;
        final String key;
        final ServerPlayer player;
        final ServerLevel level;
        final int ticks;
        final IntPredicate body;
        final Runnable end;
        int age;
        boolean over;

        One(ServerPlayer player, String key, int ticks, IntPredicate body, Runnable end) {
            this.who = player.getUUID();
            this.key = key;
            this.player = player;
            this.level = player.serverLevel();
            this.ticks = ticks;
            this.body = body;
            this.end = end;
        }

        void finish() {
            if (over) return;
            over = true;
            end.run();
        }
    }

    private static final List<One> LIVE = new ArrayList<>();
    private static final List<One> ADDED = new ArrayList<>();

    /**
     * Runs {@code body(age)} every tick for {@code ticks} ticks, from the next one on. The body returns false to stop early. A second
     * with the same player and key takes the place of the first. {@code end} always runs once, however it stops.
     */
    public static void start(ServerPlayer player, String key, int ticks, IntPredicate body, Runnable end) {
        stop(player, key);
        ADDED.add(new One(player, key, ticks, body, end));
    }

    public static void start(ServerPlayer player, String key, int ticks, IntPredicate body) {
        start(player, key, ticks, body, () -> {});
    }

    public static boolean running(ServerPlayer player, String key) {
        for (List<One> list : List.of(LIVE, ADDED)) for (One one : list) if (!one.over && one.who.equals(player.getUUID()) && one.key.equals(key)) return true;
        return false;
    }

    public static void stop(ServerPlayer player, String key) {
        for (List<One> list : List.of(LIVE, ADDED)) {
            for (One one : List.copyOf(list)) if (one.who.equals(player.getUUID()) && one.key.equals(key)) one.finish();
        }
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            LIVE.clear();
            ADDED.clear();
        });
    }

    private static void tick() {
        LIVE.addAll(ADDED);
        ADDED.clear();
        for (One one : LIVE) {
            if (one.over) continue;
            ServerPlayer p = one.player;
            boolean gone = !p.isAlive() || p.isRemoved() || p.isSpectator() || p.serverLevel() != one.level || !CombatZones.isCombatZone(p);
            if (gone || !one.body.test(one.age) || ++one.age >= one.ticks) one.finish();
        }
        LIVE.removeIf(one -> one.over);
    }
}
