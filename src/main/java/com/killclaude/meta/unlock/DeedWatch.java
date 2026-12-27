package com.killclaude.meta.unlock;

import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.BuildTag;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunManager;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Notes what the players of a run do ({@link Deed}). Everybody earns for themselves, also in a friend's run. Practice doesn't count. */
final class DeedWatch {
    private DeedWatch() {}

    /** Ticks between two looks, and between two times kills go into the profile, which is a message and a file each time. */
    private static final int LOOK = 20, PAY = 100;
    /** Two hearts. */
    private static final float CLOSE = 4;

    private static final Map<UUID, Map<Deed, Integer>> KILLS = new HashMap<>();
    /** The most weapons noted of each player in this run. */
    private static final Map<UUID, Integer> CARRIED = new HashMap<>();
    private static int ticks;

    static void told(Run run, RunEvent event) {
        // Into the next layer it is the same run.
        if (event instanceof RunEvent.Over over && over.outcome() != Run.Outcome.NEXT) ItemPool.end();
        if (!run.counts()) return;
        switch (event) {
            case RunEvent.Began began -> CARRIED.clear();
            case RunEvent.Arrived arrived -> run.party().stream().filter(p -> p.getUUID().equals(arrived.player())).forEach(ItemPool::greet);
            case RunEvent.Down down -> Deed.DOWNS.done(down.player(), 1);
            case RunEvent.WoolTaken wool -> everybody(run).forEach(id -> {
                Deed.BRANCHES.done(id, 1);
                Unlocked.count(id, Deed.branch(wool.branch()), 1, false);
            });
            case RunEvent.FightOver fight when fight.won() -> won(run, fight);
            case RunEvent.Got got when got.source() == RunEvent.Source.GOLDEN_CHEST -> Deed.GOLDEN_CHESTS.done(got.player(), 1);
            case RunEvent.Paid paid when paid.why() == RunEvent.Pay.SHRINE -> here(run).forEach(p -> Deed.SHRINES.done(p.getUUID(), 1));
            case RunEvent.Over over -> {
                pay();
                if (over.outcome() != Run.Outcome.WON && over.outcome() != Run.Outcome.WIPED) return;
                for (UUID id : everybody(run)) {
                    Deed.RUNS.done(id, 1);
                    if (over.outcome() == Run.Outcome.WON) Deed.WINS.done(id, 1);
                }
            }
            default -> {}
        }
    }

    private static void won(Run run, RunEvent.FightOver fight) {
        for (ServerPlayer player : here(run)) {
            if (!run.placeOf(player).equals(fight.place())) continue;
            if (fight.boss()) Deed.BOSSES.done(player.getUUID(), 1);
            if (!player.isSpectator() && player.getHealth() <= CLOSE) Deed.CLOSE_CALLS.done(player.getUUID(), 1);
        }
    }

    static void killed(TriggerContext ctx) {
        Run run = RunManager.current();
        if (run == null || !run.counts() || !(ctx.owner() instanceof ServerPlayer player) || !run.has(player)) return;
        if (!player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger()) note(player, Deed.AIR_KILLS);
        Set<BuildTag> hand = BuildTag.of(player.getMainHandItem());
        if (hand.contains(BuildTag.WAND) || hand.contains(BuildTag.BOOK)) note(player, Deed.SPELL_KILLS);
    }

    private static void note(ServerPlayer player, Deed deed) {
        KILLS.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Deed.class)).merge(deed, 1, Integer::sum);
    }

    static void tick() {
        ticks++;
        if (ticks % PAY == 0) pay();
        Run run = RunManager.current();
        if (ticks % LOOK != 0 || run == null || !run.counts() || run.outcome() != null) return;
        for (ServerPlayer player : run.party()) {
            int weapons = WeaponLoot.carried(player);
            if (weapons <= CARRIED.getOrDefault(player.getUUID(), 1)) continue;
            CARRIED.put(player.getUUID(), weapons);
            Deed.WEAPONS_CARRIED.done(player.getUUID(), weapons);
        }
    }

    private static void pay() {
        Map<UUID, Map<Deed, Integer>> now = Map.copyOf(KILLS);
        KILLS.clear();
        now.forEach((id, deeds) -> deeds.forEach((deed, n) -> deed.done(id, n)));
    }

    private static Collection<ServerPlayer> here(Run run) {
        return List.copyOf(run.party());
    }

    /** Also whoever has lost the connection for now. */
    private static Set<UUID> everybody(Run run) {
        Set<UUID> all = new LinkedHashSet<>();
        run.party().forEach(p -> all.add(p.getUUID()));
        all.addAll(run.away());
        return all;
    }

    static void stopped() {
        KILLS.clear();
        CARRIED.clear();
        ItemPool.end();
    }
}
