package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.ai.Card;
import com.killclaude.ai.Director;
import com.killclaude.ai.Directors;
import com.killclaude.ai.Happening.Kind;
import com.killclaude.ai.Watcher;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.Friend;
import com.killclaude.enemy.boss.FriendEntity;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.onboarding.built.greenhouse.GardenLessons;
import com.killclaude.rooms.content.sandbox.SandboxLayer;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.Locator;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.Temperature;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.sound.SoundModule;
import com.killclaude.world.Playground;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A robot that plays whole runs (FIRST_PLAYABLE §6 "Done when"), on when {@code -Dkillclaude.dev.runSelfTest=<runs>} is
 * set by {@code gradlew runRunSelfTest}. It is teleported from place to place and its hits are magic, so it says
 * nothing about how a run feels or whether a jump can be made. What it does prove: every fight starts and ends, crates
 * hold plates down, platforms keep to their paths, wools can be taken and placed, the exam ends the run, and afterwards
 * the levels, the dimension and the player are exactly as before. Results are {@code [runtest]} lines in the log.
 */
public final class RunSelfTest {
    private RunSelfTest() {}

    private static final int RUNS = Integer.getInteger("killclaude.dev.runSelfTest", 0);
    /** Instead of whole runs: through Moving Parts this often, watching its platforms. */
    private static final int LAPS = Integer.getInteger("killclaude.dev.runSelfTest.laps", 0);
    /** How many layers each run crosses. While there is only one, it is the same again. */
    private static final int LAYERS = Integer.getInteger("killclaude.dev.runSelfTest.layers", 1);
    /** Every run is a real one, from the first layer to the end of the ending. */
    private static final boolean WHOLE = Boolean.getBoolean("killclaude.dev.runSelfTest.whole");
    /** The first run goes through this wing: it is one of the two it does. */
    private static final String WING = System.getProperty("killclaude.dev.runSelfTest.wing", "");
    /** Instead of whole runs: the boss of this branch, fought with the real tool by the real client. */
    private static final String BOSS = System.getProperty("killclaude.dev.runSelfTest.boss", "");
    /** Instead of whole runs: only this map's finale. */
    private static final String FINALE = System.getProperty("killclaude.dev.runSelfTest.finale", "");
    /** Every run on this map instead of the usual ones in turn. */
    /** Every run is about this card of the director's, or null. */
    private static final @org.jetbrains.annotations.Nullable Card CARD = Card.byId(System.getProperty("killclaude.dev.director.card", ""));
    private static int cards;
    private static final String MAP = System.getProperty("killclaude.dev.runSelfTest.map", "");
    /** What the robot starts The Tutorial with. */
    static final StartingSet SET = StartingSet.valueOf(System.getProperty("killclaude.dev.runSelfTest.set", "BLADE").toUpperCase(java.util.Locale.ROOT));
    /** Instead of whole runs: the doors, the money, the shops and the lids of The Sandbox. */
    private static final boolean PLACES = Boolean.getBoolean("killclaude.dev.runSelfTest.places");
    static final long SEED = Long.getLong("killclaude.dev.runSelfTest.seed", 100);
    /** Instead of whole runs: takes one wool and places three with real left clicks, with pictures of every moment. */
    private static final boolean SHOW = Boolean.getBoolean("killclaude.dev.runSelfTest.show");
    /** {@code -Pshow=monuments}: the wools into every other layer's monument by clicking, and the last fight that clears it. */
    private static final boolean MONUMENTS = "monuments".equals(System.getProperty("killclaude.dev.runSelfTest.show"));
    /** Instead of whole runs: one that is left and opened again at every stage. */
    private static final Temperature TEMPERATURE = Temperature.byId(System.getProperty("killclaude.dev.runSelfTest.temperature", ""));
    /** Which moves the robot has: {@code found} as it goes, {@code none}, {@code all}, or {@code lend} for one lent by each branch and no other. */
    private static final String MOVES = System.getProperty("killclaude.dev.runSelfTest.moves", "found");
    private static final boolean SAVE = Boolean.getBoolean("killclaude.dev.runSelfTest.save");
    /**
     * Two players: waits for a second client ({@code gradlew runRunGuest}) and takes it along. The friend stands wherever the
     * robot stands, except on the ride to the finale, and buys, opens, dies and drops out for itself.
     */
    public static final boolean GUEST = !System.getProperty("killclaude.dev.runSelfTest.guest", "").isEmpty();
    /** Instead of whole runs: only the friend's bad connection, in every place it can fail. */
    private static final boolean DROPS = System.getProperty("killclaude.dev.runSelfTest.guest", "").equals("drops");
    /** Only the end of that: runs that hang on one player. */
    private static final boolean LAST = System.getProperty("killclaude.dev.runSelfTest.guest", "").equals("last");
    /** Instead of whole runs: the friend only watches, chosen or because they came late ({@link WatchRobot}). */
    private static final boolean WATCH = System.getProperty("killclaude.dev.runSelfTest.guest", "").equals("watch");
    /** Instead of whole runs: the two share the chests of a run with the Greed modifier ({@link GreedRobot}). */
    private static final boolean GREED = System.getProperty("killclaude.dev.runSelfTest.guest", "").equals("greed");
    /** Instead of whole runs: the two vote on skipping a boss's film ({@link FilmRobot}). */
    private static final boolean FILM = System.getProperty("killclaude.dev.runSelfTest.guest", "").equals("film");
    /** What the host's own screen shows the player with this id wearing: copies by passive. Set by the client. */
    public static volatile java.util.function.Function<UUID, List<Integer>> wornOnScreen = id -> List.of();
    private static volatile boolean follow = true;
    static volatile boolean turnAway;
    private static UUID friend;
    private static Vec3 friendBefore;
    /** Makes the client press the left mouse button once. */
    public static volatile boolean clickAttack;
    /** Keeps it down, as weapons want it. */
    public static volatile boolean holdAttack;
    /** One press of the gun's reload key. */
    public static volatile boolean reload;
    /** And the right one. */
    public static volatile boolean clickUse;
    private static final float TICK_RATE = 80;

    static final class Failed extends RuntimeException {
        Failed(String message) {
            super(message);
        }
    }

    private static boolean started;
    static volatile int ticks;
    static volatile boolean immortal = true;
    private static volatile int timesHurt;
    static MinecraftServer server;
    private static UUID id;
    private static int problems;

