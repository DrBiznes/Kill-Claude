package com.killclaude.world.tube;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The mailman's round: a while at a station, then through the tubes to another, soon one where somebody is. The round goes on
 * where nobody is near. There he has no body, and gets one as soon as somebody comes. Server thread only.
 */
public final class Mailman {
    private Mailman() {}

    /** Ticks at a station, at least and at most, and from his last words to the whoosh. */
    private static final int LEAST = 20 * 40, MOST = 20 * 70, BYE = 45;
    /** Nobody is left standing in the middle of a talk: with somebody this near he waits as long again. */
    private static final double COMPANY = 5;
    /** A station with somebody this near is worth a visit, unless he was there a short while ago. */
    private static final double SEEN = 24;
    private static final int LATELY = 20 * 180;

    private static final class Round {
        int stop, next = -1;
        /** When he goes, or while he is in a tube when he arrives. */
        long at;
        boolean riding, saidBye, atQuay;
        final Map<Integer, Long> visited = new HashMap<>();
        @Nullable MailmanEntity body;
    }

    private static final Map<ResourceKey<Level>, Round> ROUNDS = new HashMap<>();

    static void forget() {
        ROUNDS.clear();
    }

    /** The station he is at or on his way to. */
    public static int stop(ServerLevel level) {
        Round round = ROUNDS.get(level.dimension());
        return round == null ? -1 : round.riding ? round.next : round.stop;
    }

    public static @Nullable MailmanEntity body(ServerLevel level) {
        Round round = ROUNDS.get(level.dimension());
        return round == null || round.body == null || round.body.isRemoved() ? null : round.body;
    }

    /** For the playground and the robots: he says goodbye and goes to this station now. */
    public static void sendTo(ServerLevel level, int stop) {
        Round round = ROUNDS.get(level.dimension());
        if (round == null || round.riding || round.stop == stop) return;
        round.next = stop;
        round.at = level.getGameTime();
    }

    public static void hold(ServerLevel level, Vec3 at) {
        TubeNet net = TubeNets.of(level);
        if (net == null) return;
        Round round = ROUNDS.computeIfAbsent(level.dimension(), k -> start(level, net, level.getGameTime()));
        MailmanEntity body = body(level);
        boolean fresh = body == null;
        if (fresh) body = TubeModule.MAILMAN.get().create(level);
        if (body == null) return;
        body.stopRiding();
        body.hush();
        body.quay(at);
        if (fresh && !level.addFreshEntity(body)) return;
        round.body = body;
        round.atQuay = true;
    }

    public static void release(ServerLevel level) {
        Round round = ROUNDS.get(level.dimension());
        if (round == null || !round.atQuay) return;
        round.atQuay = false;
        if (round.body != null) round.body.discard();
        round.body = null;
        stay(level, round, round.riding ? round.next : round.stop, level.getGameTime());
    }

    static void tick(ServerLevel level, TubeNet net) {
        long now = level.getGameTime();
        Round round = ROUNDS.computeIfAbsent(level.dimension(), k -> start(level, net, now));
        if (round.atQuay) return;
        if (round.body != null && round.body.isRemoved()) round.body = null;
        if (round.riding) {
            // He is put down by his carrier. One that stood still where nobody was near is given up.
            if (now < round.at + 3) return;
            if (round.body != null && round.body.isPassenger()) {
                if (round.body.getVehicle() != null) round.body.getVehicle().discard();
                round.body.discard();
                round.body = null;
            }
            stay(level, round, round.next, now);
            if (round.body != null) round.body.arrive(net.stops().get(round.stop), !net.wrong());
        }
        if (round.body == null) {
            if (now % 10 != 0) return;
            appear(level, net, round);
        }
        if (now < round.at) return;
        if (round.next < 0) round.next = next(level, net, round, now);
        if (!round.saidBye) {
            // Once more as long for whoever is with him, but not for ever.
            if (round.body != null && now < round.at + LEAST && level.getNearestPlayer(round.body, COMPANY) != null && round.body.talking()) return;
            if (!Tubes.free(level, net, round.stop)) return;
            if (round.body != null) {
                round.body.say("leaving");
                round.body.leave(net.stops().get(round.stop).feet());
            }
            round.saidBye = true;
            round.at = now + BYE;
            return;
        }
        if (Tubes.busy(level, net, round.stop)) return;
        List<Integer> route = net.route(round.stop, round.next);
        round.riding = true;
        round.at = now + TubePath.ride(net, route).ticks();
        if (round.body == null) return;
        round.body.hush();
        round.body.getNavigation().stop();
        if (TubeRideEntity.launch(round.body, net, route) != null) Tubes.whoosh(level, net, round.stop);
    }

    /** At the gate, where all the mail goes. */
    private static Round start(ServerLevel level, TubeNet net, long now) {
        Round round = new Round();
        stay(level, round, net.home(), now);
        return round;
    }

    private static void stay(ServerLevel level, Round round, int stop, long now) {
        round.stop = stop;
        round.next = -1;
        round.riding = round.saidBye = false;
        round.visited.put(stop, now);
        round.at = now + LEAST + level.random.nextInt(MOST - LEAST);
    }

    private static void appear(ServerLevel level, TubeNet net, Round round) {
        TubeNet.Stop stop = net.stops().get(round.stop);
        // Into a chunk that isn't running he would be gone again at once.
        if (!level.isPositionEntityTicking(BlockPos.containing(TubeStation.beside(stop)))) return;
        MailmanEntity body = TubeModule.MAILMAN.get().create(level);
        if (body == null) return;
        body.arrive(stop, !net.wrong());
        level.addFreshEntity(body);
        round.body = body;
    }

    private static int next(ServerLevel level, TubeNet net, Round round, long now) {
        for (int stop : net.addresses(round.stop)) {
            Vec3 feet = net.stops().get(stop).feet();
            boolean somebody = level.players().stream().anyMatch(p -> !p.isSpectator() && !p.isPassenger() && p.position().distanceTo(feet) < SEEN);
            if (somebody && now - round.visited.getOrDefault(stop, now - LATELY) >= LATELY) return stop;
        }
        List<Integer> others = net.addresses(round.stop);
        RandomSource random = level.random;
        return others.get(random.nextInt(others.size()));
    }
}
