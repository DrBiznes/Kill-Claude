package com.killclaude.meta.unlock;

import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.status.Statuses;
import com.killclaude.items.BuildTag;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunManager;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Notes what the players of a run do ({@link Deed}). Everybody earns for themselves, also in a friend's run. Practice doesn't count. */
final class DeedWatch {
    private DeedWatch() {}

    /** Ticks between two looks, and between two times kills go into the profile, which is a message and a file each time. */
    private static final int LOOK = 20, PAY = 100;
    /** Two hearts. */
    private static final float CLOSE = 4;
    /** What counts as a big hit, the time a crowd has to fall in, and how far is far. All are in the hints ({@code unlocks.json}). */
    static final int BIG = 40, CROWD_TICKS = 60, FAR = 20;

    private static final Map<UUID, Map<Deed, Integer>> KILLS = new HashMap<>();
    /** The most noted of each player in this run, by deed. */
    private static final Map<UUID, Map<String, Integer>> MOST = new HashMap<>();
    /** When each player's last kills were. */
    private static final Map<UUID, ArrayDeque<Integer>> FALLEN = new HashMap<>();
    private static int ticks;

    static void told(Run run, RunEvent event) {
        // Into the next layer it is the same run.
        if (event instanceof RunEvent.Over over && over.outcome() != Run.Outcome.NEXT) ItemPool.end();
        if (!run.counts()) return;
        switch (event) {
            case RunEvent.Began began -> {
                MOST.clear();
                FALLEN.clear();
            }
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
        if (!(ctx.owner() instanceof ServerPlayer player) || !counts(player)) return;
        deeds(player, ctx.other()).forEach(deed -> note(player, deed));
        int now = player.server.getTickCount();
        ArrayDeque<Integer> fallen = FALLEN.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        fallen.addLast(now);
        while (now - fallen.peekFirst() > CROWD_TICKS) fallen.removeFirst();
        most(player, Deed.CROWD.id(), fallen.size());
    }

    /** What defeating somebody now counts as. */
    static Set<Deed> deeds(ServerPlayer player, @Nullable LivingEntity target) {
        EnumSet<Deed> out = EnumSet.noneOf(Deed.class);
        if (!player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger()) out.add(Deed.AIR_KILLS);
        Set<BuildTag> hand = BuildTag.of(player.getMainHandItem());
        if (hand.contains(BuildTag.WAND) || hand.contains(BuildTag.BOOK)) out.add(Deed.SPELL_KILLS);
        if (hand.contains(BuildTag.GUN)) out.add(Deed.GUN_KILLS);
        if (hand.contains(BuildTag.MELEE)) out.add(Deed.MELEE_KILLS);
        if (target == null) return out;
        if (target.distanceToSqr(player) >= FAR * FAR) out.add(Deed.FAR_KILLS);
        if (Statuses.bleeds(target) > 0) out.add(Deed.BLEED_KILLS);
        if (Statuses.burns(target)) out.add(Deed.BURN_KILLS);
        if (target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) out.add(Deed.COLD_KILLS);
        return out;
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
            most(player, Deed.WEAPONS_CARRIED.id(), WeaponLoot.carried(player));
            int items = 0;
            for (Passive passive : Passive.values()) if (ItemServer.count(player, passive) > 0) items++;
            most(player, Deed.ITEMS_CARRIED.id(), items);
            for (Passive passive : ASKED) most(player, Deed.copies(passive), ItemServer.count(player, passive));
        }
    }

    /** The items some other one asks copies of. */
    private static final List<Passive> ASKED = Arrays.stream(Passive.values()).filter(p -> Unlocks.all().values().stream().anyMatch(goal -> goal.deed().equals(Deed.copies(p)))).toList();

    /** Into the profile only when it is more than before in this run. One of anything is nothing to note. */
    private static void most(ServerPlayer player, String deed, int n) {
        Map<String, Integer> mine = MOST.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        if (n <= mine.getOrDefault(deed, 1)) return;
        mine.put(deed, n);
        Unlocked.count(player.getUUID(), deed, n, true);
    }

    private static boolean counts(ServerPlayer player) {
        Run run = RunManager.current();
        return run != null && run.counts() && run.has(player);
    }

    static void hit(TriggerContext ctx) {
        if (ctx.damage() != null && ctx.damage().amount >= BIG && ctx.owner() instanceof ServerPlayer player && counts(player)) note(player, Deed.BIG_HITS);
    }

    static void crit(TriggerContext ctx) {
        if (ctx.owner() instanceof ServerPlayer player && counts(player)) note(player, Deed.CRITS);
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
        MOST.clear();
        FALLEN.clear();
        ItemPool.end();
    }
}
