package com.killclaude.stats;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.KcIds;
import com.killclaude.Build;
import com.killclaude.KillClaude;
import com.killclaude.ai.Directors;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.Tokens;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Listens to the run that is on, adds up its {@link RunStats} and writes its file. Practice is recorded too, and marked. Server thread only. */
public final class StatsRecorder {
    private StatsRecorder() {}

    static final int FORMAT = 1;
    private static final int SECOND = 20;
    /** Seconds between two looks at what everybody has, and between two times the totals are written. */
    private static final int LOOK = 5, TOTALS = 30;
    /** Rounds from which on somebody has plenty: from here the Pacer drops none. */
    private static final int MANY_ROUNDS = com.killclaude.director.Pacer.WELL_STOCKED;

    /** The run that is on, or the last one. */
    private static @Nullable Recording now;

    private static final class Recording {
        Run run;
        final RunStats stats;
        final StatsFile file;
        boolean closed;
        boolean directorTold;
        final Map<UUID, Purse> purses = new HashMap<>();
        final Map<String, Fight> fights = new LinkedHashMap<>();
        /** The last thing that hurt each player outside our own damage, such as hunger. */
        final Map<UUID, String> hurtBy = new HashMap<>();
        final Map<UUID, Integer> hungerBefore = new HashMap<>();
        float healthBefore;
        boolean failed;

        Recording(Run run, RunStats stats) {
            this.run = run;
            this.stats = stats;
            this.file = new StatsFile(StatsFile.folder().resolve(stats.file));
        }

        /** Ticks since the run began, over all layers. */
        int ticks() {
            return run.ticks();
        }

        String place(String id) {
            return run.layer() + "/" + id;
        }

        Tally at(ServerPlayer player) {
            return stats.playerOrNew(player.getUUID()).at(place(run.placeOf(player)));
        }

        String tag(UUID player) {
            return stats.playerOrNew(player).tag;
        }

        JsonObject line(String what) {
            JsonObject line = new JsonObject();
            line.addProperty("what", what);
            line.addProperty("t", ticks());
            return line;
        }

        void totals() {
            JsonObject line = line("totals");
            stats.toJson().entrySet().forEach(e -> line.add(e.getKey(), e.getValue()));
            file.write(line);
        }
    }

    /** What somebody had at the last look, and by how much it should have changed since. The rest came from something nobody told us of. */
    private static final class Purse {
        int had, change;
    }

    private record Had(float health, int rounds, int healing, int food, double taken, double dealt, double healed, double shots, double downs) {
        static Had of(ServerPlayer player, PlayerStats stats) {
            return new Had(player.isSpectator() ? 0 : player.getHealth(), GunKit.rounds(player), Supplies.carried(player, Supplies.HEALING), Supplies.carried(player, Supplies.FOOD),
                    stats.sum(Measure.TAKEN), stats.sum(Measure.DEALT), stats.sum(Measure.HEALED), stats.sum(Measure.USED), stats.sum(Measure.DOWNS));
        }
    }

    private record Fight(String place, String id, boolean boss, int began, Map<UUID, Had> before) {}

    static @Nullable RunStats statsOf(Run run) {
        return now != null && now.run == run ? now.stats : null;
    }

