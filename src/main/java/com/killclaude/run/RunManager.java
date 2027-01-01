package com.killclaude.run;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.camera.Ceremony;
import com.killclaude.camera.Films;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.sets.Layouts;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.run.save.RunSave;
import com.killclaude.run.save.SaveFile;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Home;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Starts, ticks and ends the one run a server has at a time. Server thread only. */
public final class RunManager {
    private RunManager() {}

    private static @Nullable Run current;
    private static @Nullable Preparing preparing;
    /** The save of the server that is up. */
    private static @Nullable SaveFile file;
    /** Marks what belongs to the run that is on: a sleeping chunk may bring back things of an earlier one. */
    private static String session = "";
    /** Levels checked against their code since the server started, by id: a branch made from a set changes under the same one. */
    private static final Map<String, Site> STANDING = new HashMap<>();
    /** Meant to be in the run that is on, but out of reach when it began. They are let in when they are back. */
    private static final java.util.Set<UUID> EXPECTED = new java.util.HashSet<>();
    private static @Nullable String lastMap;
    private static @Nullable List<String> lastRoute;
    private static @Nullable String lastBoss;
    /** Below zero before the first run. */
    private static long lastSeed = -1;

    /** Waiting for levels to be sculpted and stamped. */
    private static final class Preparing {
        RunChoices choices;
        /** One set for everybody (dev checks), or null for each player's own. */
        final @Nullable StartingSet set;
        final Run.Trial trial;
        /** The branch whose boss to go straight to, or null for a normal run. */
        final @Nullable String boss;
        /** The save this run goes on from, or null for a new one. */
        @Nullable RunSave from;
        /** The next layer of the run that is on, which plays to its end meanwhile. */
        boolean crossing;
        /** Doesn't count and is never saved, although it has neither a boss nor a trial. */
        boolean practice;
        /** Built while the party is still in the hub, which says when it leaves ({@link #release}). */
        boolean held;
        /** Everything stands. Only a crossing and a held one wait after that. */
        boolean ready;
        final List<UUID> players = new ArrayList<>();
        final Map<String, CompletableFuture<Site>> sites = new LinkedHashMap<>();
        final LoadingBar bar;
        /** For a crossing: how the party goes from the layer before, or null while that has not begun. */
        @Nullable Ceremony ceremony;
        @Nullable Deque<SiteStamper> stampers;
        int count;

        Preparing(RunChoices choices, @Nullable StartingSet set, @Nullable String boss, Run.Trial trial) {
            this.choices = choices;
            this.set = set;
            this.boss = boss;
            this.trial = trial;
            this.bar = LoadingBar.of(choices.world().title());
        }
    }

