package com.killclaude.ai;

import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemTiers;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Reads the run and turns it into {@link Happening}s and a {@link Situation}. Changes nothing. It compares the run with a
 * moment ago, because the run doesn't announce its events yet (harness §6). Server thread only.
 */
public final class Watcher {
    static final String MAIN_AREA = "main area";
    /** Shares of full health: under the first is close to death, over the second is safe again. */
    private static final double LOW = 0.3, SAFE = 0.5;
    private static final int LATELY = 10;
    /** Rounds and food points under which somebody is short. */
    private static final int FEW_ROUNDS = 32, HUNGRY = 8;

    /** What is remembered about one player. */
    private static final class Seen {
        @Saved(Director.PART)
        final String tag;
        @Saved(Director.PART)
        final String name;
        @Saved(Director.PART)
        final Map<DamageEvent.Kind, Integer> kills = new EnumMap<>(DamageEvent.Kind.class);
        @Saved(Director.PART)
        int airKills, allKills, downs, betsWon, betsLost;
        @Saved(Director.PART)
        boolean low, out;
        @NotSaved("they come back one by one")
        boolean here = true;
        @NotSaved("a run is only saved with everybody in the main area")
        String site = MAIN_AREA;
        @Saved(Director.PART)
        final Set<String> chests = new HashSet<>();

        Seen(String tag, String name) {
            this.tag = tag;
            this.name = name;
        }
    }

    /** What a saved run keeps of it. */
    record Person(UUID id, String tag, String name, Map<DamageEvent.Kind, Integer> kills, int airKills, int allKills, int downs, int betsWon, int betsLost, boolean low, boolean out,
            Set<String> chests) {}

    record State(List<Person> players, Set<String> taken, List<Happening> all, int wools, int mountains, boolean bell) {}

    @NotSaved("the run itself")
    final Run run;
    @Saved(Director.PART)
    private final Map<UUID, Seen> players = new LinkedHashMap<>();
    @NotSaved("nothing is saved in a fight")
    private final Set<String> fights = new LinkedHashSet<>();
    @Saved(Director.PART)
    private final Set<String> taken = new HashSet<>();
    @Saved(Director.PART)
    private final List<Happening> all = new ArrayList<>();
    @Saved(Director.PART)
    private int wools, mountains;
    @Saved(Director.PART)
    private boolean bell;
    @NotSaved("nothing is saved in the finale or after it")
    private boolean finale, over;

    Watcher(Run run) {
        this.run = run;
    }

    State saved() {
        List<Person> people = new ArrayList<>();
        players.forEach((id, s) -> people.add(new Person(id, s.tag, s.name, new EnumMap<>(s.kills), s.airKills, s.allKills, s.downs, s.betsWon, s.betsLost, s.low, s.out, new TreeSet<>(s.chests))));
        return new State(people, new TreeSet<>(taken), List.copyOf(all), wools, mountains, bell);
    }

    /** Into one that hasn't seen anything yet, so that nothing is told a second time. */
    void load(State saved) {
        Map<UUID, Seen> people = new LinkedHashMap<>();
        for (Person p : saved.players) {
            Seen seen = new Seen(p.tag, p.name);
            p.kills.forEach((kind, n) -> {
                if (kind != null) seen.kills.put(kind, n);
            });
            seen.airKills = p.airKills;
            seen.allKills = p.allKills;
            seen.downs = p.downs;
            seen.betsWon = p.betsWon;
            seen.betsLost = p.betsLost;
            seen.low = p.low;
            seen.out = p.out;
            seen.here = false;
            seen.chests.addAll(p.chests);
            people.put(p.id, seen);
        }
        players.putAll(people);
        taken.addAll(saved.taken);
        saved.all.stream().filter(h -> h.kind() != null).forEach(all::add);
        wools = saved.wools;
        mountains = saved.mountains;
        bell = saved.bell;
    }

    // ---- Events ----------------------------------------------------------------------------------

