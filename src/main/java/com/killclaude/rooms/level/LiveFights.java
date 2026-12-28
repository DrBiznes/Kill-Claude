package com.killclaude.rooms.level;

import com.killclaude.director.Battle;
import com.killclaude.director.BossBattle;
import com.killclaude.director.Economy;
import com.killclaude.director.Encounter;
import com.killclaude.enemy.Cast;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.together.Gather;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The fights of a {@link LiveSite}: which are going on, their bars, what starts them and what winning one opens. Server thread only.
 */
final class LiveFights {
    /** Within this many blocks of a fight, you are in it. */
    private static final double RANGE = 80;

    private final LiveSite live;
    private final Site site;
    private final Run run;
    private final ServerLevel level;
    private final Map<String, Encounter> battles = new HashMap<>();
    /** The fights those battles belong to, authored or not. */
    private final Map<String, Site.Fight> running = new HashMap<>();
    private final Map<String, ServerBossEvent> bars = new HashMap<>();

    LiveFights(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
        this.level = live.level;
    }

    boolean any() {
        return !battles.isEmpty();
    }

    /** Help for whoever is stuck in a fight here, or null. */
    @Nullable String advice() {
        return battles.values().stream().map(Encounter::advice).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    boolean isOn(String fightId) {
        return battles.containsKey(fightId);
    }

    /** Whether a fight is going on in one of these boxes. Level coordinates. */
    boolean inside(List<AABB> boxes) {
        return battles.values().stream().anyMatch(battle -> boxes.stream().anyMatch(box -> site.world(box).contains(battle.centre())));
    }

    /** A wave fight outside the authored list: the final exam, a combat shrine. */
    void fight(Site.Fight fight, Encounter battle, Component title) {
        battles.put(fight.id(), battle);
        running.put(fight.id(), fight);
        ServerBossEvent bar = new ServerBossEvent(title, BossEvent.BossBarColor.WHITE,
                battle.title() == null ? BossEvent.BossBarOverlay.PROGRESS : BossEvent.BossBarOverlay.NOTCHED_6);
        bars.put(fight.id(), bar);
        for (String lock : fight.locks()) live.shutDoor(lock);
        run.tell(new RunEvent.FightBegan(place(battle), fight.id(), boss(battle),
                live.playersHere().stream().filter(p -> !p.isSpectator()).map(ServerPlayer::getUUID).collect(Collectors.toSet())));
    }

    /** The branch it is in, also one that stands on the map. */
    private String place(Encounter battle) {
        return site.buildings.values().stream().filter(b -> b.inside().stream().anyMatch(box -> site.world(box).contains(battle.centre())))
                .map(Site.Building::id).findFirst().orElse(site.id);
    }

    private static boolean boss(Encounter battle) {
        return battle.title() != null;
    }

    private void tellOver(Site.Fight fight, Encounter battle, boolean won) {
        run.tell(new RunEvent.FightOver(place(battle), fight.id(), boss(battle), won));
    }

    /** Starts an authored fight without anyone walking into it: an ambush. */
    void start(String fightId) {
        if (live.isCleared(fightId) || battles.containsKey(fightId)) return;
        for (Site.Fight fight : site.fights) if (fight.id().equals(fightId)) begin(fight, live.playersHere());
    }

    void begin(Site.Fight fight, List<ServerPlayer> here) {
        run.beforeFight(live);
        Site.Boss boss = site.bosses.get(fight.id());
        if (boss != null) {
            run.reviveAll();
            BossBattle battle = new BossBattle(live, boss, fight.spawns(), here.size(), Economy.bossHealth(run.difficulty()), run.seed() ^ fight.id().hashCode());
            fight(fight, battle, battle.title());
            here.forEach(p -> run.title(p, battle.title(), Component.translatable("killclaude.boss." + boss.entity().getPath() + ".sub")));
            return;
        }
        fight(fight, Battle.of(level, site, fight, Math.max(1, here.size()), run.difficulty(), Cast.of(run, new Cast.Home(run.layer(), run.world().id()), run.seed()), run.seed() ^ fight.id().hashCode(), run.takeRules(live, fight.id())),
                Component.translatable("killclaude.run.wave", 1, fight.waves()));
    }

    /** For the self-test's log. */
    String describe() {
        StringBuilder out = new StringBuilder();
        battles.forEach((id, battle) -> out.append('[').append(id).append(": ").append(battle.describe()).append(']'));
        return out.toString();
    }

    /** Ends every fight somebody walked away from, unpaid, and starts no other: the finale has the map to itself. */
    void callOff() {
        for (Site.Fight fight : List.copyOf(running.values())) {
            Encounter battle = battles.remove(fight.id());
            running.remove(fight.id());
            if (battle != null) {
                battle.end();
                tellOver(fight, battle, false);
            }
            ServerBossEvent bar = bars.remove(fight.id());
            if (bar != null) bar.removeAllPlayers();
            for (String lock : fight.locks()) live.openDoor(lock);
        }
        site.fights.forEach(fight -> live.skip(fight.id()));
    }

    void tick(List<ServerPlayer> here) {
        for (Site.Fight fight : List.copyOf(running.values())) {
            if (fight.id().equals(Run.EXAM)) continue;
            Encounter battle = battles.get(fight.id());
            if (battle == null) continue;
            List<ServerPlayer> fighters = here.stream().filter(p -> !p.isSpectator()).toList();
            if (!tickBattle(fight.id(), battle, fighters, here)) continue;
            finish(fight, here);
        }
        Encounter exam = battles.get(Run.EXAM);
        if (exam != null && tickBattle(Run.EXAM, exam, here.stream().filter(p -> !p.isSpectator()).toList(), here)) {
            battles.remove(Run.EXAM);
            tellOver(running.remove(Run.EXAM), exam, true);
            bars.remove(Run.EXAM).removeAllPlayers();
            run.examWon(live);
        }
    }

    private boolean tickBattle(String id, Encounter battle, List<ServerPlayer> fighters, List<ServerPlayer> here) {
        int before = battle.wave();
        int killed = battle.killed();
        boolean done = battle.tick(fighters, run.pacer().intensity());
        run.addKills(battle.killed() - killed);
        ServerBossEvent bar = bars.get(id);
        if (bar != null) {
            bar.setProgress(done ? 0 : battle.remaining());
            com.killclaude.run.HudFeed.fight(level.getServer(), new com.killclaude.net.HudPayload.Fight(bar.getId(), battle.title() != null,
                    battle.wave(), battle.waveCount(), battle.left(), battle.waveSize()));
            Set<ServerPlayer> near = new HashSet<>();
            for (ServerPlayer p : here) if (p.position().distanceToSqr(battle.centre()) < RANGE * RANGE) near.add(p);
            for (ServerPlayer p : com.killclaude.watch.Watchers.of(level.getServer())) if (p.position().distanceToSqr(battle.centre()) < RANGE * RANGE) near.add(p);
            for (ServerPlayer p : List.copyOf(bar.getPlayers())) if (!near.contains(p)) bar.removePlayer(p);
            near.forEach(bar::addPlayer);
        }
        // A boss can turn out to be somebody else.
        if (battle.wave() != before && bar != null) {
            bar.setName(battle.title() != null ? battle.title() : Component.translatable("killclaude.run.wave", battle.wave(), battle.waveCount()));
        }
        return done;
    }

    /** A room that locks, or a boss: the whole party is in it or it doesn't begin. */
    private boolean gathers(Site.Fight fight) {
        return !fight.locks().isEmpty() || site.bosses.containsKey(fight.id());
    }

    void startWhereEntered(List<ServerPlayer> here) {
        for (Site.Fight fight : site.fights) {
            if (!gathers(fight) && live.ticks() % 5 != 0) continue;
            if (live.isCleared(fight.id()) || battles.containsKey(fight.id())) continue;
            if (fight.poi() != null && !run.livePoi(fight.poi())) continue;
            if (site.fightWhen.containsKey(fight.id()) && !site.fightWhen.get(fight.id()).test(live)) continue;
            AABB trigger = site.world(fight.trigger());
            Predicate<ServerPlayer> inside = p -> run.siteOf(p) == live && trigger.contains(p.position().add(0, 0.1, 0));
            if (gathers(fight)) {
                ServerPlayer leader = run.countdowns().tick("fight/" + site.id + "/" + fight.id(), Gather.Kind.FIGHT, inside,
                        Component.translatable("killclaude.together.fight"), true);
                if (leader == null) continue;
                run.bring(live, leader, inside.negate());
                here = live.playersHere();
            } else if (here.stream().noneMatch(p -> !p.isSpectator() && inside.test(p))) {
                continue;
            }
            begin(fight, here);
        }
    }

    private void finish(Site.Fight fight, List<ServerPlayer> here) {
        Encounter battle = battles.remove(fight.id());
        running.remove(fight.id());
        ServerBossEvent bar = bars.remove(fight.id());
        if (bar != null) bar.removeAllPlayers();
        live.facts().mark("fight", fight.id());
        tellOver(fight, battle, true);
        for (String lock : fight.locks()) live.openDoor(lock);
        for (String door : fight.opens()) live.openDoor(door);
        live.chests().appearAfter(fight.id());
        if (fight.onClear() != null) fight.onClear().accept(live);
        run.roomCleared(!place(battle).equals(run.hub().site.id), here);
    }

    /** The fights someone at this spot is part of: the ones whose bar they see. */
    Set<String> around(Vec3 at) {
        Set<String> out = new HashSet<>();
        battles.forEach((id, battle) -> {
            if (at.distanceToSqr(battle.centre()) < RANGE * RANGE) out.add(id);
        });
        return out;
    }

    void end() {
        battles.values().forEach(Encounter::end);
        battles.clear();
        running.clear();
        bars.values().forEach(ServerBossEvent::removeAllPlayers);
        bars.clear();
    }
}
