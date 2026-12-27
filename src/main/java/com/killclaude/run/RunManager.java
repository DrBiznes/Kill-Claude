package com.killclaude.run;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.layout.Wings;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Starts, ticks and ends the one run a server has at a time. Server thread only. */
public final class RunManager {
    private RunManager() {}

    private static @Nullable Run current;
    private static @Nullable Preparing preparing;
    /** Levels checked against their code since the server started, by id: a branch made from a set changes under the same one. */
    private static final Map<String, Site> STANDING = new HashMap<>();
    private static @Nullable String lastMap;
    private static @Nullable String lastBoss;
    private static long lastSeed;

    /** Waiting for levels to be sculpted and stamped. */
    private static final class Preparing {
        final String map;
        final long seed;
        /** One set for everybody (dev checks), or null for each player's own. */
        final @Nullable StartingSet set;
        Run.Trial trial = Run.Trial.NONE;
        /** The branch whose boss to go straight to, or null for a normal run. */
        final @Nullable String boss;
        final List<UUID> players = new ArrayList<>();
        final Map<String, String> dealt = new LinkedHashMap<>();
        final Map<String, CompletableFuture<Site>> sites = new LinkedHashMap<>();
        final ServerBossEvent bar = new ServerBossEvent(Component.translatable("killclaude.run.building"), BossEvent.BossBarColor.WHITE,
                BossEvent.BossBarOverlay.PROGRESS);
        @Nullable Deque<SiteStamper> stampers;
        int count;

        Preparing(String map, long seed, @Nullable StartingSet set, @Nullable String boss) {
            this.map = map;
            this.seed = seed;
            this.set = set;
            this.boss = boss;
        }
    }