    public static void init() {
        IEventBus bus = NeoForge.EVENT_BUS;
        ClickFeed.init();
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        // Every level is authored to the last block. Left to itself, covered grass turns to dirt, and crops grow, in the middle of a run.
        bus.addListener((ServerStartedEvent event) -> event.getServer().getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, event.getServer()));
        bus.addListener((ServerStoppingEvent event) -> stop(event.getServer()));
        bus.addListener((ServerStoppedEvent event) -> {
            current = null;
            preparing = null;
            STANDING.clear();
            EXPECTED.clear();
            if (file != null) file.close();
            file = null;
        });
        // Before anything that treats a cancelled death as survival.
        bus.addListener(EventPriority.HIGH, RunManager::onDeath);
        bus.addListener(RunManager::onUse);
        bus.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (current == null || !(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof com.killclaude.enemy.boss.KeeperEntity keeper)) return;
            if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !current.askKeeper(player, keeper)) return;
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        });
        com.killclaude.net.KcNetwork.onClick = RunManager::onClick;
        // Last, so that what others turn away is not counted.
        bus.addListener(EventPriority.LOWEST, RunManager::onJoinLevel);
        bus.addListener((EntityLeaveLevelEvent event) -> {
            if (current != null && !event.getLevel().isClientSide() && event.getLevel().dimension() == KcIds.RUN && event.getEntity() instanceof ItemEntity item) current.leftLevel(item);
        });
        Home.onArrive(Home.Door.CONTINUE, RunManager::goOn);
        // Before the stash restore, which moves the player out.
        bus.addListener(EventPriority.HIGH, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && current != null && current.has(player)) current.dropped(player);
        });
        // First of all, so nobody is offered it. What players keep between runs is in other files.
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedInEvent event) -> {
            if (current == null && event.getEntity() instanceof ServerPlayer player && file(player.server).dropOther()) {
                player.sendSystemMessage(Component.translatable("killclaude.run.other_build").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
        bus.addListener(com.killclaude.run.RunCommands::register);
        // Whatever an enemy or a boss does to a player, in one place: before their guard, so that counts as much as ever.
        Combat.api().registerTrigger(TriggerType.MODIFY_HIT, ctx -> {
            if (current != null && ctx.owner() instanceof KcEnemy && ctx.other() instanceof ServerPlayer player && current.has(player) && ctx.damage() != null) {
                ctx.damage().amount *= current.hits();
            }
        });
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (current != null && ctx.owner() instanceof ServerPlayer player && current.has(player) && ctx.damage() != null) current.pacer().hurt(player, ctx.damage().amount);
        });
        Combat.api().registerTrigger(TriggerType.ON_KILL, ctx -> {
            if (current != null && ctx.owner() instanceof ServerPlayer player && current.has(player) && ctx.other() instanceof KcEnemy) {
                current.pacer().killed(player, ctx.other());
            }
        });
    }

    public static @Nullable Run current() {
        return current;
    }

    /** Whether this player's place in the run is kept from before it began. */
    public static boolean expects(UUID id) {
        return EXPECTED.contains(id);
    }

    /** Whether a run has this player, or is being built for them. */
    public static boolean takes(ServerPlayer player) {
        return current != null && current.has(player) || preparing != null && preparing.players.contains(player.getUUID());
    }

    public static boolean busy() {
        return current != null || preparing != null;
    }

    // ---- The run that was left -------------------------------------------------------------------

    private static SaveFile file(MinecraftServer server) {
        if (file == null) file = SaveFile.of(server);
        return file;
    }

    /** What a menu says about the run that was left. */
    public record Left(Layer world, int layer, int wools, int minutes, int players) {}

    /** The run that was left here, or null. */
    public static @Nullable Left left(MinecraftServer server) {
        RunSave save = current != null ? null : file(server).read();
        // One this build can't open is told about when they try.
        if (save == null) return null;
        Layer world = Layers.find(save.choices().route().get(save.choices().layer() - 1));
        CompoundTag progress = save.parts().containsKey("progress") ? save.parts().get("progress").data() : new CompoundTag();
        return new Left(world != null ? world : Layers.ALL.getFirst(), save.choices().exists() ? save.choices().depth() : save.choices().layer(), progress.getList("Placed", Tag.TAG_COMPOUND).size() + progress.getList("Held", Tag.TAG_STRING).size(),
                progress.getInt("Ticks") / 1200, save.players().size());
    }

    /** Throws away the run that was left. */
    public static void forget(MinecraftServer server) {
        if (current == null) file(server).delete();
    }

    /** Goes on with the run that was left. @return a problem to show, or null if it is on its way */
    public static @Nullable Component resume(MinecraftServer server, Collection<ServerPlayer> all) {
        if (busy()) return Component.translatable("killclaude.run.error.busy");
        List<ServerPlayer> players = Watchers.playing(all);
        if (server.getLevel(KcIds.RUN) == null) return Component.translatable("killclaude.arena.error.no_dimension");
        if (players.isEmpty()) return Component.translatable("killclaude.arena.error.empty");
        RunSave save = file(server).read();
        if (save == null) return Component.translatable("killclaude.run.error.nothing_left");
        if (!save.choices().exists()) {
            KillClaude.LOGGER.error("[save] this build does not have all of {}", save.choices());
            return Component.translatable("killclaude.run.error.old_save");
        }
        prepare(players, save.choices(), null, null, Run.Trial.NONE).from = save;
        lastMap = null;
        lastBoss = null;
        lastRoute = save.choices().route();
        return null;
    }

    // ---- Built behind the gate --------------------------------------------------------------------

    /**
     * Builds a new run, or the one that was left, while the party is still in the hub ({@code world/hub/gate/GateCall}). Nobody is moved and
     * nothing is thrown away before {@link #release}. @return a problem to show, or null if it is being built
     */
    public static @Nullable Component hold(MinecraftServer server, boolean goOn) {
        if (busy()) return Component.translatable("killclaude.run.error.busy");
        if (server.getLevel(KcIds.RUN) == null) return Component.translatable("killclaude.arena.error.no_dimension");
        RunSave save = goOn ? file(server).read() : null;
        if (goOn && save == null) return Component.translatable("killclaude.run.error.nothing_left");
        if (goOn && !save.choices().exists()) {
            KillClaude.LOGGER.error("[save] this build does not have all of {}", save.choices());
            return Component.translatable("killclaude.run.error.old_save");
        }
        long seed = goOn ? 0 : Layouts.seedForRun(new Random(), 1_000_000);
        Preparing p = prepare(List.of(), goOn ? save.choices() : RunChoices.start(Layers.route(seed), seed), null, null, Run.Trial.NONE);
        p.held = true;
        p.from = save;
        lastMap = null;
        lastBoss = null;
        lastRoute = goOn ? save.choices().route() : null;
        return null;
    }

    /** Whether a run is being built, or stands, for a party in the hub. False again if it could not be built. */
    public static boolean held() {
        return preparing != null && preparing.held;
    }

    /** Whether that run can be entered. */
    public static boolean heldStands() {
        return held() && preparing.ready;
    }

    /** How much of it stands, 0 to 1. */
    public static float heldProgress() {
        return !held() ? 0 : preparing.ready ? 1 : preparing.bar.progress();
    }

    /** The party goes in. Whoever of them is not here right now is let in when they are back. */
    public static void release(MinecraftServer server, Collection<UUID> players) {
        if (!heldStands()) return;
        Preparing p = preparing;
        p.held = false;
        p.players.addAll(players);
        // A new run takes the place of the one that was left.
        if (p.from == null) file(server).delete();
        begin(server, server.getLevel(KcIds.RUN), p);
    }

    /** Nobody goes after all. */
    public static void callOff() {
        if (held()) stopPreparing();
    }

    /** Back to the hub with the run kept, if there is anything to keep yet. */
    public static void leave() {
        if (current == null) return;
        current.saveNow();
        current.finish(current.kept() ? Run.Outcome.LEFT : Run.Outcome.QUIT);
        stopPreparing();
    }

    /** Behind the menu's Continue: through the hub and straight on. */
    private static boolean goOn(ServerPlayer player) {
        if (!Home.toHub(player)) return false;
        Home.setDoor(Home.Door.HUB);
        Component problem = resume(player.server, List.of(player));
        if (problem != null) player.sendSystemMessage(problem);
        return true;
    }

    public static long lastSeed() {
        return lastSeed;
    }

    public static @Nullable String lastBoss() {
        return lastBoss;
    }

    /** The map the last run was started on by name, or null. */
    public static @Nullable String lastMap() {
        return lastMap;
    }

    /** The layers the last run was started through by name, or null. */
    public static @Nullable List<String> lastRoute() {
        return lastRoute;
    }

    /**
     * Gets a run ready for these players and takes them there once the levels stand.
     *
     * @param map  to start on one the seed didn't pick, also of a layer runs don't go to yet. That layer is then the whole run
     * @param seed null for a new one
     * @param set  null for each player's own ({@link Loadouts})
     * @return a problem to show, or null if it is on its way
     */
    public static @Nullable Component start(MinecraftServer server, Collection<ServerPlayer> players, @Nullable String map, @Nullable Long seed, @Nullable StartingSet set) {
        return start(server, players, map, seed, set, null, Run.Trial.NONE);
    }

    /** @param boss a branch whose boss to go straight to, for practice, or null */
    public static @Nullable Component start(MinecraftServer server, Collection<ServerPlayer> players, @Nullable String map, @Nullable Long seed, @Nullable StartingSet set, @Nullable String boss) {
        return start(server, players, map, seed, set, boss, Run.Trial.NONE);
    }

    private static @Nullable Component start(MinecraftServer server, Collection<ServerPlayer> all, @Nullable String map, @Nullable Long seed, @Nullable StartingSet set, @Nullable String boss, Run.Trial trial) {
        if (busy()) return Component.translatable("killclaude.run.error.busy");
        List<ServerPlayer> players = Watchers.playing(all);
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null) return Component.translatable("killclaude.arena.error.no_dimension");
        if (players.isEmpty()) return Component.translatable("killclaude.arena.error.empty");
        // Short enough to read out and type in.
        long useSeed = seed != null ? seed : Layouts.seedForRun(new Random(), 1_000_000);
        Layer only = map == null ? null : Layers.ofMap(map);
        if (map != null && only == null) throw new IllegalArgumentException("No layer has a map " + map);
        RunChoices choices = map == null ? RunChoices.start(Layers.route(useSeed), useSeed) : RunChoices.start(List.of(only.id()), useSeed).onMap(map);
        lastMap = map;
        lastRoute = null;
        return start(server, players, choices, set, boss, trial);
    }

    /** A run through these layers, for trying out how they follow each other. One that starts in the ending is practice. */
    public static @Nullable Component startRoute(MinecraftServer server, Collection<ServerPlayer> all, List<String> route, long seed, @Nullable StartingSet set) {
        if (busy()) return Component.translatable("killclaude.run.error.busy");
        List<ServerPlayer> players = Watchers.playing(all);
        if (players.isEmpty()) return Component.translatable("killclaude.arena.error.empty");
        lastMap = null;
        lastRoute = List.copyOf(route);
        return start(server, players, RunChoices.start(route, seed), set, null, Run.Trial.NONE);
    }

    /** Through these layers, with the last fight of the first one as already won, for practice. */
    public static @Nullable Component startWon(MinecraftServer server, Collection<ServerPlayer> players, List<String> route, long seed) {
        return startWon(server, players, route, seed, Run.WON);
    }

    /** See a particular Keeper scene from up close in the playground. */
    public static @Nullable Component previewKeeper(MinecraftServer server, Collection<ServerPlayer> players, String world, boolean sceneB) {
        return startWon(server, players, List.of(world), sceneB ? 1L : 0L, Run.KEEPER_PREVIEW);
    }

    private static @Nullable Component startWon(MinecraftServer server, Collection<ServerPlayer> players, List<String> route, long seed, String practice) {
        if (busy()) return Component.translatable("killclaude.run.error.busy");
        if (players.isEmpty()) return Component.translatable("killclaude.arena.error.empty");
        lastMap = null;
        lastRoute = List.copyOf(route);
        return start(server, players, RunChoices.start(route, seed), null, practice, Run.Trial.NONE);
    }

    private static @Nullable Component start(MinecraftServer server, Collection<ServerPlayer> players, RunChoices choices, @Nullable StartingSet set, @Nullable String boss, Run.Trial trial) {
        lastBoss = boss;
        prepare(players, choices, set, boss, trial).practice = choices.world().stage();
        // A new run takes the place of the one that was left. Practice doesn't.
        if (keeps(preparing)) file(server).delete();
        return null;
    }

    private static boolean keeps(Preparing p) {
        return !p.practice && p.boss == null && p.trial == Run.Trial.NONE;
    }

    private static Preparing prepare(Collection<ServerPlayer> players, RunChoices choices, @Nullable StartingSet set, @Nullable String boss, Run.Trial trial) {
        lastSeed = choices.runSeed();
        Preparing p = new Preparing(choices, set, boss, trial);
        for (ServerPlayer player : players) {
            p.players.add(player.getUUID());
            p.bar.show(player);
        }
        p.sites.put(choices.map(), Levels.get(choices.map()));
        preparing = p;
        return p;
    }

    /** A click on a {@link com.killclaude.rooms.block.ClickBlock}. */
    private static void onClick(com.killclaude.net.ClickPayload payload, ServerPlayer player) {
        if (player.isSpectator() || !player.canInteractWithBlock(payload.pos(), 1)) return;
        if (player.level().getBlockState(payload.pos()).getBlock() instanceof com.killclaude.rooms.block.ClickBlock block && block.click(player, payload.pos())) return;
        if (current == null || player.level().dimension() != KcIds.RUN) return;
        LiveSite site = current.siteOf(player);
        if (site != null) site.use(player, payload.pos());
    }

    /** A run on a map with some of it already done, for playtests. */
    public static @Nullable Component startTrial(MinecraftServer server, Collection<ServerPlayer> players, String map, @Nullable StartingSet set, Run.Trial trial) {
        return start(server, players, map, null, set, null, trial);
    }

    public static void quit() {
        if (current != null) current.finish(Run.Outcome.QUIT);
        stopPreparing();
    }

    private static void stopPreparing() {
        if (preparing != null) {
            preparing.bar.hide();
            if (preparing.ceremony != null) preparing.ceremony.end();
        }
        preparing = null;
    }

    private static void tick(MinecraftServer server) {
        if (preparing != null) prepare(server, preparing);
        if (current == null) return;
        current.comeBack();
        letIn(server);
        boolean over = current.tick();
        // A stage has no last fight to look on from while the next one is built, so that starts as soon as they are in it.
        boolean ahead = current.outcome() == null && current.stage() && !current.choices().last();
        if ((ahead || current.outcome() == Run.Outcome.NEXT) && !current.party().isEmpty()) cross(server, current, over);
        else if (over) close(server);
    }

    /** Builds the next layer while the party still enjoys the win in this one, and takes them there when both are done. */
    private static void cross(MinecraftServer server, Run run, boolean over) {
        if (preparing == null) {
            RunChoices next = run.choices().next();
            // The same layer again, for a tryout: the party stands on that ground, so it stays the same map.
            if (next.world() == run.world()) next = next.onMap(run.map());
            preparing = prepare(List.of(), next, null, null, Run.Trial.NONE);
            preparing.crossing = true;
            preparing.practice = !run.counts();
        }
        Preparing p = preparing;
        if (!over) return;
        if (!p.ready) {
            run.party().forEach(p.bar::show);
            return;
        }
        // Not a cut: the Keeper shows them where they go, and they are seen to go, and to come (docs/CAMERA.md §4d). The ending has no Keeper.
        if (p.ceremony == null) {
            p.bar.hide();
            p.ceremony = new Ceremony(run.level(), run.stage() ? null : p.choices.world().id(), run.guide());
        }
        if (!p.ceremony.tick(run.party(), Watchers.of(server))) return;
        p.ceremony.end();
        // What listens may still add to what it carries over.
        run.tell(new RunEvent.Over(Run.Outcome.NEXT));
        // Not before now: they may have picked something up since the win.
        p.from = run.next();
        run.party().forEach(player -> p.players.add(player.getUUID()));
        run.handOver();
        current = null;
        KillClaude.LOGGER.info("[run] layer {} is done after {} ticks", run.layer(), run.ticks());
        begin(server, run.level(), p);
        if (current != null) Films.land(current.party(), Watchers.of(server));
    }

    private static void prepare(MinecraftServer server, Preparing p) {
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null || p.ready) return;
        if (p.sites.values().stream().anyMatch(f -> !f.isDone())) {
            p.bar.planning();
            return;
        }
        Map<String, Site> sites = new LinkedHashMap<>();
        for (var entry : p.sites.entrySet()) {
            try {
                sites.put(entry.getKey(), entry.getValue().join());
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("Level {} could not be built", entry.getKey(), e);
                fail(server, p);
                return;
            }
        }
        if (p.sites.size() == 1) {
            // The hub says which slots there are; now the wings behind them are known.
            Site main = sites.get(p.choices.map());
            if (p.choices.dealt().isEmpty()) p.choices = p.choices.deal(p.choices.world().deal(main.slots, p.choices.seed()));
            String wanted = p.boss == null || p.boss.startsWith(Run.FINALE) || p.boss.startsWith(Run.PLACE) ? null : Run.branchOf(p.boss);
            if (wanted != null && !p.choices.dealt().containsValue(wanted)) {
                // In place of another, and behind its own door where it has one.
                Map<String, String> dealt = new LinkedHashMap<>(p.choices.dealt());
                String first = dealt.keySet().iterator().next();
                dealt.remove(first);
                dealt.put(main.slots.contains(wanted) ? wanted : first, wanted);
                p.choices = p.choices.deal(dealt);
            }
            boolean more = false;
            for (String wing : p.choices.dealt().values()) {
                if (Wings.get(wing).building()) continue;
                // Asked for by name, it is the layout that was got ready for that.
                if (Wings.get(wing).made() && !wing.equals(p.boss)) Layouts.prepare(Layouts.set(wing), Layouts.ofRun(Layouts.set(wing), p.choices.seed()));
                p.sites.put(wing, Levels.get(wing));
                more = true;
            }
            if (more) return;
        }
        if (p.stampers == null) {
            p.stampers = new ArrayDeque<>();
            for (Site site : sites.values()) if (STANDING.get(site.ground()) != site) p.stampers.add(new SiteStamper(level, site));
            // Called off halfway, neither the old level nor the new one is there.
            for (SiteStamper stamper : p.stampers) STANDING.remove(stamper.site().ground());
            p.count = p.stampers.size();
            // The layer they are leaving may have another layout of the same branch on that ground. It has to be put back first, not on top of the new one.
            if (p.crossing && current != null) for (SiteStamper stamper : p.stampers) current.giveUp(stamper.site().ground());
        }
        if (!p.stampers.isEmpty()) {
            SiteStamper stamper = p.stampers.peek();
            // Most of the tick, unless somebody is still playing.
            if (stamper.work(p.crossing && current != null ? 8_000_000L : 40_000_000L)) {
                STANDING.put(stamper.site().ground(), stamper.site());
                p.stampers.poll();
            }
            p.bar.building((p.count - p.stampers.size() + (p.stampers.isEmpty() ? 0 : p.stampers.peek().progress())) / p.count);
            return;
        }
        p.ready = true;
        // Goes on in cross, or in release.
        if (!p.crossing && !p.held) begin(server, level, p);
    }

    /** Everything stands and nothing else is on. */
    private static void begin(MinecraftServer server, ServerLevel level, Preparing p) {
        preparing = null;
        p.bar.hide();
        sweep(level);
        Map<String, Site> sites = new LinkedHashMap<>();
        p.sites.forEach((id, site) -> sites.put(id, site.join()));
        Site hub = sites.remove(p.choices.map());
        session = "kc_run_" + UUID.randomUUID();
        Run run = new Run(level, p.choices, hub, sites, keeps(p) ? file(server) : null, p.from);
        current = run;
        run.tell(new RunEvent.Began(p.from != null && !p.crossing));
        List<ServerPlayer> players = p.players.stream().map(id -> server.getPlayerList().getPlayer(id)).filter(java.util.Objects::nonNull).filter(player -> !Watchers.chose(player.getUUID())).toList();
        java.util.function.Function<ServerPlayer, List<ItemStack>> kit = player -> (p.set != null ? p.set : Loadouts.get(player)).startingItems();
        int joined = 0;
        if (p.from != null) joined = run.reopen(p.from, p.crossing, players, kit);
        else for (ServerPlayer player : players) if (run.join(player, kit.apply(player))) joined++;
        KillClaude.LOGGER.info("[run] {} on {} seed {} with {} players; {}", p.crossing ? "crossed" : p.from != null ? "goes on" : "started", p.choices.map(), p.choices.runSeed(), joined, p.choices);
        if (!p.crossing) run.party().forEach(player -> {
            player.sendSystemMessage(run.temperature().line());
            for (RunModifier modifier : run.modifiers()) {
                player.sendSystemMessage(modifier.line());
                player.sendSystemMessage(modifier.describe().copy().withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
        // Those who had something in the run already are in Run.away.
        if (!p.crossing) EXPECTED.clear();
        for (UUID id : p.players) if (server.getPlayerList().getPlayer(id) == null && !run.away().contains(id)) EXPECTED.add(id);
        if (joined > 0) Watchers.began(server, run, p.crossing);
        if (joined == 0) close(server);
        else if (p.boss != null) run.practise(p.boss);
        else run.trial(p.trial);
    }

    /** Whoever lost the connection while the levels were being built. */
    private static void letIn(MinecraftServer server) {
        if (EXPECTED.isEmpty() || current.outcome() != null) return;
        for (UUID id : List.copyOf(EXPECTED)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            // As long as for those who come back.
            if (player == null || player.tickCount < 20 || Watchers.chose(id)) continue;
            if (current.has(player) || current.joinLate(player, Loadouts.get(player).startingItems())) EXPECTED.remove(id);
        }
    }

    private static void fail(MinecraftServer server, Preparing p) {
        // The save already stands at the start of the next layer, so nothing is lost.
        if (p.crossing && current != null) {
            current.party().forEach(player -> p.players.add(player.getUUID()));
            leave();
        }
        preparing = null;
        p.bar.hide();
        for (UUID id : p.players) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) player.sendSystemMessage(Component.translatable("killclaude.run.error.build"));
        }
    }

    private static void close(MinecraftServer server) {
        Run run = current;
        if (run == null) return;
        List<ServerPlayer> party = run.party();
        run.end();
        current = null;
        EXPECTED.clear();
        Watchers.over(server, run.goingBack());
        // Everybody left while the next layer was on its way.
        if (preparing != null && preparing.crossing) stopPreparing();
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level != null) sweep(level);
        KillClaude.LOGGER.info("[run] ended: {} after {} ticks", run.outcome(), run.ticks());
        if (run.goingBack()) {
            Component problem = resume(server, party);
            if (problem != null) party.forEach(player -> player.sendSystemMessage(problem));
        }
    }

    /** Clean shutdown in the middle of a run: the levels are put back before they are saved. */
    private static void stop(MinecraftServer server) {
        stopPreparing();
        if (current != null) {
            current.saveNow();
            current.end();
            current = null;
            Watchers.over(server, false);
        }
    }

    /** No body, enemy, drop or shot from an earlier run is left. */
    private static void sweep(ServerLevel level) {
        PhysicsRegistry.removeAll(level);
        SableBridge.removeAll(level);
        List<Entity> doomed = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) if (!(entity instanceof Player)) doomed.add(entity);
        doomed.forEach(Entity::discard);
    }

    private static void onJoinLevel(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().dimension() != KcIds.RUN || event.getLevel().isClientSide() || entity instanceof Player) return;
        // A sleeping chunk may still hold something a past run lost track of.
        if (event.loadedFromDisk()) {
            if (current == null || !entity.getTags().contains(session)) event.setCanceled(true);
        } else if (entity.getTags().contains(Site.RUN_TAG)) {
            entity.addTag(session);
        }
        if (!event.isCanceled() && current != null && entity instanceof ItemEntity item) current.joinedLevel(item);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != KcIds.RUN) return;
        event.setCanceled(true);
        if (current != null && current.has(player)) current.down(player, event.getSource());
        else player.setHealth(player.getMaxHealth());
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().dimension() != KcIds.RUN || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || current == null) return;
        LiveSite site = current.siteOf(player);
        if (site != null && site.use(player, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

}