    /** @return what happened since the last call */
    List<Happening> tick() {
        int before = all.size();
        if (run.ticks() % 5 != 0 && run.outcome() == null) return List.of();
        List<ServerPlayer> party = run.party();
        for (ServerPlayer player : party) {
            Seen seen = players.get(player.getUUID());
            if (seen == null) {
                seen = new Seen("P" + (players.size() + 1), Referee.name(player.getGameProfile().getName()));
                players.put(player.getUUID(), seen);
                tell(Happening.Kind.ARRIVED, seen.tag, "", "");
            }
            seen.here = true;
            player(player, seen);
        }
        for (Map.Entry<UUID, Seen> entry : players.entrySet()) {
            Seen seen = entry.getValue();
            if (!seen.here || party.stream().anyMatch(p -> p.getUUID().equals(entry.getKey()))) continue;
            seen.here = false;
            tell(Happening.Kind.LEFT, seen.tag, "", "");
        }
        fights();
        for (String wing : run.dealt().values()) {
            if (run.woolTaken(wing) && taken.add(wing)) tell(Happening.Kind.WOOL, "", wing, "");
        }
        while (wools < run.woolsPlaced()) tell(Happening.Kind.PLACED, "", "", "number " + ++wools);
        while (mountains < run.mountains()) {
            mountains++;
            tell(Happening.Kind.MOUNTAIN, "", "", "");
        }
        if (count(Happening.Kind.HELPED) == 0) {
            for (Site.Lost lost : run.hub().site.lost) {
                for (UUID who : run.hub().facts().players("lost", lost.id())) tell(Happening.Kind.HELPED, players.containsKey(who) ? players.get(who).tag : "", "", "");
            }
        }
        if (!bell && bellReady()) {
            bell = true;
            tell(Happening.Kind.BELL, "", "", "");
        }
        if (!finale && run.finaleStarted()) {
            finale = true;
            tell(Happening.Kind.FINALE, "", "", "");
        }
        if (!over && run.outcome() != null) {
            over = true;
            // The parts of the ending have words of their own.
            if (!run.stage() && (run.outcome() == Run.Outcome.WON || run.outcome() == Run.Outcome.NEXT)) tell(Happening.Kind.WON, "", "", "");
            else if (run.outcome() == Run.Outcome.WIPED) tell(Happening.Kind.WIPED, "", "", "");
        }
        return List.copyOf(all.subList(before, all.size()));
    }

    private void player(ServerPlayer player, Seen seen) {
        String site = place(run.siteOf(player));
        if (!site.equals(seen.site)) {
            seen.site = site;
            if (!site.equals(MAIN_AREA)) tell(Happening.Kind.ENTERED, seen.tag, site, "");
        }
        double health = player.getHealth() / player.getMaxHealth();
        if (player.isSpectator() != seen.out) {
            seen.out = player.isSpectator();
            if (seen.out) seen.downs++;
            // Once everybody is out or the run is won, coming back is only the way home.
            if (seen.out || run.outcome() == null) tell(seen.out ? Happening.Kind.DOWN : Happening.Kind.BACK, seen.tag, site, "");
        } else if (!seen.out) {
            if (!seen.low && health <= LOW) tell(Happening.Kind.LOW, seen.tag, site, "");
            if (health <= LOW) seen.low = true;
            else if (health >= SAFE) seen.low = false;
        }
        run.hub().loot().dealt().forEach((chest, size) -> {
            if (run.hub().loot().opened(chest, player) && seen.chests.add(chest.id())) {
                tell(Happening.Kind.CHEST, seen.tag, "", size.name().toLowerCase(java.util.Locale.ROOT));
            }
        });
    }

    private void fights() {
        for (LiveSite live : run.sites()) {
            for (Site.Fight fight : live.site.fights) fight(live, fight.id(), live.site.bosses.containsKey(fight.id()) ? "the boss" : "");
            for (Site.Shrine shrine : live.site.shrines) {
                if (shrine.kind() == Site.ShrineKind.COMBAT) fight(live, "shrine_" + shrine.id(), "at the combat shrine");
            }
        }
    }