    public static void init() {
        if (RUNS <= 0) return;
        com.killclaude.world.Playground.firstMode = net.minecraft.world.level.GameType.ADVENTURE;
        ToldCheck.init();
        StatsCheck.init();
        FollowerCheck.init();
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) -> {
            if (turnAway && event.getEntity() instanceof ServerPlayer player) player.connection.disconnect(Component.literal("not now"));
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            ticks++;
            if (started) {
                for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
                    if (!immortal || !p.isAlive()) continue;
                    // Counted before it is undone: all a test can tell of having been hit.
                    if (p.getHealth() < p.getMaxHealth() - 0.5f) timesHurt++;
                    p.setHealth(p.getMaxHealth());
                }
                if (GUEST) keepUp();
                return;
            }
            List<ServerPlayer> there = event.getServer().getPlayerList().getPlayers().stream().filter(p -> Playground.isPlayground(p.level())).toList();
            if (there.size() < (GUEST ? 2 : 1)) return;
            started = true;
            server = event.getServer();
            // The one whose game this is came first.
            id = there.get(0).getUUID();
            if (GUEST) friend = there.get(1).getUUID();
            Thread robot = new Thread(RunSelfTest::play, "run self-test");
            robot.setDaemon(true);
            robot.start();
        });
    }

    /** The friend is where the robot is, so that whatever needs everyone has everyone. */
    private static void keepUp() {
        ServerPlayer me = me(), other = friend();
        Run run = RunManager.current();
        if (!follow || run == null || me == null || other == null || !run.has(me) || !run.has(other) || me.isSpectator() || other.isSpectator()) return;
        if (me.position().distanceTo(other.position()) > 1.5) run.teleport(other, me.position(), me.getYRot());
    }

    // ---- Talking to the server thread ------------------------------------------------------------

    static <T> T on(Supplier<T> work) {
        return server.submit(work).join();
    }

    static void act(Runnable work) {
        server.submit(work).join();
    }

    static void waitTicks(int n) {
        int until = ticks + n;
        while (ticks < until) nap();
    }

    private static void nap() {
        try {
            Thread.sleep(3);
        } catch (InterruptedException e) {
            throw new Failed("interrupted");
        }
    }

    static void until(String what, int limit, BooleanSupplier done) {
        int start = ticks;
        while (!on(done::getAsBoolean)) {
            if (ticks - start > limit) throw new Failed("waited " + limit + " ticks for " + what);
            nap();
        }
    }

    static ServerPlayer me() {
        return server.getPlayerList().getPlayer(id);
    }

    static UUID friendId() {
        return friend;
    }

    /** The second player, or null while they are out. */
    static ServerPlayer friend() {
        return friend == null ? null : server.getPlayerList().getPlayer(friend);
    }

    private static List<ServerPlayer> party() {
        return GUEST ? List.of(me(), friend()) : List.of(me());
    }

    static void log(String text, Object... args) {
        KillClaude.LOGGER.info("[runtest] " + text, args);
    }

    private static void problem(String text) {
        problems++;
        KillClaude.LOGGER.error("[runtest] PROBLEM {}", text);
    }

    static void check(boolean fine, String otherwise) {
        if (!fine) problem(otherwise);
    }

    // ---- Playing ---------------------------------------------------------------------------------

    private static void play() {
        try {
            waitTicks(60);
            act(() -> server.tickRateManager().setTickRate(TICK_RATE));
            act(() -> Temperature.choose(server, TEMPERATURE));
            if (LAPS > 0) laps();
            if (!BOSS.isEmpty()) {
                try {
                    if (SandboxLayer.HOOKS.stream().anyMatch(w -> w.id().equals(BOSS))) HookRobot.boss(BOSS);
                    else if (NoonRobot.knows(BOSS)) NoonRobot.boss(BOSS);
                    else if (BOSS.equals("containment")) hallMonitor();
                    else if (BOSS.equals("moving_parts")) stationmaster();
                    else if (BOSS.equals("load_test")) dockhand();
                    else if (BOSS.equals("drop_tower")) highStriker();
                    else if (BOSS.equals("greenhouse")) gardener();
                    else if (BOSS.equals("hourglass")) eggTimer();
                    else if (BOSS.equals("toy_boat")) skipper();
                    else if (BOSS.endsWith("/castle_king")) castleKing();
                    else if (GhostwriterRobot.knows(BOSS)) GhostwriterRobot.fight(BOSS);
                    else if (LastBossRobot.knows(BOSS)) LastBossRobot.fight(BOSS);
                    else if (BOSS.startsWith("finale/")) tutorial();
                    else if (BOSS.startsWith("place/turtle")) TurtleRunRobot.ride();
                    else if (BOSS.equals("branch/snow_globe")) GlobeRobot.branch(server);
                    else if (BOSS.equals("branch/slippery_slope") || BOSS.equals("branch/gradient_descent")) CourseRobot.branch(server, BOSS.substring(7));
                    else if (BOSS.equals("branch/lighthouse")) LighthouseRobot.branch(server);
                    else if (BOSS.equals("branch/ice_hotel")) HotelRobot.branch(server);
                    else if (BOSS.equals("branch/clock_tower")) ClockRobot.branch(server);
                    else if (BOSS.equals("branch/pyramid")) PyramidRobot.branch(server);
                    else if (BOSS.equals("branch/playhouse")) PlayRobot.branch(server);
                    else if (BOSS.equals("branch/paper_dragon")) DragonRobot.branch(server);
                    else if (BOSS.equals("branch/magic_lantern")) LanternRobot.branch(server);
                    else if (BOSS.equals("branch/page_turner")) PageTurnerRobot.branch(server);
                    else if (BOSS.equals("branch/hourglass")) SandboxRobot.hourglass(server);
            else if (BOSS.equals("branch/toy_boat")) SandboxRobot.toyBoat(server);
                    else if (BOSS.equals("branch/last_call")) LastCallRobot.branch(server);
                    else if (BOSS.equals("buttons/last_call")) LastCallRobot.buttons(server);
                    else if (BOSS.equals("buttons/toy_chest")) NoonRobot.buttons();
                    else if (BOSS.equals("branch/short_fuse")) ShortFuseRobot.branch(server);
                    else if (BOSS.equals("branch/heist")) HeistRobot.branch(server);
                    else if (BOSS.equals("final/express")) ExpressRobot.fight(server);
                    else if (BOSS.equals("branch/games")) FrontierRobot.games(server);
                    else stargazer();
                } catch (RuntimeException e) {
                    problem("the boss: " + e);
                    KillClaude.LOGGER.error("[runtest]", e);
                }
            }
            for (int i = 0; !FINALE.isEmpty() && i < RUNS; i++) {
                try {
                    finale(i);
                } catch (RuntimeException e) {
                    problem("the finale: " + e);
                    KillClaude.LOGGER.error("[runtest]", e);
                    act(RunManager::quit);
                    waitTicks(20);
                }
            }
            if (SHOW) wools();
            if (MONUMENTS) {
                for (Layer layer : Layers.ALL.subList(1, Layers.ALL.size())) {
                    try {
                        monument(layer);
                    } catch (RuntimeException e) {
                        problem("the monument of " + layer.id() + ": " + e);
                        KillClaude.LOGGER.error("[runtest]", e);
                    }
                    PlaygroundSelfTest.aimAt = null;
                    follow = true;
                    act(() -> server.tickRateManager().setTickRate(20));
                    act(RunManager::quit);
                    waitTicks(100);
                }
            }
            if (PLACES) {
                try {
                    places();
                } catch (RuntimeException e) {
                    problem("the places: " + e);
                    KillClaude.LOGGER.error("[runtest]", e);
                    PlaygroundSelfTest.aimAt = null;
                    act(RunManager::quit);
                }
            }
            for (int i = 0; LAPS == 0 && !SAVE && !DROPS && !LAST && !WATCH && !GREED && !FILM && FINALE.isEmpty() && !SHOW && !MONUMENTS && !PLACES && BOSS.isEmpty() && i < RUNS; i++) {
                // One that asks for a tool or for light: through that one alone, played for real. With a map, a run that has it.
                if (MAP.isEmpty() && (NoonRobot.knows(WING) || SandboxLayer.HOOKS.stream().anyMatch(w -> w.id().equals(WING)))) {
                    try {
                        if (NoonRobot.knows(WING)) NoonRobot.branch(WING);
                        else HookRobot.branch(WING);
                    } catch (RuntimeException e) {
                        problem(WING + ": " + e);
                        KillClaude.LOGGER.error("[runtest]", e);
                        act(RunManager::quit);
                    }
                    continue;
                }
                if (WHOLE) {
                    try {
                        whole(SEED + i, i);
                    } catch (RuntimeException e) {
                        problem("whole run, seed " + (SEED + i) + ": " + e);
                        KillClaude.LOGGER.error("[runtest]", e);
                        act(RunManager::quit);
                        waitTicks(20);
                    }
                    continue;
                }
                String map = !MAP.isEmpty() ? MAP : Levels.mainAreas().get(i % Levels.mainAreas().size());
                try {
                    long seed = SEED + i;
                    // The first run has it, and goes there first.
                    List<String> slots = Levels.get(map).join().slots;
                    while (i == 0 && !WING.isEmpty() && !Layers.ofMap(map).deal(slots, seed).containsValue(WING)) seed++;
                    run(map, seed, i);
                } catch (RuntimeException e) {
                    problem(map + " seed " + (SEED + i) + ": " + e);
                    KillClaude.LOGGER.error("[runtest]", e);
                    act(RunManager::quit);
                    waitTicks(20);
                }
            }
            if (SAVE) {
                try {
                    leaveAndReturn();
                } catch (RuntimeException e) {
                    problem("leaving and coming back: " + e);
                    KillClaude.LOGGER.error("[runtest]", e);
                    act(RunManager::quit);
                }
            }
            if (GUEST) {
                try {
                    if (WATCH) {
                        WatchRobot.watches();
                    } else if (GREED) {
                        GreedRobot.shares();
                    } else if (FILM) {
                        FilmRobot.watch();
                    } else {
                        if (DROPS) dropsEverywhere();
                        lastOneStanding();
                    }
                } catch (RuntimeException e) {
                    problem("dropping out: " + e);
                    KillClaude.LOGGER.error("[runtest]", e);
                    act(RunManager::quit);
                }
            }
            log("DONE: {} runs, {} problems", RUNS, problems);
        } finally {
            act(() -> server.tickRateManager().setTickRate(20));
            RoomShots.finished = true;
        }
    }

    /** What an enemy does to a player at the start of a run is what the temperature says, and what a player does to an enemy is left alone. */
    private static void hits(Run run) {
        check(run.temperature() == TEMPERATURE, "the run started with the temperature " + run.temperature());
        double[] got = on(() -> {
            var token = com.killclaude.enemy.EnemyEntities.TOKEN.get().create(me().serverLevel());
            token.setPos(me().position().add(3, 0, 0));
            DamageEvent bite = DamageEvent.of(token, me(), KcIds.id("test"), DamageEvent.Kind.MELEE, 1).noCrit().hitStop(0);
            DamageEvent blow = DamageEvent.of(me(), token, KcIds.id("test"), DamageEvent.Kind.MELEE, 1).noCrit().hitStop(0);
            double guard = 1 - Combat.api().stats(me()).get(com.killclaude.combat.Stat.DAMAGE_REDUCTION), strength = Combat.api().stats(me()).get(com.killclaude.combat.Stat.DAMAGE);
            double expected = run.hits();
            Combat.api().damage(bite);
            Combat.api().damage(blow);
            token.discard();
            return new double[] {bite.amount / guard, expected, blow.amount / strength};
        });
        log("  {}: an enemy's hit of 1 does {}", run.temperature(), got[0]);
        check(Math.abs(got[0] - got[1]) < 1e-6 && Math.abs(got[0] - TEMPERATURE.hits) < 0.05, "an enemy's hit of 1 did " + got[0] + " and not " + got[1]);
        check(got[2] < 1.001, "a player's hit of 1 did " + got[2]);
    }

    /** From this map on through the layers of the game; over again where they end. */
    private static List<String> route(String map) {
        int first = Layers.ALL.indexOf(Layers.ofMap(map));
        return java.util.stream.IntStream.range(first, first + LAYERS).mapToObj(i -> Layers.ALL.get(i % Layers.ALL.size()).id()).toList();
    }

    private static void run(String map, long seed, int number) {
        ItemStack marker = new ItemStack(Items.DIAMOND, 7);
        marker.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("run " + number));
        act(() -> {
            me().getInventory().clearContent();
            me().getInventory().setItem(5, marker.copy());
        });
        packFriend();
        Vec3 before = on(() -> me().position());
        // Before the start: a visit counts within the first second.
        // The friend drops out on the way, and in the playground that forgets their copy of the profile (docs/dev/PROFILE.md).
        List<WholeRunCheck> kept = on(() -> (GUEST ? List.of(me()) : party()).stream().map(WholeRunCheck::of).toList());
        StartingSet set = StartingSet.values()[number % StartingSet.values().length];
        Component refused = on(() -> LAYERS > 1 ? RunManager.startRoute(server, party(), route(map), seed, set)
                : RunManager.start(server, party(), map, seed, set));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        log("run {}: {} seed {} wings {}", number + 1, map, seed, run.dealt());
        games = 0;
        waitTicks(20);
        check(on(() -> me().getInventory().countItem(Items.DIAMOND)) == 0, "outside items came along");
        if (GUEST) {
            check(on(() -> run.party().size()) == 2, "the friend did not come along");
            check(on(() -> friend().getInventory().countItem(Items.EMERALD)) == 0, "the friend's outside items came along");
            check(on(() -> !friend().getInventory().getItem(0).isEmpty()), "the friend has no starting set");
        }
        hits(run);
        moves(run);
        // Luck to take along: the next layer has to deal its chests with it (docs/TIERS.md §3a).
        if (LAYERS > 1) act(() -> com.killclaude.items.PackRules.give(me(), new ItemStack(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.CHERRY_PICK))));
        List<Run> won = new ArrayList<>();
        // With company the friend stands in the picture.
        boolean photos = number == 0 && !GUEST;
        Run now = run;
        for (int layer = 1; layer <= LAYERS; layer++) {
            check(now.layer() == layer, "this is layer " + now.layer() + ", not " + layer);
            if (!layer(now, number, photos && layer == 1, null)) {
                after(map, seed, marker, before, Run.Outcome.WIPED, now, number % 2 == 1 ? layer - 1 : 0);
                return;
            }
            won.add(now);
            if (layer < LAYERS) now = cross(now, number % 2 == 1);
        }
        after(map, seed, marker, before, Run.Outcome.WON, now, number % 2 == 1 ? LAYERS - 1 : 0);
        Run last = now;
        for (WholeRunCheck player : kept) on(() -> player.after(server, won, last)).forEach(RunSelfTest::problem);
    }

    /** A run as the hub starts it: through all its layers and the ending, and then everything it leaves in the profile. */
    private static void whole(long seed, int number) {
        ItemStack marker = new ItemStack(Items.DIAMOND, 7);
        act(() -> {
            me().getInventory().clearContent();
            me().getInventory().setItem(5, marker.copy());
        });
        packFriend();
        Vec3 home = on(() -> me().position());
        // The friend drops out on the way, and in the playground that forgets their copy of the profile (docs/dev/PROFILE.md).
        List<WholeRunCheck> kept = on(() -> (GUEST ? List.of(me()) : party()).stream().map(WholeRunCheck::of).toList());
        MealCheck meal = on(() -> MealCheck.serve(me()));
        List<Run> won = new ArrayList<>();
        Component refused = on(() -> RunManager.start(server, party(), null, seed, StartingSet.BLADE));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        List<String> worlds = Layers.draw(Layers.ROUTE, seed);
        log("whole run {}: seed {} through {} and {}", number + 1, seed, worlds, Layers.ENDING.stream().map(com.killclaude.layout.Layer::id).toList());
        waitTicks(20);
        Run now = RunManager.current();
        moves(now);
        // Luck to take along, as a run of two layers gets it: every crossing is checked with it, and what the chests give is not sure to hold any.
        act(() -> com.killclaude.items.PackRules.give(me(), new ItemStack(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.CHERRY_PICK))));
        // Every other run is left on each way, and gone on with.
        boolean leaving = number % 2 == 1;
        for (int layer = 1; layer <= worlds.size(); layer++) {
            check(now.layer() == layer && now.world().id().equals(worlds.get(layer - 1)), "layer " + layer + " is " + now.world().id() + ", number " + now.layer());
            check(now.lastLayer() == (layer == worlds.size()) && now.beaten().size() == layer - 1, "in layer " + layer + " the last one is " + now.lastLayer() + ", beaten " + now.beaten());
            if (!layer(now, number, false, meal)) {
                until("the way home", 400, () -> RunManager.current() == null);
                check(now.outcome() == Run.Outcome.WIPED, "the run ended " + now(now));
                return;
            }
            won.add(now);
            if (layer < worlds.size() || !Layers.ENDING.isEmpty()) now = cross(now, leaving);
        }
        for (int i = 0; i < Layers.ENDING.size(); i++) {
            Run stage = now;
            check(stage.world() == Layers.ENDING.get(i) && stage.layer() == worlds.size() && !stage.lastLayer(), "this is " + stage.world().id() + ", layer " + stage.layer());
            check(!on(stage::saveNow), "a run is saved in the middle of the ending");
            waitTicks(100);
            boolean last = i == Layers.ENDING.size() - 1;
            act(() -> stage.finishStage(40));
            check(stage.outcome() == (last ? Run.Outcome.WON : Run.Outcome.NEXT), stage.world().id() + " ended " + stage.outcome());
            if (!last) now = cross(stage, leaving);
        }
        Run end = now;
        until("the way home", 1400, () -> RunManager.current() == null);
        waitTicks(60);
        check(end.outcome() == Run.Outcome.WON, "the run ended " + now(end));
        if (!end.stage()) FollowerCheck.problems(end).forEach(RunSelfTest::problem);
        for (WholeRunCheck player : kept) on(() -> player.after(server, won, end)).forEach(RunSelfTest::problem);
        on(() -> meal.after(server, won.size() * 2)).forEach(RunSelfTest::problem);
        home(end, marker, home);
        log("whole run with seed {} is won after {} s", seed, end.ticks() / 20);
    }

    private static String now(Run run) {
        return run.outcome() + " in " + run.world().id();
    }

    private static List<String> lockedItems() {
        return com.killclaude.meta.unlock.Unlocks.all().keySet().stream().filter(item -> !com.killclaude.meta.unlock.ItemPool.allows(item)).toList();
    }

    /** From a won layer into the next: with everything they had, and no way through the hub, unless they leave on the way. */
    private static Run cross(Run run, boolean leaving) {
        until("the layer to be won", 100, () -> run.outcome() == Run.Outcome.NEXT);
        waitTicks(20);
        // What the boss left and nobody picked up comes into its owner's pack before they go, as it does whenever the won layer is saved. Luck may be among it.
        act(() -> run.saveNow());
        double hard = on(run::difficulty), luck = on(() -> com.killclaude.combat.Luck.party(run.party()));
        List<String> locked = on(RunSelfTest::lockedItems);
        List<Belongings> had = on(() -> party().stream().map(Belongings::withoutWools).toList());
        List<Vec3> seenOutside = new ArrayList<>();
        if (leaving) {
            act(RunManager::leave);
            until("the way home", 400, () -> !RunManager.busy());
            waitTicks(20);
            RunManager.Left left = on(() -> RunManager.left(server));
            check(left != null && left.layer() == run.layer() + (run.stage() || run.lastLayer() ? 0 : 1), "leaving after a won layer kept " + left);
            Component refused = on(() -> RunManager.resume(server, party()));
            if (refused != null) throw new Failed("could not go on into the next layer: " + refused.getString());
        }
        if (!leaving && !run.stage()) {
            // Nothing takes them on by itself: the Keeper is asked, twice.
            waitTicks(60);
            check(on(() -> RunManager.current() == run && run.keeperWaits()), "the party was taken on before anybody talked to the Keeper");
            until("the Keeper to take them on", 1400, () -> {
                if (run.keeper() != null) run.askKeeper(me(), run.keeper());
                return !run.keeperWaits();
            });
        }
        until("the next layer", 4000, () -> {
            if (!leaving && me().level().dimension() != KcIds.RUN) seenOutside.add(me().position());
            return RunManager.current() != null && RunManager.current() != run && me().level().dimension() == KcIds.RUN;
        });
        Run next = RunManager.current();
        log("  layer {}: {}", next.layer(), next.dealt());
        log("  the host lacks {} items", locked.size());
        waitTicks(20);
        check(seenOutside.isEmpty(), "the crossing led out of the run");
        if (run.lastLayer() && !leaving) check(run.claudeGone(), "Claude didn't go ahead through the portal home");
        check(next.id().equals(run.id()) && next.runSeed() == run.runSeed(), "the next layer is another run");
        if (!run.stage()) for (ServerPlayer p : on(RunSelfTest::party)) check(on(() -> com.killclaude.items.Tokens.balance(p)) == 0, p.getGameProfile().getName() + " brought Tokens along into the next layer");
        check(next.seed() != run.seed(), "both layers are drawn alike");
        check(on(RunSelfTest::lockedItems).equals(locked), "the next layer gives other items: without " + on(RunSelfTest::lockedItems) + ", not " + locked);
        check(on(next::difficulty) >= hard * (next.stage() ? 1 : com.killclaude.director.Economy.PER_LAYER) - 0.001 || on(next::difficulty) == com.killclaude.director.Economy.MAX_DIFFICULTY,
                "the next layer is no harder: " + hard + " and " + next.difficulty());
        List<Belongings> have = on(() -> party().stream().map(Belongings::withoutWools).toList());
        // What the last fight dropped may have come along, and is picked up by now.
        for (int i = 0; i < had.size(); i++) check(have.get(i).has(had.get(i)), "crossing lost something, from " + had.get(i) + " to " + have.get(i));
        for (ServerPlayer p : on(RunSelfTest::party)) {
            check(on(() -> !p.isSpectator() && p.getHealth() == p.getMaxHealth()), p.getGameProfile().getName() + " did not arrive in good health");
            check(on(() -> next.siteOf(p) == next.hub() && p.position().distanceTo(next.entryOf(next.hub())) < 6), p.getGameProfile().getName() + " arrived at " + p.position());
        }
        check(next.woolsPlaced() == 0 && !next.bigChestOpen() && next.mountains() == 0, "something of the last layer is done already");
        // A Shrine of Chance stands in one small chest's place on some layers, and is no chest.
        var withLuck = com.killclaude.rooms.level.ChestDeal.deal(next.hub().site, next.seed(), luck, next.layer());
        int chests = on(() -> next.hub().loot().dealt().size()), lucky = withLuck.size() - (com.killclaude.rooms.level.ChestDeal.chance(next.hub().site, next.seed(), withLuck) != null ? 1 : 0),
                plain = com.killclaude.rooms.level.ChestDeal.deal(next.hub().site, next.seed(), 0, next.layer()).size();
        log("  luck {} came along: {} chests, {} without it", luck, chests, plain);
        if (luck <= 0) log("  no luck to take along: the host carries {} Cherry Picks", on(() -> me().getInventory().countItem(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.CHERRY_PICK))));
        check(luck > 0 && Math.abs(next.luckThen() - luck) < 0.01, "the party's luck was " + luck + " and the next layer began with " + next.luckThen());
        check(chests == lucky && (next.stage() || lucky > plain), "luck " + luck + " should bring " + lucky + " chests, and there are " + chests);
        // Leaving a won layer is no end of a run, and the ranch gets nothing for it.
        if (run.stage()) return next;
        if (!leaving) LostRobot.after(true);
        ToldCheck.problems(run, true).forEach(RunSelfTest::problem);
        FollowerCheck.problems(run).forEach(RunSelfTest::problem);
        return next;
    }

    /** Through one layer, to its last fight. @return false if they died, as the last run does */
    private static boolean layer(Run run, int number, boolean photos, @org.jetbrains.annotations.Nullable MealCheck served) {
        if (photos) shot("hub_start");
        goals(run, "at the start", Locator.Kind.BRANCH, Locator.Kind.BRANCH, Locator.Kind.BRANCH);
        if (number == 0) sights(run);
        if (GUEST && number == 0) apart(run);

        if (run.layer() == 1) act(() -> StatsCheck.tryOut(me()));
        combatShrine(run, photos);
        LostRobot.help(run, name -> {
            if (photos) picture(name);
        });
        ColdRobot.curling(run, name -> {
            if (photos) picture(name);
        });

        // The last run ends in the middle, on its last legs.
        boolean dies = number == RUNS - 1 && RUNS > 2;
        List<String> slots = new ArrayList<>(run.dealt().keySet());
        if (number % 2 == 1) java.util.Collections.reverse(slots);
        if (number == 0 && !WING.isEmpty()) slots.sort(java.util.Comparator.comparing(s -> !WING.equals(run.dealt().get(s))));
        for (int w = 0; w < 2; w++) {
            // The second branch: the friend goes down in it, and its boss brings them back.
            if (GUEST && w == 1) {
                ghost(run);
                until("the friend to stand up again in the quiet main area", 300, () -> !friend().isSpectator());
                ghostInside = true;
            }
            wing(run, slots.get((w + number) % 3));
            if (GUEST && w == 1) check(on(() -> !friend().isSpectator() && run.siteOf(friend()) == run.siteOf(me())), "neither the boss nor the wool brought the ghost back");
            goals(run, "with a wool", Locator.Kind.MONUMENT);
            int placed = w;
            until("the wool on the monument", 200, () -> {
                LiveSite hub = run.hub();
                stand(hub, hub.site.monument.get(1).offset(0, -1, 4));
                click(hub, hub.site.monument.get(placed));
                return run.woolsPlaced() == placed + 1;
            });
            log("  wool {} placed", w + 1);
            waitTicks(80);
            if (w == 0) {
                fights(run, run.hub(), f -> f.id().equals("ambush"));
                if (GUEST && number == 0) dropOut(run);
                openBigChest(run);
                check(run.bigChestOpen(), "the big chest did not open");
                Run opened = run;
                if (number == 0) shot("chest_big");
                act(() -> party().forEach(p -> emptied(opened.hub(), "big_chest", p)));
                if (GUEST && number == 0) wears(run);
                goals(run, "after one branch", Locator.Kind.BRANCH, Locator.Kind.BRANCH);
                if (dies) {
                    die(run);
                    LostRobot.after(false);
                    return false;
                }
            }
        }
        goals(run, "after two branches", run.hub().site.examBell == null ? Locator.Kind.GUARDIAN : Locator.Kind.BELL, Locator.Kind.BRANCH);
        if (number == 0) shot("hub_bell");
        // Every camp and chest that is live.
        fights(run, run.hub(), f -> f.poi() != null && run.livePoi(f.poi()));
        chests(run, run.hub());
        check(on(() -> com.killclaude.items.Tokens.balance(me())) >= 2 * com.killclaude.director.Economy.WOOL_PAY, "two branches paid too little");
        log("difficulty {} after two branches, hits times {}", on(run::difficulty), on(run::hits));
        check(on(run::difficulty) > 1 + 0.15 * run.temperature().pace, "two branches did not raise the difficulty: " + run.difficulty());
        act(() -> party().forEach(p -> com.killclaude.items.Tokens.add(p, 2000)));
        int bought = 0;
        java.util.Set<com.killclaude.rooms.chest.ChestKind> seen = new java.util.HashSet<>();
        for (var chest : run.hub().loot().dealt().entrySet()) {
            Site.ChestSpot spot = chest.getKey();
            String size = chest.getValue().name().toLowerCase(java.util.Locale.ROOT);
            boolean fresh = photos && seen.add(chest.getValue());
            if (fresh) {
                far(run, spot.pos(), spot.facing(), "chest_" + size + "_far");
                photo(run, spot.pos(), spot.facing(), "chest_" + size);
            }
            if (buy(run, spot, price(run, chest.getValue()))) bought++;
            if (fresh) photo(run, spot.pos(), spot.facing(), "chest_" + size + "_open");
        }
        log("  opened {} of {} chests", bought, run.hub().loot().dealt().size());
        shop(run);
        if (GUEST) {
            int mine = on(() -> com.killclaude.items.Tokens.balance(me())), theirs = on(() -> com.killclaude.items.Tokens.balance(friend()));
            log("  after the same shopping: {} and {} Tokens", mine, theirs);
        }
        if (number % 2 == 0 && CARD != Card.LAST_BET) {
            Site.Shrine mountain = shrine(run, Site.ShrineKind.MOUNTAIN);
            act(() -> {
                stand(run.hub(), mountain.pos().offset(0, 0, 2));
                click(run.hub(), mountain.pos());
                click(run.hub(), mountain.pos());
            });
            check(run.mountains() == 1, "the mountain shrine counts " + run.mountains());
        }
        moves(run);
        // The last win can send us home while the robot is still walking through the rewards.
        if (served != null) on(() -> served.during(server, run)).forEach(RunSelfTest::problem);
        exam(run, number < 2 && !GUEST && run.layer() == 1);
        // What the layer brought the ranch is counted once the next one stands (cross).
        if (run.lastLayer() && !(WHOLE && !Layers.ENDING.isEmpty())) LostRobot.after(true);
        return true;
    }

    /** What the locator bar points at now. */
    private static void goals(Run run, String when, Locator.Kind... wanted) {
        List<Locator.Kind> got = on(() -> run.goals(me()).stream().map(Locator.Mark::kind).toList());
        check(got.equals(List.of(wanted)), "the locator points at " + got + " " + when);
    }

    /** The bell that starts the last fight: once to ask, once more to start. From its far side, where the ring once went unheard. */
    static void ring(LiveSite hub) {
        BlockPos bell = hub.site.examBell;
        act(() -> stand(hub, bell.offset(0, -2, -2)));
        // After a fast run the client is some seconds behind.
        waitTicks(60);
        if (CARD == Card.LAST_BET) {
            int before = on(hub.run::mountains);
            card();
            check(on(hub.run::mountains) == before + 1, "his last bet made nothing harder");
        }
        act(() -> click(hub, bell));
        waitTicks(20);
        check(on(() -> hub.site.world(bell).getY() - me().getY()) == 2, "one ring already started the finale");
        act(() -> click(hub, bell));
        until("the finale's countdown", 300, hub.run::finaleBegan);
    }

    /** In The Sandbox drained means drained: no water between the walls. And in no world does anything stand or hang where the island was, or the castle. */
    private static void nothingLeft(LiveSite hub) {
        BlockPos middle = BlockPos.containing(hub.site.world(java.util.Objects.requireNonNull(hub.site.examFloor).centre()));
        List<String> left = on(() -> {
            List<String> out = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(middle.offset(-45, -1, -45), middle.offset(44, 24, 44))) {
                double r = Math.hypot(p.getX() - middle.getX() + 0.5, p.getZ() - middle.getZ() + 0.5);
                boolean wet = r < 36 && hub.site.id.startsWith("sandbox") && !hub.level.getFluidState(p).isEmpty();
                boolean stray = r < Math.min(11, hub.site.examFloor.radius()) && p.getY() >= middle.getY() && !hub.level.getBlockState(p).isAir();
                if (wet || stray) out.add(p.subtract(hub.site.origin).toShortString() + " " + hub.level.getBlockState(p));
            }
            return out;
        });
        check(left.isEmpty(), left.size() + " blocks were left in the drained lake: " + left.stream().limit(12).toList());
    }

    /** Into the last fight, by walking in or by the bell, and through it. */
    private static void exam(Run run, boolean photos) {
        LiveSite hub = run.hub();
        BlockPos bell = hub.site.examBell;
        if (bell == null) {
            act(() -> run.teleport(me(), hub.site.world(examSpot(hub.site)), 0));
            until("the exam", 100, () -> hub.fighting(Run.EXAM));
        } else {
            // The client moves the player, and it can't keep up with a fast server.
            act(() -> server.tickRateManager().setTickRate(20));
            if (photos) {
                // What a player sees with both wools in: the bell calling.
                act(() -> stand(hub, bell.offset(4, -2, 9)));
                waitTicks(60);
                act(() -> me().connection.teleport(me().getX(), me().getY(), me().getZ(), 160, -12));
                waitTicks(60);
                picture("exam_" + run.map() + "_bell");
            }
            ring(hub);
            // On their own feet from here.
            follow = false;
            waitTicks(hub.site.examDelay / 2);
            double half = on(() -> me().getY() - hub.site.origin.getY());
            double floor = java.util.Objects.requireNonNull(hub.site.examFloor).centre().y;
            // The Terraces' island takes them down, elsewhere they stay where they are.
            boolean ride = Layers.ofMap(run.map()) == Layers.ALL.getFirst();
            check(ride ? half > 48 && half < 56 : Math.abs(half - floor) < 0.1, "halfway to the last fight the player is at " + half);
            if (photos) {
                lookNorth();
                picture("exam_" + run.map() + "_ride");
            }
            until("the exam", hub.site.examDelay, () -> hub.fighting(Run.EXAM));
            waitTicks(15);
            Vec3 at = on(() -> me().position().subtract(Vec3.atLowerCornerOf(hub.site.origin)));
            check(at.y == floor && Math.hypot(at.x, at.z) < (ride ? 9 : hub.site.examFloor.radius()), "the way to the last fight ended at " + at);
            check(on(() -> !me().isInWater()), "the ride down was wet");
            if (GUEST) {
                Vec3 theirs = on(() -> friend().position().subtract(Vec3.atLowerCornerOf(hub.site.origin)));
                check(Math.abs(theirs.y - floor) < 0.1 && Math.hypot(theirs.x, theirs.z) < (ride ? 9 : hub.site.examFloor.radius()), "the friend's ride ended at " + theirs);
            }
            follow = true;
            log("  the last fight starts at {}", at);
            nothingLeft(hub);
            // Up in the seats is no place to fight from.
            act(() -> run.teleport(me(), hub.site.world(ride ? new Vec3(-20.5, 55, 20.5) : new Vec3(0.5, floor, hub.site.examFloor.radius() + 7)), 0));
            // It may set them down on a pier, which is fine too.
            until("the gust back into the arena", 200, () -> me().onGround() && me().getY() < hub.site.origin.getY() + floor + 6
                    && Math.hypot(me().getX() - hub.site.origin.getX(), me().getZ() - hub.site.origin.getZ()) < hub.site.examFloor.radius() + 6);
            act(() -> server.tickRateManager().setTickRate(TICK_RATE));
        }
        if (photos) {
            lookNorth();
            shot("exam_" + run.map());
            if (bell != null) {
                // From the air, as a ghost: the seats would throw a player back in.
                act(() -> {
                    me().setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                    me().setXRot(38);
                    run.teleport(me(), hub.site.world(new Vec3(0.5, hub.site.examFloor.centre().y + 29, 40.5)), 180);
                });
                shot("exam_" + run.map() + "_above");
                act(() -> {
                    run.teleport(me(), hub.site.world(new Vec3(0.5, hub.site.examFloor.centre().y, 10.5)), 180);
                    me().setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
                });
            }
        }
        if (GUEST) down(friend());
        slay("the exam", run, hub, () -> run.outcome() != null);
        if (GUEST) check(on(() -> !friend().isSpectator()), "the win did not bring the ghost back");
        reward(run, hub, photos);
        if (photos) {
            act(() -> server.tickRateManager().setTickRate(20));
            lookNorth();
            waitTicks(60);
            if (on(() -> RunManager.current() == run)) picture("exam_" + run.map() + "_won");
            act(() -> server.tickRateManager().setTickRate(TICK_RATE));
        }
    }

    private static List<net.minecraft.world.entity.item.ItemEntity> rewards(LiveSite hub, ServerPlayer whose) {
        return hub.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, net.minecraft.world.phys.AABB.ofSize(me().position(), 200, 200, 200),
                e -> e.isAlive() && e.getTags().contains(com.killclaude.rooms.level.show.RewardShow.TAG) && whose.getUUID().equals(e.getTarget()));
    }

    private static void faceRewards(LiveSite hub) {
        act(() -> {
            List<net.minecraft.world.entity.item.ItemEntity> mine = rewards(hub, me());
            if (mine.isEmpty()) return;
            Vec3 to = mine.get(mine.size() / 2).position().subtract(me().getEyePosition());
            me().connection.teleport(me().getX(), me().getY(), me().getZ(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y + 1.5, Math.hypot(to.x, to.z))));
        });
    }

    /** What the last boss leaves comes out of it and lies there, each player's own, until they walk into it. */
    private static void reward(Run run, LiveSite hub, boolean photos) {
        act(() -> server.tickRateManager().setTickRate(20));
        if (photos) {
            // From the side of the floor, with the boss ahead. In the air: the first is out when the title has gone.
            if (hub.site.examFloor != null) act(() -> {
                run.teleport(me(), hub.site.world(hub.site.examFloor.centre().add(0.5, 0, Math.min(10.5, hub.site.examFloor.radius() - 2))), 180);
                me().connection.teleport(me().getX(), me().getY(), me().getZ(), 180, -12);
            });
            waitTicks(84);
            if (on(() -> RunManager.current() == run)) picture("exam_" + run.map() + "_reward_flying");
        }
        var container = com.killclaude.items.ItemModule.HEART_CONTAINER.get();
        java.util.function.Predicate<ServerPlayer> got = p -> p.getInventory().countItem(container) > 0 || rewards(hub, p).stream().anyMatch(e -> e.getItem().is(container));
        until("what the boss left", 300, () -> RunManager.current() != run || party().stream().allMatch(got));
        if (on(() -> RunManager.current() != run)) {
            act(() -> server.tickRateManager().setTickRate(TICK_RATE));
            return;
        }
        // All of it: after a Challenge of the Mountain there is as much again, and it comes out one thing at a time.
        for (int still = 0, last = -1; still < 3 && on(() -> RunManager.current() == run); ) {
            waitTicks(15);
            int now = on(() -> rewards(hub, me()).size());
            still = now == last ? still + 1 : 0;
            last = now;
        }
        int lying = on(() -> rewards(hub, me()).size());
        log("  the boss left {} things for the host: {}", lying, on(() -> rewards(hub, me()).stream().map(e -> e.getItem().getHoverName().getString()).toList()));
        if (photos) {
            faceRewards(hub);
            waitTicks(25);
            picture("exam_" + run.map() + "_reward");
        }
        // Nobody else's: a friend who stands in it gets nothing of it. The host may take it meanwhile, and that is fine.
        if (GUEST && lying > 0) {
            Vec3 at = on(() -> rewards(hub, me()).get(0).position());
            Vec3 was = on(() -> friend().position());
            java.util.function.Supplier<Integer> carries = () -> on(() -> {
                int n = 0;
                for (int i = 0; i < friend().getInventory().getContainerSize(); i++) n += friend().getInventory().getItem(i).getCount();
                return n;
            });
            // Their own are out of reach while they stand there.
            int friends = on(() -> rewards(hub, friend()).size()), before = carries.get();
            act(() -> {
                if (RunManager.current() == run) friend().teleportTo(at.x, at.y, at.z);
            });
            waitTicks(30);
            if (on(() -> RunManager.current() == run)) check(on(() -> rewards(hub, friend()).size()) < friends || carries.get() == before, "a friend picked up what the boss left for the host");
            act(() -> {
                if (RunManager.current() == run) friend().teleportTo(was.x, was.y, was.z);
            });
        }
        // Walked into, one after the other. One may be taken along with its neighbour. What has no room stays, and comes along at the crossing.
        for (var next : on(() -> rewards(hub, me()))) {
            if (on(() -> RunManager.current() != run)) break;
            // Walked into more than once: the game takes a moment to see the robot where it was put.
            for (int tries = 0; tries < 4 && on(() -> RunManager.current() == run && next.isAlive()); tries++) {
                act(() -> {
                    if (RunManager.current() == run && next.isAlive()) me().teleportTo(next.getX() + 1.5, next.getY(), next.getZ());
                });
                waitTicks(6);
                act(() -> {
                    if (RunManager.current() == run && next.isAlive()) me().teleportTo(next.getX(), next.getY(), next.getZ());
                });
                waitTicks(24);
                if (on(() -> !com.killclaude.items.PackRules.hasRoom(me().getInventory(), next.getItem()))) break;
            }
            if (on(() -> RunManager.current() == run && next.isAlive())) {
                boolean room = on(() -> com.killclaude.items.PackRules.hasRoom(me().getInventory(), next.getItem()));
                log("  {} stayed on the ground: {}", next.getItem().getHoverName().getString(), room ? "there is room for it" : "no room for it");
                check(!room, "the host walked into " + next.getItem().getHoverName().getString() + " from the boss and it stayed, " + on(() -> next.position().distanceTo(me().position())) + " blocks away, delay " + on(next::hasPickUpDelay));
                check(!next.getItem().is(container), "a Heart Container stayed on the ground, and a full pack should use it at once");
            }
        }
        if (on(() -> RunManager.current() == run)) check(on(() -> rewards(hub, me()).stream().noneMatch(e -> e.getItem().is(container))), "the host's Heart Container from the boss still lies there");
        act(() -> server.tickRateManager().setTickRate(TICK_RATE));
    }

    /** Up over the north wall, where a map's landmark looks on. */
    private static void lookNorth() {
        act(() -> me().connection.teleport(me().getX(), me().getY(), me().getZ(), 180, -25));
    }

    /** Only the finale of one map, from the playground's own shortcut: {@code -Pfinale=<map>}. */
    private static void finale(int number) {
        ItemStack marker = new ItemStack(Items.DIAMOND, 7);
        act(() -> {
            me().getInventory().clearContent();
            me().getInventory().setItem(5, marker.copy());
        });
        packFriend();
        Vec3 before = on(() -> me().position());
        Component refused = on(() -> RunManager.startTrial(server, party(), FINALE, StartingSet.BLADE, Run.Trial.FINALE));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        waitTicks(20);
        // Every other time as the Challenge of the Mountain leaves it: harder.
        if (number % 2 == 1) act(() -> check(run.raiseMountain(), "the finale could not be made harder"));
        exam(run, number == 0 && !GUEST);
        after(FINALE, run.seed(), marker, before, Run.Outcome.WON, run, 0);
    }

    /** What stands on The Sandbox's plots does its work: {@code -Pplaces}. The Slam is a real one, by the real client. */
    private static void places() {
        Component refused = on(() -> RunManager.startTrial(server, party(), "sandbox", StartingSet.BLADE, Run.Trial.LOOT));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite hub = run.hub();
        log("the doors: {}", run.dealt());
        check(run.dealt().size() == 3, "not three open doors");
        for (Site.Stage stage : hub.site.stages.values()) {
            boolean shown = on(() -> stage.blocks().entrySet().stream().allMatch(e -> hub.level.getBlockState(hub.site.world(e.getKey())).equals(e.getValue())));
            String slot = hub.site.slots.stream().filter(stage.id()::startsWith).findFirst().orElse(null);
            if (slot == null) continue;
            check(!stage.id().endsWith("_shut") || shown != run.dealt().containsKey(slot), "the planks across " + slot + " are wrong");
            if (shown) log("  shows {}", stage.id());
        }
        for (String slot : hub.site.slots) {
            if (!slot.startsWith("door_")) continue;
            Site.Arrival out = hub.site.arrivals.get("gate_" + slot);
            Vec3 way = Vec3.directionFromRotation(0, out.yaw()), door = hub.site.world(hub.site.labels.get("gate_" + slot));
            act(() -> run.teleport(me(), hub.site.world(out.pos()).add(way.scale(2)), 0));
            PlaygroundSelfTest.aimAt = () -> door.add(0, 9, 0);
            shot("sandbox_" + slot);
        }
        PlaygroundSelfTest.aimAt = null;
        combatShrine(run, true);
        act(() -> check(run.goals(me()).size() == 3, "the doors are not on the locator bar"));

        for (Site.Lid lid : hub.site.lids) {
            BlockPos middle = lid.cells().get(lid.cells().size() / 2), chest = hub.site.secrets.stream().filter(s -> s.id().equals(lid.id())).findFirst().orElseThrow().pos();
            java.util.function.BooleanSupplier open = () -> lid.cells().stream().allMatch(cell -> hub.level.getBlockState(hub.site.world(cell)).isAir());
            act(() -> {
                if (!MoveServer.has(me(), Move.SLAM)) me().getInventory().placeItemBackInInventory(new ItemStack(ItemModule.item(Passive.of(Move.SLAM))));
                run.teleport(me(), hub.site.world(Vec3.atBottomCenterOf(middle.offset(0, 1, 5))), 180);
            });
            PlaygroundSelfTest.aimAt = () -> hub.site.world(Vec3.atBottomCenterOf(middle));
            shot("sandbox_" + lid.id());
            check(!on(open::getAsBoolean), "the lid " + lid.id() + " is open already");
            // The robot on the client starts in the air.
            PlaygroundSelfTest.aimAt = null;
            PlaygroundSelfTest.jumping = "slam";
            act(() -> run.teleport(me(), hub.site.world(Vec3.atBottomCenterOf(middle.above(7))), 0));
            try {
                until("a Slam on the lid " + lid.id(), 200, open);
            } finally {
                PlaygroundSelfTest.jumping = null;
            }
            until("the fall into the cellar", 60, () -> me().onGround() && me().getY() < hub.site.world(middle).getY() - 3);
            log("  the lid {} broke, {} blocks to its chest", lid.id(), on(() -> me().position().distanceTo(Vec3.atBottomCenterOf(hub.site.world(chest)))));
            PlaygroundSelfTest.aimAt = () -> hub.site.world(Vec3.atBottomCenterOf(chest));
            shot("sandbox_" + lid.id() + "_in");
            PlaygroundSelfTest.aimAt = null;
        }

        java.util.Map.Entry<String, String> first = run.dealt().entrySet().iterator().next();
        enter(run, first.getKey(), run.sites().stream().filter(s -> s.site.id.equals(first.getValue())).findFirst().orElseThrow());
        act(RunManager::quit);
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(20);

        // From the board's own button.
        act(() -> server.getCommands().performPrefixedCommand(me().createCommandSourceStack().withPermission(4), "killclaude run trial shop sandbox"));
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        shot("sandbox_shop");
        LiveSite again = RunManager.current().hub();
        for (Site.Lid lid : again.site.lids) check(on(() -> !again.level.getBlockState(again.site.world(lid.cells().getFirst())).isAir()), "the lid " + lid.id() + " is still open in the next run");
        act(RunManager::quit);
        until("the way home", 400, () -> RunManager.current() == null);
        log("the places are done");
    }

    private static void wools() {
        act(() -> server.getCommands().performPrefixedCommand(me().createCommandSourceStack().withPermission(4), "killclaude run trial wool terraces"));
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        act(() -> server.tickRateManager().setTickRate(20));
        Run run = RunManager.current();
        LiveSite site = on(() -> run.siteOf(me()));
        String wing = site.site.id;
        Site.Stand stand = site.site.stands.get(wing);
        Vec3 wool = site.site.world(Vec3.atCenterOf(stand.wool()));
        PlaygroundSelfTest.aimAt = () -> wool.add(0, 0.7, 0);
        shot("wool_stand");
        act(() -> run.teleport(me(), wool.add(stand.front().getStepX() * 2.6, -1.5, stand.front().getStepZ() * 2.6), 0));
        PlaygroundSelfTest.aimAt = () -> wool;
        shot("wool_near");
        // Slow, so that the pictures come out when they should.
        act(() -> server.tickRateManager().setTickRate(4));
        clickAttack = true;
        until("the left click to take the wool", 20, () -> site.level.getBlockState(site.site.world(stand.wool())).isAir());
        act(() -> run.teleport(me(), wool.add(stand.front().getStepX() * 6.5, -1.5, stand.front().getStepZ() * 6.5), 0));
        PlaygroundSelfTest.aimAt = () -> wool.add(0, 1.6, 0);
        moments("take", 16, 40, 48, 60, 68);
        waitTicks(12);
        check(on(() -> me().getInventory().countItem(Wings.get(wing).wool().asItem())) == 1, "the wool did not reach the inventory");
        LiveSite hub = run.hub();
        act(() -> {
            server.tickRateManager().setTickRate(20);
            Site.Portal back = site.site.portals.stream().filter(p -> p.id().equals("end_back")).findFirst().orElseThrow();
            run.teleport(me(), site.site.world(back.volume().getBottomCenter()), 0);
        });
        until("the lift back", 300, () -> run.siteOf(me()) == hub);
        Site.Dial dial = hub.site.dial;
        Vec3 centre = hub.site.world(dial.centre()), far = centre.add(-1, -4.4, 14);
        for (int slot = 0; slot < 3; slot++) {
            Vec3 socket = hub.site.world(dial.sockets().get(slot).middle());
            act(() -> run.teleport(me(), far, 0));
            PlaygroundSelfTest.aimAt = () -> centre.add(0, 1, 0);
            waitTicks(slot == 0 ? 200 : 40);
            picture("monument_" + slot);
            act(() -> run.teleport(me(), socket.add(0, -2, 3.2), 0));
            PlaygroundSelfTest.aimAt = () -> socket;
            waitTicks(20);
            act(() -> server.tickRateManager().setTickRate(4));
            clickAttack = true;
            int want = slot + 1;
            until("the left click to place a wool", 20, () -> run.woolsPlaced() == want);
            act(() -> run.teleport(me(), far, 0));
            PlaygroundSelfTest.aimAt = () -> centre.add(0, 4, 0);
            moments("place_" + slot, 10, 24, 50, 90);
            act(() -> server.tickRateManager().setTickRate(20));
            waitTicks(80);
        }
        act(() -> run.teleport(me(), hub.site.world(new Vec3(dial.centre().x + 1, dial.centre().y - 4.4, dial.centre().z + 11)), 0));
        PlaygroundSelfTest.aimAt = () -> centre.add(0, -1.5, 0);
        waitTicks(40);
        picture("monument_done");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
        log("wool show over");
    }

    /** One layer's monument, as its playground button starts it: each wool placed with a real click, then the bells. */
    private static void monument(Layer layer) {
        act(() -> server.getCommands().performPrefixedCommand(me().createCommandSourceStack().withPermission(4), "killclaude run trial monument " + layer.maps().getFirst()));
        until("the levels", 6000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        act(() -> server.tickRateManager().setTickRate(20));
        Run run = RunManager.current();
        LiveSite hub = run.hub();
        Site.Dial dial = hub.site.dial;
        Vec3 centre = hub.site.world(dial.centre());
        double floor = centre.y - 4.5;
        waitTicks(200);
        for (int slot = 0; slot < 3; slot++) {
            Vec3 socket = hub.site.world(dial.sockets().get(slot).middle());
            act(() -> run.teleport(me(), socket.add(0, floor - socket.y, 3.2), 180));
            PlaygroundSelfTest.aimAt = () -> socket;
            waitTicks(60);
            int want = slot + 1;
            clickAttack = true;
            until("the left click to place wool " + want, 40, () -> run.woolsPlaced() == want);
            act(() -> run.teleport(me(), new Vec3(centre.x, floor, centre.z + 12), 180));
            PlaygroundSelfTest.aimAt = () -> centre.add(0, -1, 0);
            if (slot == 2) moments(layer.id() + "_show", 30);
            waitTicks(200);
            int at = slot;
            List<String> wrong = on(() -> {
                String wing = placedAt(run, hub, at);
                List<String> out = new ArrayList<>();
                com.killclaude.rooms.level.show.PlaceShow.after(dial, at, wing, at + 1).forEach((p, state) -> {
                    BlockState there = hub.level.getBlockState(BlockPos.containing(hub.site.world(Vec3.atCenterOf(p))));
                    if (!there.getBlock().equals(state.getBlock()) || there.getBlock() instanceof com.killclaude.rooms.block.TankStaveBlock && !there.equals(state)) out.add(p.toShortString() + " is " + there + ", not " + state);
                });
                return out;
            });
            int changes = on(() -> com.killclaude.rooms.level.show.PlaceShow.after(dial, at, placedAt(run, hub, at), at + 1).size());
            log("  {}: wool {} placed by click, {} blocks should have changed, {} did not", layer.id(), want, changes, wrong.size());
            check(wrong.isEmpty(), layer.id() + " wool " + want + ": " + wrong.stream().limit(8).toList());
        }
        waitTicks(100);
        List<String> wings = on(() -> List.of(placedAt(run, hub, 0), placedAt(run, hub, 1), placedAt(run, hub, 2)));
        // Clean pictures: from the eyes of nobody, with nothing drawn over them.
        act(() -> {
            me().getInventory().clearContent();
            net.minecraft.client.Minecraft.getInstance().execute(() -> bare(true));
        });
        act(() -> run.teleport(me(), new Vec3(centre.x, floor, centre.z + 13), 180));
        PlaygroundSelfTest.aimAt = () -> centre.add(0, -1.5, 0);
        shot("monument_" + layer.id() + "_all");
        boolean hall = layer.id().equals("sandbox");
        act(() -> run.teleport(me(), new Vec3(centre.x - (hall ? 8.5 : 12), floor, centre.z + (hall ? 10.5 : 16)), 180));
        PlaygroundSelfTest.aimAt = () -> centre.add(0, -1.5, -1);
        shot("monument_" + layer.id() + "_all_side");
        PlaygroundSelfTest.aimAt = null;
        act(() -> {
            net.minecraft.client.Minecraft.getInstance().execute(() -> bare(false));
        });
        check(hub.site.examBell != null, layer.id() + " has no bell");
        ring(hub);
        until("the last fight of " + layer.id(), hub.site.examDelay + 600, () -> hub.fighting(Run.EXAM));
        waitTicks(200);
        // What is still standing of what stood on the floor, as it was built or as the wools left it.
        List<String> left = on(() -> {
            List<String> out = new ArrayList<>();
            java.util.Map<BlockPos, BlockState> painted = new java.util.HashMap<>();
            for (int k = 0; k < 3; k++) painted.putAll(com.killclaude.rooms.level.show.PlaceShow.after(dial, k, wings.get(k), k + 1));
            BlockPos middle = BlockPos.containing(dial.centre().x, dial.centre().y - 4, dial.centre().z);
            for (BlockPos p : BlockPos.betweenClosed(middle.offset(-com.killclaude.rooms.style.Monument.RADIUS, 0, -com.killclaude.rooms.style.Monument.RADIUS),
                    middle.offset(com.killclaude.rooms.style.Monument.RADIUS - 1, com.killclaude.rooms.style.Monument.HEIGHT, com.killclaude.rooms.style.Monument.RADIUS - 1))) {
                BlockState there = hub.level.getBlockState(BlockPos.containing(hub.site.world(Vec3.atCenterOf(p))));
                if (there.isAir()) continue;
                BlockState built = hub.site.authored(p), wool = painted.get(p);
                if (!built.isAir() && there.getBlock().equals(built.getBlock()) || wool != null && there.getBlock().equals(wool.getBlock())) out.add(p.toShortString() + " " + there.getBlock().getDescriptionId());
            }
            return out;
        });
        log("  {}: the last fight began, {} blocks of the monument left", layer.id(), left.size());
        check(left.isEmpty(), layer.id() + ": still standing in the last fight: " + left.stream().limit(10).toList());
        act(() -> run.teleport(me(), hub.site.world(new Vec3(0.5, hub.site.examFloor.centre().y, 16)), 180));
        PlaygroundSelfTest.aimAt = () -> centre.add(0, -3, 0);
        waitTicks(40);
        picture("monument_" + layer.id() + "_fight");
    }

    /** The wing whose wool is in this socket. */
    private static String placedAt(Run run, LiveSite hub, int slot) {
        BlockState there = hub.level.getBlockState(BlockPos.containing(hub.site.world(Vec3.atCenterOf(hub.site.dial.sockets().get(slot).cells().get(0)))));
        return run.dealt().values().stream().filter(w -> there.is(Wings.get(w).wool())).findFirst().orElseThrow(() -> new IllegalStateException("socket " + slot + " holds " + there));
    }

    private static boolean bare, hiding;
    private static net.minecraft.client.CameraType seen;

    /** The client's picture without anything drawn over it and from the player's own eyes, and back. */
    private static void bare(boolean on) {
        var options = net.minecraft.client.Minecraft.getInstance().options;
        if (!hiding) {
            hiding = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiEvent.Pre event) -> event.setCanceled(bare));
        }
        if (on) seen = options.getCameraType();
        bare = on;
        options.setCameraType(on || seen == null ? net.minecraft.client.CameraType.FIRST_PERSON : seen);
    }

    /** Pictures at these ticks from now. */
    private static void moments(String name, int... at) {
        int start = ticks;
        for (int moment : at) {
            while (ticks - start < moment) nap();
            picture(name + "_" + moment);
        }
    }

    private static Site.Shrine shrine(Run run, Site.ShrineKind kind) {
        return run.hub().site.shrines.stream().filter(s -> s.kind() == kind).findFirst().orElseThrow();
    }

    /** The shrine by the start, and a chest from what it pays. */
    private static void combatShrine(Run run, boolean photos) {
        Site.Shrine shrine = shrine(run, Site.ShrineKind.COMBAT);
        LiveSite hub = run.hub();
        if (photos) {
            photo(run, shrine.pos(), shrine.facing(), "combat_shrine");
            Site.Shrine mountain = shrine(run, Site.ShrineKind.MOUNTAIN);
            photo(run, mountain.pos(), mountain.facing(), "mountain_shrine");
        }
        act(() -> {
            stand(hub, shrine.pos().offset(0, 0, 2));
            click(hub, shrine.pos());
            check(hub.fighting(), "the combat shrine started no fight");
        });
        slay("the combat shrine", run, hub, () -> !hub.fighting());
        int paid = on(() -> com.killclaude.items.Tokens.balance(me()));
        check(paid >= com.killclaude.director.Economy.COMBAT_PAY, "the combat shrine paid " + paid);
        log("  the combat shrine paid {}, coins on the ground not counted", paid);
        act(() -> {
            click(hub, shrine.pos());
            check(!hub.fighting(), "the combat shrine worked twice");
        });
        hub.loot().dealt().entrySet().stream().filter(e -> e.getValue() == com.killclaude.rooms.chest.ChestKind.SMALL).findFirst()
                .ifPresent(e -> check(buy(run, e.getKey(), price(run, e.getValue())), "the first chest did not open"));
    }

    /** The extras of a main area: both ways on every ride, the lunch, a day of fishing, and every smile looked at from where it is meant to be seen. */
    private static void sights(Run run) {
        LiveSite hub = run.hub();
        if (hub.site.smiles.isEmpty()) return;
        int had = on(() -> com.killclaude.items.Tokens.balance(me()));
        for (Site.Smile smile : hub.site.smiles) {
            int before = on(() -> com.killclaude.items.Tokens.balance(me()));
            act(() -> {
                Vec3 to = smile.at().subtract(smile.from());
                me().setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
                run.teleport(me(), hub.site.world(smile.from().subtract(0, me().getEyeHeight() - 0.05, 0)), (float) Math.toDegrees(Math.atan2(-to.x, to.z)));
            });
            waitTicks(30);
            shot("smile_" + smile.id());
            check(on(() -> com.killclaude.items.Tokens.balance(me())) > before, "the smile " + smile.id() + " did not count");
        }
        log("  {} smiles paid {}", hub.site.smiles.size(), on(() -> com.killclaude.items.Tokens.balance(me())) - had);
        for (Site.Interact spot : hub.site.interacts) {
            boolean lunch = spot.id().equals("lunch");
            if (!lunch && !spot.id().equals("fishing")) continue;
            int coins = on(() -> com.killclaude.items.Tokens.balance(me()));
            act(() -> {
                stand(hub, spot.pos().above());
                if (lunch) me().setHealth(me().getMaxHealth() - 10);
            });
            for (int i = 0; i < (lunch ? 1 : 7); i++) {
                act(() -> click(hub, spot.pos()));
                if (lunch) check(on(() -> me().getHealth() >= me().getMaxHealth() - 3), "lunch did not heal");
                else waitTicks(45);
            }
            if (!lunch) check(on(() -> com.killclaude.items.Tokens.balance(me())) == coins + com.killclaude.rooms.content.onboarding.Traces.CATCH_PAY, "seven catches paid the wrong sum");
        }
        for (Site.Zip zip : hub.site.zips) {
            act(() -> {
                stand(hub, zip.handle().above());
                click(hub, zip.handle());
            });
            waitTicks(5);
            check(on(() -> me().isPassenger()), "no ride from " + zip.handle().toShortString());
            until("the end of the ride from " + zip.handle().toShortString(), 1200, () -> !me().isPassenger());
            waitTicks(20);
            Vec3 at = on(() -> me().position().subtract(hub.site.world(Vec3.ZERO)));
            check(at.distanceTo(zip.to()) < 6, "the ride to " + zip.to() + " ends at " + at);
            log("  rode from {} to {}", zip.handle().toShortString(), at);
        }
        for (com.killclaude.rooms.lift.Lift lift : hub.site.lifts) {
            var path = new com.killclaude.rooms.lift.LiftPath(lift);
            for (boolean high : new boolean[] {false, true}) {
                String name = lift.id() + (high ? " from above" : " from below");
                act(() -> run.teleport(me(), hub.site.world(path.boarding(high)), high ? 0 : 180));
                until("a chair of lift " + name, 400, () -> me().isPassenger());
                int from = on(() -> server.getTickCount());
                waitTicks(50);
                if (!high) picture("lift_" + lift.id());
                until("the end of lift " + name, 1200, () -> !me().isPassenger());
                int took = on(() -> server.getTickCount()) - from;
                waitTicks(20);
                Vec3 at = on(() -> me().position().subtract(hub.site.world(Vec3.ZERO)));
                check(at.distanceTo(path.landing(!high)) < 2 && !on(() -> me().isPassenger()), "lift " + name + " puts you down at " + at + ", not " + path.landing(!high));
                log("  lift {}: {} ticks, off at {}", name, took, at);
            }
            // Hopping off half way.
            act(() -> run.teleport(me(), hub.site.world(path.boarding(false)), 180));
            until("another chair of lift " + lift.id(), 400, () -> me().isPassenger());
            waitTicks(70);
            // The real client keeps saying that the keys are up, so say it more than once.
            for (int i = 0; i < 20 && on(() -> me().isPassenger()); i++) {
                act(() -> me().setPlayerInput(0, 0, false, true));
                waitTicks(1);
            }
            act(() -> me().setShiftKeyDown(false));
            check(!on(() -> me().isPassenger()), "sneaking does not get you off lift " + lift.id());
            waitTicks(60);
            act(() -> run.teleport(me(), hub.site.world(path.boarding(false)), 180));
            until("a third chair of lift " + lift.id(), 400, () -> me().isPassenger());
            waitTicks(70);
            for (int i = 0; i < 20 && on(() -> me().isPassenger()); i++) {
                act(() -> me().setPlayerInput(0, 0, true, false));
                waitTicks(1);
            }
            check(!on(() -> me().isPassenger()), "a jump does not get you off lift " + lift.id());
            waitTicks(60);
        }
        act(() -> me().setHealth(me().getMaxHealth()));
    }

    /** What someone sees who walks up to it from the front. */
    /** From the air, because on foot there is always something in the way of one of them. */
    private static void far(Run run, BlockPos local, net.minecraft.core.Direction facing, String name) {
        act(() -> {
            me().setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            me().setXRot(20);
            run.teleport(me(), run.hub().site.world(Vec3.atBottomCenterOf(local.relative(facing, 24).above(9))), facing.getOpposite().toYRot());
        });
        shot(name);
        act(() -> me().setGameMode(net.minecraft.world.level.GameType.ADVENTURE));
    }

    private static void photo(Run run, BlockPos local, net.minecraft.core.Direction facing, String name) {
        act(() -> {
            me().setXRot(22);
            Vec3 at = Vec3.atBottomCenterOf(local.relative(facing, 3));
            run.teleport(me(), run.hub().site.world(at), facing.getOpposite().toYRot());
        });
        shot(name);
    }

    /** @return false if it was opened before */
    private static int price(Run run, com.killclaude.rooms.chest.ChestKind kind) {
        return com.killclaude.director.Economy.chestPrice(kind, run.layer());
    }

    private static boolean buy(Run run, Site.ChestSpot chest, int price) {
        act(() -> stand(run.hub(), chest.pos().above()));
        waitTicks(6);
        boolean opened = on(() -> buy(run, chest, price, me()));
        if (!GUEST || !opened) return opened;
        act(() -> check(buy(run, chest, price, friend()), "the friend got nothing from chest " + chest.id()));
        return true;
    }

    private static boolean used(Run run, BlockPos at) {
        return run.hub().level.getBlockState(at).getValue(com.killclaude.rooms.block.LootBlock.USED);
    }

    private static boolean buy(Run run, Site.ChestSpot chest, int price, ServerPlayer who) {
        BlockPos at = run.hub().site.world(chest.pos());
        int had = com.killclaude.items.Tokens.balance(who);
        run.hub().use(who, at);
        int paid = had - com.killclaude.items.Tokens.balance(who);
        check(paid == price || paid == 0, "chest " + chest.id() + " took " + paid);
        var chests = run.hub().loot().chests();
        var spot = chests.spot(chest.id());
        var in = chests.left(spot, who.getUUID());
        check(paid == 0 || in.size() >= 2, "chest " + chest.id() + " gave " + in);
        // One for one press, then the rest. A full pack leaves some of it.
        if (paid > 0 && in.stream().noneMatch(stack -> noRoom(who, List.of(stack)))) {
            chests.take(who, spot, 0);
            check(chests.left(spot, who.getUUID()).size() == in.size() - 1, "one thing from chest " + chest.id() + " left " + chests.left(spot, who.getUUID()) + " of " + in);
        }
        // Of the big one's three things they take the first, and the others go.
        chests.take(who, spot, spot.kind().chooseOne() ? 0 : com.killclaude.rooms.chest.ChestUsePayload.ALL);
        com.killclaude.items.swap.Swaps.leave(who);
        check(noRoom(who, chests.left(spot, who.getUUID())), "chest " + chest.id() + " keeps " + chests.left(spot, who.getUUID()));
        run.hub().use(who, at);
        check(com.killclaude.items.Tokens.balance(who) == had - paid, "chest " + chest.id() + " was paid for twice");
        return paid > 0;
    }

    /** With no room for what they want to buy, the last thing that can go for it goes. */
    private static void swap(ServerPlayer who) {
        int offer = com.killclaude.items.swap.Swaps.current(who);
        for (int i = who.getInventory().getContainerSize() - 1; i >= 0 && offer != 0; i--) {
            ItemStack old = who.getInventory().getItem(i);
            // Not the luck it was given to take along: the crossing is checked with it.
            if (carriesLuck(old)) continue;
            String went = old.getHoverName().getString();
            if (!old.isEmpty() && com.killclaude.items.swap.Swaps.choose(who, offer, i, old.getItem())) {
                log("  {} let {} go to make room", who.getGameProfile().getName(), went);
                return;
            }
        }
        check(offer == 0, "nothing could go for what is for sale");
    }

    private static boolean carriesLuck(ItemStack stack) {
        return stack.is(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.CHERRY_PICK)) || stack.is(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.LUCKY_SEED));
    }

    /** Whether none of these fits into their pack any more. */
    private static boolean noRoom(ServerPlayer who, List<ItemStack> things) {
        return things.stream().noneMatch(stack -> PackRules.hasRoom(who.getInventory(), stack));
    }

    /** Two blocks from something for sale, on a side with nothing in between: a counter has a wall behind it and a post at its end. */
    private static BlockPos inFront(LiveSite hub, BlockPos goods) {
        for (net.minecraft.core.Direction side : List.of(net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH)) {
            BlockPos next = goods.below().relative(side);
            if (roomFor(hub, next) && roomFor(hub, next.relative(side))) return next.relative(side);
        }
        throw new Failed("no room to stand in front of what is for sale at " + goods);
    }

    private static boolean roomFor(LiveSite hub, BlockPos feet) {
        BlockPos at = hub.site.world(feet);
        return hub.level.getBlockState(at).getCollisionShape(hub.level, at).isEmpty() && hub.level.getBlockState(at.above()).getCollisionShape(hub.level, at.above()).isEmpty();
    }

    /** Buys one of each, and tries to buy it again. */
    private static void shop(Run run) {
        if (run.hub().site.goods.isEmpty()) return;
        check(run.hub().loot().offers().size() == run.hub().site.goods.size(), "the shop has empty stands");
        shopPhoto(run, "shop");
        // The chests may have filled the pack, and what finds no room lies on the ground. Slots 27 on may be closed or only for ammo.
        act(() -> party().forEach(p -> {
            // Not their luck: the crossing is checked with it, and the game never takes a passive away by itself.
            for (int i = 18; i < 36; i++) if (!carriesLuck(p.getInventory().getItem(i))) p.getInventory().setItem(i, ItemStack.EMPTY);
        }));
        int gifts = (int) run.hub().loot().offers().values().stream().filter(o -> o.goods().meal() == null && o.goods().shelf() == null).count();
        int[] bought = {0};
        run.hub().loot().offers().forEach((pos, offer) -> {
            boolean gift = offer.goods().meal() == null && offer.goods().shelf() == null;
            // Of the locals' three things everyone gets one, and the first one it is. Of the seed's, all but the last (Economy.shopMost).
            boolean refused = gift ? bought[0]++ >= com.killclaude.director.Economy.shopMost(gifts)
                    : offer.goods().shelf() != null && offer.goods().shelf() != run.hub().site.goods.stream().filter(g -> g.shelf() != null).findFirst().orElseThrow().shelf();
            boolean patch = offer.goods().meal() == com.killclaude.director.Meal.PATCH;
            act(() -> stand(run.hub(), inFront(run.hub(), pos)));
            waitTicks(20);
            act(() -> party().forEach(p -> {
                BlockPos at = run.hub().site.world(pos);
                if (offer.goods().meal() == null && !refused) check(!used(run, at), offer.stack() + " shows sold out before everyone had one");
                // Nobody is sold a Patch they can't use.
                if (patch) com.killclaude.items.Hotfix.drain(p);
                int had = com.killclaude.items.Tokens.balance(p);
                run.hub().use(p, at);
                swap(p);
                run.hub().use(p, at);
                // The shop's own stands hold something else for each player.
                var theirs = run.hub().loot().mine(p, offer);
                check(com.killclaude.items.Tokens.balance(p) == had - (refused ? 0 : theirs.price()), "the shop took " + (had - com.killclaude.items.Tokens.balance(p)) + " for " + theirs.stack());
            }));
            waitTicks(60);
            if (refused) return;
            for (ServerPlayer p : on(RunSelfTest::party)) {
                // With a full pack it lies at their feet. A second client on the same machine can be slow to come and get it.
                ItemStack theirs = on(() -> run.hub().loot().mine(p, offer).stack());
                BooleanSupplier got = () -> patch ? com.killclaude.items.Hotfix.charges(p) == 1 : noRoom(p, List.of(theirs)) || p.getInventory().contains(i -> i.is(theirs.getItem()));
                for (int i = 0; i < 20 && !on(got::getAsBoolean); i++) waitTicks(20);
                check(on(got::getAsBoolean), offer.stack() + " did not reach " + p.getGameProfile().getName() + " at " + on(() -> p.position().subtract(Vec3.atLowerCornerOf(run.hub().site.world(pos)))) + " from it, and lies at "
                        + on(() -> run.hub().level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(12)).stream().map(i -> i.getItem() + " " + i.position().subtract(Vec3.atLowerCornerOf(run.hub().site.world(pos)))).toList()));
            }
            if (offer.goods().meal() != null) {
                act(() -> {
                    int had = com.killclaude.items.Tokens.balance(me());
                    click(run.hub(), pos);
                    check(com.killclaude.items.Tokens.balance(me()) == had - offer.price(), "no second helping of " + offer.stack());
                });
            }
            log("  bought {} for {}", offer.stack().getHoverName().getString(), offer.price());
        });
        // The last second helping is still in the air, and a Patch goes into the Hotfix a tick after it is picked up.
        waitTicks(60);
        shopPhoto(run, "shop_sold");
        run.hub().site.goods.stream().filter(g -> g.meal() == com.killclaude.director.Meal.STEAK).findFirst().ifPresent(g -> {
            act(() -> {
                me().setXRot(4);
                run.teleport(me(), run.hub().site.world(Vec3.atBottomCenterOf(g.pos().offset(0, -1, 5))), 180);
            });
            shot("canteen");
        });
    }

    private static void shopPhoto(Run run, String name) {
        run.sites().stream().filter(LiveSite::fighting).forEach(s -> log("  still fighting in {} while shopping: {}", s.site.id, s.describeFights()));
        act(() -> {
            me().setXRot(4);
            run.teleport(me(), run.hub().site.world(Vec3.atBottomCenterOf(run.hub().site.goods.get(1).pos().offset(-6, -1, 0))), -90);
        });
        shot(name);
    }

    private static void laps() {
        long seed = SEED;
        while (!Layers.ofMap("terraces").deal(Levels.get("terraces").join().slots, seed).containsValue("moving_parts")) seed++;
        long chosen = seed;
        on(() -> RunManager.start(server, List.of(me()), "terraces", chosen, StartingSet.BLADE));
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.sites().stream().filter(s -> s.site.id.equals("moving_parts")).findFirst().orElseThrow();
        enter(run, run.dealt().entrySet().stream().filter(e -> e.getValue().equals("moving_parts")).findFirst().orElseThrow().getKey(), site);
        for (int i = 0; i < LAPS; i++) {
            platforms(site);
            log("  lap {}", i + 1);
        }
        act(RunManager::quit);
        waitTicks(20);
    }

    private static Vec3 examSpot(Site site) {
        return site.examSpawns.stream().filter(s -> s.mode() == Site.Mode.GROUND).findFirst().orElseThrow().pos();
    }

    private static boolean doorTried, ghostInside;

    /** The host alone at a door: it counts, stepping away stops it, and staying brings the friend along. */
    private static void countdown(Run run, Vec3 door, java.util.function.BooleanSupplier outside) {
        doorTried = true;
        Vec3 start = on(() -> run.entryOf(run.hub()));
        follow = false;
        act(() -> {
            // Looking somewhere else, or they count as idle and nobody waits.
            run.teleport(friend(), start, 37);
            run.teleport(me(), door, 0);
        });
        waitTicks(150);
        check(on(outside::getAsBoolean), "the door did not wait for the friend");
        act(() -> run.teleport(me(), start, 0));
        waitTicks(120);
        check(on(outside::getAsBoolean), "stepping away did not stop the countdown");
        act(() -> run.teleport(friend(), door, 0));
        waitTicks(120);
        check(on(outside::getAsBoolean), "the friend went without the host");
        act(() -> {
            run.teleport(friend(), start, 52);
            run.teleport(me(), door, 0);
        });
        until("the door to take the friend along", 300, () -> !outside.getAsBoolean());
        check(on(() -> friend().position().distanceTo(me().position())) < 3, "the friend was left behind");
        follow = true;
        log("  the host's countdown waits, stops and takes everyone along");
    }

    /** Asks Claude for a hint where the branch has some, and hears the one for its first step (docs/ROOMS_AND_PUZZLES.md §4b). */
    static void hint(Run run, String wing) {
        com.killclaude.rooms.level.Hints hints = run.hub().site.hints.get(wing);
        Director director = Directors.last();
        if (hints == null || director == null || on(() -> !director.meant(me(), "hint"))) return;
        com.killclaude.rooms.level.Hints.Now now = on(() -> com.killclaude.rooms.level.Hints.at(run.hub(), me()));
        check(now != null, wing + ": no hint for somebody who stands in it");
        if (now == null) return;
        String nudge = now.line(1);
        act(() -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.ServerChatEvent(me(), "hint", net.minecraft.network.chat.Component.literal("hint"))));
        int waited = 0;
        while (waited++ < 100 && on(() -> director.lastPage().stream().noneMatch(line -> line.contains(nudge)))) waitTicks(2);
        if (on(() -> director.lastPage().stream().anyMatch(line -> line.contains(nudge)))) log("  " + wing + ": asked for a hint and heard \"" + nudge + "\"");
        else problem(wing + ": asked for a hint at " + now.step() + " and didn't hear it: " + on(director::lastPage));
    }

    /** Through the door of a branch that stands on the map, out again and back in. */
    private static void enterBuilding(Run run, String wing) {
        LiveSite hub = run.hub();
        Site.Building building = hub.site.buildings.get(wing);
        Vec3 door = hub.site.world(building.door().getBottomCenter().with(net.minecraft.core.Direction.Axis.Y, hub.site.arrivals.get("in_" + wing).pos().y));
        check(on(() -> !hub.level.getBlockState(hub.site.world(hub.site.doors.get("gate_" + wing).cells().get(0))).isAir()), wing + ": its door is open before anyone went in");
        if (GUEST && !doorTried) countdown(run, door, () -> run.building() == null);
        else act(() -> run.teleport(me(), door, 0));
        until("the way into " + wing, 200, () -> wing.equals(run.building()));
        hint(run, wing);
        // The first fight may already wait right behind the door, so out and in again is a race, and the other tests have it.
        if (SAVE) return;
        act(() -> run.teleport(me(), hub.site.world(hub.site.arrivals.get("gate_" + wing).pos()), 0));
        until("the way out of " + wing, 300, () -> run.building() == null || hub.fightingIn(building.inside()));
        if (on(() -> run.building() != null)) {
            // The fight won the race, and nobody leaves during one. Through the door they are back in it.
            log("  the fight in {} began before the way out", wing);
            act(() -> run.teleport(me(), door, 0));
            waitTicks(20);
            return;
        }
        waitTicks(20);
        act(() -> run.teleport(me(), door, 0));
        until("the way back into " + wing, 200, () -> wing.equals(run.building()));
        waitTicks(20);
    }

    private static void enter(Run run, String slot, LiveSite wing) {
        LiveSite hub = run.hub();
        Site.Portal gate = hub.site.portals.stream().filter(p -> p.to().equals("wing:" + slot)).findFirst().orElseThrow();
        Vec3 door = hub.site.world(gate.volume().getBottomCenter());
        if (GUEST && !doorTried) countdown(run, door, () -> run.siteOf(me()) == hub);
        act(() -> run.teleport(me(), door, 0));
        until("the lift to " + wing.site.id, 200, () -> run.siteOf(me()) == wing);
        waitTicks(40);
    }

    /** Gives and takes what {@code -Pmoves} says. Again before every branch and the finale: a chest may have held one. */
    private static void moves(Run run) {
        if (MOVES.equals("found")) return;
        act(() -> {
            for (ServerPlayer player : party()) for (Move move : Move.values()) {
                Item item = ItemModule.item(Passive.of(move));
                if (!MOVES.equals("all")) player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), -1, player.inventoryMenu.getCraftSlots());
                else if (player.getInventory().countItem(item) == 0) player.getInventory().add(new ItemStack(item));
            }
        });
        waitTicks(5);
        for (Move move : Move.values()) check(on(() -> MoveServer.has(me(), move)) == MOVES.equals("all"), "with moves " + MOVES + ", " + move + " is " + on(() -> MoveServer.has(me(), move)));
        if (MOVES.equals("lend")) lending(run, true);
    }

    /** No level lends one yet, so the robot has every branch lend a move of its own. */
    private static void lending(Run run, boolean on) {
        act(() -> run.dealt().values().forEach(wing -> {
            Site site = run.sites().stream().map(s -> s.site).filter(s -> s.id.equals(wing)).findFirst().orElse(run.hub().site);
            site.lends.remove(wing);
            if (on) site.lend(wing, lent(wing));
        }));
    }

    private static Move lent(String wing) {
        return Move.values()[Math.floorMod(wing.hashCode(), Move.values().length)];
    }

    /** A lent move is there inside, and gone outside. */
    private static void lentNow(String wing, boolean inside) {
        if (!MOVES.equals("lend")) return;
        waitTicks(3);
        for (ServerPlayer player : party()) for (Move move : Move.values()) {
            boolean has = on(() -> MoveServer.has(player, move)), should = inside && move == lent(wing);
            check(has == should, (inside ? "in " : "out of ") + wing + " " + player.getScoreboardName() + (has ? " has " : " lacks ") + move);
        }
        if (inside) log("  {} lends {}", wing, lent(wing));
    }

    private static void wing(Run run, String slot) {
        moves(run);
        String wing = run.dealt().get(slot);
        LiveSite hub = run.hub();
        boolean building = Wings.get(wing).building();
        if (building && !hub.site.buildings.containsKey(wing)) {
            game(run, hub, wing);
            return;
        }
        LiveSite site = building ? hub : run.sites().stream().filter(s -> s.site.id.equals(wing)).findFirst().orElseThrow();
        if (!building) {
            enter(run, slot, site);
            ghostInside(run);
            // Visiting its platforms may start the boss already.
            platforms(site);
        } else {
            // Those of the main area first: out there the party isn't in the branch any more.
            platforms(site);
            enterBuilding(run, wing);
            ghostInside(run);
        }
        lentNow(wing, true);
        if (wing.equals("load_test")) crate(site);
        if (wing.equals("slippery_slope") || wing.equals("gradient_descent")) CourseRobot.play(run, site, false);
        if (wing.equals("snow_globe")) GlobeRobot.puzzles(run, site, false);
        if (wing.equals("ice_hotel")) HotelRobot.puzzles(run, site, false);
        if (wing.equals("clock_tower")) ClockRobot.puzzles(run, site, false);
        if (wing.equals("pyramid")) PyramidRobot.puzzles(run, site, false);
        if (wing.equals("playhouse")) PlayRobot.puzzles(run, site, false);
        // A branch with a tool: from its stand first, as a player has to. Only from then on is it lent, and lent again to whoever comes back in.
        Site.Loan loan = building ? null : site.site.tools.get(wing);
        if (loan != null) {
            BlockPos stand = site.site.interacts.stream().filter(i -> i.id().equals(loan.fact())).findFirst().orElseThrow().pos();
            Site.Door out = site.site.doors.get("hook_out");
            check(on(() -> me().getInventory().countItem(loan.tool().item())) == 0, wing + ": " + loan.tool() + " is held before anyone took it from its stand");
            if (out != null) check(on(() -> !site.level.getBlockState(site.site.world(out.cells().get(0))).isAir()), wing + ": the door is open before anyone took the " + loan.tool());
            act(() -> {
                stand(site, stand.offset(0, -1, -2));
                click(site, stand);
            });
            if (out != null) check(on(() -> site.level.getBlockState(site.site.world(out.cells().get(0))).isAir()), wing + ": taking the " + loan.tool() + " opens no door");
            until(wing + ": the " + loan.tool() + " from its stand", 20, () -> me().getInventory().countItem(loan.tool().item()) == 1);
        }
        for (Site.Sensor sensor : site.site.sensors) {
            act(() -> {
                if (!site.facts().has("plate", sensor.id())) sensor.on().accept(site);
            });
        }
        if (wing.equals("greenhouse")) garden(run, site);
        fights(run, site, f -> !(wing.equals("load_test") && f.id().equals(LEFT_OPEN)) && (!building || site.site.buildings.get(wing).inside().stream().anyMatch(box -> box.contains(f.trigger().getCenter()) || f.spawns().stream().anyMatch(spawn -> box.contains(spawn.pos())))));
        if (wing.equals("load_test")) shut(run, site);
        if (wing.equals("line_of_sight")) hooks(run, site);
        if (!building) chests(run, site);
        BlockPos wool = site.site.wools.get(wing);
        act(() -> {
            check(!site.level.getBlockState(site.site.world(wool)).isAir(), wing + ": no wool to take");
            stand(site, wool);
            click(site, wool);
        });
        check(on(() -> site.level.getBlockState(site.site.world(wool)).isAir()), wing + ": the wool is still there");
        if (!building) {
            Site.Portal back = site.site.portals.stream().filter(p -> p.id().equals("end_back")).findFirst().orElseThrow();
            waitTicks(10);
            act(() -> run.teleport(me(), site.site.world(back.volume().getBottomCenter()), 0));
            until("the lift back from " + wing, 300, () -> run.siteOf(me()) == hub);
        }
        toolsStay(run, "after " + wing);
        if (!building && !site.site.tools.isEmpty()) inAgain(run, slot, site);
        check(on(run::building) == null, "still in " + wing + " with its wool taken");
        lentNow(wing, false);
        log("  {} done", wing);
    }

    /** How many branches of the run were a game with no fight in it, which the director then sees no fight of. */
    private static int games;

    /** A wool won on the land itself, at a game that has no door: The Frontier's Derby and Few-Shot. The robot starts the game and is told it won. */
    private static void game(Run run, LiveSite hub, String wing) {
        games++;
        BlockPos wool = hub.site.wools.get(wing), cage = hub.site.doors.get("cage_" + wing).cells().get(0);
        check(on(() -> !hub.level.getBlockState(hub.site.world(cage)).isAir()), wing + ": its wool is free before the game is won");
        Site.Interact start = hub.site.interacts.stream().filter(i -> i.id().equals(wing + "_start")).findFirst().orElseThrow();
        act(() -> {
            stand(hub, start.pos().offset(0, -1, 2));
            start.action().accept(hub, me());
        });
        waitTicks(60);
        check(on(() -> com.killclaude.rooms.content.frontier.FrontierRun.playing(wing)), wing + ": its button started nothing");
        picture(wing);
        act(() -> com.killclaude.rooms.content.frontier.FrontierRun.winForTest(hub.level, wing));
        waitTicks(10);
        check(on(() -> hub.level.getBlockState(hub.site.world(cage)).isAir()), wing + ": won, and its wool is still shut in");
        act(() -> {
            me().stopRiding();
            check(!hub.level.getBlockState(hub.site.world(wool)).isAir(), wing + ": no wool to take");
            stand(hub, wool);
            click(hub, wool);
        });
        check(on(() -> hub.level.getBlockState(hub.site.world(wool)).isAir()), wing + ": the wool is still there");
        log("  {} done", wing);
    }

    /** The Load Test's fight that locks nothing, which the robot leaves for later as players do. */
    private static final String LEFT_OPEN = "exam";

    /** With a fight left open the way out is shut, the enemies are marked, and the bar stays. Taking the wool ends all that. */
    private static void shut(Run run, LiveSite site) {
        Site.Fight fight = site.site.fights.stream().filter(f -> f.id().equals(LEFT_OPEN)).findFirst().orElseThrow();
        act(() -> {
            // Passing through may have started it, and the robot strikes everything in the branch.
            site.facts().set("fight", LEFT_OPEN, 0);
            run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(spotIn(site.site, fight))), 0);
        });
        until(LEFT_OPEN + " to start", 600, () -> site.fighting(LEFT_OPEN));
        Site.Portal back = site.site.portals.stream().filter(p -> p.id().equals("end_back")).findFirst().orElseThrow();
        act(() -> run.teleport(me(), site.site.world(back.volume().getBottomCenter()), 0));
        waitTicks(60);
        act(() -> {
            check(site.fighting(), "the fight left open is over by itself");
            check(run.siteOf(me()) == site, "out of the branch with a fight still open");
            check(!site.leftBehind(me()).isEmpty(), "the way out is shut and no enemy is marked");
            check(run.goals(me()).stream().allMatch(goal -> goal.kind() == Locator.Kind.GUARDIAN), "something else is marked than the enemies left");
        });
        picture("shut");
    }

    /** Everyone holds the tool of the branch they are in, once, and none of another. */
    static void toolsStay(Run run, String when) {
        waitTicks(25);
        for (com.killclaude.items.tool.Tool tool : com.killclaude.items.tool.Tool.values()) {
            for (ServerPlayer player : on(run::party)) {
                int has = on(() -> player.getInventory().countItem(tool.item()));
                int should = on(() -> {
                    LiveSite site = run.siteOf(player);
                    Site.Loan loan = site == null ? null : site.site.tools.get(run.placeOf(player));
                    return loan != null && loan.tool() == tool && site.facts().has("progress", loan.fact()) ? 1 : 0;
                });
                check(has == should, player.getScoreboardName() + " has " + has + " of " + tool + " in " + on(() -> run.placeOf(player)) + " " + when + ", not " + should
                        + (has < should ? "; hotbar " + on(() -> java.util.stream.IntStream.range(0, 9).mapToObj(i -> player.getInventory().getItem(i).getItem().toString()).toList()) : ""));
            }
        }
    }

    /** Back into a branch whose tool was handed back at the door: it is there again, and gone again outside. */
    static void inAgain(Run run, String slot, LiveSite site) {
        com.killclaude.items.tool.Tool tool = site.site.tools.get(site.site.id).tool();
        act(() -> run.travel(run.hub(), "wing:" + slot, run.party()));
        toolsStay(run, "back in " + site.site.id);
        check(on(() -> me().getInventory().countItem(tool.item())) == 1, "going back in gave no " + tool);
        act(() -> run.travel(site, "back", run.party()));
        toolsStay(run, "out of " + site.site.id + " a second time");
        log("  {} stayed in {}", tool, site.site.id);
    }

    static void holdHookshot() {
        ItemStack tool = new ItemStack(com.killclaude.items.ItemModule.HOOKSHOT.get());
        int slot = me().getInventory().findSlotMatchingItem(tool);
        check(slot >= 0, "no Hookshot in the inventory");
        if (slot > 0) {
            me().getInventory().setItem(slot, me().getInventory().getItem(0));
            me().getInventory().setItem(0, tool);
        }
        me().getInventory().selected = 0;
        me().connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
    }

    // ---- The Stargazer ---------------------------------------------------------------------------

    static void quick(String name) {
        RoomShots.pendingShot = Path.of(System.getProperty("killclaude.bake.review", "build/room-review"), "boss", name + ".png");
        int start = ticks;
        while (RoomShots.pendingShot != null && ticks - start < 200) nap();
    }

    /**
     * Three rounds with the real client on the real rope. It is put in the right place on the floor by magic, but every
     * hook is aimed, fired and held, and in round 3 it swings up from an anchor by itself.
     */
    private static void stargazer() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, StartingSet.BLADE, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.sites().stream().filter(x -> x.site.id.equals(BOSS)).findFirst().orElseThrow();
        waitTicks(60);
        check(on(() -> run.siteOf(me())) == site, "practice did not start in the branch");
        act(RunSelfTest::holdHookshot);
        quick("0_ledge");
        Vec3 centre = on(() -> site.site.world(new Vec3(0.5, 9, 212.5)));
        act(() -> run.teleport(me(), centre.add(0, 0, -9), 0));
        Supplier<com.killclaude.enemy.boss.StargazerEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.StargazerEntity)
                .map(e -> (com.killclaude.enemy.boss.StargazerEntity) e).findFirst().orElse(null);
        until("the Stargazer", 200, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(30);
        quick("1_enters");
        int began = ticks;
        for (int round = 1; round <= 3; round++) {
            int now = round;
            until("round " + round, 400, () -> boss.round() == now && boss.getEnemyState() == com.killclaude.enemy.EnemyState.MOVE);
            if (round > 1) waitTicks(100); // its floor goes
            quick("r" + round + "_floor");
            // Too long at it: the words come, and who joins it.
            if (round < 3) {
                waitTicks(round == 1 ? 420 : 130);
                quick("r" + round + "_told");
                log("  with it: {}", on(() -> enemies(site.level).stream().filter(e -> e != boss).map(e -> e.getType().toShortString()).sorted().toList()));
                if (round == 2) {
                    PlaygroundSelfTest.aimAt = () -> new Vec3(boss.getX(), centre.y, boss.getZ()).subtract(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(3));
                    waitTicks(8);
                    quick("r2_where");
                    PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                }
            }
            int misses = 0;
            while (!on(boss::isDown)) {
                // It falls with the floor and is swept by the lamp while it waits for its moment, which is not what is tested here.
                act(() -> me().setHealth(me().getMaxHealth()));
                if (misses++ > 6) throw new Failed("round " + round + ": the hook never brought it down; " + on(() -> boss.getEnemyState() + " at " + boss.position().subtract(centre) + ", me " + me().position().subtract(centre)));
                boolean caught = round == 3 ? swing(run, site, boss, centre) : pull(run, boss, centre, round);
                log("  round {} try {}: {}", round, misses, caught ? "caught" : "missed");
            }
            waitTicks(4);
            quick("r" + round + "_down");
            int openings = 1;
            while (on(() -> boss.round() == now && !boss.isFreed() && boss.getEnemyState() != com.killclaude.enemy.EnemyState.BREAKING)) {
                if (!on(boss::isDown)) break;
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
                waitTicks(9);
            }
            log("  round {} won in {} opening, health {}", round, openings, on(boss::getHealth));
        }
        until("the Stargazer to be free", 100, boss::isFreed);
        until("the room to be cleared", 100, () -> site.isCleared("exam"));
        log("  fought in {} s", (ticks - began) / 20);
        waitTicks(10);
        act(() -> run.teleport(me(), centre.add(0, 0, -6), 0));
        waitTicks(25);
        quick("4_freed");
        waitTicks(150);
        act(() -> run.teleport(me(), site.site.world(new Vec3(0.5, 9, 193.5)), 0));
        waitTicks(20);
        quick("5_perch");
        PlaygroundSelfTest.aimAt = null;
        hooks(run, site, h -> h.id().equals("exam"));
        act(RunManager::quit);
        waitTicks(20);
    }

    /** From a ledge onto a deck as it comes by, on real keys: walk, jump, jump again. */
    private static void hop(Run run, LiveSite site, Vec3 foot, double degrees, double height) {
        double a = Math.toRadians(degrees);
        Vec3 edge = foot.add(Math.cos(a) * 13.4, height, Math.sin(a) * 13.4);
        for (int attempt = 1; attempt <= 6; attempt++) {
            act(() -> run.teleport(me(), edge.add(0, 0.05, 0), 0));
            Supplier<Vec3> deck = () -> site.site.bodies.values().stream().filter(b -> b.id().startsWith("shed_ride") && site.bodyId(b.id()) != null)
                    .map(b -> SableBridge.position(site.level, site.bodyId(b.id()))).filter(p -> Math.abs(p.y - edge.y) < 2)
                    .min(java.util.Comparator.comparingDouble(p -> p.distanceTo(edge))).orElse(edge);
            PlaygroundSelfTest.aimAt = () -> deck.get().add(0, 1.5, 0);
            waitTicks(10);
            until("a deck to come by", 600, () -> deck.get().distanceTo(edge) < 8.4);
            PlaygroundSelfTest.holdForward = true;
            waitTicks(3);
            PlaygroundSelfTest.holdJump = true;
            waitTicks(3);
            PlaygroundSelfTest.holdJump = false;
            waitTicks(6);
            PlaygroundSelfTest.holdJump = true;
            waitTicks(3);
            PlaygroundSelfTest.holdJump = false;
            int start = ticks;
            StringBuilder path = new StringBuilder();
            while (ticks - start < 30 && !on(() -> SableBridge.bodyUnder(me()) != null && me().onGround())) {
                Vec3 now = on(() -> me().position().subtract(foot));
                path.append(String.format(" %.1f/%.1f", Math.hypot(now.x, now.z), now.y - height));
                waitTicks(3);
            }
            PlaygroundSelfTest.holdForward = false;
            waitTicks(20);
            boolean there = on(() -> SableBridge.bodyUnder(me()) != null && Math.abs(me().getY() - edge.y) < 1.5);
            log("  jump onto the deck {} up, try {}: {}; out and up on the way:{}", height, attempt, there ? "made it" : "missed", path);
            if (there) return;
        }
        problem("no jump from the ledge " + height + " up reached a deck");
    }

    /** Rides the decks, steps on beside where the steam goes, and hits the coupling once it has been carried behind it. */
    private static void stationmaster() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, SET, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.sites().stream().filter(x -> x.site.id.equals(BOSS)).findFirst().orElseThrow();
        waitTicks(40);
        quick("0_door");
        Vec3 foot = on(() -> site.site.world(new Vec3(-44.5, 59, 192.5)));
        act(() -> run.teleport(me(), foot.add(7, 0.1, 0), 90));
        Supplier<com.killclaude.enemy.boss.StationmasterEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.StationmasterEntity)
                .map(e -> (com.killclaude.enemy.boss.StationmasterEntity) e).findFirst().orElse(null);
        until("the Stationmaster", 200, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(60);
        quick("1_enters");
        hop(run, site, foot, 105, 7);
        hop(run, site, foot, 195, 13);
        // Up here until its helpers come: they must be level with us, not over the floor far below.
        Supplier<com.killclaude.enemy.CursorEntity> helper = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.CursorEntity).map(e -> (com.killclaude.enemy.CursorEntity) e)
                .findFirst().orElse(null);
        until("a Cursor", 700, () -> helper.get() != null);
        var cursor = on(helper);
        PlaygroundSelfTest.aimAt = () -> cursor.getBoundingBox().getCenter();
        Vec3 last = on(cursor::position);
        int blinks = 0, level = 0;
        for (int i = 0; i < 80; i++) {
            waitTicks(3);
            Vec3 now = on(cursor::position);
            if (now.distanceTo(last) > 3) {
                blinks++;
                if (on(() -> Math.abs(cursor.getY() - me().getY())) < 3.5) level++;
                if (blinks == 2) quick("1_cursor");
            }
            last = now;
        }
        log("  the Cursor teleported {} times in 12 s, {} of them level with me", blinks, level);
        check(blinks > 1 && level * 2 > blinks, "the Cursor is no help up here");
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        int began = ticks, round = 0, rides = 0, longest = 0, since = 0, swings = 0, spent = 0;
        boolean aboard = false;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 8000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " at " + boss.position().subtract(foot) + ", me " + me().position().subtract(foot)));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} rides, the longest {} ticks, at {} s", round, rides, longest, (ticks - began) / 20);
                round = on(boss::round);
                rides = 0;
                longest = 0;
            }
            var state = on(boss::getEnemyState);
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT);
            if (state == com.killclaude.enemy.EnemyState.STUNNED) {
                aboard = false;
                holdAttack = false;
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                act(() -> run.teleport(me(), boss.position().add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot()).scale(4.5)).add(0, 0.1, 0), 0));
                waitTicks(9);
                if (shots.add(shot)) quick(shot);
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
            } else if (state == com.killclaude.enemy.EnemyState.TELEGRAPH && !aboard) {
                // Onto the deck that is nearest to its side, as someone who waited for the steam would.
                act(() -> {
                    Vec3 best = null;
                    double most = 0;
                    for (Site.Body body : site.site.bodies.values()) {
                        if (!body.id().startsWith("shed_ride") || site.bodyId(body.id()) == null) continue;
                        Vec3 at = SableBridge.position(site.level, site.bodyId(body.id()));
                        if (Math.abs(at.y - boss.getY()) > 2.5) continue;
                        Vec3 out = at.subtract(foot);
                        double off = net.minecraft.util.Mth.degreesDifferenceAbs(com.killclaude.enemy.KcEnemyEntity.yawOf(out.x, out.z), boss.getYRot());
                        if (best != null && off < most) continue;
                        best = at;
                        most = off;
                    }
                    if (best != null) run.teleport(me(), best.add(0, 0.6, 0), 0);
                });
                aboard = true;
                since = ticks;
                rides++;
                waitTicks(10);
                if (shots.add(shot)) quick(shot);
            } else if (aboard) {
                longest = Math.max(longest, ticks - since);
                if (shots.add(shot)) quick(shot);
                if (on(() -> SableBridge.bodyUnder(me()) == null && Math.abs(me().getY() - boss.getY()) > 3.5)) aboard = false;
                else if (on(() -> boss.wellPlaced(me()))) {
                    // The weapon itself, from wherever the deck carries us. A shot goes at what you see.
                    if (SET != StartingSet.BLADE) PlaygroundSelfTest.aimAt = boss::coupling;
                    if (shots.add("r" + round + "_behind")) quick("r" + round + "_behind");
                    for (int k = 0; k < 2; k++) {
                        if (SET == StartingSet.BLADE) holdAttack = true;
                        else attack();
                        waitTicks(1);
                    }
                    swings++;
                    spent++;
                    if (on(() -> boss.getEnemyState() == com.killclaude.enemy.EnemyState.YANKED)) {
                        log("  uncoupled after {} ticks of attacking, {} from the pole", swings * 2, on(() -> String.format("%.1f", Math.hypot(me().getX() - foot.x, me().getZ() - foot.z))));
                        swings = 0;
                    }
                } else {
                    holdAttack = false;
                    PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                }
                if (SET == StartingSet.BLADE || !holdAttack) waitTicks(2);
            } else {
                waitTicks(3);
                if (shots.add(shot)) quick(shot);
            }
        }
        log("  fought in {} s with the {}, {} ticks of attacking the coupling", (ticks - began) / 20, SET.id(), spent * 2);
        until("the room to be cleared", 100, () -> site.isCleared("shed"));
        waitTicks(30);
        quick("4_freed");
        waitTicks(120);
        quick("5_door");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** Shoves the nearest crates over the floor onto the lit plates, as a player's pushes would, and hits it while it is down. */
    private static void dockhand() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, StartingSet.BLADE, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.sites().stream().filter(x -> x.site.id.equals(BOSS)).findFirst().orElseThrow();
        waitTicks(40);
        quick("0_door");
        Vec3 middle = on(() -> site.site.world(new Vec3(0.5, 9, 210.5)));
        act(() -> run.teleport(me(), middle.add(13, 0, -9), 0));
        Supplier<com.killclaude.enemy.boss.DockhandEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.DockhandEntity)
                .map(e -> (com.killclaude.enemy.boss.DockhandEntity) e).findFirst().orElse(null);
        until("the Dockhand", 200, () -> find.get() != null);
        var boss = on(find);
        // Low enough that what it paints on the floor is in the picture.
        PlaygroundSelfTest.aimAt = () -> new Vec3(boss.getX(), boss.isFreed() ? boss.getY(0.5) : middle.y + 3, boss.getZ());
        waitTicks(60);
        quick("1_enters");
        int began = ticks, round = 0, attacks = 0, taken = 0;
        var last = com.killclaude.enemy.EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 6000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " at " + boss.position().subtract(middle) + ", lit " + boss.litPlates()));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} attacks, at {} s", round, attacks, (ticks - began) / 20);
                round = on(boss::round);
                attacks = 0;
            }
            var state = on(boss::getEnemyState);
            if (state != last && state == com.killclaude.enemy.EnemyState.TELEGRAPH) attacks++;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown);
            if (state == com.killclaude.enemy.EnemyState.ATTACK && shot.endsWith("drop") && !shots.contains(shot)) for (int i = 0; i < 5; i++) {
                quick(shot + i);
                waitTicks(3);
            }
            if (state == com.killclaude.enemy.EnemyState.STUNNED) {
                act(() -> run.teleport(me(), middle.add(3.4, 0, -3.4), 0));
                waitTicks(9);
                if (shots.add(shot)) quick(shot);
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
                continue;
            }
            // It gets to show what it can do first.
            boolean shove = attacks >= new int[] {3, 4, 5}[round - 1];
            if (shove) act(() -> {
                List<Vec3> lit = boss.litPlates();
                if (lit.isEmpty() || boss.isSnatching()) return;
                site.site.bodies.keySet().stream().filter(id -> id.startsWith("p5_")).map(id -> SableBridge.info(site.level, site.bodyId(id))).filter(java.util.Objects::nonNull)
                        .filter(b -> b.position().y - middle.y < 1.2)
                        .min(java.util.Comparator.comparingDouble(b -> b.box().getCenter().distanceTo(lit.getFirst()))).ifPresent(b -> {
                            Vec3 way = lit.getFirst().subtract(b.box().getCenter()).multiply(1, 0, 1);
                            SableBridge.steer(site.level, b.id(), way.normalize().scale(4.5), 1, false, 0.5);
                        });
            });
            if (on(() -> boss.isSnatching()) && attacks > 2 && taken == 0) {
                waitTicks(12);
                if (shots.add(shot)) quick(shot);
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 4).noCrit().hitStop(0)));
                taken++;
            }
            waitTicks(state == com.killclaude.enemy.EnemyState.TELEGRAPH && !shots.contains(shot) ? 9 : 2);
            if (shots.add(shot)) quick(shot);
        }
        log("  fought in {} s", (ticks - began) / 20);
        until("the room to be cleared", 100, () -> site.isCleared("yard"));
        waitTicks(30);
        quick("4_freed");
        waitTicks(120);
        quick("5_door");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** Off the lit stand and onto the pad on real keys, first from too low, and hits it while it is dizzy. */
    private static void highStriker() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, StartingSet.BLADE, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        Supplier<com.killclaude.enemy.boss.HighStrikerEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.HighStrikerEntity)
                .map(e -> (com.killclaude.enemy.boss.HighStrikerEntity) e).findFirst().orElse(null);
        until("the High Striker", 400, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(60);
        quick("1_enters");
        Vec3 middle = on(() -> site.site.world(site.site.bosses.get("drop_top").at()));
        BlockPos wool = site.site.wools.get("drop_tower");
        check(on(() -> !site.level.getBlockState(site.site.world(wool.above())).isAir()), "the wool is not in its cage");
        double[][] stands = {{-9, 6, -9}, {9, 10, -9}, {9, 14, 7}};
        int began = ticks, round = 0, falls = 0, attacks = 0;
        var last = com.killclaude.enemy.EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        // Down on the deck first: what it does to someone who stands there.
        while (ticks - began < 260) {
            var state = on(boss::getEnemyState);
            String shot = "r0_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown);
            waitTicks(state == com.killclaude.enemy.EnemyState.TELEGRAPH && !shots.contains(shot) ? 12 : 3);
            if (shots.add(shot)) quick(shot);
        }
        while (!on(boss::isFreed)) {
            if (ticks - began > 8000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " at " + boss.position().subtract(middle) + ", me " + me().position().subtract(middle)));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} falls and {} attacks, at {} s", round, falls, attacks, (ticks - began) / 20);
                round = on(boss::round);
                falls = 0;
                attacks = 0;
            }
            var state = on(boss::getEnemyState);
            if (state != last && state == com.killclaude.enemy.EnemyState.TELEGRAPH) attacks++;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown);
            if (state == com.killclaude.enemy.EnemyState.STUNNED) {
                act(() -> run.teleport(me(), boss.position().add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot() + 25).scale(5)).add(0, 0.1, 0), 0));
                waitTicks(9);
                if (shots.add(shot)) quick(shot);
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
                continue;
            }
            // From round 2, one jump from the stand below the lit one first.
            double[] to = stands[round > 1 && falls == 0 ? round - 2 : round - 1];
            if (on(() -> me().getY() < middle.y + to[1] - 0.5 && me().onGround()) && state != com.killclaude.enemy.EnemyState.YANKED && state != com.killclaude.enemy.EnemyState.BREAKING) {
                act(() -> run.teleport(me(), middle.add(to[0], to[1] + 0.1, to[2]), 0));
                waitTicks(20);
            } else if ((state == com.killclaude.enemy.EnemyState.OPEN || state == com.killclaude.enemy.EnemyState.TELEGRAPH && !shot.endsWith("gust")) && attacks >= 2) {
                // Walk off the edge towards the pad, looking at it.
                PlaygroundSelfTest.aimAt = () -> boss.pad().add(0, 0.4, 0);
                waitTicks(4);
                if (shots.add(shot + "_pad")) quick(shot + "_pad");
                PlaygroundSelfTest.holdForward = true;
                int start = ticks;
                boolean rang = false;
                double nearest = 99;
                while (ticks - start < 80 && !rang) {
                    Vec3 off = on(() -> me().position().subtract(boss.pad()));
                    nearest = Math.min(nearest, Math.hypot(off.x, off.z));
                    // Let go over the pad, as anyone would.
                    if (Math.hypot(off.x, off.z) < 0.7) PlaygroundSelfTest.holdForward = false;
                    if (off.y < 0.5 && on(() -> me().onGround())) break;
                    rang = on(() -> boss.getEnemyState() == com.killclaude.enemy.EnemyState.YANKED);
                    nap();
                }
                PlaygroundSelfTest.holdForward = false;
                falls++;
                log("  fall {} in round {} from {}: {}, nearest to the pad's middle {}", falls, round, to[1], rang ? "rang" : "no bell", String.format("%.1f", nearest));
                check(!rang || to == stands[round - 1], "it rang for a fall from the stand below");
                if (rang) {
                    waitTicks(6);
                    if (shots.add("r" + round + "_rang")) quick("r" + round + "_rang");
                }
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            } else {
                waitTicks(state == com.killclaude.enemy.EnemyState.TELEGRAPH && !shots.contains(shot) ? 12 : 2);
                if (shots.add(shot)) quick(shot);
            }
        }
        log("  fought in {} s", (ticks - began) / 20);
        until("the room to be cleared", 100, () -> site.isCleared("drop_top"));
        check(on(() -> site.level.getBlockState(site.site.world(wool.above())).isAir()), "the cage is still shut");
        waitTicks(30);
        quick("4_freed");
        waitTicks(120);
        quick("5_door");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** Clicks the valves, swims up on real keys while the bowl fills, and hits the bloom from the water. */
    private static void gardener() {
        act(() -> server.tickRateManager().setTickRate(20));
        // First the playground's button for the whole branch: at its door, and the first flower wants water.
        act(() -> server.getCommands().performPrefixedCommand(me().createCommandSourceStack().withPermission(2), "killclaude run branch greenhouse"));
        until("the branch from its door", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run whole = RunManager.current();
        until("the first flower to be thirsty", 200, () -> GardenLessons.of(whole.hub()) != null && GardenLessons.of(whole.hub()).thirsty() != null);
        check(on(() -> !whole.hub().isCleared(GardenLessons.FIGHTS.get(0))), "the branch from its door starts with a fight already won");
        quick("whole_branch");
        act(RunManager::quit);
        until("the run to be over", 400, () -> RunManager.current() == null);
        waitTicks(20);
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, StartingSet.BLADE, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        Supplier<com.killclaude.enemy.boss.GardenerEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.GardenerEntity)
                .map(e -> (com.killclaude.enemy.boss.GardenerEntity) e).findFirst().orElse(null);
        until("the Gardener", 400, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(60);
        quick("1_enters");
        List<Site.Interact> valves = site.site.interacts.stream().filter(i -> i.id().startsWith("garden_valve")).toList();
        // A real click with the Blade in hand, on the rim of the wheel: weapons used to swallow it.
        BlockPos wheel = valves.get(0).pos();
        act(() -> run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(wheel.below())).add(boss.position().subtract(site.site.world(Vec3.atBottomCenterOf(wheel))).multiply(1, 0, 1).normalize().scale(3)), 0));
        PlaygroundSelfTest.aimAt = () -> site.site.world(Vec3.atCenterOf(wheel)).add(0, 0.65, 0.5);
        waitTicks(20);
        quick("0_wheel");
        clickUse = true;
        waitTicks(10);
        check(on(() -> boss.valve(0) == com.killclaude.enemy.boss.Waterworks.Valve.RESTING || boss.waterNow() > 0), "a click on the wheel with a weapon in hand did nothing");
        waitTicks(40);
        quick("0_wheel_turned");
        until("the water to run out again", 1200, () -> boss.waterNow() == 0 && boss.valve(0) == com.killclaude.enemy.boss.Waterworks.Valve.READY);
        int began = ticks, round = 0, turns = 0, attacks = 0, gulps = 0, clicked = 0;
        var last = com.killclaude.enemy.EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 6000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + ", water " + boss.waterNow() + ", me " + me().position().subtract(boss.position())));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} clicks on valves and {} attacks, at {} s", round, turns, attacks, (ticks - began) / 20);
                round = on(boss::round);
                turns = 0;
                attacks = 0;
            }
            var state = on(boss::getEnemyState);
            if (state != last && state == com.killclaude.enemy.EnemyState.TELEGRAPH) attacks++;
            if (state != last && state == com.killclaude.enemy.EnemyState.OPEN) gulps++;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown);
            int water = on(boss::waterNow);
            // Swims whenever there is water to swim in.
            PlaygroundSelfTest.holdJump = water > 0 && state != com.killclaude.enemy.EnemyState.STUNNED;
            if (state == com.killclaude.enemy.EnemyState.STUNNED) {
                act(() -> run.teleport(me(), boss.position().add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot() + 60).scale(4.5)).add(0, 0.1, 0), 0));
                waitTicks(9);
                if (shots.add(shot)) quick(shot);
                act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
                continue;
            }
            if (state == com.killclaude.enemy.EnemyState.OPEN) {
                PlaygroundSelfTest.aimAt = boss::heart;
                PlaygroundSelfTest.holdForward = on(() -> me().getEyePosition().distanceTo(boss.heart()) > 2.6);
                waitTicks(2);
                if (on(() -> boss.wellPlaced(me()) && me().getEyePosition().distanceTo(boss.heart()) < 3.2)) {
                    if (shots.add(shot)) quick(shot);
                    log("  swam up to the bloom, {} above the floor, in water {}", String.format("%.1f", on(() -> me().getY() - boss.getY())), on(() -> me().isInWater()));
                    act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 4).noCrit().hitStop(0)));
                    PlaygroundSelfTest.holdForward = false;
                }
                continue;
            }
            PlaygroundSelfTest.holdForward = false;
            PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            // It gets to show what it can do first.
            if (attacks >= 3 && ticks - clicked >= 12 && water < com.killclaude.enemy.boss.Waterworks.FULL) {
                for (int i = 0; i < valves.size(); i++) {
                    int valve = i;
                    if (on(() -> boss.valve(valve) == com.killclaude.enemy.boss.Waterworks.Valve.RESTING)) continue;
                    act(() -> {
                        Vec3 at = site.site.world(Vec3.atBottomCenterOf(valves.get(valve).pos().below()));
                        run.teleport(me(), at.add(boss.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.6)).add(0, boss.waterNow(), 0), 0);
                        click(site, valves.get(valve).pos());
                    });
                    turns++;
                    clicked = ticks;
                    break;
                }
            }
            waitTicks(state == com.killclaude.enemy.EnemyState.TELEGRAPH && !shots.contains(shot) ? 12 : 2);
            if (shots.add(shot)) quick(shot);
        }
        PlaygroundSelfTest.holdJump = false;
        PlaygroundSelfTest.holdForward = false;
        log("  fought in {} s, it drank {} times", (ticks - began) / 20, gulps);
        until("the room to be cleared", 100, () -> site.isCleared("greenhouse_crown"));
        waitTicks(40);
        BlockPos wool = site.site.wools.get("greenhouse");
        check(on(() -> site.level.getBlockState(site.site.world(wool.above())).isAir()), "the bud is still shut");
        List<BlockPos> wet = on(() -> GardenLessons.of(site).leftWet());
        check(on(() -> !site.level.getBlockState(site.site.world(wool)).isAir()), "the wool is gone");
        check(wet.isEmpty(), wet.size() + " blocks are still wet, first " + (wet.isEmpty() ? "" : wet.get(0).toShortString()));
        quick("4_freed");
        waitTicks(120);
        quick("5_door");
        PlaygroundSelfTest.aimAt = null;
        offWater(run, site);
        act(RunManager::quit);
        waitTicks(20);
    }

    /** Leads it onto the ring, turns a wheel with the weapon in hand, and hits it while it is stuck. In round 3 it only has to be there in time. */
    private static void eggTimer() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "sandbox", SEED, SET, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        waitTicks(60);
        quick("0_door");
        Vec3 middle = on(() -> site.site.world(new Vec3(-91.5, 112, -55.5)));
        act(() -> run.teleport(me(), middle.add(0, 0, -8), 0));
        PlaygroundSelfTest.aimAt = () -> middle.add(0, 2, 0);
        Supplier<com.killclaude.enemy.boss.EggTimerEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.EggTimerEntity)
                .map(e -> (com.killclaude.enemy.boss.EggTimerEntity) e).findFirst().orElse(null);
        until("the Egg Timer", 400, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(50);
        quick("1_enters");
        int began = ticks, round = 0, attacks = 0, turned = 0, clicks = 0;
        var last = com.killclaude.enemy.EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 5000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + ", on the ring " + boss.isOnRing() + ", floor " + (boss.arena().floor() - boss.arena().centre().y)
                    + ", me " + me().position().subtract(boss.position())));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} attacks and {} wheels, at {} s", round, attacks, turned, (ticks - began) / 20);
                round = on(boss::round);
                attacks = 0;
                turned = 0;
            }
            var state = on(boss::getEnemyState);
            if (state != last && state == com.killclaude.enemy.EnemyState.TELEGRAPH) attacks++;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown);
            if (state == com.killclaude.enemy.EnemyState.STUNNED) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(boss.position()).horizontalDistance() > 3.2);
                if (!PlaygroundSelfTest.holdForward) {
                    if (shots.add(shot)) quick(shot);
                    attack();
                }
                waitTicks(1);
                continue;
            }
            holdAttack = false;
            // It gets to show what it can do first.
            var cue = on(boss::shownCue);
            if (attacks >= 5 && cue == com.killclaude.enemy.boss.EggTimerEntity.Cue.TURN) {
                PlaygroundSelfTest.holdForward = false;
                if (shots.add("r" + round + "_turn")) quick("r" + round + "_turn");
                Vec3 wheel = on(() -> site.level.getEntitiesOfClass(com.killclaude.rooms.sand.SandWheel.class, boss.getBoundingBox().inflate(20)).stream()
                        .min(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(me()))).orElseThrow().getBoundingBox().getCenter());
                double floor = on(() -> boss.arena().floor());
                act(() -> run.teleport(me(), wheel.add(middle.subtract(wheel).multiply(1, 0, 1).normalize().scale(2)).with(net.minecraft.core.Direction.Axis.Y, floor + 0.1), 0));
                PlaygroundSelfTest.aimAt = () -> wheel;
                waitTicks(3);
                for (int i = 0; i < 30 && on(() -> boss.shownCue() == com.killclaude.enemy.boss.EggTimerEntity.Cue.TURN); i++) {
                    attack();
                    waitTicks(1);
                }
                holdAttack = false;
                clicks++;
                if (on(() -> boss.shownCue() != com.killclaude.enemy.boss.EggTimerEntity.Cue.TURN)) turned++;
                if (shots.add("r" + round + "_turned")) quick("r" + round + "_turned");
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                continue;
            }
            // Opposite of it, with the ring between them: it walks over the ring, or hops onto it.
            Vec3 lead = on(() -> {
                Vec3 away = middle.subtract(boss.position()).multiply(1, 0, 1);
                return middle.add((away.lengthSqr() < 1 ? new Vec3(0, 0, -1) : away.normalize()).scale(2.5));
            });
            PlaygroundSelfTest.aimAt = () -> lead.with(net.minecraft.core.Direction.Axis.Y, me().getEyeY());
            PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(lead).horizontalDistance() > 1);
            PlaygroundSelfTest.holdJump = state == com.killclaude.enemy.EnemyState.ATTACK && on(() -> boss.sweepingHands() > 0);
            waitTicks(state == com.killclaude.enemy.EnemyState.TELEGRAPH && !shots.contains(shot) ? 10 : 2);
            if (shots.add(shot)) {
                PlaygroundSelfTest.holdForward = false;
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                waitTicks(3);
                quick(shot);
            }
        }
        holdAttack = false;
        PlaygroundSelfTest.holdJump = false;
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        log("  fought in {} s with the {}, {} tries at wheels", (ticks - began) / 20, SET.id(), clicks);
        until("the room to be cleared", 600, () -> site.isCleared("hourglass_top"));
        check(on(() -> com.killclaude.rooms.sand.SandGlass.of(site, "top").height()) >= 9.9, "the glass isn't full again");
        waitTicks(60);
        quick("4_freed");
        check(on(() -> boss.isRemoved() || boss.position().distanceTo(middle) < 20), "it went off somewhere");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** Always on the other side of the mast from it: that is all the Skipper asks for. */
    private static void skipper() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "sandbox", SEED, SET, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        waitTicks(60);
        quick("0_door");
        com.killclaude.physics.deck.TippingDeck deck = com.killclaude.physics.deck.TippingDeck.of(site, "main");
        Vec3 middle = new Vec3(82.5, 83, -49.5);
        act(() -> run.teleport(me(), site.site.world(middle.add(-6, 0.2, 0)), 0));
        Supplier<com.killclaude.enemy.boss.SkipperEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.SkipperEntity)
                .map(e -> (com.killclaude.enemy.boss.SkipperEntity) e).findFirst().orElse(null);
        until("the Skipper", 400, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(50);
        quick("1_enters");
        int began = ticks, round = 0, attacks = 0, overboard = 0;
        double most = 0;
        EnemyState last = EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 9000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + ", it stands at " + deck.place(boss.position()).subtract(middle) + ", me at " + deck.place(me().position()).subtract(middle)
                    + ", tilt " + deck.tilt()));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} attacks, at {} s", round, attacks, (ticks - began) / 20);
                round = on(boss::round);
                attacks = 0;
            }
            most = Math.max(most, Math.abs(on(deck::tilt)));
            EnemyState state = on(boss::getEnemyState);
            if (state != last && state == EnemyState.TELEGRAPH) attacks++;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown) + "_" + on(() -> boss.shownCue().name().toLowerCase(java.util.Locale.ROOT));
            if (!on(() -> deck.holds(me().position()))) {
                overboard++;
                act(() -> run.teleport(me(), deck.onDeck(middle.add(-6, 0.3, 0)), 0));
            }
            boolean down = state == EnemyState.STUNNED;
            if (!down) holdAttack = false;
            Vec3 it = on(() -> deck.place(boss.position()).subtract(middle));
            Vec3 goal = down ? null : new Vec3(0, 0, it.z > 0 ? -7 : 7);
            Vec3 anchor = on(() -> boss.anchor() == 1 ? boss.anchorAt() : null);
            if (on(boss::wave) != 0) {
                String wave = "r3_wave" + Math.abs(on(boss::wave)) + (on(boss::isLoose) ? "" : "_busy");
                if (shots.add(wave)) {
                    PlaygroundSelfTest.holdForward = false;
                    PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                    waitTicks(wave.contains("1") ? 24 : 8);
                    quick(wave);
                }
            }
            if (anchor != null && (state == EnemyState.MOVE || state == EnemyState.RECOVER)) {
                PlaygroundSelfTest.aimAt = () -> boss.anchorAt().add(0, 1, 0);
                PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(boss.anchorAt()).horizontalDistance() > 2.6);
                if (!PlaygroundSelfTest.holdForward) {
                    if (shots.add("r" + round + "_anchor")) quick("r" + round + "_anchor");
                    attack();
                }
            } else if (down) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(boss.position()).horizontalDistance() > 3.2);
                if (!PlaygroundSelfTest.holdForward) {
                    if (shots.add(shot)) quick(shot);
                    attack();
                }
            } else {
                // Round the mast, not through it.
                Vec3 mine = on(() -> deck.place(me().position()).subtract(middle));
                Vec3 to = Math.abs(mine.x) < 2 && mine.z * goal.z < 0 ? new Vec3(3, 0, goal.z) : goal;
                boolean there = mine.subtract(goal).horizontalDistance() < 1;
                PlaygroundSelfTest.holdForward = !there;
                PlaygroundSelfTest.aimAt = there ? () -> boss.getBoundingBox().getCenter() : () -> deck.onDeck(middle.add(to)).with(net.minecraft.core.Direction.Axis.Y, me().getEyeY());
                if (there && shots.add(shot)) {
                    waitTicks(3);
                    quick(shot);
                }
            }
            waitTicks(1);
        }
        holdAttack = false;
        PlaygroundSelfTest.holdForward = false;
        log("  fought in {} s with the {}, the deck tipped {} degrees at most, overboard {} times", (ticks - began) / 20, SET.id(), String.format("%.1f", most), overboard);
        until("the room to be cleared", 600, () -> site.isCleared("boat_deck"));
        waitTicks(60);
        quick("4_freed");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** Up a tower, step by step with real double jumps, and off again when the king comes. */
    private static void castleKing() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "sandbox", SEED, SET, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        waitTicks(60);
        ring(site);
        until("the way to the last fight", site.site.examDelay + 100, () -> site.fighting(Run.EXAM));
        Supplier<com.killclaude.enemy.boss.CastleKingEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.CastleKingEntity)
                .map(e -> (com.killclaude.enemy.boss.CastleKingEntity) e).findFirst().orElse(null);
        until("the King", 400, () -> find.get() != null);
        var boss = on(find);
        Vec3 middle = on(() -> site.site.world(site.site.examFloor.centre()));
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(60);
        quick("1_enters");
        int began = ticks, round = 0, attacks = 0, climbs = 0, falls = 0;
        EnemyState last = EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 7000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " " + boss.attackShown() + " at " + boss.position().subtract(middle) + ", me " + me().position().subtract(middle)));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} attacks, {} climbs and {} falls, at {} s", round, attacks, climbs, falls, (ticks - began) / 20);
                round = on(boss::round);
                attacks = climbs = falls = 0;
            }
            EnemyState state = on(boss::getEnemyState);
            if (state != last && state == EnemyState.TELEGRAPH) attacks++;
            last = state;
            var cue = on(boss::shownCue);
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(boss::attackShown);
            PlaygroundSelfTest.holdSneak = cue == com.killclaude.enemy.boss.CastleKingEntity.Cue.BOW;
            if (state == EnemyState.STUNNED) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(boss.position()).horizontalDistance() > 3.6);
                if (!PlaygroundSelfTest.holdForward) {
                    if (shots.add(shot)) quick(shot);
                    attack();
                }
                waitTicks(1);
                continue;
            }
            holdAttack = false;
            PlaygroundSelfTest.holdForward = false;
            PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            if (cue == com.killclaude.enemy.boss.CastleKingEntity.Cue.OFF) {
                waitTicks(12);
                if (shots.add(shot)) quick(shot);
                Vec3 off = on(() -> middle.subtract(me().position()).multiply(1, 0, 1).normalize().scale(6));
                act(() -> run.teleport(me(), new Vec3(me().getX() + off.x, middle.y + 0.1, me().getZ() + off.z), 0));
                until("it to land", 100, () -> boss.shownCue() != com.killclaude.enemy.boss.CastleKingEntity.Cue.OFF);
                continue;
            }
            Integer place = on(() -> {
                for (int i = 0; i < com.killclaude.enemy.boss.CastleKingEntity.PLACES; i++) if (boss.stands(i)) return i;
                return null;
            });
            // It gets to show what it can do first.
            if (attacks >= (round == 3 ? 1 : 5) && place != null && !PlaygroundSelfTest.holdSneak) {
                if (shots.add("r" + round + "_tower")) {
                    List<Vec3> steps = on(() -> boss.climb(place));
                    act(() -> run.teleport(me(), new Vec3(steps.get(0).x * 0.3 + middle.x * 0.7, middle.y + HILL_CLEAR, steps.get(0).z * 0.3 + middle.z * 0.7), 0));
                    PlaygroundSelfTest.aimAt = () -> steps.get(1);
                    waitTicks(10);
                    quick("r" + round + "_tower");
                }
                climbs++;
                if (!climb(run, boss, place, middle)) falls++;
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                holdOut(boss, place, middle, shots, round);
                PlaygroundSelfTest.holdSneak = false;
                continue;
            }
            waitTicks(state == EnemyState.TELEGRAPH && !shots.contains(shot) ? 14 : 2);
            if (shots.add(shot)) quick(shot);
        }
        holdAttack = false;
        PlaygroundSelfTest.holdSneak = false;
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        log("  fought in {} s with the {}", (ticks - began) / 20, SET.id());
        waitTicks(125);
        quick("4_freed");
        for (int i = 0; i < com.killclaude.enemy.boss.CastleKingEntity.PLACES; i++) {
            int at = i;
            Vec3 foot = on(() -> boss.climb(at).get(0).with(net.minecraft.core.Direction.Axis.Y, middle.y));
            check(on(() -> site.level.getBlockState(BlockPos.containing(foot)).isAir()), "a tower still stands at " + foot.subtract(middle));
        }
        until("the run to be won", 1200, () -> RunManager.current() != run || run.outcome() != null);
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** On top, jumping the low sand and sneaking under the high, until the King comes or the storm has had it off. */
    private static void holdOut(com.killclaude.enemy.boss.CastleKingEntity boss, int place, Vec3 middle, java.util.Set<String> shots, int round) {
        int from = ticks, down = 0, hurt = timesHurt, jump = 0, duck = 0;
        boolean held = false;
        while (ticks - from < 700 && down < 80 && on(() -> boss.stands(place) && boss.shownCue() != com.killclaude.enemy.boss.CastleKingEntity.Cue.OFF)) {
            var cue = on(boss::shownCue);
            held |= cue == com.killclaude.enemy.boss.CastleKingEntity.Cue.HOLD;
            if (cue == com.killclaude.enemy.boss.CastleKingEntity.Cue.RIDE && shots.add("r" + round + "_storm_ride")) quick("r" + round + "_storm_ride");
            if (cue == com.killclaude.enemy.boss.CastleKingEntity.Cue.HOLD && ticks - from > 70 && shots.add("r" + round + "_storm_hold")) quick("r" + round + "_storm_hold");
            // What is about to arrive, by how high over its feet.
            int what = on(() -> {
                int found = 0;
                for (var shot : me().level().getEntitiesOfClass(com.killclaude.enemy.EnemyProjectileEntity.class, me().getBoundingBox().inflate(3, 2, 3))) {
                    Vec3 way = me().position().subtract(shot.center()).multiply(1, 0, 1);
                    double high = shot.center().y - me().getY();
                    if (way.length() > 2.7 || way.dot(shot.getDeltaMovement()) <= 0) continue;
                    if (high > 0 && high < 1) found |= 1;
                    else if (high > 1.6 && high < 2.3) found |= 2;
                }
                return found;
            });
            if ((what & 1) != 0 && jump == 0) jump = 8;
            if ((what & 2) != 0) duck = 6;
            PlaygroundSelfTest.holdJump = jump > 5;
            PlaygroundSelfTest.holdSneak = duck > 0 || cue == com.killclaude.enemy.boss.CastleKingEntity.Cue.BOW;
            if (jump > 0) jump--;
            if (duck > 0) duck--;
            waitTicks(1);
            down = on(() -> me().getY() < middle.y + 1.2) ? down + 1 : 0;
        }
        PlaygroundSelfTest.holdJump = false;
        String end = on(() -> boss.shownCue() == com.killclaude.enemy.boss.CastleKingEntity.Cue.OFF) ? "the King came"
                : !boss.stands(place) ? "the tower is gone" : down >= 80 ? "it was off the tower" : "nothing came";
        log("  on the tower for {} ticks, hit {} times, {}, {}; feet {} up", ticks - from, timesHurt - hurt, held ? "was on top" : "never counted as on top",
                end, on(() -> Math.round((me().getY() - middle.y) * 10) / 10.0));
    }

    /** Over its hill, so that nobody is put into it. */
    private static final double HILL_CLEAR = 3.2;

    /** From the ground beside the first step. @return whether it got to the top */
    private static boolean climb(Run run, com.killclaude.enemy.boss.CastleKingEntity boss, int place, Vec3 middle) {
        List<Vec3> steps = on(() -> boss.climb(place));
        Vec3 first = steps.get(0), along = first.subtract(steps.get(1)).multiply(1, 0, 1).normalize();
        act(() -> run.teleport(me(), new Vec3(first.x, middle.y + 0.1, first.z).add(along.scale(4.5)), 0));
        waitTicks(4);
        int at = 0, began = ticks, jump = 0;
        while (at < steps.size() && ticks - began < 200 && on(() -> boss.stands(place))) {
            Vec3 goal = steps.get(at);
            PlaygroundSelfTest.aimAt = () -> goal.with(net.minecraft.core.Direction.Axis.Y, me().getEyeY());
            boolean there = on(() -> me().getY() > goal.y - 0.1 && me().onGround() && me().position().subtract(goal).horizontalDistance() < 2.4);
            if (there) {
                at++;
                jump = 0;
                PlaygroundSelfTest.holdJump = false;
                continue;
            }
            double away = on(() -> me().position().subtract(goal).horizontalDistance());
            PlaygroundSelfTest.holdForward = away > 0.8;
            // Up, let go, and once more in the air.
            int beat = jump++ % 16;
            PlaygroundSelfTest.holdJump = beat < 3 || beat >= 6 && beat < 9;
            waitTicks(1);
        }
        PlaygroundSelfTest.holdJump = false;
        PlaygroundSelfTest.holdForward = false;
        return at == steps.size();
    }

    /** Stands so that a post is behind it, steps aside when the charge comes, and hits it while it is down. */
    private static void hallMonitor() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, StartingSet.BLADE, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.sites().stream().filter(x -> x.site.id.equals(BOSS)).findFirst().orElseThrow();
        waitTicks(40);
        quick("0_door");
        Vec3 centre = on(() -> site.site.world(new Vec3(10.5, 13, -21.5)));
        act(() -> run.teleport(me(), centre.add(10, 0, 0), 90));
        Supplier<com.killclaude.enemy.boss.HallMonitorEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof com.killclaude.enemy.boss.HallMonitorEntity)
                .map(e -> (com.killclaude.enemy.boss.HallMonitorEntity) e).findFirst().orElse(null);
        until("the Hall Monitor", 200, () -> find.get() != null);
        var boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(50);
        quick("1_enters");
        int began = ticks;
        var last = com.killclaude.enemy.EnemyState.IDLE;
        int round = 0, telegraphs = 0;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 6000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " at " + boss.position().subtract(centre) + ", posts " + boss.standingPosts()));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} telegraphs, at {} s", round, telegraphs, (ticks - began) / 20);
                round = on(boss::round);
                telegraphs = 0;
            }
            var state = on(boss::getEnemyState);
            boolean fresh = state != last;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + (on(boss::isCharging) ? "_charge" : "");
            switch (state) {
                case MOVE -> {
                    act(() -> behindMe(run, boss));
                    waitTicks(4);
                }
                case TELEGRAPH -> {
                    if (fresh) telegraphs++;
                    waitTicks(7);
                    if (shots.add(shot)) quick(shot);
                }
                case ATTACK -> {
                    if (fresh && on(boss::isCharging)) act(() -> {
                        Vec3 aside = com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.aimYaw() + 90).scale(3.2);
                        run.teleport(me(), me().position().add(aside), 0);
                    });
                    waitTicks(3);
                    if (shots.add(shot)) quick(shot);
                }
                case STUNNED -> {
                    act(() -> {
                        Vec3 out = centre.subtract(boss.position()).multiply(1, 0, 1).normalize().scale(5);
                        run.teleport(me(), boss.position().add(out), 0);
                    });
                    waitTicks(12);
                    if (shots.add(shot)) quick(shot);
                    act(() -> Combat.api().damage(DamageEvent.of(me(), boss, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 14).noCrit().hitStop(0)));
                }
                default -> {
                    waitTicks(4);
                    if (shots.add(shot)) quick(shot);
                }
            }
        }
        log("  fought in {} s", (ticks - began) / 20);
        until("the room to be cleared", 100, () -> site.isCleared("chamber"));
        waitTicks(30);
        quick("4_freed");
        waitTicks(120);
        quick("5_door");
        PlaygroundSelfTest.aimAt = null;
        act(RunManager::quit);
        waitTicks(20);
    }

    /** With every friend as a player would do it: on real keys where it is a jump, a fall or a hit. */
    private static void tutorial() {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP.isEmpty() ? "terraces" : MAP, SEED, SET, BOSS));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite site = run.hub();
        waitTicks(60);
        ring(site);
        until("the ride down", site.site.examDelay + 100, () -> site.fighting(Run.EXAM));
        Supplier<TutorialEntity> find = () -> enemies(site.level).stream().filter(e -> e instanceof TutorialEntity).map(e -> (TutorialEntity) e).findFirst().orElse(null);
        until("The Tutorial", 400, () -> find.get() != null);
        TutorialEntity boss = on(find);
        Vec3 middle = on(() -> site.site.world(site.site.examFloor.centre()));
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(30);
        quick("1_enters");
        waitTicks(40);
        int began = ticks, round = 0, attacks = 0, tries = 0;
        int downs = 0;
        EnemyState last = EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (ticks - began > 9000) throw new Failed("stuck in round " + on(() -> boss.round() + " " + boss.helper() + " " + boss.getEnemyState() + " at " + boss.position().subtract(middle) + ", me " + me().position().subtract(middle)));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} attacks and {} tries, at {} s", round, attacks, tries, (ticks - began) / 20);
                round = on(boss::round);
                attacks = 0;
                tries = 0;
            }
            EnemyState state = on(boss::getEnemyState);
            Friend helper = on(boss::helping);
            FriendEntity friend = on(boss::friend);
            if (state != last && state == EnemyState.TELEGRAPH) attacks++;
            boolean fresh = state != last;
            last = state;
            if (state != EnemyState.STUNNED) holdAttack = false;
            String shot = "r" + round + "_" + (helper == null ? "alone" : helper.key()) + "_" + state.name().toLowerCase(java.util.Locale.ROOT)
                    + (state == EnemyState.STUNNED ? "" : "_" + on(boss::attackShown));
            if (state == EnemyState.STUNNED) {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                if (fresh) {
                    act(() -> run.teleport(me(), boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot() + 25).scale(4)).add(0, 0.1, 0), 0));
                    downs++;
                    if (shots.add(shot)) quick(shot);
                }
                attack();
                waitTicks(1);
                continue;
            }
            if (state == EnemyState.BREAKING || state == EnemyState.YANKED) {
                waitTicks(4);
                if (shots.add(shot)) quick(shot);
                continue;
            }
            // It gets to show what it can do first.
            boolean go = attacks >= 3;
            com.killclaude.enemy.boss.MarkEntity mark = on(() -> site.level.getEntitiesOfClass(com.killclaude.enemy.boss.MarkEntity.class, me().getBoundingBox().inflate(3.2), m -> !m.isGoingBack())
                    .stream().findFirst().orElse(null));
            PlaygroundSelfTest.holdJump = false;
            PlaygroundSelfTest.holdForward = false;
            if (mark != null) {
                PlaygroundSelfTest.aimAt = () -> mark.getBoundingBox().getCenter();
                attack();
                waitTicks(1);
                if (shots.add("mark")) quick("mark");
                if (on(mark::isGoingBack)) {
                    log("  hit its mark back");
                    if (shots.add("mark_back")) quick("mark_back");
                    holdAttack = false;
                }
                continue;
            }
            if (shot.endsWith("attack_order") || shot.endsWith("telegraph_order")) {
                obey(run, boss, state, fresh, shots, round);
                continue;
            }
            if (state == EnemyState.TELEGRAPH && fresh) PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            if (shot.endsWith("recover_keys") && shots.add("r" + round + "_keys_down")) quick("r" + round + "_keys_down");
            if (shot.endsWith("recover_keys") && shots.add("space")) {
                Entity space = on(() -> site.level.getEntitiesOfClass(com.killclaude.enemy.boss.KeyCapEntity.class, boss.getBoundingBox().inflate(16), k -> k.isDown() && k.legend().equals("SPACE")).stream().findFirst().orElse(null));
                if (space != null) {
                    act(() -> run.teleport(me(), space.position().add(0, com.killclaude.enemy.boss.KeyCapEntity.HEIGHT + 0.3, 0), 0));
                    double top = 0;
                    for (int i = 0; i < 22; i++) {
                        top = Math.max(top, on(() -> me().getY() - middle.y));
                        waitTicks(1);
                    }
                    log("  Space threw me {} up", String.format("%.1f", top));
                    check(top > 3, "Space threw nobody");
                }
            }
            boolean ready = friend != null && on(friend::isReady);
            if (ready && shots.add("r" + round + "_" + helper.key())) {
                PlaygroundSelfTest.aimAt = () -> friend.getBoundingBox().getCenter();
                act(() -> run.teleport(me(), friend.position().multiply(1, 0, 1).add(0, middle.y, 0).add(middle.subtract(friend.position()).multiply(1, 0, 1).normalize().yRot(0.5f).scale(7)), 0));
                waitTicks(8);
                quick("r" + round + "_" + helper.key());
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
            }
            if (shot.endsWith("attack_charge") && fresh) {
                tries++;
                act(() -> run.teleport(me(), me().position().add(KcEnemyEntity.dirOfYaw(boss.aimYaw() + 90).scale(3.6)), 0));
                waitTicks(4);
                if (shots.add(shot)) quick(shot);
            } else if (helper == Friend.HALL_MONITOR && friend != null && state == EnemyState.MOVE) {
                // The sign between the two of us.
                act(() -> run.teleport(me(), friend.position().add(friend.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(3)), 0));
                waitTicks(4);
            } else if (helper == Friend.STARGAZER && ready && go) {
                act(() -> run.teleport(me(), friend.spot().add(friend.spot().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(3.2)), 0));
                waitTicks(12);
                if (shots.add("r" + round + "_lured")) quick("r" + round + "_lured");
                tries++;
            } else if ((helper == Friend.STATIONMASTER || helper == Friend.DOCKHAND || helper == Friend.GARDENER) && ready && go) {
                // Up to it, on the side away from The Tutorial, and on it with the real attack key.
                double off = on(() -> boss.getZ() - middle.z);
                if (helper == Friend.STATIONMASTER && Math.abs(off) > 1.6) {
                    act(() -> run.teleport(me(), new Vec3(boss.getX() * 0.7 + middle.x * 0.3, middle.y, middle.z - Math.signum(off) * 3.2), 0));
                    waitTicks(3);
                    continue;
                }
                tries++;
                PlaygroundSelfTest.aimAt = () -> friend.getBoundingBox().getCenter();
                act(() -> run.teleport(me(), friend.position().multiply(1, 0, 1).add(0, middle.y, 0).add(friend.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(2.6)), 0));
                waitTicks(3);
                for (int start = ticks; ticks - start < (helper == Friend.GARDENER ? 160 : 40) && on(friend::isReady); waitTicks(1)) attack();
                holdAttack = false;
                log("  hit the {}: {}", helper, on(friend::isActing) ? "it goes" : "nothing, turned " + on(friend::turned));
                waitTicks(helper == Friend.STATIONMASTER ? 14 : 4);
                if (shots.add("r" + round + "_acts")) quick("r" + round + "_acts");
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                check(tries < 12, "twelve tries with the " + helper + " and it is still up");
            } else if (helper == Friend.PARTY_POPPER && ready && go) {
                // Behind the nearest keg, and on it with the real attack key.
                Entity keg = on(() -> friend.kegs().stream().min(java.util.Comparator.comparingDouble(boss::distanceTo)).orElse(null));
                if (keg == null) {
                    waitTicks(3);
                    continue;
                }
                tries++;
                PlaygroundSelfTest.aimAt = () -> keg.getBoundingBox().getCenter();
                act(() -> run.teleport(me(), keg.position().add(keg.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(2.4)), 0));
                waitTicks(3);
                if (shots.add("r" + round + "_keg")) quick("r" + round + "_keg");
                for (int i = 0; i < 20 && on(() -> friend.kegs().contains(keg)); i++) {
                    attack();
                    waitTicks(1);
                }
                holdAttack = false;
                waitTicks(12);
                if (shots.add("r" + round + "_acts")) quick("r" + round + "_acts");
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                waitTicks(12);
                log("  sent a keg from {} blocks off: {}", on(() -> (int) keg.position().distanceTo(boss.position())), on(boss::getEnemyState));
                check(tries < 12, "twelve kegs and it is still up");
            } else if (helper == Friend.HIGH_STRIKER && ready && go) {
                tries++;
                fallOn(run, boss, friend, shots, round);
            } else if (on(boss::lampsOut) < TutorialEntity.LAMPS && go) {
                tries++;
                lamp(run, boss, middle, shots);
            } else {
                waitTicks(state == EnemyState.TELEGRAPH && !shots.contains(shot) ? 11 : 3);
                if (shots.add(shot)) quick(shot);
            }
        }
        holdAttack = false;
        log("  fought in {} s with the {}, down {} times", (ticks - began) / 20, SET.id(), downs);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter().add(0, -1, 0);
        act(() -> run.teleport(me(), boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot() + 20).scale(8)), 0));
        waitTicks(28);
        quick("4_freed");
        waitTicks(20);
        quick("5_keeper_out");
        waitTicks(62);
        quick("6_hello");
        check(on(() -> !site.level.getEntitiesOfClass(com.killclaude.enemy.boss.KeeperEntity.class, boss.getBoundingBox().inflate(10)).isEmpty()), "no Keeper");
        until("the run to be won", 100, () -> run.outcome() == Run.Outcome.WON);
        waitTicks(60);
        quick("7_won");
        Vec3 goal = site.site.examFloor.keeperGoes();
        if (goal != null) {
            Entity keeper = on(() -> site.level.getEntitiesOfClass(com.killclaude.enemy.boss.KeeperEntity.class, boss.getBoundingBox().inflate(60)).getFirst());
            PlaygroundSelfTest.aimAt = () -> keeper.getBoundingBox().getCenter();
            for (int i = 0; i < 9 && on(() -> RunManager.current() == run && keeper.isAlive()); i++) {
                log("  the Keeper is {} blocks from where it is going, {} up", on(() -> (int) keeper.position().distanceTo(site.site.world(goal))), on(() -> (int) (keeper.getY() - middle.y)));
                waitTicks(20);
                if (i == 5) quick("8_keeper_walks");
            }
        }
        PlaygroundSelfTest.aimAt = null;
        until("the way home", 400, () -> RunManager.current() == null);
        check(on(() -> SableBridge.count(site.level)) == 0, "bodies left in the levels");
        act(() -> {
            SiteStamper again = new SiteStamper(site.level, site.site);
            again.work(Long.MAX_VALUE);
            check(again.changed() == 0, again.changed() + " blocks were not put back, such as " + again.firstChange());
        });
    }

    private static void magic(Entity target, double amount) {
        act(() -> Combat.api().damage(DamageEvent.of(me(), (net.minecraft.world.entity.LivingEntity) target, KcIds.id("selftest"), DamageEvent.Kind.MELEE, amount).noCrit().hitStop(0)));
    }

    /** Up on the High Striker's plate, and forward onto its head. */
    private static void fallOn(Run run, TutorialEntity boss, FriendEntity friend, java.util.Set<String> shots, int round) {
        PlaygroundSelfTest.aimAt = () -> boss.position().add(0, 5, 0);
        act(() -> run.teleport(me(), friend.spot(), 0));
        waitTicks(12);
        double top = 0, nearest = 99;
        int start = ticks;
        PlaygroundSelfTest.holdForward = true;
        while (ticks - start < 60) {
            Vec3 off = on(() -> me().position().subtract(boss.position()));
            top = Math.max(top, off.y);
            nearest = Math.min(nearest, Math.hypot(off.x, off.z));
            if (Math.hypot(off.x, off.z) < 1) PlaygroundSelfTest.holdForward = false;
            if (off.y < 6.5 && ticks - start > 12 && shots.add("r" + round + "_fall")) quick("r" + round + "_fall");
            if (on(() -> boss.getEnemyState() == EnemyState.YANKED || me().onGround())) break;
            nap();
        }
        PlaygroundSelfTest.holdForward = false;
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        log("  fall from {}: {}, nearest {}", String.format("%.1f", top), on(() -> boss.getEnemyState() == EnemyState.YANKED) ? "rang the bell" : "missed", String.format("%.1f", nearest));
    }

    /** Does what counts when the bell rings, on real keys where it is a movement. */
    private static void obey(Run run, TutorialEntity boss, EnemyState state, boolean fresh, java.util.Set<String> shots, int round) {
        TutorialEntity.Order order = on(boss::orderNow);
        if (order == null) return;
        if (state == EnemyState.TELEGRAPH) {
            if (fresh) {
                double turn = order == TutorialEntity.Order.BEHIND ? 180 : 0;
                act(() -> run.teleport(me(), boss.position().add(KcEnemyEntity.dirOfYaw((float) (boss.aimYaw() + turn)).scale(7)), 0));
            }
            waitTicks(1);
            if (on(boss::telegraphTicks) > 30 && shots.add("r" + round + "_says_" + order)) quick("r" + round + "_says_" + order.name().toLowerCase(java.util.Locale.ROOT));
            if (on(boss::telegraphTicks) >= boss.telegraphDuration() - 3) press(order);
            return;
        }
        press(order);
        until("the verdict", 40, () -> boss.orderNow() == null);
        PlaygroundSelfTest.holdJump = false;
        PlaygroundSelfTest.holdForward = false;
        boolean dizzy = on(boss::isDizzy);
        log("  order: it says {} and means {}: {}", on(boss::round) == 3 ? "nothing" : round == 2 ? "the opposite" : "so", order, dizzy ? "did it" : "wrong");
        check(dizzy, "did " + order + " and it still counted as wrong");
    }

    private static void press(TutorialEntity.Order order) {
        PlaygroundSelfTest.holdJump = order == TutorialEntity.Order.JUMP;
        PlaygroundSelfTest.holdForward = order == TutorialEntity.Order.MOVE;
    }

    /** The attack key as somebody would press it who wants to hit as often as they can. */
    static void attack() {
        holdAttack = SET != StartingSet.REVOLVER || ticks % 6 < 3; // it goes once for each press
        if (SET == StartingSet.REVOLVER && ticks % 80 == 0) reload = true; // about six shots
    }

    /** Beside it, a jump and a second one, and a hit at the top. */
    private static void lamp(Run run, TutorialEntity boss, Vec3 middle, java.util.Set<String> shots) {
        int before = on(boss::lampsOut);
        act(() -> run.teleport(me(), boss.position().add(KcEnemyEntity.dirOfYaw(boss.getYRot() + 70).scale(3)), 0));
        waitTicks(6);
        for (int i = 0; i < 2; i++) {
            PlaygroundSelfTest.holdJump = true;
            waitTicks(3);
            PlaygroundSelfTest.holdJump = false;
            waitTicks(4);
        }
        double up = on(() -> me().getY() - middle.y);
        for (int start = ticks; ticks - start < 16 && on(boss::lampsOut) == before; waitTicks(1)) attack();
        holdAttack = false;
        int now = on(boss::lampsOut);
        log("  jump to {}: {} lamps out", String.format("%.1f", up), now);
        if (shots.add("r3_lamps" + now)) quick("r3_lamps" + now);
        // Keys pressed by a busy client come late: a jump that went nowhere is tried again, a good one has to count.
        check(up < 2 || up > 3.5 || now > before || on(() -> boss.getEnemyState() == EnemyState.YANKED), "a double jump of " + up + " put out no lamp");
        waitTicks(14);
    }

    /** In front of the post that is best placed: the line from it through me ends in the post. */
    private static void behindMe(Run run, com.killclaude.enemy.boss.HallMonitorEntity boss) {
        Vec3 from = boss.position();
        boss.standingPosts().stream().filter(p -> p.distanceTo(from) > 7).min(java.util.Comparator.comparingDouble(p -> p.distanceTo(from))).ifPresent(post -> {
            Vec3 way = post.subtract(from).multiply(1, 0, 1);
            run.teleport(me(), post.subtract(way.normalize().scale(2.6)), 0);
        });
    }

    /** Somewhere on the Stargazer's floor that is there now and from where this round's hook holds, or null. */
    private static Vec3 footing(com.killclaude.enemy.boss.StargazerEntity boss, Vec3 centre, int round) {
        List<Vec3> spots = new ArrayList<>();
        Vec3 front = com.killclaude.enemy.KcEnemyEntity.dirOfYaw(boss.getYRot());
        for (double out : new double[] {7, 5, 4, 3}) spots.add(new Vec3(boss.getX(), centre.y, boss.getZ()).add(front.scale(round == 1 ? out : -out)));
        for (int slab = 0; slab < boss.slabs(); slab++) spots.add(boss.slabMiddle(slab));
        for (Vec3 spot : spots) {
            if (boss.level().getBlockState(BlockPos.containing(spot).below()).isAir()) continue;
            if (round == 3 || boss.wellPlaced(spot, true)) return spot;
        }
        return null;
    }

    /** Rounds 1 and 2: from the floor that is left, at the moment it can't turn. */
    private static boolean pull(Run run, com.killclaude.enemy.boss.StargazerEntity boss, Vec3 centre, int round) {
        var when = round == 1 ? com.killclaude.enemy.EnemyState.OPEN : com.killclaude.enemy.EnemyState.TELEGRAPH;
        until("its moment", 900, () -> boss.getEnemyState() == when && footing(boss, centre, round) != null);
        act(() -> {
            Vec3 at = footing(boss, centre, round);
            if (at != null) run.teleport(me(), at, 0);
        });
        PlaygroundSelfTest.aimAt = boss::aimPoint;
        waitTicks(6);
        if (round == 1) quick("r1_open");
        PlaygroundSelfTest.holdUse = true;
        waitTicks(12);
        quick("r" + round + "_hooked");
        waitTicks(25);
        PlaygroundSelfTest.holdUse = false;
        return on(boss::isDown);
    }

    /** Round 3: from a slab that is there, or from the ledge, up on the anchor nearest to it, let go, and at it from the air. */
    private static boolean swing(Run run, LiveSite site, com.killclaude.enemy.boss.StargazerEntity boss, Vec3 centre) {
        Vec3 ledge = site.site.world(new Vec3(0.5, 9, 193.5));
        act(() -> {
            Vec3 at = footing(boss, centre, 3);
            run.teleport(me(), at == null ? ledge : at, 0);
        });
        waitTicks(10);
        BlockPos anchor = on(() -> boss.anchors().stream().filter(a -> site.level.getBlockState(a).is(com.killclaude.items.tool.HookshotItem.ANCHORS))
                .filter(a -> Vec3.atCenterOf(a).distanceTo(me().getEyePosition()) < com.killclaude.items.tool.HookMotion.RANGE - 2)
                .min(java.util.Comparator.comparingDouble(a -> Math.abs(Vec3.atCenterOf(a).distanceTo(boss.position()) - 9))).orElse(null));
        if (anchor == null) return false;
        PlaygroundSelfTest.aimAt = boss::aimPoint;
        waitTicks(6);
        quick("r3_from_the_floor");
        PlaygroundSelfTest.aimAt = () -> Vec3.atCenterOf(anchor);
        waitTicks(6);
        PlaygroundSelfTest.holdUse = true;
        waitTicks(28);
        quick("r3_hanging");
        PlaygroundSelfTest.holdUse = false;
        PlaygroundSelfTest.aimAt = boss::aimPoint;
        waitTicks(7);
        Vec3 off = on(() -> me().position().subtract(boss.position()));
        PlaygroundSelfTest.holdUse = true;
        waitTicks(14);
        quick("r3_hooked");
        waitTicks(40);
        PlaygroundSelfTest.holdUse = false;
        log("    fired from {} relative to it", off);
        return on(boss::isDown);
    }

    /** Crosses every gap of the Hookshot wing with the real client holding the real button. */
    private static void hooks(Run run, LiveSite site) {
        waitTicks(260); // the exam's floor falls
        act(() -> run.teleport(me(), site.site.world(new Vec3(0.5, 9.5, 212.5)), 0));
        until("the way back from the fallen floor", 200, () -> me().position().distanceTo(site.site.world(new Vec3(0.5, 9, 193.5))) < 2);
        hooks(run, site, h -> true);
    }

    private static void hooks(Run run, LiveSite site, java.util.function.Predicate<Site.Hook> which) {
        act(() -> server.tickRateManager().setTickRate(20));
        // Two players in one spot push each other, and a landing has no room for that.
        follow = false;
        // Small landings are crossed twice: hanging to a rest, then letting go at full speed and braking.
        List<Site.Hook> fast = site.site.hooks.stream().filter(which).filter(h -> h.id().equals("island") || h.id().equals("mast")).toList();
        List<Site.Hook> all = new ArrayList<>(site.site.hooks.stream().filter(which).toList());
        int once = all.size();
        all.addAll(fast);
        for (int n = 0; n < all.size(); n++) {
            Site.Hook hook = all.get(n);
            boolean early = n >= once;
            // From a platform: when it is where the level has it.
            Site.Body under = site.site.bodies.values().stream().filter(b -> carries(b, BlockPos.containing(hook.from()).below())).findFirst().orElse(null);
            if (under != null) {
                act(() -> run.teleport(me(), site.site.world(site.site.hooks.stream().filter(h -> h.anchors().stream().anyMatch(a -> carries(under, a))).findFirst().orElseThrow().from()), 0));
                until("the platform to start from", 800, () -> site.bodyId(under.id()) != null
                        && SableBridge.position(site.level, site.bodyId(under.id())).distanceTo(KinematicMover.home(site.level, site.bodyId(under.id()))) < 0.25);
            }
            act(() -> {
                run.teleport(me(), site.site.world(hook.from()), 0);
                holdHookshot();
            });
            waitTicks(under == null ? 30 : 6);
            boolean first = true;
            for (BlockPos anchor : hook.anchors()) {
                Site.Body on = site.site.bodies.values().stream().filter(b -> carries(b, anchor)).findFirst().orElse(null);
                java.util.function.Supplier<Vec3> at = () -> {
                    Vec3 centre = site.site.world(Vec3.atCenterOf(anchor));
                    UUID id = on == null ? null : site.bodyId(on.id());
                    return id == null ? centre : centre.add(SableBridge.position(site.level, id).subtract(KinematicMover.home(site.level, id)));
                };
                if (on != null) {
                    // As a player would: go when it has just come in, not when it is about to leave.
                    if (early) until("the platform to leave", 800, () -> site.bodyId(on.id()) != null && at.get().distanceTo(site.site.world(Vec3.atCenterOf(anchor))) > 1);
                    until("the platform with the anchor", 800, () -> site.bodyId(on.id()) != null && at.get().distanceTo(site.site.world(Vec3.atCenterOf(anchor))) < 0.4);
                }
                PlaygroundSelfTest.aimAt = () -> at.get();
                waitTicks(first ? 6 : 4);
                PlaygroundSelfTest.holdUse = false;
                waitTicks(first ? 0 : 9);
                PlaygroundSelfTest.holdUse = true;
                if (early) {
                    until("the pull to " + hook.id(), 100, () -> com.killclaude.items.tool.HookMotion.chest(me()).distanceTo(at.get()) < 4);
                    PlaygroundSelfTest.holdUse = false;
                    PlaygroundSelfTest.aimAt = null; // or it turns round as it flies past, and back is forward
                    PlaygroundSelfTest.holdBack = true;
                    until("landing from " + hook.id(), 100, () -> me().onGround());
                    PlaygroundSelfTest.holdBack = false;
                    waitTicks(5);
                    continue;
                }
                waitTicks(on == null ? 34 : 60);
                act(() -> {
                    double left = com.killclaude.items.tool.HookMotion.chest(me()).distanceTo(at.get());
                    check(left < 2.4, "hook " + hook.id() + ": " + String.format("%.1f", left) + " short of anchor " + anchor.toShortString());
                });
                if (on != null) {
                    // Hanging, so no waiting for the view to settle.
                    RoomShots.pendingShot = Path.of(System.getProperty("killclaude.bake.review", "build/room-review"), "runs", "hook_" + hook.id() + ".png");
                    waitTicks(8);
                }
                first = false;
            }
            PlaygroundSelfTest.holdUse = false;
            PlaygroundSelfTest.aimAt = null;
            waitTicks(30);
            act(() -> {
                Vec3 stands = me().position().subtract(site.site.world(Vec3.ZERO));
                boolean there = Math.abs(stands.y - hook.land().getY()) < 1.1 && stands.subtract(Vec3.atBottomCenterOf(hook.land())).horizontalDistance() < 5
                        || !site.site.volume.isOpen(hook.land().getX(), hook.land().getY() - 1, hook.land().getZ()) && SableBridge.bodyUnder(me()) != null;
                check(there, "hook " + hook.id() + " ends at " + stands + ", not at " + hook.land().toShortString());
                log("  hooked across {}{}, standing at {}", hook.id(), early ? " letting go early" : "", stands);
            });
        }
        follow = true;
        act(() -> server.tickRateManager().setTickRate(TICK_RATE));
    }

    private static boolean carries(Site.Body body, BlockPos pos) {
        return new net.minecraft.world.phys.AABB(Vec3.atLowerCornerOf(body.from()), Vec3.atLowerCornerOf(body.to().offset(1, 1, 1))).contains(Vec3.atCenterOf(pos));
    }

    /** The Greenhouse's three flowers: finds the lit valves, swims to the bloom on real keys, hits it, and wins the fight that follows. */
    private static void garden(Run run, LiveSite site) {
        var garden = GardenLessons.of(site);
        List<Site.Interact> valves = site.site.interacts.stream().filter(i -> i.id().startsWith("garden_valve")).toList();
        act(() -> run.teleport(me(), site.site.world(site.site.arrivals.get("boss_greenhouse").pos()), 0));
        for (int lesson = 0; lesson < 3; lesson++) {
            int n = lesson;
            until("flower " + (n + 1) + " to be thirsty", 400, () -> garden.thirsty() != null && !garden.thirsty().isSpent());
            var flower = on(garden::thirsty);
            act(() -> {
                run.teleport(me(), flower.position().add(0, 2.2, 1), 0);
                Combat.api().damage(DamageEvent.of(me(), flower, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 50).noCrit().hitStop(0));
            });
            check(on(() -> garden.thirsty() == flower), "a flower opened without water");
            PlaygroundSelfTest.aimAt = () -> flower.position().add(0, 4, 0);
            act(() -> run.teleport(me(), garden.lookOut(n), 0));
            waitTicks(60);
            quick("lesson_" + (n + 1) + "_dry");
            int turns = 0, began = ticks;
            boolean shown = false;
            while (on(() -> garden.thirsty() == flower)) {
                if (ticks - began > 1600) throw new Failed("flower " + (n + 1) + " never opens: " + on(() -> flower.getEnemyState() + ", me " + me().position().subtract(flower.position())));
                if (on(flower::getEnemyState) == com.killclaude.enemy.EnemyState.OPEN) {
                    PlaygroundSelfTest.aimAt = flower::heart;
                    // The game runs faster than the robot swims here. The whole way is swum at the Gardener.
                    if (on(() -> me().position().distanceTo(flower.heart()) > 6)) {
                        act(() -> run.teleport(me(), flower.position().add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(flower.getYRot()).scale(5)).add(0, 2.5, 0), 0));
                    }
                    PlaygroundSelfTest.holdJump = on(() -> me().getY() < flower.getY() + 2.6);
                    PlaygroundSelfTest.holdForward = on(() -> me().getEyePosition().distanceTo(flower.heart()) > 2.6);
                    waitTicks(2);
                    if (on(() -> me().getY() >= flower.getY() + 2 && me().getEyePosition().distanceTo(flower.heart()) < 3.2)) {
                        if (!shown) quick("lesson_" + (n + 1));
                        shown = true;
                        act(() -> Combat.api().damage(DamageEvent.of(me(), flower, KcIds.id("selftest"), DamageEvent.Kind.MELEE, 4).noCrit().hitStop(0)));
                    }
                    continue;
                }
                for (int i = 0; i < valves.size(); i++) {
                    int valve = i;
                    if (on(() -> garden.valve(valve) == com.killclaude.enemy.boss.Waterworks.Valve.RESTING)) continue;
                    act(() -> {
                        stand(site, valves.get(valve).pos().above());
                        click(site, valves.get(valve).pos());
                    });
                    turns++;
                    break;
                }
                waitTicks(20);
            }
            PlaygroundSelfTest.holdJump = PlaygroundSelfTest.holdForward = false;
            PlaygroundSelfTest.aimAt = null;
            log("  flower {} opened after {} clicks, in {} s", n + 1, turns, (ticks - began) / 20);
            check(turns >= (n == 0 ? 1 : 2), "flower " + (n + 1) + " opened after " + turns + " clicks");
            if (n == 2) return;
            until("the water to run out", 200, () -> garden.leftWet().isEmpty());
            String fight = com.killclaude.rooms.content.onboarding.built.greenhouse.GardenLessons.FIGHTS.get(n);
            slay("terraces/" + fight, run, site, () -> site.isCleared(fight));
        }
    }

    /** A tap at the surface of the pond jumps off it, and the next one in the air is the double jump. Needs the game at its own speed. */
    private static void offWater(Run run, LiveSite site) {
        Vec3 bank = site.site.world(site.site.arrivals.get("boss_greenhouse").pos());
        double[] high = new double[3];
        for (int time = 0; time < 3; time++) {
            act(() -> run.teleport(me(), bank.add(6.5, -1.3, 12), 0));
            waitTicks(10);
            PlaygroundSelfTest.holdJump = true;
            until("the pond's surface", 100, () -> me().getY() > bank.y - 1.6);
            waitTicks(30);
            PlaygroundSelfTest.holdJump = false;
            waitTicks(3);
            for (int t = 0; t < 34; t++) {
                PlaygroundSelfTest.holdJump = t < 4 || time > 0 && t >= 9 && t < 13;
                waitTicks(1);
                high[time] = Math.max(high[time], on(() -> me().getY()) - bank.y);
            }
            PlaygroundSelfTest.holdJump = false;
        }
        log("  off the water: feet {} above the bank, with a double jump {} and {}", String.format(java.util.Locale.ROOT, "%.2f", high[0]),
                String.format(java.util.Locale.ROOT, "%.2f", high[1]), String.format(java.util.Locale.ROOT, "%.2f", high[2]));
        check(high[0] > 0.4, "a jump off the water doesn't reach the bank: " + high[0]);
        check(Math.min(high[1], high[2]) > high[0] + 0.5, "no double jump after a jump off the water: " + java.util.Arrays.toString(high));
    }

    /** Pushes a crate onto the first plate with the same shove a walking player gives it, leaves it there and goes through the door it holds open. */
    private static void crate(LiveSite site) {
        act(() -> stand(site, new BlockPos(0, 1, 24)));
        until("the crates", 200, () -> site.bodyId("p1_a") != null);
        waitTicks(20);
        Vec3 plate = site.site.world(Vec3.atBottomCenterOf(new BlockPos(0, 1, 35)));
        until("a crate on the plate", 600, () -> {
            UUID crate = site.bodyId("p1_a");
            Vec3 at = SableBridge.position(site.level, crate), v = SableBridge.velocity(site.level, crate);
            Vec3 way = new Vec3(plate.x - at.x, 0, plate.z - at.z);
            if (way.length() > 0.3 && v.horizontalDistance() < 2) SableBridge.addVelocity(site.level, crate, way.normalize().scale(0.6));
            return site.level.getBlockState(site.site.world(new BlockPos(0, 1, 44))).isAir();
        });
        log("  a crate holds the plate down, and the door is open");
        // The crate stays where it is. Only somebody going through makes the door stay open for good.
        check(on(() -> !site.facts().has("plate", "plate")), "the first plate is down for good before anyone went through its door");
        act(() -> stand(site, new BlockPos(0, 1, 45)));
        until("the door to stay open", 100, () -> site.facts().has("plate", "plate"));

        // One on the ferry, over, and see whether it is still aboard.
        act(() -> stand(site, new BlockPos(0, 4, 98)));
        until("the ferry", 200, () -> site.bodyId("ferry") != null && site.bodyId("p3_a") != null);
        until("a crate on the ferry", 1200, () -> {
            UUID crate = site.bodyId("p3_a"), ferry = site.bodyId("ferry");
            Vec3 at = SableBridge.position(site.level, crate), deck = SableBridge.position(site.level, ferry), v = SableBridge.velocity(site.level, crate);
            Vec3 home = KinematicMover.home(site.level, ferry);
            boolean docked = home != null && deck.distanceTo(home) < 0.4;
            Vec3 goal = docked || at.z > site.site.world(new Vec3(0, 0, 102)).z ? deck : site.site.world(new Vec3(0.5, 4, 99.5));
            Vec3 way = new Vec3(goal.x - at.x, 0, goal.z - at.z);
            if (way.length() > 0.8 && v.horizontalDistance() < 2) SableBridge.addVelocity(site.level, crate, way.normalize().scale(0.6));
            return new Vec3(deck.x - at.x, 0, deck.z - at.z).length() < 1.5 && !docked && deck.distanceTo(home) > 1;
        });
        waitTicks(120);
        double gap = on(() -> SableBridge.position(site.level, site.bodyId("p3_a")).distanceTo(SableBridge.position(site.level, site.bodyId("ferry"))));
        check(gap < 4, "the crate did not stay on the ferry: " + gap + " away");
        log("  the ferry carries a crate ({} from its middle)", String.format("%.1f", gap));
    }

    /** Every driven body near its path. Visits each one, so its chunk is awake. */
    private static void platforms(LiveSite site) {
        for (Site.Body body : site.site.bodies.values()) {
            if (body.path() == null) continue;
            act(() -> {
                // One with an anchor on it hangs over nothing: watch it from where you hook it.
                Site.Hook seen = site.site.hooks.stream().filter(h -> h.anchors().stream().anyMatch(a -> carries(body, a))).findFirst().orElse(null);
                BlockPos c = seen != null ? BlockPos.containing(seen.from()) : new BlockPos((body.from().getX() + body.to().getX()) / 2, body.to().getY() + 1, body.from().getZ() - 2);
                stand(site, c);
            });
            // Bodies are built once their chunks tick, and those load in real time however fast the ticks run.
            for (int i = 0; i < 20 && on(() -> site.bodyId(body.id()) == null); i++) waitTicks(20);
            waitTicks(60);
            act(() -> {
                UUID real = site.bodyId(body.id());
                if (real == null) {
                    problem(site.site.id + ": platform " + body.id() + " is not there");
                    return;
                }
                Vec3 at = SableBridge.position(site.level, real), want = KinematicMover.target(site.level, real);
                if (LAPS > 0 && at != null && want != null && at.distanceTo(want) > 0.15) log("    {} off by {}", body.id(), at.distanceTo(want));
                // One that tips goes down with whatever lies on it.
                double off = site.memory().containsKey("deck_" + body.id()) ? 1.5 : 0.5;
                if (at == null || want == null || at.distanceTo(want) > off) problem(site.site.id + ": platform " + body.id() + " is at " + at + ", should be at " + want);
            });
        }
    }

    static void fights(Run run, LiveSite site, java.util.function.Predicate<Site.Fight> which) {
        for (Site.Fight fight : site.site.fights) {
            if (!which.test(fight) || site.isCleared(fight.id())) continue;
            if (CARD != Card.LAST_BET) card();
            if (fight.trigger().minX > -900) {
                act(() -> {
                    BlockPos spot = spotIn(site.site, fight);
                    run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(spot)), 0);
                });
                try {
                    until(site.site.id + "/" + fight.id() + " to start", 600, () -> {
                        // Something else may have moved the player first: a platform, or the end of another fight.
                        Vec3 spot = site.site.world(Vec3.atBottomCenterOf(spotIn(site.site, fight)));
                        boolean on = site.fighting(fight.id()) || site.isCleared(fight.id());
                        if (!on && ticks % 40 == 0) run.teleport(me(), spot, 0);
                        return on;
                    });
                } catch (Failed e) {
                    throw new Failed(e.getMessage() + "; standing at " + on(() -> me().position().subtract(site.site.world(Vec3.ZERO))) + ", trigger " + fight.trigger());
                }
            }
            slay(site.site.id + "/" + fight.id(), run, site, () -> site.isCleared(fight.id()));
        }
    }

    /** Says yes to whatever the director offers. When the run is about one card, waits a moment for it first. */
    private static void card() {
        // He only speaks to people who stand on the ground, and two clients can't follow a fast server.
        boolean slow = GUEST && CARD != null;
        float fast = on(() -> server.tickRateManager().tickrate());
        if (slow) act(() -> server.tickRateManager().setTickRate(20));
        answer();
        if (slow) act(() -> server.tickRateManager().setTickRate(fast));
    }

    private static void answer() {
        // A dare is on without a yes.
        boolean waits = CARD != null && CARD != Card.DARE;
        for (int i = 0; i < (waits ? 15 : 1); i++) {
            boolean taken = on(() -> {
                Director director = Directors.last();
                Entity note = director == null ? null : director.note(me());
                // The robot may have been carried off since.
                if (note == null || note.distanceTo(me()) > 4) return false;
                check(me().hasLineOfSight(note), "a note out of sight");
                Vec3 middle = note.getBoundingBox().getCenter();
                PlaygroundSelfTest.aimAt = () -> middle;
                return true;
            });
            if (taken) {
                waitTicks(20);
                if (cards++ == 0) picture(CARD == null ? "note" : "note_" + CARD.id());
                // A real click, with whatever is in the hand.
                clickUse = true;
                waitTicks(20);
                PlaygroundSelfTest.aimAt = null;
                check(on(() -> Directors.last().note(me()) == null), "the click did not reach the note");
                // What everybody is asked waits for the friend too.
                if (GUEST) act(() -> {
                    Entity still = friend() == null ? null : Directors.last().note(friend());
                    check(CARD == null || !CARD.asksEveryone() || friend().isSpectator() || still != null, "one yes was enough for two");
                    if (still != null) friend().interactOn(still, InteractionHand.MAIN_HAND);
                });
                return;
            }
            if (waits) waitTicks(20);
        }
        if (waits) log("  no note came; on the ground {}, in {}", on(() -> me().onGround()), on(() -> me().position()));
    }

    private static BlockPos spotIn(Site site, Site.Fight fight) {
        Reachable reach = new Reachable(site);
        Vec3 c = fight.trigger().getCenter();
        for (int r = 0; r < 12; r++) {
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(c.x - r, fight.trigger().minY, c.z - r), BlockPos.containing(c.x + r, fight.trigger().maxY - 1, c.z + r))) {
                if (fight.trigger().contains(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5) && reach.standable(p.getX(), p.getY(), p.getZ())) return p.immutable();
            }
        }
        throw new Failed("nowhere to stand in fight " + fight.id());
    }

    /** Kills whatever comes until {@code done}, a few hits a second. */
    static void slay(String what, Run run, LiveSite site, BooleanSupplier done) {
        int start = ticks;
        int[] seen = {0};
        while (!on(done::getAsBoolean)) {
            if (ticks - start > 3000) throw new Failed(what + " never ends; alive: " + on(() -> describe(site) + " fights " + site.describeFights() + ", player at " + me().position().subtract(site.site.world(Vec3.ZERO))));
            act(() -> {
                for (Entity e : List.copyOf(enemies(site.level))) {
                    if (e.tickCount < 40) continue;
                    seen[0]++;
                    if (e instanceof com.killclaude.enemy.boss.BossEntity boss && !boss.isDown()) {
                        boss.forceDown();
                        continue;
                    }
                    // Nothing hurts a Stub in the ground. The robot takes it by the handle, as Tool Use and the Hookshot do.
                    if (e instanceof com.killclaude.enemy.StubEntity stub && !stub.isPulled()) {
                        stub.pull(me());
                        continue;
                    }
                    // The robot never walks round anybody, and a Linter alone with it would turn its shield to it for ever.
                    // Nor does it aim at a Captcha's panels.
                    DamageEvent.Kind kind = e instanceof com.killclaude.enemy.LinterEntity || e instanceof com.killclaude.enemy.CaptchaEntity ? DamageEvent.Kind.AREA : DamageEvent.Kind.MELEE;
                    Combat.api().damage(DamageEvent.of(me(), (net.minecraft.world.entity.LivingEntity) e, KcIds.id("selftest"), kind, 30).noCrit().hitStop(0));
                }
            });
            waitTicks(8);
        }
        log("  {} over in {} s of game time", what, (ticks - start) / 20);
        check(seen[0] > 0, what + " had no enemies");
    }

    static List<Entity> enemies(ServerLevel level) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : level.getAllEntities()) if (e instanceof KcEnemy enemy && e.isAlive() && !enemy.isSpent()) out.add(e);
        return out;
    }

    private static String describe(LiveSite site) {
        StringBuilder out = new StringBuilder();
        for (Entity e : enemies(site.level)) {
            out.append(e.getType().toShortString()).append(' ').append(e.blockPosition().subtract(site.site.origin).toShortString());
            if (e instanceof com.killclaude.enemy.boss.BossEntity boss) out.append(" round ").append(boss.round()).append(' ').append(boss.getEnemyState()).append(" health ").append(Math.round(boss.getHealth()));
            out.append("; ");
        }
        return out.toString();
    }

    private static void chests(Run run, LiveSite site) {
        for (Site.Chest chest : site.site.chests) {
            if (chest.poi() != null && !run.livePoi(chest.poi()) || chest.id().startsWith("drop") || chest.id().startsWith("greenhouse")) continue;
            act(() -> stand(site, chest.pos().above()));
            waitTicks(6);
            act(() -> {
                click(site, chest.pos());
                var entity = site.level.getBlockEntity(site.site.world(chest.pos()));
                boolean loot = entity instanceof net.minecraft.world.Container c && !c.isEmpty();
                check(loot, site.site.id + ": chest " + chest.id() + " is empty or missing");
            });
        }
        for (Site.Supply supply : site.site.supplies) {
            // Standing there would start the fights of a branch nobody has been to.
            if (supply.id().startsWith("drop") || supply.id().startsWith("greenhouse")) continue;
            BlockPos at = site.site.world(supply.pos());
            act(() -> stand(site, supply.pos().above()));
            waitTicks(6);
            act(() -> {
                var before = site.level.getBlockState(at);
                check(!before.isAir(), site.site.id + ": supply " + supply.id() + " is missing");
                party().forEach(p -> site.use(p, at));
                if (supply.kind() == Site.SupplyKind.SUPPLY) {
                    // A ghost gets nothing. In a branch without a boss one stays a ghost until the wool is taken.
                    party().stream().filter(p -> !p.isSpectator()).forEach(p -> emptied(site, "supply." + supply.id(), p));
                    return;
                }
                // Once everyone had theirs, it is empty and looks different.
                check(!site.level.getBlockState(at).equals(before), site.site.id + ": supply " + supply.id() + " gave nothing");
            });
        }
    }

    /** In The Sandbox it comes up on a turtle's back, and then it is on its way. */
    static void openBigChest(Run run) {
        until("the big chest", 900, () -> run.hub().loot().bigChest() != null);
        act(() -> {
            var chests = run.hub().loot().chests();
            chests.use(me(), chests.spot("big_chest"));
        });
    }

    private static String bigChest(Run run) {
        var chests = run.hub().loot().chests();
        return chests.left(chests.spot("big_chest"), me().getUUID()).toString();
    }

    /** There is something of their own in this chest, and they take it with them. */
    private static void emptied(LiveSite site, String id, ServerPlayer who) {
        var chests = site.loot().chests();
        var spot = chests.spot(id);
        check(!chests.left(spot, who.getUUID()).isEmpty(), site.site.id + ": " + id + " has nothing for " + who.getScoreboardName());
        // Of the big one's three things they take the first, and the others go.
        ItemStack first = chests.left(spot, who.getUUID()).getFirst();
        boolean one = spot.kind().chooseOne(), fits = PackRules.hasRoom(who.getInventory(), first);
        chests.take(who, spot, one ? 0 : com.killclaude.rooms.chest.ChestUsePayload.ALL);
        com.killclaude.items.swap.Swaps.leave(who);
        List<ItemStack> left = chests.left(spot, who.getUUID());
        // With no room for the one they want, all three stay to choose from.
        if (one && !fits) log("  {}: no room for {}, and it keeps {}", id, first, left);
        check(one ? left.isEmpty() == fits : noRoom(who, left), site.site.id + ": " + id + " keeps " + left);
    }

    private static void die(Run run) {
        if (GUEST) down(friend());
        immortal = false;
        // The first death is taken back, the second is not.
        for (int i = 0; i < (GUEST ? 1 : 2); i++) {
            act(() -> me().hurt(me().damageSources().genericKill(), 10_000));
            waitTicks(70);
        }
        immortal = true;
        check(run.outcome() == Run.Outcome.WIPED, "two deaths did not end the run: " + run.outcome());
    }

    // ---- The friend ------------------------------------------------------------------------------

    static void packFriend() {
        if (!GUEST) return;
        act(() -> {
            friend().getInventory().clearContent();
            friend().getInventory().setItem(3, new ItemStack(Items.EMERALD, 5));
            friendBefore = friend().position();
        });
    }

    private static void friendHome() {
        ServerPlayer p = friend();
        check(Playground.isPlayground(p.level()) && p.position().distanceTo(friendBefore) < 1.5, "the friend is back in the wrong place: " + p.position());
        check(!p.isSpectator(), "the friend is still a ghost");
        check(p.getInventory().getItem(3).is(Items.EMERALD) && p.getInventory().items.stream().filter(i -> !i.isEmpty()).count() == 1,
                "the friend came home with " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
        check(com.killclaude.items.Tokens.balance(p) == 0, "the friend kept Tokens");
    }

    private static void down(ServerPlayer who) {
        // Nothing hurts whoever is being shown a boss coming in.
        until("the end of the boss's entrance", 1200, () -> !com.killclaude.camera.Films.shielded(who));
        // Nor whoever's game is still loading the world they were sent to, which a slow machine takes its time over.
        until("their game to have loaded the world", 1200, () -> !who.isChangingDimension());
        act(() -> who.hurt(who.damageSources().genericKill(), 10_000));
        check(on(who::isSpectator), who.getGameProfile().getName() + " did not become a ghost");
    }

    /** One of two dies: no Second Draft, no end, a ghost that can't use anything. */
    private static void ghostInside(Run run) {
        if (!ghostInside) return;
        ghostInside = false;
        ghost(run);
        waitTicks(200);
        check(on(() -> friend().isSpectator()), "the ghost came back before the boss");
    }

    private static void ghost(Run run) {
        down(friend());
        waitTicks(20);
        check(run.outcome() == null, "one death of two ended the run");
        log("  the friend is a ghost");
    }

    private record Belongings(List<String> items, int tokens, List<com.killclaude.combat.Move> moves) {
        static Belongings of(ServerPlayer p) {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) items.add(p.getInventory().getItem(i).toString());
            return new Belongings(items, com.killclaude.items.Tokens.balance(p),
                    java.util.Arrays.stream(com.killclaude.combat.Move.values()).filter(m -> com.killclaude.combat.weapon.MoveServer.has(p, m)).toList());
        }

        /** Everything the other has, and maybe more. */
        boolean has(Belongings other) {
            java.util.Map<String, Integer> mine = count(), theirs = other.count();
            return tokens >= other.tokens && moves.equals(other.moves) && theirs.entrySet().stream().allMatch(e -> mine.getOrDefault(e.getKey(), 0) >= e.getValue());
        }

        private java.util.Map<String, Integer> count() {
            java.util.Map<String, Integer> out = new java.util.TreeMap<>();
            for (String item : items) {
                String[] parts = item.split(" ", 2);
                out.merge(parts[1], Integer.parseInt(parts[0]), Integer::sum);
            }
            return out;
        }

        /** The wools stay in their layer, and so do the Tokens. */
        static Belongings withoutWools(ServerPlayer p) {
            Belongings all = of(p);
            return new Belongings(all.items().stream().map(i -> i.contains("_wool") ? net.minecraft.world.item.ItemStack.EMPTY.toString() : i).toList(), 0, all.moves());
        }
    }

    /** One in a branch, one outside: each still sees where the other is. */
    private static void apart(Run run) {
        String slot = run.dealt().entrySet().stream().filter(e -> !Wings.get(e.getValue()).building()).map(java.util.Map.Entry::getKey).findFirst().orElse(null);
        if (slot == null) return;
        follow = false;
        Vec3 door = run.hub().site.world(run.hub().site.labels.get("gate_" + slot));
        check(friendSeen(me(), friend(), false).distanceTo(on(() -> friend().position())) < 3, "a friend next to you is marked somewhere else");
        act(() -> run.travel(run.hub(), "wing:" + slot, List.of(friend())));
        waitTicks(20);
        check(friendSeen(me(), friend(), true).distanceTo(door) < 0.1, "a friend in a branch is not shown at its door");
        check(friendSeen(friend(), me(), true).distanceTo(on(() -> friend().position())) < 200, "from inside a branch the way to the friend is not one of its doors");
        act(() -> me().teleportTo(me().serverLevel(), door.x, door.y, door.z + 14, java.util.Set.of(), 180, 0));
        waitTicks(60);
        picture("apart");
        RoomShots.bigMap = true;
        waitTicks(40);
        picture("apart_map");
        RoomShots.bigMap = false;
        waitTicks(5);
        act(() -> run.travel(run.siteOf(friend()), "back", List.of(friend())));
        waitTicks(20);
        friendSeen(me(), friend(), false);
        follow = true;
        log("  apart and together again");
    }

    private static Vec3 friendSeen(ServerPlayer by, ServerPlayer who, boolean away) {
        var entry = on(() -> com.killclaude.run.Locator.entriesFor(by).stream().filter(e -> who.getUUID().equals(e.profile())).findFirst().orElse(null));
        if (entry == null || entry.away() != away) throw new Failed("a friend " + (away ? "elsewhere" : "here") + " is marked as " + entry);
        return new Vec3(entry.x(), entry.y(), entry.z());
    }

    /** The friend's connection goes, and they join again: everything they had, next to the party, and paid for what they missed. */
    private static void dropOut(Run run) {
        act(() -> {
            com.killclaude.items.Hearts.addContainer(friend());
            friend().getInventory().add(new ItemStack(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.SKIP_CONNECTION)));
        });
        waitTicks(5);
        Belongings had = on(() -> Belongings.of(friend()));
        float most = on(() -> friend().getMaxHealth());
        cut();
        waitTicks(5);
        check(on(() -> run.party().size()) == 1 && run.outcome() == null, "the run did not go on without the friend");
        act(() -> run.pay(com.killclaude.run.RunEvent.Pay.TEST, 7, Component.literal("a test")));
        until("the friend to come back", 80 * 90, () -> friend() != null && run.has(friend()));
        waitTicks(40);
        Belongings has = on(() -> Belongings.of(friend()));
        check(has.items().equals(had.items()), "the friend came back with " + has.items() + ", not " + had.items());
        check(has.tokens() == had.tokens() + 7, "the friend came back with " + has.tokens() + " Tokens, not " + (had.tokens() + 7));
        check(has.moves().equals(had.moves()), "the friend came back with the moves " + has.moves() + ", not " + had.moves());
        check(on(() -> friend().getMaxHealth()) == most, "the friend came back without the heart container");
        check(on(() -> friend().position().distanceTo(me().position())) < 3, "the friend came back somewhere else");
        log("  the friend dropped out and came back with everything");
    }

    /** The friend in everything that shows on the body, on the host's screen. */
    private static void wears(Run run) {
        follow = false;
        act(() -> {
            for (var passive : com.killclaude.items.Passive.values()) friend().getInventory().add(new ItemStack(com.killclaude.items.ItemModule.item(passive)));
            BlockPos spot = run.hub().site.monument.get(1).offset(0, -1, 4);
            stand(run.hub(), spot);
            run.teleport(friend(), run.hub().site.world(Vec3.atBottomCenterOf(spot.offset(0, 0, 3))), 180);
            me().setXRot(5);
        });
        waitTicks(100);
        List<Integer> seen = wornOnScreen.apply(friend);
        long kinds = seen.stream().filter(n -> n > 0).count();
        check(kinds > 5, "the host sees the friend wearing " + kinds + " kinds");
        shot("friend_wears");
        log("  the host sees {} kinds of passive on the friend", kinds);
        follow = true;
    }

    static void cut() {
        ServerPlayer gone = on(RunSelfTest::friend);
        act(() -> gone.connection.disconnect(Component.literal("robot: the line went dead")));
        until("the line to go dead", 200, () -> friend() != gone);
    }

    private static void waitForFriend(Run run) {
        until("the friend to come back", 80 * 90, () -> friend() != null && run.has(friend()));
        waitTicks(20);
    }

    private static boolean together(Run run) {
        return on(() -> run.siteOf(friend()) == run.siteOf(me()) && friend().position().distanceTo(me().position()) < 4);
    }

    /** In a branch, in a fight, as a ghost, on the ride to the finale and in the finale itself. */
    private static void dropsEverywhere() {
        String map = Levels.mainAreas().get(0);
        long seed = SEED;
        while (!Layers.ofMap(map).deal(Levels.get(map).join().slots, seed).containsValue("containment")) seed++;
        Run run = startParty(seed);
        LiveSite site = run.sites().stream().filter(s -> s.site.id.equals("containment")).findFirst().orElseThrow();
        // The party goes into a branch while the friend is out.
        doorTried = true;
        cut();
        enter(run, run.dealt().entrySet().stream().filter(e -> e.getValue().equals("containment")).findFirst().orElseThrow().getKey(), site);
        waitForFriend(run);
        check(together(run) && !friend().isSpectator(), "back after the party entered a branch: not beside them and alive");
        log("  out in the main area, back in the branch");

        List<Site.Fight> fights = site.site.fights.stream().filter(f -> f.trigger().minX > -900).toList();
        Site.Fight first = fights.get(0), second = fights.get(1);
        act(() -> run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(spotIn(site.site, first))), 0));
        until("the first fight", 600, () -> site.fighting(first.id()));
        waitTicks(20);
        cut();
        waitForFriend(run);
        check(on(() -> site.fighting(first.id()) && friend().isSpectator()), "back in the middle of a fight: not a ghost");
        slay("the fight they left", run, site, () -> site.isCleared(first.id()));
        waitTicks(5);
        check(together(run) && !friend().isSpectator(), "the end of the fight did not bring them back to life");
        log("  out in a fight, a ghost until it was won");

        down(friend());
        cut();
        waitForFriend(run);
        check(on(() -> friend().isSpectator()), "leaving as a ghost brought them back to life");
        log("  out as a ghost, back as a ghost");
        // And out as a ghost while the room is cleared.
        act(() -> run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(spotIn(site.site, second))), 0));
        until("the second fight", 600, () -> site.fighting(second.id()));
        turnAway = true;
        cut();
        slay("the fight they missed", run, site, () -> site.isCleared(second.id()));
        turnAway = false;
        waitForFriend(run);
        check(on(() -> friend().isSpectator()), "a cleared room brought back a ghost");
        Site.Fight boss = fights.stream().filter(f -> site.site.bosses.containsKey(f.id())).findFirst().orElseThrow();
        act(() -> run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(spotIn(site.site, boss))), 0));
        until("the boss", 600, () -> site.fighting(boss.id()));
        waitTicks(5);
        check(together(run) && !friend().isSpectator(), "the boss did not bring the ghost back");
        log("  out as a ghost, still one after a cleared room, back alive for the boss");
        act(RunManager::quit);
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(20);
        act(RunSelfTest::friendHome);

        packFriend();
        Component refused = on(() -> RunManager.startTrial(server, party(), map, null, Run.Trial.FINALE));
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run last = RunManager.current();
        LiveSite hub = last.hub();
        act(() -> server.tickRateManager().setTickRate(20));
        ring(hub);
        follow = false;
        waitTicks(10);
        cut();
        waitForFriend(last);
        double depth = on(() -> friend().getY() - me().getY());
        check(!friend().isSpectator() && Math.abs(depth) < 1.5, "back on the ride down: " + depth + " above the party");
        log("  out on the ride down, back on it: {} before the fight", hub.fighting(Run.EXAM) ? "not" : "still");
        until("the finale", hub.site.examDelay, () -> hub.fighting(Run.EXAM));
        waitTicks(40);
        check(together(last) || on(() -> friend().getY() < hub.site.origin.getY() + 49), "the friend is not in the arena");
        act(() -> server.tickRateManager().setTickRate(TICK_RATE));
        cut();
        waitForFriend(last);
        check(on(() -> friend().isSpectator()) && last.outcome() == null, "back in the finale: not a ghost");
        slay("the finale", last, hub, () -> last.outcome() != null);
        check(last.outcome() == Run.Outcome.WON && on(() -> !friend().isSpectator()), "the friend is not there for the win");
        log("  out in the finale, there again for the win");
        until("the way home", 600, () -> RunManager.current() == null);
        waitTicks(20);
        act(RunSelfTest::friendHome);
        follow = true;
    }

    /** Runs that hang on one player whose connection is bad. */
    private static void lastOneStanding() {
        // Practice, because it has no save to go back to: any other run is saved from its first second.
        // Back in time: the run is still there, and so is their life.
        Run run = joined(() -> RunManager.startTrial(server, party(), Levels.mainAreas().get(0), null, Run.Trial.MOVES));
        // The wait is counted in ticks, and a client needs real seconds to join.
        act(() -> server.tickRateManager().setTickRate(20));
        down(me());
        cut();
        waitTicks(20);
        check(run.outcome() == null, "the run ended before the friend could come back");
        until("the friend to come back", 80 * 90, () -> friend() != null && run.has(friend()));
        waitTicks(20);
        check(run.outcome() == null && on(() -> !friend().isSpectator()), "the friend came back too late or as a ghost");
        act(() -> server.tickRateManager().setTickRate(TICK_RATE));
        // Never back: ghosts are not left waiting for ever. The main area may have brought the host back meanwhile.
        if (on(() -> !me().isSpectator())) down(me());
        turnAway = true;
        cut();
        until("the end of a run with only ghosts", 20 * 60, () -> run.outcome() == Run.Outcome.WIPED);
        until("the way home", 400, () -> RunManager.current() == null);
        check(on(() -> !me().isSpectator() && Playground.isPlayground(me().level())), "the host did not get home");
        turnAway = false;
        until("the friend after the run", 80 * 90, () -> friend() != null && Playground.isPlayground(friend().level()));
        waitTicks(40);
        act(RunSelfTest::friendHome);
        log("last one standing: done");
        // The same with something saved: that was a lost connection and no defeat, so the ghost goes back to the save.
        Run saved = startParty(SEED + 502);
        combatShrine(saved, false);
        until("a moment to save", 600, saved::saveNow);
        saved();
        down(me());
        turnAway = true;
        cut();
        until("the way back to the save", 20 * 60 + 4000, () -> RunManager.current() != null && RunManager.current() != saved && me().level().dimension() == KcIds.RUN);
        turnAway = false;
        Run back = RunManager.current();
        check(saved.outcome() == Run.Outcome.LEFT && back.id().equals(saved.id()), "only ghosts left: " + saved.outcome() + ", and then another run");
        check(on(() -> !me().isSpectator()), "the host is still a ghost after going back");
        check(on(() -> back.away().equals(java.util.Set.of(friend))), "nobody waits for the friend: " + back.away());
        waitForFriend(back);
        check(on(() -> !friend().isSpectator() && back.party().size() == 2), "the friend did not find the way into the run that went back");
        act(RunManager::quit);
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(20);
        act(RunSelfTest::friendHome);
        log("only a ghost left, back to the save: done");
        // Both dead is dead.
        Run second = startParty(SEED + 501);
        down(friend());
        down(me());
        check(second.outcome() == Run.Outcome.WIPED, "two ghosts did not end the run");
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(20);
        act(RunSelfTest::friendHome);
    }

    private static Run startParty(long seed) {
        return joined(() -> RunManager.start(server, party(), MAP.isEmpty() ? Levels.mainAreas().get(0) : MAP, seed, null));
    }

    private static Run joined(java.util.function.Supplier<Component> start) {
        packFriend();
        Component refused = on(start);
        if (refused != null) throw new Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(20);
        return RunManager.current();
    }

    private static void after(String map, long seed, ItemStack marker, Vec3 before, Run.Outcome want, Run run, int breaks) {
        until("the way home", 1400, () -> RunManager.current() == null);
        waitTicks(10);
        check(run.outcome() == want, "the run ended " + run.outcome() + ", not " + want);
        director(want);
        if (MOVES.equals("lend")) lending(run, false);
        for (Move move : Move.values()) check(!on(() -> MoveServer.has(me(), move)), "still has " + move + " after the run");
        ToldCheck.problems(run, FINALE.isEmpty()).forEach(RunSelfTest::problem);
        FollowerCheck.problems(run).forEach(RunSelfTest::problem);
        StatsCheck.problems(run, breaks, 0).forEach(RunSelfTest::problem);
        home(run, marker, before);
        log("run on {} seed {} over: {} after {} s", map, seed, run.outcome(), run.ticks() / 20);
    }

    /** Everything is as it was before the run, outside and in its levels. */
    private static void home(Run run, ItemStack marker, Vec3 before) {
        act(() -> {
            check(Playground.isPlayground(me().level()), "not back in the playground");
            check(me().position().distanceTo(before) < 1.5, "back in the wrong place: " + me().position());
            check(!me().isSpectator(), "still a ghost");
            check(ItemStack.matches(me().getInventory().getItem(5), marker), "the inventory did not come back");
            int things = 0;
            for (int i = 0; i < me().getInventory().getContainerSize(); i++) if (!me().getInventory().getItem(i).isEmpty()) things++;
            check(things == 1, things - 1 + " run items came home");
            if (GUEST) friendHome();
            ServerLevel level = server.getLevel(KcIds.RUN);
            int left = 0;
            for (Entity e : level.getAllEntities()) if (!(e instanceof Player)) left++;
            check(left == 0, left + " entities left in the levels");
            check(SableBridge.count(level) == 0, SableBridge.count(level) + " bodies left in the levels");
            for (LiveSite site : run.sites()) {
                SiteStamper again = new SiteStamper(level, site.site);
                again.work(Long.MAX_VALUE);
                check(again.changed() == 0, site.site.id + ": " + again.changed() + " blocks were not put back, such as " + again.firstChange());
            }
        });
    }

    /** The live director saw the run as it was. What its brain did shows in the checks after it: nothing may be left behind. */
    private static void director(Run.Outcome want) {
        Director director = Directors.last();
        if (director == null) {
            problem("the run had no director");
            return;
        }
        Watcher saw = director.watcher;
        int wools = want == Run.Outcome.WON ? 2 : 1;
        check(saw.count(Kind.ARRIVED) == (GUEST ? 2 : 1) && saw.count(Kind.WOOL) == wools && saw.count(Kind.PLACED) == wools, "the director saw " + saw.count(Kind.ARRIVED) + " arrive, "
                + saw.count(Kind.WOOL) + " wools taken and " + saw.count(Kind.PLACED) + " placed");
        check(saw.count(want == Run.Outcome.WON ? Kind.WON : Kind.WIPED) == 1, "the director missed how it ended");
        // A trial of the finale alone has no branches to fight through and opens no chests.
        boolean whole = FINALE.isEmpty();
        if (whole) check(saw.count(Kind.FIGHT_WON) >= Math.max(1, 2 - games) && saw.count(Kind.FIGHT) >= saw.count(Kind.FIGHT_WON), "the director saw " + saw.count(Kind.FIGHT) + " fights and "
                + saw.count(Kind.FIGHT_WON) + " wins");
        if (want == Run.Outcome.WON) check(saw.count(Kind.FINALE) == 1 && (!whole || saw.count(Kind.CHEST) > 0), "the director missed the finale or the chests");
        check(CARD != null || director.played() <= Card.PLAYS, "the director played " + director.played() + " cards");
        int won = director.count(Kind.BET_WON), lost = director.count(Kind.BET_LOST), traded = director.count(Kind.TRADED);
        log("director's cards: {} bets won, {} lost, {} trades, {} let go", won, lost, traded, director.count(Kind.LET_GO));
        if (CARD == Card.DARE) check(won > 0, "no bet was won");
        if (CARD == Card.RIVAL) check(director.count(Kind.RIVAL_DOWN) > 0, "no rival came");
        if (CARD == Card.HOUSE_RULE) check(director.count(Kind.RULES_DONE) > 0, "no fight went by his rules");
        if (CARD == Card.SWAP) check(traded > 0, "nothing was traded");
        if (CARD != null && CARD != Card.LAST_BET) check(director.played() > 1, "the card came " + director.played() + " times");
        if (Directors.mode() == Directors.Mode.PRETEND) {
            check(director.answers() > (whole ? 1 : 0) && director.missed() == 0, "the pretend Claude gave " + director.answers() + " answers and missed " + director.missed());
            check(director.money() != null && director.money().run() > 0, "nobody counted the play money");
        }
        log("director: {}, {} cards played. The last page:", Directors.mode().label(), director.played());
        director.lastPage().forEach(line -> log("  | {}", line));
    }

    // ---- Leaving and coming back -----------------------------------------------------------------

    /** Everything about a run that should be the same after coming back. */
    private record Snapshot(net.minecraft.nbt.CompoundTag save, java.util.Map<String, String> world) {
        static Snapshot of(Run run) {
            net.minecraft.nbt.CompoundTag tag = saved().toTag();
            // The clocks run on.
            net.minecraft.nbt.CompoundTag progress = tag.getCompound("Parts").getCompound("progress").getCompound("Data");
            progress.remove("Ticks");
            progress.remove("Clock");
            java.util.Map<String, String> world = new java.util.TreeMap<>();
            // They count on while the robot waits. StatsCheck looks at them when the run is over.
            tag.getCompound("Parts").remove("stats");
            // What lay on the ground is given back into the owner's pack, so only the sum of the two stays the same.
            java.util.Map<String, Integer> things = new java.util.TreeMap<>();
            net.minecraft.nbt.ListTag ground = tag.getCompound("Parts").getCompound("ground").getCompound("Data").getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (net.minecraft.nbt.Tag one : ground) count(things, java.util.Arrays.toString(((net.minecraft.nbt.CompoundTag) one).getIntArray("Owner")), ((net.minecraft.nbt.CompoundTag) one).getCompound("Item"));
            tag.getCompound("Parts").remove("ground");
            // The director may say something between the two looks.
            net.minecraft.nbt.CompoundTag director = tag.getCompound("Parts").getCompound("director").getCompound("Data");
            if (director.contains("State")) director.putString("State", director.getString("State").replaceAll("\"(lastLine|hiccup|remarks|asked|answers)\":-?\\d+,", ""));
            net.minecraft.nbt.CompoundTag players = tag.getCompound("Players");
            for (String who : players.getAllKeys()) {
                net.minecraft.nbt.CompoundTag pack = players.getCompound(who);
                String owner = java.util.Arrays.toString(net.minecraft.core.UUIDUtil.uuidToIntArray(UUID.fromString(who)));
                for (net.minecraft.nbt.Tag one : pack.getList("Inventory", net.minecraft.nbt.Tag.TAG_COMPOUND)) count(things, owner, (net.minecraft.nbt.CompoundTag) one);
                pack.remove("Inventory");
            }
            things.forEach((what, n) -> world.put(what, n.toString()));
            act(() -> {
                for (LiveSite site : run.sites()) {
                    // Nobody can go back into a finished branch.
                    if (site != run.hub() && run.isDone(site.site.id)) continue;
                    new SiteStamper(site.level, site.site).differences().forEach((pos, state) -> {
                        // A machine is built out of its blocks when somebody comes near.
                        if (state.isAir() && site.site.bodies.values().stream().anyMatch(b -> net.minecraft.world.phys.AABB.encapsulatingFullBlocks(b.from(), b.to()).contains(Vec3.atCenterOf(pos)))) return;
                        // The tower's eyes look at whoever is nearest.
                        if (state.is(net.minecraft.world.level.block.Blocks.OCHRE_FROGLIGHT) || state.is(net.minecraft.world.level.block.Blocks.BLACK_CONCRETE)) return;
                        world.put(site.site.id + " block " + pos.toShortString(), state + " for " + site.site.authored(pos));
                    });
                    for (Site.Chest chest : site.site.chests) {
                        if (!(site.level.getBlockEntity(site.site.world(chest.pos())) instanceof net.minecraft.world.Container c)) continue;
                        for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) world.put(site.site.id + " chest " + chest.id() + " " + i, c.getItem(i).toString());
                    }
                }
                world.put("goals", run.goals(me()).toString());
                world.put("difficulty", String.valueOf(run.difficulty()));
            });
            return new Snapshot(tag, world);
        }
    }

    private static void count(java.util.Map<String, Integer> things, String owner, net.minecraft.nbt.CompoundTag item) {
        net.minecraft.nbt.CompoundTag kind = item.copy();
        // A Patch at somebody's feet goes into their Hotfix, so only the sum of the two stays the same.
        ItemStack stack = ItemStack.parseOptional(server.registryAccess(), item);
        if (stack.is(com.killclaude.items.ItemModule.PATCH.get())) {
            things.merge(owner + " charges and Patches", stack.getCount(), Integer::sum);
            return;
        }
        if (stack.is(com.killclaude.items.ItemModule.HOTFIX.get())) {
            var state = com.killclaude.items.Hotfix.of(stack);
            things.merge(owner + " charges and Patches", state.charges(), Integer::sum);
            things.merge(owner + " Hotfix version", state.version(), Integer::sum);
            return;
        }
        kind.remove("Slot");
        kind.remove("count");
        // A Patch from the ground goes into the Hotfix as a charge.
        var hotfix = kind.getCompound("components").getCompound("killclaude:hotfix");
        if (hotfix.contains("charges")) {
            things.merge(owner + " healing", hotfix.getInt("charges"), Integer::sum);
            hotfix.remove("charges");
        }
        if (kind.getString("id").equals("killclaude:patch")) things.merge(owner + " healing", item.getInt("count"), Integer::sum);
        else things.merge(owner + " " + kind, item.getInt("count"), Integer::sum);
    }

    private static com.killclaude.run.save.RunSave saved() {
        // Its writer has a thread of its own.
        for (int i = 0; i < 100; i++) nap();
        try (var file = com.killclaude.run.save.SaveFile.of(server)) {
            var save = file.read();
            if (save == null) throw new Failed("no run is saved");
            return save;
        }
    }

    private static boolean kept() {
        try (var file = com.killclaude.run.save.SaveFile.of(server)) {
            return file.exists();
        }
    }

    private static void differ(String at, net.minecraft.nbt.Tag a, net.minecraft.nbt.Tag b, List<String> out) {
        if (a instanceof net.minecraft.nbt.CompoundTag x && b instanceof net.minecraft.nbt.CompoundTag y) {
            java.util.Set<String> keys = new java.util.TreeSet<>(x.getAllKeys());
            keys.addAll(y.getAllKeys());
            for (String key : keys) differ(at + "/" + key, x.get(key), y.get(key), out);
        } else if (!java.util.Objects.equals(a, b)) {
            out.add(at + ": " + a + " became " + b);
        }
    }

    private static void compare(String when, Snapshot was, Snapshot is) {
        List<String> out = new ArrayList<>();
        differ("save", was.save(), is.save(), out);
        // The robot drags its friend along.
        if (GUEST) out.removeIf(line -> line.matches("save/Players/" + friend + "/[XYZ]:.*"));
        // A passive off the ground can bring a heart.
        out.removeIf(line -> line.matches("save/Players/[^/]+/Health:.*") && when.startsWith("after shopping"));
        java.util.Set<String> keys = new java.util.TreeSet<>(was.world().keySet());
        keys.addAll(is.world().keySet());
        for (String key : keys) {
            String a = was.world().get(key), b = is.world().get(key);
            // The clock runs on between the two looks.
            if (key.equals("difficulty") && Math.abs(Double.parseDouble(a) - Double.parseDouble(b)) < 0.05) continue;
            if (!java.util.Objects.equals(a, b)) out.add(key + ": " + a + " became " + b);
        }
        // To the door is a step or two more after the last look.
        if (when.startsWith("from inside")) out.removeIf(line -> line.matches("save/Players/[^/]+/[XYZ]:.*"));
        for (String line : out.subList(0, Math.min(1000, out.size()))) log("  not the same {}: {}", when, line);
        check(out.isEmpty(), out.size() + " things changed by leaving and coming back " + when);
        if (out.isEmpty()) log("  left and came back {}: all the same ({} blocks and things compared)", when, was.world().size());
    }

    /** Leaves in the quiet main area and comes back. */
    private static Run again(Run run, String when) {
        until("a moment to save " + when, 600, run::saveNow);
        Snapshot was = Snapshot.of(run);
        return again(run, when, was);
    }

    private static Run again(Run run, String when, Snapshot was) {
        Run back = back(run, when);
        compare(when, was, Snapshot.of(back));
        return back;
    }

    /** What was eaten before the run that is left and gone on with. */
    private static MealCheck meal;

    private static Run back(Run run, String when) {
        act(RunManager::leave);
        check(run.outcome() == Run.Outcome.LEFT, "leaving " + when + " ended the run: " + run.outcome());
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(20);
        check(on(() -> Playground.isPlayground(me().level())), "leaving did not lead home " + when);
        int outside = on(() -> (int) me().getInventory().items.stream().filter(i -> !i.isEmpty()).count());
        check(outside == 1, "came home with " + outside + " things " + when);
        RunManager.Left left = on(() -> RunManager.left(server));
        check(left != null && left.players() == (GUEST ? 2 : 1), "what was left " + when + ": " + left);
        Component refused = on(() -> RunManager.resume(server, party()));
        if (refused != null) throw new Failed("could not go on: " + refused.getString());
        until("the levels again", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run back = RunManager.current();
        waitTicks(60);
        check(back.id().equals(run.id()), "another run came back");
        until("a moment to save after coming back " + when, 600, back::saveNow);
        if (meal != null) on(() -> meal.during(server, back)).forEach(RunSelfTest::problem);
        toolsStay(back, "after coming back " + when);
        return back;
    }

    private static void placeWool(Run run, int n) {
        until("the wool on the monument", 200, () -> {
            LiveSite hub = run.hub();
            stand(hub, hub.site.monument.get(1).offset(0, -1, 4));
            click(hub, hub.site.monument.get(n));
            return run.woolsPlaced() == n + 1;
        });
        waitTicks(40);
        check(SoundModule.sounding.get().equals("victory"), "a wool was placed and what plays is \"" + SoundModule.sounding.get() + "\"");
        waitTicks(40);
    }

    private static Run startToLeave(long seed) {
        act(() -> {
            me().getInventory().clearContent();
            me().getInventory().setItem(5, new ItemStack(Items.DIAMOND, 7));
        });
        return startParty(seed);
    }

    /** One run, left and opened again at every stage up to the win, and two whose save has to be gone. */
    private static void leaveAndReturn() {
        List<ProgressCheck> progress = progressNow();
        meal = on(() -> MealCheck.serve(me()));
        Run run = startToLeave(SEED);
        // The next run would be another one. This one must not care.
        act(() -> Temperature.choose(server, Temperature.values()[(TEMPERATURE.ordinal() + 1) % Temperature.values().length]));
        // Within a second, whatever comes first.
        waitTicks(30);
        check(kept(), "a new run is not kept");
        run = again(run, "before anything happened");
        run = quitFirstFight(run);
        combatShrine(run, false);
        chests(run, run.hub());
        Run first = run;
        act(() -> party().forEach(p -> com.killclaude.items.Tokens.add(p, 2000)));
        int bought = 0;
        for (var chest : first.hub().loot().dealt().entrySet()) if (bought < 2 && buy(first, chest.getKey(), price(first, chest.getValue()))) bought++;
        shop(run);
        act(() -> {
            com.killclaude.items.Hearts.addContainer(me());
            me().getInventory().add(new ItemStack(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.SKIP_CONNECTION)));
        });
        waitTicks(40);
        run = again(run, "after shopping");
        check(run.temperature() == TEMPERATURE, "the run came back with the temperature " + run.temperature());

        List<String> slots = new ArrayList<>(run.dealt().keySet());
        java.util.Map<String, String> dealt = run.dealt();
        slots.sort(java.util.Comparator.comparing(slot -> !WING.equals(dealt.get(slot))));
        wing(run, slots.get(0));
        // Taking it from its stand is a small show.
        until("the wool in hand", 600, () -> me().getInventory().contains(net.minecraft.tags.ItemTags.WOOL));
        // On top of the greenhouse there is only a flower to stand on, and coming back leads to firm ground instead.
        Run out = run;
        act(() -> out.teleport(me(), out.hub().site.world(out.hub().site.arrivals.get("in").pos()), 0));
        waitTicks(20);
        run = again(run, "with a wool in hand");
        placeWool(run, 0);
        fights(run, run.hub(), f -> f.id().equals("ambush"));
        Run mid = run;
        openBigChest(mid);
        check(run.bigChestOpen(), "the big chest did not open");
        waitTicks(40);
        // What is in it stays for after the break.
        var in = on(() -> bigChest(mid));
        run = again(run, "after one branch");
        Run back = run;
        check(in.length() > 2 && in.equals(on(() -> bigChest(back))), "the big chest held " + in + " and holds " + on(() -> bigChest(back)) + " after coming back");
        act(() -> party().forEach(p -> emptied(back.hub(), "big_chest", p)));

        // Out of the middle of a branch: back to just before it.
        until("a moment to save before a branch", 600, run::saveNow);
        Snapshot before = Snapshot.of(run);
        String wing = run.dealt().get(slots.get(1));
        Run last = run;
        if (Wings.get(wing).building()) enterBuilding(run, wing);
        else enter(run, slots.get(1), run.sites().stream().filter(s -> s.site.id.equals(wing)).findFirst().orElseThrow());
        waitTicks(40);
        check(!on(last::saveNow), "a run is saved inside a branch");
        run = again(run, "from inside " + wing, before);
        LiveSite main = run.hub();
        check(on(() -> main.site.buildings.values().stream().noneMatch(b -> b.door().contains(me().position().subtract(Vec3.atLowerCornerOf(main.site.origin))))),
                "back in the doorway");

        wing(run, slots.get(1));
        placeWool(run, 1);
        run = again(run, "with both wools placed");
        exam(run, false);
        check(!kept(), "a won run is still there");
        until("the way home", 1000, () -> RunManager.current() == null);
        waitTicks(20);
        remembered(progress, run, List.of(run.dealt().get(slots.get(0)), wing));
        StatsCheck.problems(run, 8, 2).forEach(RunSelfTest::problem);
        on(() -> meal.after(server, 2)).forEach(RunSelfTest::problem);
        meal = null;
        log("left at every stage and won");

        for (boolean dies : new boolean[] {true, false}) {
            progress = progressNow();
            run = startToLeave(SEED + 1);
            combatShrine(run, false);
            until("a moment to save", 600, run::saveNow);
            saved();
            if (dies) die(run);
            else act(RunManager::quit);
            check(!kept(), "a run is still there after " + (dies ? "everyone died" : "giving up"));
            until("the way home", 1000, () -> RunManager.current() == null);
            waitTicks(20);
            remembered(progress, run, List.of());
            StatsCheck.problems(run, 0, 0).forEach(RunSelfTest::problem);
        }
        log("a lost run and one given up are gone");
    }

    /** The game may be closed in the middle of the very first fight, or after walking away from it. */
    private static Run quitFirstFight(Run run) {
        Site.Shrine shrine = shrine(run, Site.ShrineKind.COMBAT);
        Snapshot before = Snapshot.of(run);
        LiveSite hub = run.hub();
        pray(hub, shrine);
        waitTicks(40);
        check(!on(run::saveNow), "a run is saved in the middle of a fight");
        Run back = again(run, "from inside the first fight", before);

        LiveSite now = back.hub();
        pray(now, shrine);
        Vec3 fight = now.site.world(Vec3.atBottomCenterOf(shrine.pos()));
        Vec3 far = now.site.arrivals.values().stream().map(a -> now.site.world(a.pos()))
                .max(java.util.Comparator.comparingDouble(fight::distanceToSqr)).orElseThrow();
        act(() -> party().forEach(p -> back.teleport(p, far, 0)));
        check(on(now::fighting) && on(back::saveNow), "a fight " + Math.round(fight.distanceTo(far)) + " blocks away keeps the run from being saved");
        // The next thing the robot does is to win this shrine's fight.
        return back(back, "after walking away from a fight");
    }

    private static void pray(LiveSite hub, Site.Shrine shrine) {
        act(() -> {
            stand(hub, shrine.pos().offset(0, 0, 2));
            click(hub, shrine.pos());
            check(hub.fighting(), "the combat shrine started no fight");
        });
    }

    /** What a player keeps between runs says what happened. */
    private static void remembered(List<ProgressCheck> progress, Run run, List<String> branches) {
        waitTicks(40);
        for (ProgressCheck player : progress) {
            String wrong = on(() -> player.after(server, run, branches));
            check(wrong == null, wrong);
        }
    }

    private static List<ProgressCheck> progressNow() {
        return on(() -> party().stream().map(player -> ProgressCheck.of(player, (MAP.isEmpty() ? Layers.ALL.getFirst() : Layers.ofMap(MAP)).id())).toList());
    }

    // ---- Hands -----------------------------------------------------------------------------------

    static void stand(LiveSite site, BlockPos local) {
        site.run.teleport(me(), site.site.world(Vec3.atBottomCenterOf(local)), 0);
    }

    static void click(LiveSite site, BlockPos local) {
        site.use(me(), site.site.world(local));
    }

    static void shot(String name) {
        waitTicks(300);
        picture(name);
    }

    /** The same at once, of something that won't wait. */
    static void picture(String name) {
        RoomShots.pendingShot = Path.of(System.getProperty("killclaude.bake.review", "build/room-review"), "runs", name + ".png");
        int start = ticks;
        while (RoomShots.pendingShot != null && ticks - start < 400) nap();
    }

    public static boolean enabled() {
        return RUNS > 0;
    }
}
