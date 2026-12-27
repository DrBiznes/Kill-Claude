package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundCommands;
import com.killclaude.playground.Yards;
import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.playground.lab.TargetRange;
import com.killclaude.rooms.RoomReview;
import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.Playground;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Dev check for the playground, on when {@code -Dkillclaude.dev.playgroundSelfTest=true} (set by
 * {@code KC_PLAYGROUND_SELFTEST=1 gradlew runPlayground}). Once a player is in the playground it
 * rebuilds it, presses the buttons the way a player would, and logs what each command block
 * answered, moving the player between viewpoints so the client's periodic screenshots show each area.
 * Results are {@code [selftest]} lines in the log.
 */
public final class PlaygroundSelfTest {
    private PlaygroundSelfTest() {}

    public static final boolean ENABLED = Boolean.getBoolean("killclaude.dev.playgroundSelfTest");

    private record Step(int delay, Consumer<ServerPlayer> action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean finished;
    private static int wait;

    public static void register(IEventBus gameBus) {
        if (!ENABLED) return;
        gameBus.addListener(PlaygroundSelfTest::onServerTick);
    }

    private static volatile boolean frontCamera;

    /** True while the script wants the client to look at the player from the front. */
    public static boolean frontCamera() {
        return frontCamera;
    }

    /** True while the script is still running; the client stops taking screenshots when it ends. */
    public static boolean running() {
        return ENABLED && !finished;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (finished) return;
        MinecraftServer server = event.getServer();
        ServerPlayer player = server.getPlayerList().getPlayers().stream()
                .filter(p -> Playground.isPlayground(p.level()) || p.level().dimension() == KcIds.RUN || com.killclaude.world.hub.Hub.isHub(p.level())).findFirst().orElse(null);
        if (player == null) return;
        if (!started) {
            started = true;
            script();
            wait = 60;
            KillClaude.LOGGER.info("[selftest] starting with {} steps", STEPS.size());
        }
        if (wait-- > 0) return;
        Step step = STEPS.poll();
        if (step == null) {
            finished = true;
            KillClaude.LOGGER.info("[selftest] DONE");
            return;
        }
        try {
            step.action().accept(player);
        } catch (RuntimeException e) {
            KillClaude.LOGGER.error("[selftest] step threw", e);
        }
        wait = step.delay();
    }

    private static void script() {
        Map<String, PlacedButton> buttons = PlaygroundBuilder.placedButtons().stream()
                .collect(Collectors.toMap(PlacedButton::key, b -> b));

        then(40, p -> PlaygroundBuilder.rebuild(p.serverLevel()));
        // KC_SELFTEST_ONLY=boards: a look at every board and every district, the weapon range and the enemy lab. For a new station.
        if ("boards".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            boards();
            range(buttons);
            lab(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=chairlift: the lift plot, up and down once each, and that there is only ever one lift.
        if ("chairlift".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            chairlift(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=toys: the physics toys, with a real client that pushes barrels, tips the stone, crosses it and rides the swing.
        if ("toys".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            toys(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=shopkeepers: all four at their counters, doing everything they do. KC_SELFTEST_ONLY=shop: the two on The Terraces.
        if ("shopkeepers".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            shopkeepers(buttons);
            return;
        }
        if ("shop".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            shop(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=hub: the buttons that lead to both hubs, and the one that leads back.
        if ("hub".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            hub(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=hookshot: the Hookshot range, with the marks, the model and a full crossing.
        if ("hookshot".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            hookshot(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=enemies: the Token, Cursor and Spinner posed side by side, then each one attacking and dying, close-up shots.
        if ("enemies".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            enemies(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=spells: every spell in the pool, cast at living targets, close-up shots.
        if ("spells".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            spells(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=jumps: a robot chains double jumps down the lane and round the jump course (client/dev/JumpRobot).
        if ("jumps".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            jumps(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=blade: the third swing leaps where the movement keys point (client/dev/BladeRobot).
        if ("blade".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            blade(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=items: just the items console and a Hookshot ride.
        if ("items".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            items(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=hud: every part of the HUD, the inventory and the party list, for the screenshots.
        if ("hud".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            hud(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=rooms: just the room shots, for looking at a kit change in a minute.
        if ("rooms".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            rooms(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=physics: just Tool Use, with a real client player holding the item.
        if ("physics".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            toolUse(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=weapons: just the weapon loot console, the shrine and Token Stream in hand.
        if ("weapons".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            weapons(buttons);
            return;
        }
        // KC_SELFTEST_ONLY=run: the Play a run console, a starting pedestal and the way out.
        if ("run".equals(System.getProperty("killclaude.dev.selfTestOnly"))) {
            runs(buttons);
            return;
        }
        view(60, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
        boards();
        view(20, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);

        for (String id : new String[] {"blade", "revolver", "wand", "chakram"}) press(buttons, "sets/" + id, 10);
        for (PlacedButton b : PlaygroundBuilder.placedButtons()) {
            if (Set.of("guns", "magic", "melee").contains(b.board())) press(buttons, b.key(), 6);
        }
        press(buttons, "targets/refill", 10);
        press(buttons, "player/clear_inv", 5);
        for (String id : new String[] {"tier1", "tier2", "tier3"}) press(buttons, "rolls/" + id, 10);
        for (String id : new String[] {"heal", "build", "fight"}) press(buttons, "player/" + id, 10);
        for (PlacedButton b : PlaygroundBuilder.placedButtons()) if (b.board().equals("enemies")) press(buttons, b.key(), 10);
        then(80, p -> {});
        press(buttons, "fight/clear", 10);
        for (int wave = 1; wave <= 4; wave++) {
            press(buttons, "fight/wave" + wave, 30);
            press(buttons, "fight/clear", 10);
        }
        press(buttons, "player/heal", 10);

        view(30, -25.5, Playground.STAND_Y, -44.5, 90, 12, false);
        for (String id : new String[] {"crate", "weight", "big_crate", "stack", "beam", "wall", "seesaw", "jenga"}) press(buttons, "physics/" + id, 25);
        then(100, p -> {});
        then(5, PlaygroundSelfTest::logBodies);
        view(60, -47.5, Playground.STAND_Y + 24, -45.5, 90, 89, true);
        press(buttons, "physics/kick", 15);
        view(70, -28.5, Playground.STAND_Y, -45.0, 90, 0, false);
        then(5, PlaygroundSelfTest::logBodies);
        view(40, -38.0, Playground.STAND_Y, -52.0, 135, 10, false);
        press(buttons, "physics/clear_bodies", 20);
        then(5, PlaygroundSelfTest::logBodies);
        toolUse(buttons);

        // Platform yard: start everything, look at it from two sides, then ride each platform as a real player.
        view(30, -24.5, Playground.STAND_Y, 49.5, -90, 15, false);
        for (String id : new String[] {"shuttle", "lift", "turntable"}) press(buttons, "platforms/" + id, 15);
        view(140, -22.0, Playground.STAND_Y + 14, 70.0, -135, 25, true);
        then(5, PlaygroundSelfTest::logBodies);
        view(140, 0.0, Playground.STAND_Y + 34, 48.0, -90, 89, true);
        then(5, PlaygroundSelfTest::logBodies);
        ride("shuttle", 0.0, 0.0);
        ride("lift", 0.0, 0.0);
        ride("turntable", 2.0, 0.0);

        // Loose crates on the shuttle, seen from beside the lane.
        view(20, -18.5, Playground.STAND_Y + 5, 47.0, -90, 20, true);
        press(buttons, "platforms/cargo", 160);
        then(5, PlaygroundSelfTest::logCargo);

        // A fight on moving ground: the player stands on the shuttle, three Tokens are dropped next to them.
        press(buttons, "player/heal", 5);
        then(20, player -> standOn(player, "shuttle", 0.0, -1.0));
        float[] healthBefore = {0f};
        then(2, player -> healthBefore[0] = player.getHealth());
        press(buttons, "platforms/tokens", 20);
        for (int i = 0; i < 4; i++) then(40, player -> logFight(player, healthBefore[0]));
        press(buttons, "fight/clear", 10);
        press(buttons, "player/heal", 5);

        // Buoyancy: a wooden crate and an iron block into the tank.
        view(20, 1.0, Playground.STAND_Y + 3, 61.0, -150, 20, true);
        press(buttons, "platforms/float", 200);
        then(5, PlaygroundSelfTest::logFloat);

        view(40, -22.0, Playground.STAND_Y + 14, 70.0, -135, 25, true);
        press(buttons, "platforms/stop", 20);
        then(5, player -> {
            int left = PhysicsRegistry.count(player.serverLevel(), PlaygroundBuilder.OWNER_PLATFORMS);
            if (left == 0) KillClaude.LOGGER.info("[selftest] platforms/stop left no platform bodies");
            else KillClaude.LOGGER.error("[selftest] FAIL platforms/stop left {} bodies", left);
        });
        then(5, PlaygroundSelfTest::logBodies);

        // Moves console and course, then the locator console, from the hub's north edge looking north.
        view(30, 0.0, Playground.STAND_Y, -49.0, 180, 15, false);
        for (String id : new String[] {"wall_kick", "slam", "leap", "none", "all", "air_jump", "tail_call", "course"}) {
            press(buttons, "moves/" + id, 15);
        }
        then(5, player -> {
            boolean all = true;
            for (Move move : Move.values()) all &= MoveServer.has(player, move);
            if (all && MoveServer.extraAirJumps(player) == 1) KillClaude.LOGGER.info("[selftest] PASS moves: all three owned, 2 air jumps");
            else KillClaude.LOGGER.error("[selftest] FAIL moves: all owned {}, extra air jumps {}", all, MoveServer.extraAirJumps(player));
        });
        view(40, 0.0, Playground.STAND_Y, -49.0, 180, 15, false);
        for (String id : new String[] {"teammates", "downed", "guardian", "chest", "exit"}) press(buttons, "locator/" + id, 15);
        // Face each way so the screenshots show the bar from different headings.
        view(40, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
        view(40, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 90, 8, false);
        view(40, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 180, -20, false);
        press(buttons, "locator/clear", 15);
        press(buttons, "moves/none", 10);

        items(buttons);
        range(buttons);
        lab(buttons);
        plots(buttons);
        rooms(buttons);

                press(buttons, "player/rebuild", 40);
        view(20, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
    }

    /** From where each district's Go to button puts you, then each board from five blocks in front of it, then all of it from above. */
    private static void boards() {
        for (com.killclaude.playground.District d : com.killclaude.playground.District.values()) {
            view(20, d.arrive.x, d.arrive.y, d.arrive.z, d.yaw, 0, false);
            then(20, player -> KillClaude.LOGGER.info("[selftest] at district {}", d));
        }
        for (Board board : PlaygroundBuilder.layout().boards()) {
            Vec3 middle = Vec3.atCenterOf(board.first()).add(Vec3.atLowerCornerOf(board.along().getNormal()).scale(board.columns()));
            Vec3 at = middle.add(Vec3.atLowerCornerOf(board.facing().getNormal()).scale(board.station().id().equals("moves") ? 4.3 : 6));
            view(20, at.x, Playground.STAND_Y, at.z, board.facing().getOpposite().toYRot(), -8, false);
            then(20, player -> KillClaude.LOGGER.info("[selftest] at board {}", board.station().id()));
        }
        for (String shot : new String[] {"line_up/near", "line_up/far"}) {
            then(40, player -> PlaygroundBuilder.placedButtons().stream().filter(b -> b.key().equals(shot)).findFirst().ifPresent(b -> b.button().action().accept(player)));
        }
        view(60, 20.0, Playground.STAND_Y + 100, 10.0, 180, 89, true);
        view(60, 0.0, Playground.STAND_Y + 45, -95.0, 0, 35, true);
        view(60, 0.0, Playground.STAND_Y + 40, 125.0, 180, 35, true);
    }

    /** Presses every button of the stations with ground of their own, so that a new feature is covered without a line here. */
    private static void plots(Map<String, PlacedButton> buttons) {
        for (Board board : PlaygroundBuilder.layout().boards()) {
            if (board.station().district() != com.killclaude.playground.District.PLOTS) continue;
            for (PlacedButton b : board.buttons()) {
                // These leave the playground. The hub's board has a robot of its own (KC_SELFTEST_ONLY=hub).
                if (b.command().contains("killclaude run ") || b.key().equals("claude/run") || b.key().startsWith("hub/")) continue;
                BlockPos at = b.buttonPos().relative(board.facing(), 2);
                view(20, at.getX() + 0.5, Playground.STAND_Y, at.getZ() + 0.5, board.facing().getOpposite().toYRot(), 0, false);
                press(buttons, b.key(), 40);
            }
        }
    }

    /** Lets the lift of the playground carry the player to the top and back, then goes to the ones on The Terraces. */
    /** Keys the client holds: w, a, s, d, and j for jump. */
    public static volatile String walk = "";

    private static Vec3 inPlot(ServerPlayer player, Board board) {
        return player.position().subtract(Vec3.atLowerCornerOf(board.plot().origin()));
    }

    private static void toyResult(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} toys: {}", ok ? "ok" : "FAIL", what);
    }

    private static void toys(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("toys")).findFirst().orElseThrow();
        java.util.function.Function<ServerPlayer, List<Entity>> tokens = p -> p.serverLevel().getEntities((Entity) null,
                net.minecraft.world.phys.AABB.of(board.plot().box()).inflate(4), e -> e instanceof KcEnemy && e.isAlive());
        BlockPos above = board.plot().at(17, 14, -12);
        view(120, above.getX(), above.getY(), above.getZ(), 0, 28, true);
        BlockPos side = board.plot().at(46, 9, 6);
        view(60, side.getX(), side.getY(), side.getZ(), 55, 15, true);
        then(5, p -> toyResult(PhysicsRegistry.count(p.serverLevel(), com.killclaude.physics.toys.ToyPlot.OWNER) == 11,
                PhysicsRegistry.count(p.serverLevel(), com.killclaude.physics.toys.ToyPlot.OWNER) + " bodies stand ready"));
        press(buttons, "toys/targets", 10);
        then(0, p -> toyResult(tokens.apply(p).size() == 5, tokens.apply(p).size() + " Tokens stand ready"));
        press(buttons, "toys/roll", 30);
        then(24, p -> walk = "w");
        then(160, p -> walk = "");
        then(0, p -> toyResult(tokens.apply(p).size() < 5, "barrels left " + tokens.apply(p).size() + " of 5 Tokens, player at " + inPlot(p, board)));
        press(buttons, "toys/stone", 30);
        then(110, p -> walk = "w");
        then(60, p -> walk = "");
        then(0, p -> toyResult(tokens.apply(p).size() <= 3, "after the stone " + tokens.apply(p).size() + " Tokens, player at " + inPlot(p, board) + " health " + p.getHealth()));
        // Onto the stone and over.
        then(6, p -> walk = "wj");
        then(60, p -> walk = "w");
        then(0, p -> {
            walk = "";
            toyResult(inPlot(p, board).z > 27 && inPlot(p, board).y > 3.9, "over the bridge at " + inPlot(p, board));
        });
        press(buttons, "toys/swing", 20);
        double[] best = new double[3];
        for (int i = 0; i < 260; i++) {
            int now = i;
            then(0, p -> {
                Vec3 at = inPlot(p, board);
                if (now == 50) toyResult(p.isPassenger(), "jumped on the swing: " + p.isPassenger() + " at " + at);
                if (now < 50) {
                    walk = p.isPassenger() ? "" : at.z > 19.3 && at.z < 20.1 || at.z > 20.8 ? "wj" : "w";
                    return;
                }
                double fast = (at.z - best[2]) * 20;
                best[2] = at.z;
                if (now % 10 == 0) KillClaude.LOGGER.info("[selftest] swing: {} at {}, {} b/s", p.isPassenger(), at, fast);
                if (best[1] > 0) {
                    // Let go of the key, then a double jump at the top.
                    walk = now - best[1] > 9 && now - best[1] < 14 ? "wj" : "w";
                    return;
                }
                best[0] = Math.max(best[0], at.z - 23);
                walk = "w";
                // On the way forward, fast and just past the bottom.
                if (now > 60 && p.isPassenger() && at.z > 25 && fast > 7.5) {
                    walk = "wj";
                    best[1] = now;
                }
            });
        }
        then(50, p -> walk = "w");
        then(0, p -> {
            walk = "";
            toyResult(best[1] > 0 && inPlot(p, board).z > 33.7 && inPlot(p, board).y > 3.9, "swung out " + best[0] + ", let go after " + best[1] + " ticks, landed at " + inPlot(p, board));
        });
        press(buttons, "toys/bang", 70);
        then(60, p -> toyResult(true, "bang"));
        press(buttons, "toys/reset", 40);
        view(40, side.getX(), side.getY(), side.getZ(), 55, 15, true);
        then(5, p -> toyResult(PhysicsRegistry.count(p.serverLevel(), com.killclaude.physics.toys.ToyPlot.OWNER) == 11, "reset puts everything back"));
    }

    private static void chairlift(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("chairlift")).findFirst().orElseThrow();
        BlockPos front = buttons.get("chairlift/ride").buttonPos().relative(board.facing(), 6);
        view(80, front.getX() + 0.5, Playground.STAND_Y, front.getZ() + 0.5, board.facing().getOpposite().toYRot(), -15, false);
        BlockPos side = board.plot().at(-14, 8, 14);
        view(80, side.getX(), side.getY(), side.getZ(), -70, 5, true);
        double[] from = new double[1];
        for (String ride : new String[] {"ride", "down"}) {
            press(buttons, "chairlift/" + ride, 5);
            then(320, player -> from[0] = player.getY());
            then(5, player -> {
                double rise = player.getY() - from[0];
                boolean there = !player.isPassenger() && Math.abs(Math.abs(rise) - 10) < 1.5 && rise > 0 == ride.equals("ride");
                int lifts = player.serverLevel().getEntities(com.killclaude.rooms.lift.LiftModule.CHAIRLIFT.get(), e -> true).size();
                KillClaude.LOGGER.info("[selftest] {} chairlift {}: rose {}, {} lift(s)", there && lifts == 1 ? "ok" : "FAIL", ride, rise, lifts);
            });
        }
        press(buttons, "chairlift/terraces", 400);
        then(5, player -> KillClaude.LOGGER.info("[selftest] {} the button leads to {} {}", player.level().dimension() == KcIds.RUN ? "ok" : "FAIL",
                player.level().dimension().location(), player.position()));
    }

    private static com.killclaude.world.shop.ShopkeeperEntity keeper(ServerPlayer player) {
        return player.serverLevel().getEntities(com.killclaude.world.shop.Shopkeepers.SHOPKEEPER.get(), e -> true).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
    }

    /** Fails if he is not in this mood with something to say. */
    private static void keeperIs(int delay, com.killclaude.world.shop.Mood mood, String when) {
        then(delay, player -> {
            var keeper = keeper(player);
            boolean ok = keeper != null && keeper.mood() == mood && !keeper.says().getString().isEmpty();
            KillClaude.LOGGER.info("[selftest] {} shopkeeper {}: {} \"{}\"", ok ? "ok" : "FAIL", when, keeper == null ? "nobody" : keeper.mood(), keeper == null ? "" : keeper.says().getString());
        });
    }

    private static void shopkeepers(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("shopkeepers")).findFirst().orElseThrow();
        // Wakes the plot, high enough up that nobody waves yet.
        BlockPos above = board.plot().at(14, 6, -4);
        view(60, above.getX(), above.getY(), above.getZ(), 0, 35, true);
        BlockPos all = board.plot().at(14, 1, -2);
        view(70, all.getX(), all.getY(), all.getZ(), 0, 4, true);
        for (int n = 1; n <= 4; n++) {
            press(buttons, "shopkeepers/layer" + n, 12);
            // Close up, for the pictures.
            then(20, player -> {
                Vec3 post = keeper(player).position();
                player.teleportTo(player.serverLevel(), post.x, post.y, post.z - 2.4, Set.of(), 0, 0);
                look(player, post.add(0, 1.5, 0));
            });
            press(buttons, "shopkeepers/layer" + n, 1);
            then(110, player -> KillClaude.LOGGER.info("[selftest] {} shopkeeper greets: \"{}\"", keeper(player).says().getString().isEmpty() ? "FAIL" : "ok", keeper(player).says().getString()));
            then(24, player -> look(player, Vec3.atCenterOf(BlockPos.containing(keeper(player).position())).add(-2, 1, -1)));
            keeperIs(45, com.killclaude.world.shop.Mood.POINT, n + " names it");
            then(1, player -> look(player, keeper(player).getEyePosition()));
            then(12, player -> keeper(player).bought());
            keeperIs(45, com.killclaude.world.shop.Mood.CHEER, n + " sells");
            then(12, player -> keeper(player).tooPoor(7));
            keeperIs(45, com.killclaude.world.shop.Mood.SHRUG, n + " shrugs");
            then(10, player -> keeper(player).skipAttackInteraction(player));
            keeperIs(45, com.killclaude.world.shop.Mood.FLINCH, n + " is hit");
            then(10, player -> player.interactOn(keeper(player), net.minecraft.world.InteractionHand.MAIN_HAND));
            then(50, player -> KillClaude.LOGGER.info("[selftest] {} shopkeeper talks: \"{}\"", keeper(player).says().getString().isEmpty() ? "FAIL" : "ok", keeper(player).says().getString()));
        }
    }

    /** Buys one of everything in the shop of a real run, then goes to the food stand. */
    private static void shop(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("shopkeepers/shop").buttonPos();
        view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "shopkeepers/shop", 5);
        // Until the layer stands: up to a minute and a half on a slow machine.
        for (int i = 0; i < 90; i++) then(0, player -> {
            if (player.level().dimension() != KcIds.RUN) STEPS.addFirst(new Step(20, p -> {}));
        });
        then(60, player -> {});
        then(5, player -> {
            Vec3 at = keeper(player).position().add(-6, 0, 0);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), -90, 0);
            com.killclaude.items.Tokens.add(player, 200);
        });
        keeperIs(150, com.killclaude.world.shop.Mood.WAVE, "in a run greets");
        var run = new Object() {
            com.killclaude.rooms.level.SiteLoot loot() {
                return com.killclaude.run.RunManager.current().hub().loot();
            }
        };
        for (int i = 0; i < 3; i++) {
            int shelf = i;
            then(60, player -> {
                BlockPos pos = run.loot().offers().entrySet().stream().filter(e -> e.getValue().goods().meal() == null).toList().get(shelf).getKey();
                Vec3 at = com.killclaude.run.RunManager.current().hub().site.world(Vec3.atBottomCenterOf(pos));
                player.teleportTo(player.serverLevel(), at.x - 2.6, at.y - 1, at.z, Set.of(), -90, 0);
                look(player, at.add(0, 0.5, 0));
            });
            then(110, player -> KillClaude.LOGGER.info("[selftest] {} shopkeeper at {} looks at shelf {}: \"{}\"", keeper(player).says().getString().isEmpty() ? "FAIL" : "ok",
                    keeper(player).position(), shelf, keeper(player).says().getString()));
            then(8, player -> {
                BlockPos pos = run.loot().offers().entrySet().stream().filter(e -> e.getValue().goods().meal() == null).toList().get(shelf).getKey();
                com.killclaude.run.RunManager.current().hub().use(player, com.killclaude.run.RunManager.current().hub().site.world(pos));
            });
            keeperIs(100, com.killclaude.world.shop.Mood.CHEER, "sells shelf " + shelf);
        }
        then(12, player -> {
            var stand = com.killclaude.run.RunManager.current().hub().site.clerks.stream().filter(c -> c.trade() == com.killclaude.rooms.level.Site.Trade.FOOD).findFirst().orElseThrow();
            Vec3 at = com.killclaude.run.RunManager.current().hub().site.world(Vec3.atBottomCenterOf(stand.pos().relative(stand.faces(), 5)));
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), stand.faces().getOpposite().toYRot(), 0);
        });
        then(8, player -> {});
        keeperIs(80, com.killclaude.world.shop.Mood.WAVE, "at the food stand greets");
        then(5, player -> {
            var level = player.serverLevel();
            com.killclaude.run.RunManager.quit();
            then(60, p -> {});
            then(5, p -> KillClaude.LOGGER.info("[selftest] {} shopkeepers left after the run: {}", level.getEntities(com.killclaude.world.shop.Shopkeepers.SHOPKEEPER.get(), e -> true).isEmpty() ? "ok" : "FAIL",
                    level.getEntities(com.killclaude.world.shop.Shopkeepers.SHOPKEEPER.get(), e -> true).size()));
        });
    }

    /** Each button of the hub's board: the right version, and the green button home. */
    private static void hub(Map<String, PlacedButton> buttons) {
        for (String key : new String[] {"before", "after", "win"}) {
            BlockPos front = buttons.get("hub/" + key).buttonPos();
            view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, "hub/" + key, 100);
            if (key.equals("win")) {
                inHub(KcIds.HUB_BEFORE, key);
                then(80, player -> {});
            }
            inHub(key.equals("before") ? KcIds.HUB_BEFORE : KcIds.HUB, key);
            then(60, player -> {
                BlockPos back = com.killclaude.rooms.content.hub.HubPlan.DEV_RETURN;
                player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(back.getCenter(), net.minecraft.core.Direction.UP, back, false));
            });
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} back from the hub to {}", Playground.isPlayground(player.level()) ? "ok" : "FAIL",
                    player.level().dimension().location()));
        }
        // The land it moves to, in both versions: there, and home by its own button.
        for (String key : new String[] {"land_before", "land_after"}) {
            press(buttons, "hub/" + key, 600);
            inHub(key.equals("land_before") ? KcIds.HUB_BEFORE : KcIds.HUB, key);
            then(60, player -> {
                KillClaude.LOGGER.info("[selftest] {} on the new land at {}, speed {}", player.getX() > 700 ? "ok" : "FAIL", player.blockPosition().toShortString(), player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED));
                BlockPos back = com.killclaude.rooms.content.hub.Homestead.ORIGIN.offset(4, com.killclaude.rooms.content.hub.Homestead.LANDING + 2, 86);
                player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(back.getCenter(), net.minecraft.core.Direction.UP, back, false));
            });
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} back from the new land to {}", Playground.isPlayground(player.level()) ? "ok" : "FAIL",
                    player.level().dimension().location()));
        }
    }

    private static void inHub(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> which, String key) {
        then(5, player -> KillClaude.LOGGER.info("[selftest] {} hub button {} leads to {}", player.level().dimension() == which ? "ok" : "FAIL",
                key, player.level().dimension().location()));
    }

    /** Shoots at each arrangement of targets, and checks that they measure and survive it. */
    private static void range(Map<String, PlacedButton> buttons) {
        // A button only works where the world is awake, and not again while it is still in.
        view(40, Yards.LINE_X - 1.0, Playground.STAND_Y, Yards.LANE_Z, -90, 0, false);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "guns/token_stream", 5);
        press(buttons, "targets/kind", 5);
        for (String setup : new String[] {"moving", "crowd", "row"}) {
            press(buttons, "targets/" + setup, 5);
            then(50, ArtificeBridge::reloadForTest);
            view(25, Yards.LINE_X - 1.0, Playground.STAND_Y, Yards.LANE_Z, -90, 0, false);
            for (int i = 0; i < 15; i++) {
                then(2, player -> {
                    player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(60), TargetRange::isTarget).stream()
                            .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).ifPresent(e -> look(player, e.getBoundingBox().getCenter()));
                    ArtificeBridge.fireForTest(player, player.getLookAngle());
                });
            }
            then(80, player -> {
                var targets = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(60), TargetRange::isTarget);
                long hit = targets.stream().filter(net.minecraft.world.entity.LivingEntity::hasCustomName).count();
                boolean whole = targets.stream().allMatch(e -> e.isAlive() && e.getHealth() == e.getMaxHealth());
                check("range " + setup, hit > 0 && whole, hit + " of " + targets.size() + " targets show damage, all whole: " + whole);
            });
        }
        press(buttons, "targets/kind", 20);
        press(buttons, "fight/clear", 5);
        then(1, player -> check("range: clearing enemies leaves the targets", player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                player.getBoundingBox().inflate(60), TargetRange::isTarget).size() == Yards.distances().length, ""));
        press(buttons, "targets/remove", 5);
    }

    /** The switches of the enemy lab: a crowd, frozen and elite, and a fight that ends with a report. */
    private static void lab(Map<String, PlacedButton> buttons) {
        java.util.function.ToLongFunction<ServerPlayer> enemies = player -> java.util.stream.StreamSupport.stream(player.serverLevel().getAllEntities().spliterator(), false)
                .filter(e -> e instanceof KcEnemy && !com.killclaude.playground.PlaygroundEntities.isFixture(e) && ((net.minecraft.world.entity.LivingEntity) e).isAlive()).count();
        press(buttons, "fight/clear", 5);
        press(buttons, "fight/safe", 5);
        for (int i = 0; i < 3; i++) press(buttons, "fight/group", 30);
        press(buttons, "fight/elite", 5);
        press(buttons, "fight/freeze", 5);
        view(20, 0.5, Playground.STAND_Y, -22.5, 0, 0, false);
        press(buttons, "enemies/cursor", 40);
        then(20, player -> check("lab: 3 + 10 Tokens", enemies.applyAsLong(player) == 13, enemies.applyAsLong(player) + " enemies, " + EnemyLab.groupLabel()));
        press(buttons, "fight/freeze", 60);
        then(80, player -> com.google.common.collect.Lists.newArrayList(player.serverLevel().getAllEntities()).forEach(e -> {
            if (e instanceof KcEnemy && !com.killclaude.playground.PlaygroundEntities.isFixture(e)) {
                com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, (net.minecraft.world.entity.LivingEntity) e, KcIds.id("selftest"),
                        com.killclaude.combat.DamageEvent.Kind.AREA, 5000));
            }
        }));
        then(5, player -> check("lab: the player can't be hurt", player.getHealth() == player.getMaxHealth(), "health " + player.getHealth()));
        // Back to how it was.
        press(buttons, "fight/safe", 5);
        press(buttons, "fight/elite", 5);
        press(buttons, "fight/group", 5);
    }

    /** The small enemies as a player sees them: standing still from the front, the back and 20 blocks away, then in a fight. */
    private static void enemies(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        press(buttons, "fight/clear", 5);
        press(buttons, "fight/safe", 5);
        double floor = Playground.STAND_Y;
        then(20, player -> {
            for (int i = 0; i < 5; i++) pose(player, com.killclaude.enemy.EnemyEntities.TOKEN.get(), -1.9 + i * 1.2, 0, -17.2);
            pose(player, com.killclaude.enemy.EnemyEntities.CURSOR.get(), 2.0, 0.5, -15.8);
            pose(player, com.killclaude.enemy.EnemyEntities.SPINNER.get(), -1.0, 0, -15.8);
        });
        view(50, 0.5, floor, -20.5, 0, 16, false);
        view(45, 0.5, floor, -12.5, 180, 22, false);
        view(45, 0.5, floor, -36.5, 0, 3, false);
        press(buttons, "fight/clear", 5);
        for (String kind : new String[] {"token", "cursor", "spinner"}) {
            KcEnemy[] one = {null};
            then(5, player -> {
                player.setGameMode(GameType.ADVENTURE);
                player.teleportTo(player.serverLevel(), 0.5, floor, -20.5, 0f, 0f);
                var e = (net.minecraft.world.entity.Mob) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(KcIds.id(kind)).create(player.serverLevel());
                e.moveTo(0.5, floor, kind.equals("token") ? -14.5 : -16.0, 180, 0);
                player.serverLevel().addFreshEntity(e);
                one[0] = (KcEnemy) e;
                closeUp = true;
            });
            for (int i = 0; i < 50; i++) {
                then(1, player -> look(player, ((Entity) one[0]).getBoundingBox().getCenter()));
            }
            then(20, player -> com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, (net.minecraft.world.entity.LivingEntity) one[0],
                    KcIds.id("selftest"), com.killclaude.combat.DamageEvent.Kind.AREA, 5000)));
            then(20, player -> {
                closeUp = false;
                check("enemies: " + kind + " dies", !((Entity) one[0]).isAlive(), "");
            });
            press(buttons, "fight/clear", 5);
        }
        press(buttons, "fight/safe", 5);
    }

    private static void pose(ServerPlayer player, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type, double x, double up, double z) {
        var e = type.create(player.serverLevel());
        e.moveTo(x, Playground.STAND_Y + up, z, 180, 0);
        e.yHeadRot = e.yBodyRot = 180;
        e.setNoAi(true);
        player.serverLevel().addFreshEntity(e);
    }

    /** Casts the whole pool (docs/MAGIC.md) at a crowd, through the same input path a player uses, and checks that each one hurt it. */
    private static void spells(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        cast("spark", com.killclaude.combat.spell.SpellModule.SPARK_WAND.get(), false, 16, 20);
        cast("thunderstrike", com.killclaude.combat.spell.SpellModule.SPARK_WAND.get(), true, 1, 28);
        cast("ember", com.killclaude.combat.spell.SpellModule.EMBER_WAND.get(), false, 20, 20);
        cast("meteor", com.killclaude.combat.spell.SpellModule.EMBER_WAND.get(), true, 1, 44);
        cast("frost", com.killclaude.combat.spell.SpellModule.FROST_WAND.get(), false, 20, 16);
        cast("ice wave", com.killclaude.combat.spell.SpellModule.FROST_WAND.get(), true, 1, 48);
        cast("black hole", com.killclaude.combat.spell.SpellModule.BOOK_OF_GARBAGE_COLLECTION.get(), false, 1, 96);
        cast("beam", com.killclaude.combat.spell.SpellModule.BOOK_OF_FULL_ATTENTION.get(), false, 1, 90);
        cast("pulse", com.killclaude.combat.spell.SpellModule.SCROLL_OF_PULSE.get(), false, 1, 16);
        cast("blink", com.killclaude.combat.spell.SpellModule.SCROLL_OF_BLINK.get(), false, 1, 16);
        // The same three big ones as another player would see them.
        then(1, player -> frontCamera = true);
        cast("thunderstrike, seen from outside", com.killclaude.combat.spell.SpellModule.SPARK_WAND.get(), true, 1, 24);
        cast("beam, seen from outside", com.killclaude.combat.spell.SpellModule.BOOK_OF_FULL_ATTENTION.get(), false, 1, 50);
        then(1, player -> {
            frontCamera = false;
            closeUp = false;
        });
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** One spell: stand, aim at a fresh crowd of six Spinners, hold the button for {@code hold} ticks, look for {@code watch}. */
    private static void cast(String name, net.minecraft.world.item.Item item, boolean secondary, int hold, int watch) {
        List<net.minecraft.world.entity.LivingEntity> crowd = new java.util.ArrayList<>();
        float[] before = {0};
        then(14, player -> {
            ServerLevel level = player.serverLevel();
            level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy)
                    .forEach(Entity::discard);
            player.setGameMode(GameType.ADVENTURE);
            player.setHealth(player.getMaxHealth());
            player.teleportTo(level, 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
            for (int i = 0; i < 6; i++) {
                var e = com.killclaude.enemy.EnemyEntities.SPINNER.get().create(level);
                e.moveTo(-2.5 + i % 3 * 2.5 + i / 3, Playground.STAND_Y, -14.5 + i / 3 * 2.5, 180, 0);
                e.setNoAi(true);
                level.addFreshEntity(e);
                crowd.add(e);
            }
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(item));
            if (slot < 0) player.getInventory().setItem(slot = 0, new ItemStack(item));
            player.getInventory().setItem(0, new ItemStack(item));
            player.getInventory().selected = 0;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            look(player, new Vec3(0.5, Playground.STAND_Y + 0.9, -12));
        });
        then(hold, player -> {
            before[0] = (float) crowd.stream().mapToDouble(e -> e.getHealth()).sum();
            KillClaude.LOGGER.info("[selftest] cast {}", name);
            ActionServer.onInput(new ArsenalInputPayload(secondary, true), player);
        });
        then(watch, player -> ActionServer.onInput(new ArsenalInputPayload(secondary, false), player));
        then(1, player -> {
            float dealt = before[0] - (float) crowd.stream().mapToDouble(e -> Math.max(0, e.getHealth())).sum();
            boolean hurts = !name.equals("pulse") && !name.equals("blink");
            check("spell " + name, dealt > 0 == hurts, "dealt " + dealt + " to six");
        });
    }

    /** What the robot on the client should do: null, "run", "single", "double", "chain", "early", "back", "late", "slam", "climb", "course" or "rope". */
    public static volatile String jumping;
    /** The movement keys the client holds for the Blade's third swing, "" for none, null for no swinging (client/dev/BladeRobot). */
    public static volatile String bladeKeys;

    private static void blade(Map<String, PlacedButton> buttons) {
        press(buttons, "moves/none", 5);
        press(buttons, "player/clear_inv", 5);
        for (String keys : new String[] {"", "w", "a", "s", "d", "wd", "sa"}) {
            then(15, player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KitRegistry.BLADE.get()));
                // Turned, so that a leap along the world's axes would show.
                player.teleportTo(player.serverLevel(), 28.5, Playground.STAND_Y, -7.5, 30f, 0f);
            });
            then(20, player -> bladeKeys = keys);
            then(45, player -> {});
            then(3, player -> bladeKeys = null);
        }
    }

    private static void jumps(Map<String, PlacedButton> buttons) {
        press(buttons, "moves/none", 5);
        press(buttons, "player/clear_inv", 5);
        // {what the robot does, Tail Calls, moves}
        String[][] tries = {{"single", "0", ""}, {"double", "0", ""}, {"chain", "0", ""}, {"chain", "1", ""}, {"chain", "3", ""}, {"chain", "64", ""}, {"early", "1", ""}, {"back", "0", ""},
                {"single", "0", "leap"}, {"double", "0", "leap"}, {"late", "0", "leap"}, {"late", "1", "leap"}, {"double", "64", "leap"},
                {"slamfar", "0", "slam"}, {"slamfar", "64", "slam"}};
        for (String[] t : tries) {
            then(15, player -> {
                setUp(player, t);
                player.teleportTo(player.serverLevel(), 28.5, Playground.STAND_Y + (t[0].equals("slamfar") ? 20 : 0), -17.5, 0f, 10f);
            });
            then(70, player -> jumping = t[0]);
            then(3, player -> jumping = null);
        }
        // Off the Hookshot tower: slam, then jump as it lands.
        for (String tails : new String[] {"0", "1"}) {
            then(15, player -> {
                setUp(player, new String[] {"slam", tails, "slam"});
                player.teleportTo(player.serverLevel(), -43.5, Playground.STAND_Y + 12, -1.5, 180f, 10f);
            });
            then(60, player -> jumping = "slam");
            then(3, player -> jumping = null);
        }
        // Up the shaft, wall to wall.
        double[] highest = {0};
        then(15, player -> {
            setUp(player, new String[] {"climb", "0", "wall_kick"});
            player.teleportTo(player.serverLevel(), 63.35, Playground.STAND_Y, -10.5, 180f, 0f);
        });
        then(1, player -> jumping = "climb");
        for (int i = 0; i < 80; i++) then(1, player -> highest[0] = Math.max(highest[0], player.getY() - Playground.STAND_Y));
        then(3, player -> {
            jumping = null;
            check("jumps: up the wall-kick shaft", highest[0] > 11, "got " + highest[0] + " up");
        });
        for (String tails : new String[] {"0", "1"}) {
            press(buttons, "moves/none", 5);
            press(buttons, "moves/course", 5);
            then(10, player -> setUp(player, new String[] {"", tails, ""}));
            then(tails.equals("0") ? 260 : 160, player -> {
                closeUp = true;
                jumping = "course";
            });
            then(5, player -> {
                closeUp = false;
                jumping = null;
                int[] end = Yards.JUMP_PADS.get(Yards.JUMP_PADS.size() - 1);
                check("jumps: round the course with " + tails + " Tail Calls", player.getY() > Playground.STAND_Y + 1.9 && player.getX() > end[0] - 0.5 && player.getZ() < end[3] + 1.5,
                        player.position().toString());
            });
        }
        press(buttons, "moves/none", 5);
    }

    private static void setUp(ServerPlayer player, String[] how) {
        player.setGameMode(GameType.ADVENTURE);
        player.getFoodData().setFoodLevel(20); // a hungry robot cannot sprint
        PlaygroundCommands.setTailCalls(player, Integer.parseInt(how[1]));
        for (Move move : Move.values()) {
            if (how[2].equals(move.id())) MoveServer.grant(player, move);
            else MoveServer.revoke(player, move);
        }
        KillClaude.LOGGER.info("[selftest] -- {} with {} Tail Calls {}", how[0], how[1], how[2]);
    }

    /** Swings the whole Hookshot range with the real client, letting go at speed, and looks at the marks and the model. */
    private static void hookshot(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        press(buttons, "hookshot/take", 10);
        List<BlockPos> anchors = Yards.HOOK_ANCHORS;
        BlockPos start = Yards.HOOK_START;
        Consumer<ServerPlayer> toStart = player -> {
            holdUse = false;
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
        };
        then(40, toStart);
        then(1, player -> closeUp = true);
        // Seven degrees off: the mark sits on the anchor and the hook goes there all the same.
        Vec3 first = Vec3.atCenterOf(anchors.get(0));
        then(10, player -> look(player, first.add(1.4, 0, 0)));
        then(12, player -> frontCamera = true);
        then(12, player -> frontCamera = false);
        then(24, player -> holdUse = true);
        then(1, player -> check("hookshot: a near miss still holds", com.killclaude.items.tool.HookMotion.chest(player).distanceTo(first) < 2, ""));
        // Hanging still, then letting go: straight down.
        then(25, player -> holdUse = false);
        then(1, player -> check("hookshot: a rested hang drops straight", Math.abs(player.getZ() - first.z) < 3, "z " + player.getZ()));

        // One pull, let go at full speed.
        then(20, toStart);
        then(6, player -> look(player, first));
        swing(List.of(first), 45);
        then(1, player -> check("hookshot: letting go at speed throws you past the anchor", player.getZ() > first.z + 4, "z " + player.getZ() + ", anchor " + first.z));

        // The same, braking.
        then(20, toStart);
        then(6, player -> look(player, first));
        swing(List.of(first), 14);
        then(1, player -> holdBack = true);
        then(25, player -> {});
        // 6.7 blocks as a rule, about 0.4 more when the key lands a tick late, 12 without the brake.
        then(1, player -> check("hookshot: holding back after letting go brakes", player.getZ() > first.z && player.getZ() < first.z + 9, "z " + player.getZ() + ", anchor " + first.z));
        then(1, player -> holdBack = false);

        // Off the rope into a double jump and a chain (client/dev/JumpRobot logs where each lands).
        then(20, toStart);
        then(6, player -> {
            PlaygroundCommands.setTailCalls(player, 1);
            look(player, first);
        });
        swing(List.of(first), 13);
        then(50, player -> jumping = "rope");
        then(1, player -> check("hookshot: a throw runs on into jumps", player.getZ() > first.z + 24, "z " + player.getZ() + ", anchor " + first.z));
        then(1, player -> jumping = null);

        // The whole range without touching the ground.
        then(20, toStart);
        swing(anchors.stream().map(Vec3::atCenterOf).toList(), 110);
        then(1, player -> check("hookshot: three anchors in a row, over the gap", player.getZ() > 17,
                player.position().toString()));
        // An enemy that comes to you: the other mark.
        press(buttons, "fight/clear", 5);
        view(10, 0.5, Playground.STAND_Y, -20.5, 0, 0, false);
        press(buttons, "enemies/token", 5);
        then(12, player -> player.serverLevel().getEntitiesOfClass(com.killclaude.enemy.TokenEntity.class, player.getBoundingBox().inflate(40)).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).ifPresent(e -> look(player, e.getBoundingBox().getCenter())));
        press(buttons, "fight/clear", 5);
        // Too far.
        then(20, player -> {
            player.teleportTo(player.serverLevel(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
            look(player, Vec3.atCenterOf(anchors.get(2)));
        });
        then(5, player -> closeUp = false);
        press(buttons, "player/clear_inv", 10);
    }

    /** Flies from anchor to anchor the way a player does: let go a little before each, turn, fire at the next. */
    private static void swing(List<Vec3> anchors, int ticks) {
        int[] at = {0}, wait = {0};
        for (int i = 0; i < ticks; i++) {
            then(1, player -> {
                if (at[0] >= anchors.size()) return;
                var hook = com.killclaude.items.tool.HookEntity.live(player);
                boolean pulling = hook != null && hook.mode() == com.killclaude.items.tool.HookEntity.Mode.REEL_PLAYER;
                // At speed it can sail past one and catch the next.
                for (int n = at[0] + 1; pulling && n < anchors.size(); n++) if (hook.position().distanceTo(anchors.get(n)) < 1) at[0] = n;
                Vec3 anchor = anchors.get(at[0]);
                if (pulling && holdUse && hook.position().distanceTo(anchor) < 1 && com.killclaude.items.tool.HookMotion.chest(player).distanceTo(anchor) < 4) {
                    holdUse = false;
                    wait[0] = 1;
                    at[0]++;
                    if (at[0] < anchors.size()) look(player, anchors.get(at[0]));
                } else if (!holdUse && --wait[0] <= 0) {
                    look(player, anchor);
                    holdUse = true;
                }
            });
        }
        then(1, player -> holdUse = false);
    }

    private static void look(ServerPlayer player, Vec3 at) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }

    /** Items console, then a real ride along the Hookshot range: the client holds RMB and moves itself. */
    private static void items(Map<String, PlacedButton> buttons) {
        view(30, 25.0, Playground.STAND_Y, -50.0, 180, 0, false);
        press(buttons, "player/clear_inv", 10);
        press(buttons, "items/reset", 5); // Tokens left in the saved world by an earlier run
        for (String id : new String[] {"passives", "accessories", "many", "healing", "container", "pieces", "tokens"}) {
            press(buttons, "items/" + id, 10);
        }
        press(buttons, "rolls/chest", 10);
        press(buttons, "hookshot/take", 10);
        then(10, player -> {
            int tokens = com.killclaude.items.Tokens.balance(player);
            check("items: 25 Tokens and a combined container", tokens == 25
                    && player.getInventory().countItem(com.killclaude.items.ItemModule.HEART_CONTAINER.get()) == 2, "tokens " + tokens);
            int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.HOOKSHOT.get()));
            player.getInventory().setItem(slot, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.HOOKSHOT.get()));
            player.getInventory().selected = 0;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
        });
        net.minecraft.core.BlockPos start = Yards.HOOK_START;
        then(20, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
        });
        Vec3 anchor = Vec3.atCenterOf(Yards.HOOK_ANCHORS.get(0));
        then(15, player -> player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, anchor));
        then(30, player -> holdUse = true);
        then(3, player -> {
            double left = com.killclaude.items.tool.HookMotion.chest(player).distanceTo(anchor);
            check("hookshot reels the real client to the first anchor", left < 2.5, String.format("%.2f blocks left", left));
        });
        then(30, player -> holdUse = false);
        press(buttons, "items/reset", 10);
        then(5, player -> check("items reset", com.killclaude.items.Tokens.balance(player) == 0
                && player.getInventory().countItem(com.killclaude.items.ItemModule.HOOKSHOT.get()) == 0, "leftovers"));
        press(buttons, "player/clear_inv", 10);
        press(buttons, "player/heal", 5);
    }

    private static void hud(Map<String, PlacedButton> buttons) {
        view(30, 0.0, Playground.STAND_Y, -46.0, 0, 25, false);
        press(buttons, "player/fight", 5);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "sets/blade", 10);
        for (String id : new String[] {"passives", "passives", "accessories", "healing", "tokens"}) press(buttons, "items/" + id, 5);
        press(buttons, "moves/all", 5);
        press(buttons, "hud/clear", 5);
        press(buttons, "hud/difficulty", 40);
        for (String id : new String[] {"guardian", "chest", "exit"}) press(buttons, "locator/" + id, 5);
        view(40, 0.0, Playground.STAND_Y, -46.0, 0, 5, false);
        view(40, 0.0, Playground.STAND_Y, -46.0, -90, 5, false);
        view(5, 0.0, Playground.STAND_Y, -46.0, 0, 25, false);
        press(buttons, "locator/clear", 5);
        press(buttons, "hud/party", 5);
        press(buttons, "hud/boss", 5);
        press(buttons, "hud/wave", 60);
        press(buttons, "hud/procs", 6);
        press(buttons, "hud/procs", 60);
        press(buttons, "hud/down", 40);
        for (int i = 0; i < 8; i++) press(buttons, "hud/difficulty", 25);
        press(buttons, "hud/clock", 40);
        press(buttons, "hud/boss", 5);
        then(60, player -> holdList = true);
        then(5, player -> holdList = false);
        then(60, player -> openInventory = 1);
        then(40, player -> openInventory = 2);
        then(10, player -> openInventory = 0);
        then(10, player -> {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200));
            com.killclaude.items.Tokens.add(player, 7);
            net.minecraft.world.phys.Vec3 at = player.position().add(0, 1, 9);
            for (int i = 0; i < 7; i++) {
                var coin = new net.minecraft.world.entity.item.ItemEntity(player.level(), at.x - 3 + i, at.y, at.z,
                        new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.TOKEN_COIN.get()), 0, 0, 0);
                coin.setNeverPickUp();
                player.level().addFreshEntity(coin);
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("killclaude.finale.sure"), true);
        });
        then(60, player -> {});
        press(buttons, "hud/clear", 10);
        press(buttons, "items/reset", 5);
        press(buttons, "moves/none", 5);
        press(buttons, "player/clear_inv", 5);
    }

    /** The client holds the player list key. */
    public static volatile boolean holdList;
    /** The client shows the inventory: 0 not, 1 with the mouse away, 2 with it on the first passive. */
    public static volatile int openInventory;

    /** Read by the self-test client, which presses the real use key while it is set. */
    public static volatile boolean holdUse;
    /** The walk-backwards key. */
    public static volatile boolean holdBack;
    /** The run self-test walks and jumps with these. */
    public static volatile boolean holdForward, holdJump;
    /** Screenshots five times a second instead of one. */
    public static volatile boolean closeUp;

    /** Where the self-test client keeps its crosshair while this is set, in the world. */
    public static volatile java.util.function.Supplier<Vec3> aimAt;

    private static void check(String what, boolean ok, String detail) {
        if (ok) KillClaude.LOGGER.info("[selftest] PASS {} ({})", what, detail);
        else KillClaude.LOGGER.error("[selftest] FAIL {} ({})", what, detail);
    }

    /**
     * Rooms console: loads each specimen room in both skins and stands in it at fixed viewpoints,
     * so the screenshots are comparable from one kit change to the next and from skin to skin.
     * Positions are the room's local coordinates moved to where {@code /killclaude room load} puts it.
     */
    private static void rooms(Map<String, PlacedButton> buttons) {
        double ox = -21, oz = -82, y = Playground.STAND_Y;
        // A room button pressed again loads the next skin; the next room comes up in the skin the last one had.
        String[] layer = {"onboarding"};
        for (String id : new String[] {"specimen", "specimen_deep"}) {
            for (int skin = 0; skin < 2; skin++) {
                if (skin == 1) layer[0] = other(layer[0]);
                press(buttons, "rooms/" + id, 60);
                expectRoom(id, id.contains("deep") ? "dev/specimen_deep" : "dev/specimen", layer[0]);
                view(45, ox + 15.5, y, oz + 14.5, 180, -5, false);  // from the door
                view(45, ox + 8.0, y, oz + 12.0, 180, -8, false);   // bay catalogue, left
                view(45, ox + 22.0, y, oz + 12.0, 180, -8, false);  // bay catalogue, right
                view(45, ox + 20.0, y, oz + 8.5, -90, -5, false);   // the steps and the upper level
                view(45, ox + 6.0, y, oz + 9.0, 0, 0, false);       // props, left
                view(45, ox + 22.0, y, oz + 9.0, 0, 0, false);      // props, right
                view(45, ox + 40.0, y + 2, oz + 8.5, 90, 0, false); // from the upper level
                view(45, ox + 2.5, y, oz + 2.5, -50, -25, false);   // ceiling, from a corner
            }
        }
        // The arena room in each skin: its markers as labels, then a wave at them.
        for (int skin = 0; skin < 2; skin++) {
            if (skin == 1) layer[0] = other(layer[0]);
            press(buttons, "rooms/arena", 80);
            expectRoom("arena", "dev/arena", layer[0]);
            press(buttons, "rooms/markers", 60);
            press(buttons, "rooms/markers", 10);
            press(buttons, "rooms/wave", 80);
            press(buttons, "fight/clear", 10);
        }
        // The physics rooms (ROOM_KIT §5a) in each skin: every body is built, the lift runs, and a reset brings them all back.
        String[][] physics = {{"push", "dev/phys_push"}, {"tool", "dev/phys_tool"}, {"phys_arena", "dev/phys_arena"}};
        for (String[] room : physics) {
            for (int skin = 0; skin < 2; skin++) {
                if (skin == 1) layer[0] = other(layer[0]);
                press(buttons, "rooms/" + room[0], 60);
                expectRoom(room[0], room[1], layer[0]);
                expectBodies(room[0], "after loading");
                then(120, player -> {});
                then(5, PlaygroundSelfTest::logBodies);
                press(buttons, "rooms/reset", 40);
                expectBodies(room[0], "after a reset");
            }
        }
    }

    private static String other(String layer) {
        return layer.equals("onboarding") ? "workshop" : "onboarding";
    }

    /** The room on the pad has one live body for each of its body markers. */
    private static void expectBodies(String button, String when) {
        then(0, player -> {
            RoomReview.Loaded loaded = RoomReview.current();
            int want = loaded == null ? -1 : loaded.room().markers("body").size();
            int have = PhysicsRegistry.count(player.serverLevel(), RoomReview.OWNER);
            if (want > 0 && want == have) KillClaude.LOGGER.info("[selftest] PASS rooms/{}: {} physics bodies {}", button, have, when);
            else KillClaude.LOGGER.error("[selftest] FAIL rooms/{}: {} physics bodies {}, the room marks {}", button, have, when, want);
        });
    }

    /**
     * Tool Use as a real player (M1c slices 1 and 2): the button hands over the item, then the same
     * input edges the client sends grab a crate, hold it, throw it at the yard's Tokens, and shove a
     * second crate. Positions are in the physics yard, east of where loose props land.
     */
    private static void toolUse(Map<String, PlacedButton> buttons) {
        double y = Playground.STAND_Y;
        double dropX = Yards.PROP_DROP.getX() + 0.5, dropZ = Yards.PROP_DROP.getZ() + 0.5;
        press(buttons, "physics/clear_bodies", 10);
        press(buttons, "physics/tool_use", 10);
        then(0, player -> {
            boolean held = player.getMainHandItem().is(PhysicsModule.TOOL_USE.get());
            if (held) KillClaude.LOGGER.info("[selftest] PASS physics/tool_use: Tool Use is in the main hand");
            else KillClaude.LOGGER.error("[selftest] FAIL physics/tool_use: main hand holds {}", player.getMainHandItem());
        });
        press(buttons, "physics/crate", 40);
        // Five blocks east of the crate, looking down at it.
        view(20, dropX + 5.0, y, dropZ, 90, 12.5f, false);
        UUID[] crate = {null};
        then(10, player -> {
            ActionServer.onInput(new ArsenalInputPayload(true, true), player);
            crate[0] = GrabController.held(player);
            if (crate[0] != null) KillClaude.LOGGER.info("[selftest] PASS tool use grab: holding a crate of mass {}", SableBridge.mass(player.serverLevel(), crate[0]));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use grab: nothing grabbed; bodies: {}", SableBridge.describe(player.serverLevel()));
        });
        then(40, player -> player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), Set.of(), 90f, 0f));
        then(0, player -> {
            if (crate[0] == null) return;
            Vec3 at = SableBridge.position(player.serverLevel(), crate[0]);
            Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
            double gap = at == null ? -1 : at.distanceTo(point);
            if (at != null && gap < 0.8) KillClaude.LOGGER.info("[selftest] PASS tool use hold: crate {} from the hold point", String.format("%.2f", gap));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use hold: crate at {}, hold point {}, gap {}", at, point, gap);
        });
        press(buttons, "physics/targets", 30);
        Vec3[] before = {null};
        then(15, player -> {
            if (crate[0] == null) return;
            before[0] = SableBridge.position(player.serverLevel(), crate[0]);
            ActionServer.onInput(new ArsenalInputPayload(false, true), player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), player);
            ActionServer.onInput(new ArsenalInputPayload(true, false), player);
        });
        then(25, player -> {
            if (crate[0] == null || before[0] == null) return;
            Vec3 at = SableBridge.position(player.serverLevel(), crate[0]);
            double flown = at == null ? -1 : before[0].x - at.x;
            boolean released = GrabController.held(player) == null;
            if (released && flown > 3.0) KillClaude.LOGGER.info("[selftest] PASS tool use throw: the crate flew {} blocks west", String.format("%.1f", flown));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use throw: released {}, flew {} (now at {})", released, flown, at);
        });
        press(buttons, "fight/clear", 10);
        press(buttons, "physics/clear_bodies", 10);

        // Shove: a fresh crate two blocks ahead, nothing held.
        press(buttons, "physics/crate", 40);
        view(20, dropX + 2.2, y, dropZ, 90, 25f, false);
        UUID[] second = {null};
        then(15, player -> {
            var bodies = PhysicsRegistry.bodies(player.serverLevel(), PlaygroundBuilder.OWNER_PROPS);
            second[0] = bodies.isEmpty() ? null : bodies.get(0);
            before[0] = second[0] == null ? null : SableBridge.position(player.serverLevel(), second[0]);
            ActionServer.onInput(new ArsenalInputPayload(false, true), player);
            ActionServer.onInput(new ArsenalInputPayload(false, false), player);
        });
        then(10, player -> {
            Vec3 at = second[0] == null ? null : SableBridge.position(player.serverLevel(), second[0]);
            double slid = at == null || before[0] == null ? -1 : before[0].x - at.x;
            if (slid > 0.5) KillClaude.LOGGER.info("[selftest] PASS tool use shove: the crate went {} blocks west", String.format("%.1f", slid));
            else KillClaude.LOGGER.error("[selftest] FAIL tool use shove: the crate moved {} (now at {})", slid, at);
        });
        press(buttons, "physics/clear_bodies", 10);
    }

    /** Starts a run from each button, picks another starting set, and leaves by the button on the entry pad. */
    private static void runs(Map<String, PlacedButton> buttons) {
        view(60, 9.0, Playground.STAND_Y, -37.0, -90, 0, false);
        String[] seen = {null};
        for (String id : new String[] {"plateau", "campus", "terraces", "again", "start"}) {
            press(buttons, "run/" + id, 5);
            until("run/" + id, 1200, player -> player.level().dimension() == KcIds.RUN && RunManager.current() != null);
            then(60, player -> {
                String map = RunManager.current().hub().site.id;
                boolean right = switch (id) {
                    case "plateau" -> map.equals("plateau");
                    case "campus" -> map.equals("campus");
                    case "terraces" -> map.equals("terraces");
                    case "again" -> map.equals(seen[0]);
                    default -> true;
                };
                seen[0] = map;
                KillClaude.LOGGER.info("[selftest] {} run/{} opened {}", right ? "PASS" : "FAIL", id, map);
            });
            then(20, player -> interact(player, "set_" + StartingSet.REVOLVER.id()));
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} run/{}: the revolver pedestal gives {}",
                    GunKit.isGun(player.getInventory().getItem(0)) ? "PASS" : "FAIL", id, player.getInventory().getItem(0)));
            if (id.equals("terraces")) drain();
            then(20, player -> interact(player, "leave"));
            then(20, player -> {
                KillClaude.LOGGER.info("[selftest] {} run/{}: one press of the way out ends nothing", RunManager.current() != null ? "PASS" : "FAIL", id);
                interact(player, "leave");
            });
            until("run/" + id + " leaving", 400, player -> Playground.isPlayground(player.level()) && !RunManager.busy());
            then(40, player -> {});
        }
    }

    /** The Terraces' lake empties for the finale and stays empty: no stream finds its way back in. */
    private static void drain() {
        then(200, player -> {
            for (String stage : new String[] {"lake_drained", "island_gone", "walks_gone", "steps_gone"}) RunManager.current().hub().stage(stage);
        });
        then(5, player -> {
            Site site = RunManager.current().hub().site;
            int left = 0;
            for (BlockPos p : BlockPos.betweenClosed(-38, Terraces.BED + 1, -38, 37, Terraces.WATER, 37)) if (Math.hypot(p.getX() + 0.5, p.getZ() + 0.5) < 38 && !player.serverLevel().getFluidState(site.world(p)).isEmpty()) left++;
            KillClaude.LOGGER.info("[selftest] {} the drained lake holds {} blocks of water after ten seconds", left == 0 ? "PASS" : "FAIL", left);
        });
    }

    /** Stands at a button of the run's hub and uses it like a player. */
    private static void interact(ServerPlayer player, String id) {
        Site site = RunManager.current().hub().site;
        Site.Interact target = site.interacts.stream().filter(i -> i.id().equals(id)).findFirst().orElseThrow();
        BlockPos at = site.world(target.pos());
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** Holds the script until something is so, and says when it never was. */
    private static void until(String what, int ticks, Predicate<ServerPlayer> so) {
        int[] left = {ticks};
        STEPS.add(new Step(0, new Consumer<>() {
            @Override
            public void accept(ServerPlayer player) {
                if (so.test(player)) return;
                if (left[0]-- <= 0) KillClaude.LOGGER.error("[selftest] FAIL {}: gave up waiting", what);
                else STEPS.addFirst(new Step(0, this));
            }
        }));
    }

    /**
     * The weapon loot console and the Reroll Shrine beside it, then Token Stream in the player's hand:
     * held, firing, reloading, and seen from the front.
     */
    private static void weapons(Map<String, PlacedButton> buttons) {
        double y = Playground.STAND_Y;
        press(buttons, "player/clear_inv", 5);
        view(60, 37.0, y, -50.0, 180, 0, false);
        for (String id : new String[] {"tier1", "tier2", "tier3"}) press(buttons, "rolls/" + id, 20);
        press(buttons, "items/tokens", 5); // the shrine costs Tokens
        view(40, Yards.SHRINE_SPOT.getX() + 0.5, y, Yards.SHRINE_SPOT.getZ() - 2.0, 0, 30, false);
        ItemStack[] offered = {null};
        // The loot above is random; the shrine only takes guns.
        then(5, player -> player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path")));
        then(30, player -> {
            offered[0] = player.getMainHandItem().copy();
            player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(
                    Vec3.atCenterOf(Yards.SHRINE_SPOT), Direction.NORTH, Yards.SHRINE_SPOT, false));
        });
        then(50, player -> {
            if (player.getMainHandItem().isEmpty()) KillClaude.LOGGER.info("[selftest] PASS shrine: it took {}", offered[0].getHoverName().getString());
            else KillClaude.LOGGER.error("[selftest] FAIL shrine: the gun is still in hand");
        });
        then(20, player -> {
            ItemStack now = player.getMainHandItem();
            if (GunKit.isGun(now) && !ItemStack.isSameItemSameComponents(now, offered[0])) {
                KillClaude.LOGGER.info("[selftest] PASS shrine: it gave back {}", now.getHoverName().getString());
            } else KillClaude.LOGGER.error("[selftest] FAIL shrine: the hand holds {}", now);
        });
        press(buttons, "player/clear_inv", 5);
        view(20, Playground.SPAWN.x, y, Playground.SPAWN.z, 0, 0, false);
        then(60, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("token_stream"));
            GunKit.bullets(64).forEach(player.getInventory()::add);
        });
        for (int i = 0; i < 20; i++) then(2, player -> ArtificeBridge.fireForTest(player, player.getLookAngle()));
        then(40, ArtificeBridge::reloadForTest);
        then(30, player -> frontCamera = true);
        for (int i = 0; i < 10; i++) then(2, player -> ArtificeBridge.fireForTest(player, player.getLookAngle()));
        then(30, player -> {});
        then(5, player -> frontCamera = false);
        // The rest of the pool: each held, then a moment after a shot, then from the front.
        for (GunBuilds.GunBuild build : GunBuilds.pool()) {
            if (build.id().equals("token_stream")) continue;
            then(5, player -> player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build)));
            then(30, player -> KillClaude.LOGGER.info("[selftest] holding {}", build.id()));
            then(3, player -> ArtificeBridge.fireForTest(player, player.getLookAngle()));
            then(30, player -> frontCamera = true);
            then(20, player -> {});
            then(5, player -> frontCamera = false);
        }
    }

    /** The button put its room on the pad in this skin, and the player inside it. */
    private static void expectRoom(String button, String room, String layer) {
        then(0, player -> {
            RoomReview.Loaded loaded = RoomReview.current();
            boolean inside = loaded != null && loaded.placed().box().isInside(player.blockPosition());
            if (loaded != null && loaded.room().id().equals(room) && loaded.layer().equals(layer) && inside) {
                KillClaude.LOGGER.info("[selftest] PASS rooms/{}: {} [{}] is loaded and the player is inside", button, room, layer);
            } else {
                KillClaude.LOGGER.error("[selftest] FAIL rooms/{}: wanted {} [{}], got {} [{}], player inside: {}", button, room, layer,
                        loaded == null ? "nothing" : loaded.room().id(), loaded == null ? "" : loaded.layer(), inside);
            }
        });
    }

    private static void then(int delay, Consumer<ServerPlayer> action) {
        STEPS.add(new Step(delay, action));
    }

    /** Moves the player to a viewpoint; {@code fly} hovers there in creative, otherwise adventure on the ground. */
    private static void view(int delay, double x, double y, double z, float yaw, float pitch, boolean fly) {
        then(delay, player -> {
            player.setGameMode(fly ? GameType.CREATIVE : GameType.ADVENTURE);
            if (fly) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
            player.teleportTo(player.serverLevel(), x, y, z, Set.of(), yaw, pitch);
        });
    }

    /** Presses the real button, then reads the command block's answer a few ticks later. */
    private static void press(Map<String, PlacedButton> buttons, String key, int delayAfter) {
        PlacedButton button = buttons.get(key);
        if (button == null) {
            then(0, p -> KillClaude.LOGGER.error("[selftest] FAIL no such button {}", key));
            return;
        }
        then(4, player -> {
            ServerLevel level = player.serverLevel();
            BlockState state = level.getBlockState(button.buttonPos());
            if (!(state.getBlock() instanceof ButtonBlock block)) {
                KillClaude.LOGGER.error("[selftest] FAIL {}: no button at {}", key, button.buttonPos());
                return;
            }
            block.press(state, level, button.buttonPos(), null);
        });
        then(delayAfter, player -> {
            // The button may have taken the player out of the playground already.
            if (player.server.getLevel(KcIds.PLAYGROUND).getBlockEntity(button.commandBlock()) instanceof CommandBlockEntity commandBlock) {
                KillClaude.LOGGER.info("[selftest] {} -> success {} | {} | {}", key, commandBlock.getCommandBlock().getSuccessCount(),
                        commandBlock.getCommandBlock().getLastOutput().getString(), button.command());
            } else {
                KillClaude.LOGGER.error("[selftest] FAIL {}: no command block at {}", key, button.commandBlock());
            }
        });
    }

    private static UUID platform(ServerLevel level, String id) {
        var bodies = PhysicsRegistry.bodies(level, PlaygroundBuilder.OWNER_PLATFORMS + "/" + id);
        return bodies.isEmpty() ? null : bodies.get(0);
    }

    /** Puts the player on a platform's deck, on foot, {@code dx}/{@code dz} from its centre. */
    private static boolean standOn(ServerPlayer player, String id, double dx, double dz) {
        ServerLevel level = player.serverLevel();
        UUID deck = platform(level, id);
        Vec3 at = deck == null ? null : SableBridge.position(level, deck);
        if (at == null) {
            KillClaude.LOGGER.error("[selftest] FAIL no {} platform to stand on", id);
            return false;
        }
        player.setGameMode(GameType.ADVENTURE);
        player.teleportTo(level, at.x + dx, at.y + 0.55, at.z + dz, Set.of(), 0f, 20f);
        return true;
    }

    /**
     * Rides a platform for five seconds as the real client player and reports how far the deck went,
     * how far the player went, and how much the player slipped on the deck. This is the coarse answer
     * to "do players ride platforms"; how it feels still needs a person.
     */
    private static void ride(String id, double dx, double dz) {
        Vec3[] start = new Vec3[2];
        then(30, player -> standOn(player, id, dx, dz));
        then(100, player -> {
            UUID deck = platform(player.serverLevel(), id);
            start[0] = deck == null ? null : SableBridge.position(player.serverLevel(), deck);
            start[1] = player.position();
        });
        then(5, player -> {
            ServerLevel level = player.serverLevel();
            UUID deck = platform(level, id);
            Vec3 deckNow = deck == null ? null : SableBridge.position(level, deck);
            if (deckNow == null || start[0] == null) {
                KillClaude.LOGGER.error("[selftest] FAIL ride {}: the platform is gone", id);
                return;
            }
            Vec3 before = start[1].subtract(start[0]);
            Vec3 after = player.position().subtract(deckNow);
            // On a turntable the offset turns with the deck: compare its length, not its direction.
            double slip = Math.abs(after.horizontalDistance() - before.horizontalDistance()) + Math.abs(after.y - before.y);
            double carried = player.position().distanceTo(start[1]);
            boolean tracking = deck.equals(SableBridge.bodyUnder(player));
            boolean ok = slip < 0.75 && carried > 0.75;
            String line = String.format(java.util.Locale.ROOT, "ride %s: deck moved %.2f, player carried %.2f, slip %.2f, on ground %s, tracking body %s",
                    id, deckNow.distanceTo(start[0]), carried, slip, player.onGround(), tracking);
            if (ok) KillClaude.LOGGER.info("[selftest] PASS {}", line);
            else KillClaude.LOGGER.error("[selftest] FAIL {}", line);
        });
    }

    private static void logCargo(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        UUID deck = platform(level, "shuttle");
        Vec3 deckAt = deck == null ? null : SableBridge.position(level, deck);
        int on = 0, total = 0;
        for (UUID crate : PhysicsRegistry.bodies(level, PlaygroundBuilder.OWNER_PLATFORMS + "/cargo")) {
            Vec3 at = SableBridge.position(level, crate);
            total++;
            if (deckAt != null && at != null && Math.abs(at.x - deckAt.x) < 2.6 && Math.abs(at.z - deckAt.z) < 2.6 && at.y > deckAt.y) on++;
        }
        KillClaude.LOGGER.info("[selftest] cargo: {} of {} crates still on the shuttle after 8 s (deck at {}, tilt {})", on, total, deckAt,
                deck == null ? 0 : SableBridge.tilt(level, deck));
    }

    private static void logFight(ServerPlayer player, float healthBefore) {
        ServerLevel level = player.serverLevel();
        UUID deck = platform(level, "shuttle");
        Vec3 deckAt = deck == null ? null : SableBridge.position(level, deck);
        int alive = 0, onDeck = 0;
        double nearest = Double.MAX_VALUE;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof KcEnemy) || !entity.isAlive()) continue;
            alive++;
            nearest = Math.min(nearest, entity.distanceTo(player));
            if (deckAt != null && Math.abs(entity.getX() - deckAt.x) < 2.8 && Math.abs(entity.getZ() - deckAt.z) < 2.8
                    && Math.abs(entity.getY() - (deckAt.y + 0.5)) < 0.6) onDeck++;
        }
        boolean playerOnDeck = deckAt != null && Math.abs(player.getX() - deckAt.x) < 2.8 && Math.abs(player.getZ() - deckAt.z) < 2.8
                && Math.abs(player.getY() - (deckAt.y + 0.5)) < 0.6;
        KillClaude.LOGGER.info("[selftest] fight on the shuttle: {} Tokens alive, {} on the deck, nearest {} from the player, player on deck {}, health {} -> {}",
                alive, onDeck, alive == 0 ? "-" : String.format(java.util.Locale.ROOT, "%.2f", nearest), playerOnDeck, healthBefore, player.getHealth());
    }

    private static void logFloat(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double floor = Yards.TANK_MIN.getY();
        double surface = floor + Yards.TANK_DEPTH;
        for (UUID body : PhysicsRegistry.bodies(level, PlaygroundBuilder.OWNER_PLATFORMS + "/float")) {
            Vec3 at = SableBridge.position(level, body);
            KillClaude.LOGGER.info("[selftest] float: body of mass {} rests with its centre at y {} (tank floor {}, water surface {})",
                    SableBridge.mass(level, body), at == null ? "gone" : String.format(java.util.Locale.ROOT, "%.2f", at.y), floor, surface);
        }
    }

    private static void logBodies(ServerPlayer player) {
        var lines = SableBridge.describe(player.serverLevel());
        KillClaude.LOGGER.info("[selftest] {} physics bodies", lines.size());
        for (String line : lines) KillClaude.LOGGER.info("[selftest]   {}", line);
    }
}