    private void fight(LiveSite live, String id, String what) {
        String key = live.site.id + "/" + id;
        String where = place(live, id);
        if (live.fighting(id)) {
            if (fights.add(key)) tell(Happening.Kind.FIGHT, "", where, what);
        } else if (fights.remove(key) && live.isCleared(id)) {
            tell(Happening.Kind.FIGHT_WON, "", where, what);
        }
    }

    private void tell(Happening.Kind kind, String who, String where, String what) {
        all.add(new Happening(run.ticks(), kind, who, where, what));
    }

    /** A card of his has ended. */
    Happening card(Happening.Kind kind, String tag, String what) {
        for (Seen seen : players.values()) {
            if (!seen.tag.equals(tag)) continue;
            if (kind == Happening.Kind.BET_WON) seen.betsWon++;
            if (kind == Happening.Kind.BET_LOST) seen.betsLost++;
        }
        tell(kind, tag, "", what);
        return all.getLast();
    }

    boolean knowsEverybody() {
        return !run.party().isEmpty() && run.party().stream().allMatch(p -> players.containsKey(p.getUUID()));
    }

    @Nullable ServerPlayer player(String tag) {
        return run.party().stream().filter(p -> tag.equals(tag(p))).findFirst().orElse(null);
    }

    /** Called for every kill by somebody of the party. */
    void killed(ServerPlayer player, TriggerContext ctx) {
        Seen seen = players.get(player.getUUID());
        if (seen == null || ctx.damage() == null) return;
        seen.kills.merge(ctx.damage().kind, 1, Integer::sum);
        seen.allKills++;
        if (!player.onGround()) seen.airKills++;
    }

    // ---- Asking ----------------------------------------------------------------------------------

    /** How often this has happened in this run. */
    public int count(Happening.Kind kind) {
        return (int) all.stream().filter(h -> h.kind() == kind).count();
    }

    @Nullable Happening last() {
        return all.isEmpty() ? null : all.getLast();
    }

    /** A player's tag, or null for someone who isn't in this run. */
    @Nullable String tag(ServerPlayer player) {
        Seen seen = players.get(player.getUUID());
        return seen == null ? null : seen.tag;
    }

    String name(String tag) {
        return players.values().stream().filter(s -> s.tag.equals(tag)).map(s -> s.name).findFirst().orElse("");
    }

    boolean fighting() {
        return run.sites().stream().anyMatch(LiveSite::fighting);
    }

    boolean fightingABoss() {
        return run.finaleStarted() || run.sites().stream().anyMatch(live -> live.site.bosses.keySet().stream().anyMatch(live::fighting));
    }

    boolean bellReady() {
        return run.outcome() == null && !run.finaleStarted() && run.woolsPlaced() >= Run.WOOLS_NEEDED
                && run.dealt().values().stream().filter(run::woolTaken).count() == run.woolsPlaced();
    }

    /** Whether an ordinary fight is still to come: the shrine, or one in a branch that isn't done. */
    boolean fightAhead() {
        for (LiveSite live : run.sites()) {
            if (live != run.hub() && run.woolTaken(live.site.id)) continue;
            for (Site.Fight fight : live.site.fights) {
                // The hub's ambush only comes with the first wool.
                if (live.site.bosses.containsKey(fight.id()) || live.isCleared(fight.id()) || live.fighting(fight.id()) || fight.id().equals("ambush")) continue;
                String branch = place(live, fight.id());
                if (branch.equals(MAIN_AREA) || run.dealt().containsValue(branch) && !run.woolTaken(branch)) return true;
            }
            for (Site.Shrine shrine : live.site.shrines) {
                if (shrine.kind() == Site.ShrineKind.COMBAT && !live.isCleared("shrine_" + shrine.id()) && !live.fighting("shrine_" + shrine.id())) return true;
            }
        }
        return false;
    }