    public static void init() {
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener((ServerStoppingEvent event) -> stop());
        bus.addListener((ServerStoppedEvent event) -> {
            current = null;
            preparing = null;
            STANDING.clear();
        });
        // Before anything that treats a cancelled death as survival.
        bus.addListener(EventPriority.HIGH, RunManager::onDeath);
        bus.addListener(RunManager::onUse);
        com.killclaude.net.KcNetwork.onClick = RunManager::onClick;
        bus.addListener(RunManager::onJoinLevel);
        // Before the stash restore, which moves the player out.
        bus.addListener(EventPriority.HIGH, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && current != null && current.has(player)) current.dropped(player);
        });
        bus.addListener(com.killclaude.run.RunCommands::register);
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

    public static boolean busy() {
        return current != null || preparing != null;
    }

    public static long lastSeed() {
        return lastSeed;
    }

    public static @Nullable String lastBoss() {
        return lastBoss;
    }

    public static @Nullable String lastMap() {
        return lastMap;
    }

    /**
     * Gets a run ready for these players and takes them there once the levels stand.
     *
     * @param map  null for one that is not the last one played
     * @param seed null for a new one
     * @param set  null for each player's own ({@link Loadouts})
     * @return a problem to show, or null if it is on its way
     */
    public static @Nullable Component start(MinecraftServer server, Collection<ServerPlayer> players, @Nullable String map, @Nullable Long seed, @Nullable StartingSet set) {
        return start(server, players, map, seed, set, null);
    }

    /** @param boss a branch whose boss to go straight to, for practice, or null */
    public static @Nullable Component start(MinecraftServer server, Collection<ServerPlayer> players, @Nullable String map, @Nullable Long seed, @Nullable StartingSet set, @Nullable String boss) {
        if (busy()) return Component.translatable("killclaude.run.error.busy");
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null) return Component.translatable("killclaude.arena.error.no_dimension");
        if (players.isEmpty()) return Component.translatable("killclaude.arena.error.empty");
        // Short enough to read out and type in.
        long useSeed = seed != null ? seed : new Random().nextInt(1_000_000);
        String useMap = map;
        if (useMap == null) {
            List<String> maps = new ArrayList<>(Levels.MAPS);
            if (maps.size() > 1) maps.remove(lastMap);
            useMap = maps.get(new Random(useSeed).nextInt(maps.size()));
        }
        Preparing p = new Preparing(useMap, useSeed, set, boss);
        for (ServerPlayer player : players) {
            p.players.add(player.getUUID());
            p.bar.addPlayer(player);
        }
        p.sites.put(useMap, Levels.get(useMap));
        preparing = p;
        lastMap = useMap;
        lastSeed = useSeed;
        lastBoss = boss;
        return null;
    }

    /** A click on a {@link com.killclaude.rooms.block.ClickBlock}. */
    private static void onClick(com.killclaude.net.ClickPayload payload, ServerPlayer player) {
        if (current == null || player.level().dimension() != KcIds.RUN || player.isSpectator() || !player.canInteractWithBlock(payload.pos(), 1)) return;
        LiveSite site = current.siteOf(player);
        if (site != null) site.use(player, payload.pos());
    }

    /** A run on a map with some of it already done, for playtests. */
    public static @Nullable Component startTrial(MinecraftServer server, Collection<ServerPlayer> players, String map, @Nullable StartingSet set, Run.Trial trial) {
        Component problem = start(server, players, map, null, set);
        if (problem == null && preparing != null) preparing.trial = trial;
        return problem;
    }

    public static void quit() {
        if (current != null) current.finish(Run.Outcome.QUIT);
        if (preparing != null) {
            preparing.bar.removeAllPlayers();
            preparing = null;
        }
    }

    private static void tick(MinecraftServer server) {
        if (preparing != null) prepare(server, preparing);
        if (current != null) current.comeBack();
        if (current != null && current.tick()) close(server);
    }

    private static void prepare(MinecraftServer server, Preparing p) {
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null) return;
        if (p.sites.values().stream().anyMatch(f -> !f.isDone())) return;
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
            p.dealt.putAll(Wings.deal(sites.get(p.map).slots, p.seed));
            if (p.boss != null && !p.boss.startsWith(Run.FINALE) && !p.dealt.containsValue(p.boss)) {
                // In place of another, and behind its own door where it has one.
                String first = p.dealt.keySet().iterator().next();
                p.dealt.remove(first);
                p.dealt.put(sites.get(p.map).slots.contains(p.boss) ? p.boss : first, p.boss);
            }
            boolean more = false;
            for (String wing : p.dealt.values()) {
                if (Wings.get(wing).building()) continue;
                p.sites.put(wing, Levels.get(wing));
                more = true;
            }
            if (more) return;
        }
        if (p.stampers == null) {
            p.stampers = new ArrayDeque<>();
            for (Site site : sites.values()) if (STANDING.get(site.id) != site) p.stampers.add(new SiteStamper(level, site));
            p.count = p.stampers.size();
        }
        if (!p.stampers.isEmpty()) {
            SiteStamper stamper = p.stampers.peek();
            // Nobody is playing yet, so take most of the tick.
            if (stamper.work(40_000_000L)) {
                STANDING.put(stamper.site().id, stamper.site());
                p.stampers.poll();
            }
            p.bar.setProgress((float) Math.min(1, (p.count - p.stampers.size() + (p.stampers.isEmpty() ? 0 : p.stampers.peek().progress())) / p.count));
            return;
        }
        preparing = null;
        p.bar.removeAllPlayers();
        sweep(level);
        Site hub = sites.remove(p.map);
        Run run = new Run(level, p.map, p.seed, hub, sites, p.dealt, new com.killclaude.run.save.Facts());
        current = run;
        int joined = 0;
        for (UUID id : p.players) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && run.join(player, (p.set != null ? p.set : Loadouts.get(player)).startingItems())) joined++;
        }
        KillClaude.LOGGER.info("[run] started on {} seed {} with {} players; wings {}", p.map, p.seed, joined, p.dealt);
        if (joined == 0) close(server);
        else if (p.boss != null) run.practise(p.boss);
        else run.trial(p.trial);
    }

    private static void fail(MinecraftServer server, Preparing p) {
        preparing = null;
        p.bar.removeAllPlayers();
        for (UUID id : p.players) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) player.sendSystemMessage(Component.translatable("killclaude.run.error.build"));
        }
    }

    private static void close(MinecraftServer server) {
        Run run = current;
        if (run == null) return;
        run.end();
        current = null;
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level != null) sweep(level);
        KillClaude.LOGGER.info("[run] ended: {} after {} ticks", run.outcome(), run.ticks());
    }

    /** Clean shutdown in the middle of a run: the levels are put back before they are saved. */
    private static void stop() {
        if (current != null) {
            current.end();
            current = null;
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
        // A sleeping chunk may still hold something a past run lost track of.
        if (event.getLevel().dimension() == KcIds.RUN && !event.getLevel().isClientSide() && event.loadedFromDisk()
                && !(event.getEntity() instanceof Player) && !(current != null && event.getEntity().getTags().contains(Site.RUN_TAG))) {
            event.setCanceled(true);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != KcIds.RUN) return;
        event.setCanceled(true);
        if (current != null && current.has(player)) current.down(player);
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