    public static void init() {
        RunEvents.listen(StatsRecorder::told);
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, (ServerTickEvent.Post event) -> safely(StatsRecorder::tick));
        bus.addListener((ServerStoppedEvent event) -> {
            now = null;
            Stats.clear();
            StatsFile.flush();
        });
        // Last, so that it is what really happens.
        bus.addListener(EventPriority.LOWEST, (LivingHealEvent event) -> safely(() -> healed(event)));
        bus.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) -> {
            if (now != null) now.healthBefore = event.getEntity().getHealth();
        });
        bus.addListener(EventPriority.LOWEST, (LivingDamageEvent.Post event) -> safely(() -> hurtOtherwise(event)));
        bus.addListener((LivingEntityUseItemEvent.Tick event) -> {
            if (event.getEntity() instanceof ServerPlayer player && on(player)) now.hungerBefore.put(player.getUUID(), player.getFoodData().getFoodLevel());
        });
        bus.addListener((LivingEntityUseItemEvent.Finish event) -> safely(() -> usedUp(event)));
        bus.addListener((ItemEntityPickupEvent.Post event) -> safely(() -> pickedUp(event)));
        bus.addListener(EventPriority.LOWEST, (EntityJoinLevelEvent event) -> safely(() -> fell(event)));
        bus.addListener(EventPriority.LOWEST, (ItemTossEvent event) -> safely(() -> thrownAway(event)));
        for (TriggerType attack : new TriggerType[] {TriggerType.ON_SHOT, TriggerType.ON_CAST, TriggerType.ON_SWING}) {
            Combat.api().registerTrigger(attack, ctx -> {
                if (!(ctx.owner() instanceof ServerPlayer player) || !on(player)) return;
                ItemStack with = WeaponLoot.isWeapon(player.getMainHandItem()) ? player.getMainHandItem() : player.getOffhandItem();
                now.at(player).add(Measure.USES, with.isEmpty() ? "nothing" : RunEvent.Thing.of(with).id(), 1);
                if (attack == TriggerType.ON_SHOT) now.at(player).add(Measure.USED, Supplies.BULLETS, 1);
            });
        }
    }

    /** Nothing that goes wrong in here may reach the game. The log hears of the first time in a run. */
    private static void safely(Runnable work) {
        try {
            work.run();
        } catch (RuntimeException e) {
            if (now == null || !now.failed) KillClaude.LOGGER.error("[stats] something wasn't counted", e);
            if (now != null) now.failed = true;
        }
    }

    private static boolean on(ServerPlayer player) {
        return now != null && !now.closed && now.run.has(player);
    }

    // ---- What the run announces ------------------------------------------------------------------

    private static void told(Run run, RunEvent event) {
        if (event instanceof RunEvent.Began began) {
            begin(run, began.again());
            return;
        }
        if (now == null || now.run != run || now.closed) return;
        switch (event) {
            case RunEvent.Arrived e -> arrived(e);
            case RunEvent.Dropped e -> now.file.write(who("dropped", e.player()));
            case RunEvent.FightBegan e -> fightBegan(e);
            case RunEvent.FightOver e -> {
                Fight fight = now.fights.remove(e.place() + "/" + e.fight());
                if (fight != null) fightOver(fight, e.won() ? "won" : "walked_away");
            }
            case RunEvent.Down e -> down(e.player(), e.place(), Measure.DOWNS, "down");
            case RunEvent.Spared e -> down(e.player(), e.place(), Measure.SPARED, "spared");
            case RunEvent.Up e -> now.file.write(who("up", e.player()));
            case RunEvent.Got e -> got(e);
            case RunEvent.Paid e -> {
                Set<UUID> all = new java.util.LinkedHashSet<>(run.away());
                run.party().forEach(player -> all.add(player.getUUID()));
                for (UUID player : all) earned(player, e.each(), e.why().name().toLowerCase(Locale.ROOT));
            }
            case RunEvent.WoolTaken e -> now.file.write(at(who("wool_taken", e.player()), e.branch()));
            case RunEvent.WoolPlaced e -> now.file.write(at(who("wool_placed", e.player()), e.branch()));
            case RunEvent.Helped e -> now.file.write(who("helped", e.player()));
            case RunEvent.TurtleWoke e -> now.file.write(now.line("turtle"));
            case RunEvent.Rode e -> now.file.write(who("rode", e.player()));
            case RunEvent.MountainRaised e -> now.file.write(now.line("mountain"));
            case RunEvent.FinaleBegan e -> now.file.write(now.line("finale"));
            case RunEvent.Over e -> over(e.outcome());
            default -> {}
        }
    }

    private static JsonObject who(String what, UUID player) {
        JsonObject line = now.line(what);
        line.addProperty("player", now.tag(player));
        return line;
    }

    private static JsonObject at(JsonObject line, String place) {
        line.addProperty("place", now.place(place));
        return line;
    }

    private static void begin(Run run, boolean again) {
        // Another layer of the run that is on already.
        boolean onward = now != null && !again && now.run.id().equals(run.id());
        RunStats stats = onward ? now.stats : new RunStats(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + "-" + run.map() + "-" + run.id().toString().substring(0, 8) + ".jsonl");
        run.keep(stats);
        now = new Recording(run, stats);
        JsonObject line = now.line("run");
        line.addProperty("format", FORMAT);
        line.addProperty("id", run.id().toString());
        line.addProperty("again", again);
        line.addProperty("at", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        line.addProperty("build", Build.NAME);
        line.addProperty("kind", kind(run));
        line.addProperty("from", run.hub().level.getServer().getPlayerList().getPlayers().stream().anyMatch(p -> Playground.isPlayground(p.level())) ? "playground" : "hub");
        line.addProperty("level", level(run));
        JsonObject layer = new JsonObject(), branches = new JsonObject();
        layer.addProperty("layer", run.layer());
        layer.addProperty("map", run.map());
        // As text: a page reads numbers less exactly.
        layer.addProperty("seed", String.valueOf(run.runSeed()));
        run.dealt().forEach(branches::addProperty);
        layer.add("branches", branches);
        line.add("layer", layer);
        now.file.write(line);
        StatsFile.prune();
    }

    private static String kind(Run run) {
        boolean test = Integer.getInteger("killclaude.dev.runSelfTest", 0) > 0 || !System.getProperty("killclaude.dev.home", "").isEmpty();
        return test ? "robot" : run.counts() ? "real" : "practice";
    }

    /** The difficulty level the party chose, as an id. */
    static String level(Run run) {
        return run.temperature().id();
    }

    private static void arrived(RunEvent.Arrived e) {
        ServerPlayer player = player(e.player());
        if (player == null) return;
        JsonArray pack = new JsonArray();
        Set<String> things = new TreeSet<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && Supplies.kind(stack) == null) things.add(RunEvent.Thing.of(stack).id());
        }
        things.forEach(pack::add);
        JsonObject line = who("arrived", e.player());
        line.addProperty("back", e.back());
        line.add("pack", pack);
        now.file.write(line);
        // Told before their first place is, so this may not be theirs yet.
        now.purses.remove(e.player());
        if (e.back()) return;
        for (String kind : List.of(Supplies.BULLETS, Supplies.HEALING, Supplies.FOOD)) now.at(player).add(Measure.FOUND, kind + "/start", Supplies.carried(player, kind));
    }

    private static @Nullable ServerPlayer player(UUID id) {
        return now.run.party().stream().filter(p -> p.getUUID().equals(id)).findFirst().orElse(null);
    }

    private static void got(RunEvent.Got e) {
        Tally tally = now.stats.playerOrNew(e.player()).at(now.place(e.place()));
        String source = e.source().name().toLowerCase(Locale.ROOT);
        for (RunEvent.Thing thing : e.things()) {
            String kind = Supplies.kind(thing.id());
            if (kind != null) tally.add(Measure.FOUND, kind + "/" + source, thing.count());
            else tally.add(Measure.GOT, thing.id(), thing.count());
        }
        if (e.source() == RunEvent.Source.SHOP || e.source() == RunEvent.Source.MEAL) {
            // The first is what was on the shelf, the rest its bullets.
            if (!e.things().isEmpty()) tally.add(Measure.BOUGHT, e.things().getFirst().id(), 1);
        } else {
            tally.add(Measure.OPENED, source, 1);
        }
        if (e.price() <= 0) return;
        tally.add(Measure.SPENT, source, e.price());
        Purse purse = now.purses.get(e.player());
        if (purse != null) purse.change -= e.price();
    }

    private static void down(UUID id, String place, Measure measure, String what) {
        ServerPlayer player = player(id);
        DamageEvent hit = player == null ? null : Stats.landingOn(player);
        String by = hit != null ? cause(hit) : now.hurtBy.getOrDefault(id, "unknown");
        now.stats.playerOrNew(id).at(now.place(place)).add(measure, by, 1);
        JsonObject line = at(who(what, id), place);
        line.addProperty("by", by);
        now.file.write(line);
    }

    // ---- Fights ----------------------------------------------------------------------------------

    private static void fightBegan(RunEvent.FightBegan e) {
        Map<UUID, Had> before = new LinkedHashMap<>();
        for (UUID id : e.players()) {
            ServerPlayer player = player(id);
            if (player != null) before.put(id, Had.of(player, now.stats.playerOrNew(id)));
        }
        now.fights.put(e.place() + "/" + e.fight(), new Fight(e.place(), e.fight(), e.boss(), now.ticks(), before));
    }

    private static void fightOver(Fight fight, String how) {
        JsonObject line = at(now.line("fight"), fight.place()), players = new JsonObject();
        line.addProperty("fight", fight.id());
        line.addProperty("boss", fight.boss());
        line.addProperty("end", how);
        line.addProperty("began", fight.began());
        fight.before().forEach((id, was) -> {
            ServerPlayer player = player(id);
            if (player == null) return;
            Had is = Had.of(player, now.stats.playerOrNew(id));
            JsonObject one = new JsonObject();
            one.add("health", pair(was.health(), is.health()));
            one.add("bullets", pair(was.rounds(), is.rounds()));
            one.add("healing", pair(was.healing(), is.healing()));
            one.add("food", pair(was.food(), is.food()));
            one.addProperty("max", player.getMaxHealth());
            one.addProperty("taken", round(is.taken() - was.taken()));
            one.addProperty("dealt", round(is.dealt() - was.dealt()));
            one.addProperty("healed", round(is.healed() - was.healed()));
            one.addProperty("shots", round(is.shots() - was.shots()));
            one.addProperty("downs", round(is.downs() - was.downs()));
            players.add(now.tag(id), one);
        });
        line.add("players", players);
        now.file.write(line);
    }

    private static JsonArray pair(double before, double after) {
        JsonArray out = new JsonArray();
        out.add(round(before));
        out.add(round(after));
        return out;
    }

    private static double round(double much) {
        return Math.round(much * 10) / 10.0;
    }

    // ---- Every second ----------------------------------------------------------------------------

    private static void tick() {
        if (now == null || now.closed || RunManager.current() != now.run || now.run.ticks() % SECOND != 0) return;
        List<ServerPlayer> party = now.run.party();
        for (ServerPlayer player : party) second(player);
        if (!now.directorTold) {
            now.directorTold = true;
            JsonObject line = now.line("director");
            line.addProperty("mode", Directors.mode() == Directors.Mode.OFF ? "off" : Directors.mode().label());
            now.file.write(line);
        }
        int seconds = now.run.ticks() / SECOND;
        if (seconds % LOOK == 0) now.file.write(look(party));
        if (seconds % TOTALS == 0) now.totals();
    }

    private static void second(ServerPlayer player) {
        Tally tally = now.at(player);
        tally.add(Measure.TIME, "all", 1);
        balance(player, tally);
        if (player.isSpectator()) {
            tally.add(Measure.TIME, "ghost", 1);
            return;
        }
        if (fighting(player)) tally.add(Measure.TIME, "fight", 1);
        for (String what : Short.of(player)) tally.add(Measure.TIME, "short_" + what, 1);
        if (player.getHealth() >= player.getMaxHealth()) tally.add(Measure.TIME, "full_health", 1);
        if (GunKit.hasGun(player)) {
            tally.add(Measure.TIME, "gun", 1);
            if (GunKit.rounds(player) >= MANY_ROUNDS) tally.add(Measure.TIME, "many_bullets", 1);
        }
        Set<String> weapons = new TreeSet<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (WeaponLoot.isWeapon(stack)) weapons.add(RunEvent.Thing.of(stack).id());
        }
        weapons.forEach(weapon -> tally.add(Measure.CARRIED, weapon, 1));
    }

    private static boolean fighting(ServerPlayer player) {
        String place = now.run.placeOf(player);
        return now.fights.values().stream().anyMatch(fight -> fight.place().equals(place));
    }

    private static JsonObject look(List<ServerPlayer> party) {
        JsonObject line = now.line("look"), players = new JsonObject();
        line.addProperty("difficulty", Math.round(now.run.difficulty() * 100) / 100.0);
        line.addProperty("hits", Math.round(now.run.hits() * 100) / 100.0);
        for (ServerPlayer player : party) {
            JsonObject one = new JsonObject();
            one.addProperty("place", now.place(now.run.placeOf(player)));
            if (player.isSpectator()) {
                one.addProperty("ghost", true);
            } else {
                one.addProperty("health", round(player.getHealth()));
                one.addProperty("max", player.getMaxHealth());
                one.addProperty("hunger", player.getFoodData().getFoodLevel());
                if (GunKit.hasGun(player)) one.addProperty("bullets", GunKit.rounds(player));
                one.addProperty("healing", Supplies.carried(player, Supplies.HEALING));
                one.addProperty("food", Supplies.carried(player, Supplies.FOOD));
                if (fighting(player)) one.addProperty("fight", true);
            }
            one.addProperty("tokens", Tokens.balance(player));
            players.add(now.tag(player.getUUID()), one);
        }
        line.add("players", players);
        return line;
    }

    // ---- Tokens ----------------------------------------------------------------------------------

    static void supply(ServerPlayer player, Measure measure, String what, int count) {
        if (on(player)) safely(() -> now.at(player).add(measure, what, count));
    }

    static void earned(ServerPlayer player, int tokens, String source) {
        if (on(player)) safely(() -> earned(player.getUUID(), tokens, source));
    }

    private static void earned(UUID id, int tokens, String source) {
        ServerPlayer player = player(id);
        String place = player == null ? now.run.map() : now.run.placeOf(player);
        now.stats.playerOrNew(id).at(now.place(place)).add(Measure.EARNED, source, tokens);
        // Whoever is away finds it in their purse when they come back.
        Purse purse = now.purses.get(id);
        if (player != null && purse != null) purse.change += tokens;
    }

    /** What nobody told us of shows up as a difference: the shrine that rerolls, a coin out of a chest. */
    private static void balance(ServerPlayer player, Tally tally) {
        int has = Tokens.balance(player);
        Purse purse = now.purses.get(player.getUUID());
        if (purse == null) {
            purse = new Purse();
            now.purses.put(player.getUUID(), purse);
            purse.had = has;
            return;
        }
        int other = has - purse.had - purse.change;
        if (other > 0) tally.add(Measure.EARNED, "other", other);
        if (other < 0) tally.add(Measure.SPENT, "other", -other);
        purse.had = has;
        purse.change = 0;
    }

    // ---- Damage and healing ----------------------------------------------------------------------

    static void hit(Stats.Strike strike) {
        if (now != null && !now.closed) safely(() -> count(strike));
    }

    private static void count(Stats.Strike strike) {
        DamageEvent hit = strike.hit;
        if (hit.target instanceof ServerPlayer player) {
            if (on(player)) now.at(player).add(Measure.TAKEN, cause(hit), strike.takes);
            return;
        }
        if (!(hit.target instanceof KcEnemy) || hit.target.level().dimension() != KcIds.RUN) return;
        boolean killed = hit.target.isDeadOrDying();
        String enemy = type(hit.target);
        if (!(hit.attacker instanceof ServerPlayer player) || !on(player)) {
            if (killed) now.stats.party.add(Measure.KILLS, enemy, 1);
            return;
        }
        Tally tally = now.at(player);
        tally.add(Measure.DEALT, weapon(player, hit), strike.takes);
        if (!killed) return;
        tally.add(Measure.KILLS, enemy, 1);
        tally.add(Measure.KILLS_BY, hit.kind.name().toLowerCase(Locale.ROOT), 1);
        if (!player.onGround()) tally.add(Measure.KILLS_BY, PlayerStats.AIR, 1);
    }

    private static String type(LivingEntity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
    }

    /** Who and with what. */
    private static String cause(DamageEvent hit) {
        String what = hit.sourceId.getPath();
        if (hit.attacker instanceof ServerPlayer) return what;
        String who = hit.attacker == null ? shooter(what) : type(hit.attacker);
        return who.isEmpty() ? what : who + "/" + what;
    }

    /** A shot whose enemy is dead by now only has its own id, which begins with the enemy's: {@code cursor_beam}. */
    private static String shooter(String attack) {
        String found = "";
        for (ResourceLocation id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (id.getNamespace().equals(KillClaude.MODID) && attack.startsWith(id.getPath() + "_") && id.getPath().length() > found.length()) found = id.getPath();
        }
        return found;
    }

    /** A gun is known by its build, like everywhere else. A hit only knows the frame, so it is the one in the hand or else in the pack. */
    private static String weapon(ServerPlayer player, DamageEvent hit) {
        String id = hit.sourceId.getPath();
        if (hit.sourceId.equals(KcIds.ATK_BLADE_COMBO) || hit.sourceId.equals(KcIds.ATK_BLADE_RISING)) return KcIds.BLADE.getPath();
        if (!GunKit.isGun(new ItemStack(BuiltInRegistries.ITEM.get(hit.sourceId)))) return id;
        List<ItemStack> guns = new ArrayList<>(List.of(player.getMainHandItem(), player.getOffhandItem()));
        guns.addAll(player.getInventory().items);
        for (ItemStack gun : guns) {
            String build = GunBuilds.buildId(gun);
            if (BuiltInRegistries.ITEM.getKey(gun.getItem()).equals(hit.sourceId)) return build == null ? id : build;
        }
        return id;
    }

    /** Hunger, air and whatever else isn't our own damage. Comes before the player goes down from it. */
    private static void hurtOtherwise(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !on(player) || event.getSource().is(KcIds.COMBAT_DAMAGE)) return;
        String by = event.getSource().getMsgId();
        now.hurtBy.put(player.getUUID(), by);
        now.at(player).add(Measure.TAKEN, by, Math.min(event.getNewDamage(), now.healthBefore));
    }

    private static void healed(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !on(player)) return;
        double back = Math.clamp(player.getMaxHealth() - player.getHealth(), 0, event.getAmount());
        // What the game does by itself comes from the food bar, or from an effect.
        String source = Stats.healing() != null ? Stats.healing() : player.hasEffect(MobEffects.REGENERATION) ? "regeneration" : Supplies.FOOD;
        now.at(player).add(Measure.HEALED, source, back);
        now.at(player).add(Measure.WASTED, Short.HEALTH, event.getAmount() - back);
    }

    // ---- Supplies and things ---------------------------------------------------------------------

    private static void fell(EntityJoinLevelEvent event) {
        if (now == null || now.closed || event.loadedFromDisk() || event.getLevel().dimension() != KcIds.RUN || !(event.getEntity() instanceof ItemEntity item)) return;
        String kind = Supplies.kind(item.getItem());
        if (kind != null && item.getTarget() == null && item.getOwner() == null) now.stats.party.add(Measure.FELL, kind, item.getItem().getCount());
    }

    private static void thrownAway(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !on(player)) return;
        ItemStack stack = event.getEntity().getItem();
        if (Supplies.kind(stack) == null) now.at(player).add(Measure.DROPPED, RunEvent.Thing.of(stack).id(), stack.getCount());
    }

    /** An item they destroyed to make room. Counted with what was thrown away. */
    public static void destroyed(ServerPlayer player, ItemStack stack) {
        safely(() -> {
            if (on(player)) now.at(player).add(Measure.DROPPED, RunEvent.Thing.of(stack).id(), stack.getCount());
        });
    }

    private static void usedUp(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !on(player)) return;
        String kind = Supplies.kind(event.getItem());
        if (kind == null) return;
        now.at(player).add(Measure.EATEN, RunEvent.Thing.of(event.getItem()).id(), 1);
        now.at(player).add(Measure.USED, kind, 1);
        FoodProperties food = event.getItem().getFoodProperties(player);
        Integer before = now.hungerBefore.remove(player.getUUID());
        if (food != null && before != null) now.at(player).add(Measure.WASTED, Supplies.FOOD, Math.max(0, before + food.nutrition() - 20));
    }

    private static void pickedUp(ItemEntityPickupEvent.Post event) {
        if (event.getPlayer() instanceof ServerPlayer player) pickedUp(player, event.getItemEntity(), event.getOriginalStack(), event.getOriginalStack().getCount() - event.getCurrentStack().getCount());
    }

    static void pickedUp(ServerPlayer player, ItemEntity item, ItemStack stack, int count) {
        if (!on(player)) return;
        String kind = Supplies.kind(stack);
        // What somebody threw down was found before.
        if (count <= 0 || item.getOwner() != null) return;
        // A utility off an elite: no chest has told of it.
        if (kind == null && item.getTarget() == null && stack.getItem() instanceof com.killclaude.utility.UtilityItem) now.at(player).add(Measure.GOT, RunEvent.Thing.of(stack).id(), count);
        if (kind == null) return;
        if (item.getTarget() != null) now.at(player).add(Measure.PICKED, kind, count);
        else now.at(player).add(Measure.FOUND, kind + "/ground", count);
    }

    // ---- The end ---------------------------------------------------------------------------------

    private static void over(Run.Outcome outcome) {
        boolean ended = outcome == Run.Outcome.WON || outcome == Run.Outcome.WIPED || outcome == Run.Outcome.QUIT;
        String how = outcome.name().toLowerCase(Locale.ROOT);
        List.copyOf(now.fights.values()).forEach(fight -> fightOver(fight, how));
        for (ServerPlayer player : now.run.party()) {
            balance(player, now.at(player));
            if (outcome != Run.Outcome.LEFT) leftBehind(player);
        }
        now.file.write(look(now.run.party()));
        // Tokens stay in the layer they were won in: the next one begins with none.
        if (outcome == Run.Outcome.NEXT) for (ServerPlayer player : now.run.party()) now.at(player).add(Measure.SPENT, "left_behind", Tokens.balance(player));
        now.totals();
        JsonObject line = now.line(ended ? "over" : outcome == Run.Outcome.LEFT ? "left" : "onward");
        line.addProperty("outcome", how);
        line.addProperty("wools", now.run.woolsPlaced());
        line.addProperty("mountains", now.run.mountains());
        line.addProperty("difficulty", Math.round(now.run.difficulty() * 100) / 100.0);
        line.addProperty("hits", Math.round(now.run.hits() * 100) / 100.0);
        now.file.write(line);
        now.closed = true;
        KillClaude.LOGGER.info("[stats] {} is in {}", how, now.file.path);
    }

    /** Chests never opened and goods never bought, in the places somebody has been to. */
    private static void leftBehind(ServerPlayer player) {
        PlayerStats stats = now.stats.playerOrNew(player.getUUID());
        for (LiveSite live : now.run.sites()) {
            if (!stats.places.containsKey(now.place(live.site.id))) continue;
            Tally tally = stats.at(now.place(live.site.id));
            live.loot().dealt().forEach((chest, size) -> {
                if (!live.loot().opened(chest, player)) tally.add(Measure.LEFT_SHUT, size.name().toLowerCase(Locale.ROOT) + "_chest", 1);
            });
            for (Site.Chest chest : live.site.chests) {
                boolean there = beenIn(stats, live, chest.id()) && (chest.poi() == null || now.run.livePoi(chest.poi())) && (chest.after() == null || live.isCleared(chest.after()));
                if (there && !live.facts().has("chest", chest.id())) tally.add(Measure.LEFT_SHUT, "level_chest", 1);
            }
            for (Site.Supply supply : live.site.supplies) {
                if (supply.kind() != Site.SupplyKind.MONEY && beenIn(stats, live, supply.id()) && !live.facts().has("supply", supply.id(), player)) tally.add(Measure.LEFT_SHUT, "supply", 1);
            }
            live.loot().offers().values().forEach(offer -> {
                if (offer.goods().meal() == null && !live.loot().had(offer, player)) tally.add(Measure.NOT_BOUGHT, RunEvent.Thing.of(live.loot().mine(player, offer).stack()).id(), 1);
            });
        }
    }

    /** What stands in a branch on the map itself is called after it, and only counts for somebody who was in there. */
    private static boolean beenIn(PlayerStats stats, LiveSite live, String id) {
        for (String building : live.site.buildings.keySet()) {
            if (id.startsWith(building.split("_")[0]) && !stats.places.containsKey(now.place(building))) return false;
        }
        return true;
    }
}
