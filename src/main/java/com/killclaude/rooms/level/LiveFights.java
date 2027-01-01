package com.killclaude.rooms.level;

import com.killclaude.director.Battle;
import com.killclaude.director.BossBattle;
import com.killclaude.director.Economy;
import com.killclaude.director.Encounter;
import com.killclaude.enemy.Cast;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.together.Gather;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The fights of a {@link LiveSite}: which are going on, their bars, what starts them and what winning one opens. Server thread only.
 */
final class LiveFights {
    /** Within this many blocks of a fight, you are in it. */
    private static final double RANGE = 80;
    /** Ticks for which the enemies left stay marked for somebody who was told at the way out. */
    private static final int MARKED = 400;

    private final LiveSite live;
    private final Site site;
    private final Run run;
    private final ServerLevel level;
    private final Map<String, Encounter> battles = new HashMap<>();
    /** The fights those battles belong to, authored or not. */
    private final Map<String, Site.Fight> running = new HashMap<>();
    private final Map<String, ServerBossEvent> bars = new HashMap<>();
    /** Who was told at a way out that it is shut, and until when the enemies left are marked for them. */
    private final Map<UUID, Integer> told = new HashMap<>();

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

    /** Whether a fight's middle or one of its living enemies is this close. World coordinates. */
    boolean near(Vec3 at, double range) {
        return battles.values().stream().anyMatch(battle -> battle.centre().distanceToSqr(at) < range * range
                || battle.enemies().stream().map(level::getEntity).anyMatch(e -> e != null && e.isAlive() && e.position().distanceToSqr(at) < range * range));
    }

    /** Whether a fight is going on in one of these boxes. Level coordinates. */
    boolean inside(List<AABB> boxes) {
        return battles.values().stream().anyMatch(battle -> within(boxes, battle));
    }

    private boolean within(List<AABB> boxes, Encounter battle) {
        return boxes.stream().anyMatch(box -> site.world(box).contains(battle.centre()));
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
        return site.buildings.values().stream().filter(b -> within(b.inside(), battle))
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
        callOff(battle -> true, fight -> true);
    }

    /** The same for what is in these boxes only, level coordinates: a branch that stands on the map, with its wool taken. */
    void callOff(List<AABB> boxes) {
        callOff(battle -> within(boxes, battle), fight -> boxes.stream().anyMatch(box -> box.contains(fight.trigger().getCenter())
                || fight.spawns().stream().anyMatch(spawn -> box.contains(spawn.pos()))));
    }

    private void callOff(Predicate<Encounter> which, Predicate<Site.Fight> authored) {
        for (Site.Fight fight : List.copyOf(running.values())) {
            if (!which.test(battles.get(fight.id()))) continue;
            Encounter battle = battles.remove(fight.id());
            running.remove(fight.id());
            battle.end();
            tellOver(fight, battle, false);
            ServerBossEvent bar = bars.remove(fight.id());
            if (bar != null) bar.removeAllPlayers();
            for (String lock : fight.locks()) live.openDoor(lock);
        }
        site.fights.stream().filter(authored).forEach(fight -> live.skip(fight.id()));
    }

    /** Whether nobody can leave the branch while this goes on. Its bar stays with them wherever they are in there. */
    private boolean holds(Encounter battle) {
        if (run.hub() != live) return true;
        Site.Building building = run.building() == null ? null : site.buildings.get(run.building());
        return building != null && within(building.inside(), battle);
    }

    /** Somebody stands at a way out that a fight keeps shut: says so, and marks who is left for a while. Call it every tick. */
    void tellShut(ServerPlayer player) {
        Integer until = told.put(player.getUUID(), live.ticks() + MARKED);
        if (until != null && live.ticks() % 20 != 0) return;
        if (until == null) player.playNotifySound(SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8f, 0.8f);
        int left = battles.values().stream().filter(this::holds).mapToInt(Encounter::left).sum();
        player.displayClientMessage(left == 0 ? Component.translatable("killclaude.run.shut") : left == 1
                ? Component.translatable("killclaude.run.shut.one") : Component.translatable("killclaude.run.shut.left", left), true);
    }

    /** The enemies left in a fight that keeps this player in and that they walked away from, or that they were just told about at the way out. */
    List<Vec3> leftBehind(ServerPlayer player) {
        if (!told.containsKey(player.getUUID()) && !around(player.position()).isEmpty()) return List.of();
        List<Vec3> out = new ArrayList<>();
        for (Encounter battle : battles.values()) {
            if (!holds(battle)) continue;
            int before = out.size();
            for (UUID id : battle.enemies()) {
                Entity enemy = level.getEntity(id);
                if (enemy != null && enemy.isAlive()) out.add(enemy.position());
            }
            // Too far off to be loaded, or still on their way.
            if (out.size() == before) out.add(battle.centre());
        }
        return out;
    }

    void tick(List<ServerPlayer> here) {
        told.values().removeIf(until -> until < live.ticks());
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
            boolean holds = holds(battle);
            for (ServerPlayer p : here) if (holds || p.position().distanceToSqr(battle.centre()) < RANGE * RANGE) near.add(p);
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
        run.bossDown(live, fight);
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