    static String place(@Nullable LiveSite live) {
        return live == null || live == live.run.hub() ? MAIN_AREA : live.site.id;
    }

    /** Two branches are buildings in the main area, and their fights carry their names. */
    private static String place(LiveSite live, String fight) {
        if (live != live.run.hub()) return live.site.id;
        return fight.startsWith("greenhouse") ? "greenhouse" : fight.startsWith("drop_") ? "drop_tower" : MAIN_AREA;
    }

    /** What this player is short of, in the words of the delivery card's options. */
    static List<String> needs(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        if (player.isSpectator()) return out;
        if (player.getHealth() <= player.getMaxHealth() * 0.4) out.add("health");
        if (player.getFoodData().getFoodLevel() <= HUNGRY) out.add("food");
        if (GunKit.hasGun(player) && GunKit.rounds(player) < FEW_ROUNDS) out.add("bullets");
        return out;
    }

    Situation situation(int layer, Act.Voice voice, Purse purse, List<Legal> legal, String note) {
        List<Situation.Person> people = new ArrayList<>();
        for (ServerPlayer player : run.party()) {
            Seen seen = players.get(player.getUUID());
            if (seen != null) people.add(person(player, seen));
        }
        List<String> open = new ArrayList<>(), done = new ArrayList<>();
        for (String wing : run.dealt().values()) (run.woolTaken(wing) ? done : open).add(wing);
        List<String> lately = lately();
        return new Situation(layer, voice, run.map(), run.seed(), run.ticks() / 20, run.difficulty(), run.woolsPlaced(), bellReady(), List.copyOf(open), List.copyOf(done),
                List.copyOf(people), lately, purse.hand, purse.left(), purse.inPlay(), List.copyOf(legal), note);
    }

    /** The last few, with the same thing several times in a row told once. */
    private List<String> lately() {
        List<String> out = new ArrayList<>();
        String before = "";
        int times = 1;
        for (int i = all.size() - 1; i >= 0; i--) {
            String text = all.get(i).text();
            if (text.equals(before)) {
                out.set(0, text + " x" + ++times);
                continue;
            }
            if (out.size() == LATELY) break;
            before = text;
            times = 1;
            out.addFirst(text);
        }
        return List.copyOf(out);
    }

    private static Situation.Person person(ServerPlayer player, Seen seen) {
        Map<String, Integer> weapons = new LinkedHashMap<>(), items = new LinkedHashMap<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            boolean weapon = WeaponLoot.isWeapon(stack);
            if (weapon || ItemTiers.of(stack) != null) (weapon ? weapons : items).merge(Referee.plain(stack.getHoverName().getString(), 40), stack.getCount(), Integer::sum);
        }
        return new Situation.Person(seen.tag, seen.name, Math.round(player.getHealth()), Math.round(player.getMaxHealth()), com.killclaude.items.Tokens.balance(player),
                counted(weapons), counted(items), style(seen), List.copyOf(needs(player)), seen.downs, player.isSpectator(), seen.site, seen.betsWon, seen.betsLost);
    }

    private static List<String> counted(Map<String, Integer> things) {
        return things.entrySet().stream().map(e -> e.getValue() == 1 ? e.getKey() : e.getKey() + " x" + e.getValue()).toList();
    }

    /** From the kills: "70% shots, mostly in the air". Empty until there are enough to say anything. */
    private static String style(Seen seen) {
        if (seen.allKills < 5) return "";
        var most = seen.kills.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
        String how = switch (most.getKey()) {
            case MELEE -> "up close";
            case RANGED -> "shots";
            case AREA -> "blasts";
            case STATUS -> "fire and frost";
            case PHYSICS -> "thrown objects";
        };
        return 100 * most.getValue() / seen.allKills + "% " + how + (seen.airKills * 2 > seen.allKills ? ", mostly in the air" : "");
    }
}
