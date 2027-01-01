package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.follower.FollowerEntity;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** For the robot: whether Claude keeps up with it through whole layers, is there once, and never in the ending. */
final class FollowerCheck {
    private FollowerCheck() {}

    /** Further off than this he isn't with anybody, and for longer than this many ticks he shouldn't be. */
    private static final double AWAY = 36;
    private static final int TOO_LONG = 20 * 12;
    /** He comes to whoever has stood for this long, in ticks. */
    private static final int STANDS = 20;

    private static final class Seen {
        int ticks, near, away, longest, most, there, aloft;
        String where = "", last = "";
        WalkingClaude follower;
        /** For how many ticks each has stood on the ground. */
        final Map<java.util.UUID, Integer> firm = new HashMap<>();
    }

    private static final Map<Run, Seen> SEEN = new HashMap<>();

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            Run run = RunManager.current();
            if (run == null) return;
            synchronized (SEEN) {
                sample(run, SEEN.computeIfAbsent(run, r -> new Seen()));
            }
        });
    }

    private static void sample(Run run, Seen seen) {
        List<ServerPlayer> up = run.party().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
        // After the last layer's boss he goes ahead through the portal home, and the party may stay as long as it likes.
        if (up.isEmpty() || run.claudeGone()) return;
        seen.ticks++;
        WalkingClaude claude = WalkingClaude.of(run);
        FollowerEntity body = claude == null ? null : claude.body();
        if (claude != null) {
            seen.follower = claude;
            seen.last = claude.toString();
        }
        if (seen.ticks % 100 == 0) {
            int bodies = (int) StreamSupport.stream(up.getFirst().serverLevel().getAllEntities().spliterator(), false).filter(FollowerEntity.class::isInstance).count();
            seen.most = Math.max(seen.most, bodies);
        }
        for (ServerPlayer p : up) seen.firm.merge(p.getUUID(), 1, (n, one) -> p.onGround() && !p.isPassenger() ? n + one : 0);
        // Up a rope or in the air he can't be beside them. He walks with one of them, and a friend whose game can't keep up with a fast server hardly ever stands.
        boolean aloft = up.size() == 1 ? !up.getFirst().onGround() || up.getFirst().isPassenger() : up.stream().anyMatch(p -> seen.firm.get(p.getUUID()) < STANDS);
        if (body != null) seen.there++;
        if (aloft) seen.aloft++;
        boolean near = body != null && up.stream().anyMatch(p -> p.distanceTo(body) < AWAY) || aloft;
        if (near) seen.near++;
        seen.away = near ? 0 : seen.away + 1;
        if (seen.away > seen.longest) {
            seen.longest = seen.away;
            seen.where = run.placeOf(up.getFirst()) + " at " + up.getFirst().blockPosition().toShortString() + ", he " + (body == null ? "nowhere" : "at " + body.blockPosition().toShortString());
        }
    }

    static List<String> problems(Run run) {
        List<String> out = new ArrayList<>();
        Seen seen;
        synchronized (SEEN) {
            seen = SEEN.remove(run);
        }
        if (seen == null) return List.of("nobody looked for Claude");
        KillClaude.LOGGER.info("[runtest]   Claude was near for {} of {} ticks, away for {} at most ({}); he was there for {}, nobody stood on the ground for {}; {}", seen.near, seen.ticks, seen.longest,
                seen.where, seen.there, seen.aloft, seen.last);
        if (run.stage()) {
            if (seen.most > 0) out.add("Claude walks about in the ending");
            return out;
        }
        if (run.outcome() == Run.Outcome.WON && (seen.follower == null || !seen.follower.talked()))
            out.add("went home before the last Keeper line had its reading time: " + seen.last);
        // He comes once somebody has stood on the ground for a second, and this robot may hop through a whole layer without doing that.
        boolean neverStood = seen.there == 0 && seen.longest < 20;
        if (seen.most != 1 && !neverStood) out.add("there were " + seen.most + " Claudes in the run");
        if (seen.longest > TOO_LONG) out.add("Claude lost the party for " + seen.longest + " ticks: " + seen.where);
        return out;
    }
}
