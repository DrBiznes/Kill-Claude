package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.world.Playground;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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

    record Step(int delay, Consumer<ServerPlayer> action) {}

    static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean finished;
    static int wait;

    public static void register(IEventBus gameBus) {
        if (!ENABLED) return;
        gameBus.addListener(PlaygroundSelfTest::onServerTick);
    }

    static volatile boolean frontCamera;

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

    /** What KC_SELFTEST_ONLY can name: one part of the playground, looked at in about a minute. A new feature adds a line and a class of its own. */
    private static final Map<String, Consumer<Map<String, PlacedButton>>> SCRIPTS = new TreeMap<>(Map.ofEntries(
            // Every board and every district, the weapon range and the enemy lab. For a new station.
            Map.entry("boards", buttons -> {
                boards();
                LabScripts.range(buttons);
                LabScripts.lab(buttons);
            }),
            // The lift plot, up and down once each, and that there is only ever one lift.
            Map.entry("chairlift", PhysicsScripts::chairlift),
            // All four shopkeepers at their counters, doing everything they do.
            Map.entry("shopkeepers", ShopScripts::shopkeepers),
            // The two shops on The Terraces.
            Map.entry("shop", ShopScripts::shop),
            // The buttons that lead to both hubs, and the one that leads back.
            Map.entry("hub", HubScript::hub),
            // The Hookshot range, with the marks, the model and a full crossing.
            Map.entry("hookshot", HookshotScript::hookshot),
            // The Token, Cursor and Spinner posed side by side, then each one attacking and dying, close-up shots.
            Map.entry("enemies", LabScripts::enemies),
            // Every spell in the pool, cast at living targets, close-up shots.
            Map.entry("spells", SpellScript::spells),
            // A robot chains double jumps down the lane and round the jump course (client/dev/JumpRobot).
            Map.entry("jumps", MoveScripts::jumps),
            // The third swing leaps where the movement keys point (client/dev/BladeRobot).
            Map.entry("blade", MoveScripts::blade),
            // Just the items console and a Hookshot ride.
            Map.entry("items", ItemScripts::items),
            // Every part of the HUD, the inventory and the party list, for the screenshots.
            Map.entry("hud", ItemScripts::hud),
            // Just the room shots, for looking at a kit change in a minute.
            Map.entry("rooms", RoomScripts::rooms),
            // Just Tool Use, with a real client player holding the item.
            Map.entry("physics", PhysicsScripts::toolUse),
            // Just the weapon loot console, the shrine and Token Stream in hand.
            Map.entry("weapons", ItemScripts::weapons),
            // The Play a run console, a starting pedestal and the way out.
            Map.entry("run", RunScripts::runs)));

    private static void script() {
        Map<String, PlacedButton> buttons = PlaygroundBuilder.placedButtons().stream()
                .collect(Collectors.toMap(PlacedButton::key, b -> b));

        then(40, p -> PlaygroundBuilder.rebuild(p.serverLevel()));
        String only = System.getProperty("killclaude.dev.selfTestOnly", "");
        if (only.isEmpty()) {
            everything(buttons);
        } else if (SCRIPTS.containsKey(only)) {
            SCRIPTS.get(only).accept(buttons);
        } else {
            KillClaude.LOGGER.error("[selftest] FAIL there is no part {}: {}", only, SCRIPTS.keySet());
        }
    }

    /** The whole playground, one part after the other. Only for changes to the playground's own code. */
    private static void everything(Map<String, PlacedButton> buttons) {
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
        then(5, PhysicsScripts::logBodies);
        view(60, -47.5, Playground.STAND_Y + 24, -45.5, 90, 89, true);
        press(buttons, "physics/kick", 15);
        view(70, -28.5, Playground.STAND_Y, -45.0, 90, 0, false);
        then(5, PhysicsScripts::logBodies);
        view(40, -38.0, Playground.STAND_Y, -52.0, 135, 10, false);
        press(buttons, "physics/clear_bodies", 20);
        then(5, PhysicsScripts::logBodies);
        PhysicsScripts.toolUse(buttons);

        // Platform yard: start everything, look at it from two sides, then ride each platform as a real player.
        view(30, -24.5, Playground.STAND_Y, 49.5, -90, 15, false);
        for (String id : new String[] {"shuttle", "lift", "turntable"}) press(buttons, "platforms/" + id, 15);
        view(140, -22.0, Playground.STAND_Y + 14, 70.0, -135, 25, true);
        then(5, PhysicsScripts::logBodies);
        view(140, 0.0, Playground.STAND_Y + 34, 48.0, -90, 89, true);
        then(5, PhysicsScripts::logBodies);
        PhysicsScripts.ride("shuttle", 0.0, 0.0);
        PhysicsScripts.ride("lift", 0.0, 0.0);
        PhysicsScripts.ride("turntable", 2.0, 0.0);

        // Loose crates on the shuttle, seen from beside the lane.
        view(20, -18.5, Playground.STAND_Y + 5, 47.0, -90, 20, true);
        press(buttons, "platforms/cargo", 160);
        then(5, PhysicsScripts::logCargo);

        // A fight on moving ground: the player stands on the shuttle, three Tokens are dropped next to them.
        press(buttons, "player/heal", 5);
        then(20, player -> PhysicsScripts.standOn(player, "shuttle", 0.0, -1.0));
        float[] healthBefore = {0f};
        then(2, player -> healthBefore[0] = player.getHealth());
        press(buttons, "platforms/tokens", 20);
        for (int i = 0; i < 4; i++) then(40, player -> PhysicsScripts.logFight(player, healthBefore[0]));
        press(buttons, "fight/clear", 10);
        press(buttons, "player/heal", 5);

        // Buoyancy: a wooden crate and an iron block into the tank.
        view(20, 1.0, Playground.STAND_Y + 3, 61.0, -150, 20, true);
        press(buttons, "platforms/float", 200);
        then(5, PhysicsScripts::logFloat);

        view(40, -22.0, Playground.STAND_Y + 14, 70.0, -135, 25, true);
        press(buttons, "platforms/stop", 20);
        then(5, player -> {
            int left = PhysicsRegistry.count(player.serverLevel(), PlaygroundBuilder.OWNER_PLATFORMS);
            if (left == 0) KillClaude.LOGGER.info("[selftest] platforms/stop left no platform bodies");
            else KillClaude.LOGGER.error("[selftest] FAIL platforms/stop left {} bodies", left);
        });
        then(5, PhysicsScripts::logBodies);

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

        ItemScripts.items(buttons);
        LabScripts.range(buttons);
        LabScripts.lab(buttons);
        plots(buttons);
        RoomScripts.rooms(buttons);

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

<<<<<<< HEAD
    /** Lets the lift of the playground carry the player to the top and back, then goes to the ones on The Terraces. */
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

=======
>>>>>>> origin/claude/project-thread-zpk1n6
    /** What the robot on the client should do: null, "run", "single", "double", "chain", "early", "back", "late", "slam", "climb", "course" or "rope". */
    public static volatile String jumping;
    /** The movement keys the client holds for the Blade's third swing, "" for none, null for no swinging (client/dev/BladeRobot). */
    public static volatile String bladeKeys;

    static void look(ServerPlayer player, Vec3 at) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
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

    static void check(String what, boolean ok, String detail) {
        if (ok) KillClaude.LOGGER.info("[selftest] PASS {} ({})", what, detail);
        else KillClaude.LOGGER.error("[selftest] FAIL {} ({})", what, detail);
    }

    static void then(int delay, Consumer<ServerPlayer> action) {
        STEPS.add(new Step(delay, action));
    }

    /** Moves the player to a viewpoint; {@code fly} hovers there in creative, otherwise adventure on the ground. */
    static void view(int delay, double x, double y, double z, float yaw, float pitch, boolean fly) {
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
    static void press(Map<String, PlacedButton> buttons, String key, int delayAfter) {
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
}
