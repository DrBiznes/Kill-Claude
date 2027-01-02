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
import java.util.List;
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
        Playground.firstMode = GameType.ADVENTURE;
        gameBus.addListener(PlaygroundSelfTest::onServerTick);
    }

    static volatile boolean frontCamera;
    /** The client looks over the player's shoulder instead. */
    public static volatile boolean backCamera;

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
            // Frame time with three other players and twelve enemies on screen.
            Map.entry("crowd", CrowdScript::crowd),
            // The UTILITIES page, and each of the ten used once, with a picture.
            Map.entry("utilities", UtilityScript::utilities),
            // Items going off on six enemies that stand still: missiles, lightning, blasts, kills, and a hit taken.
            Map.entry("procs", ProcScript::procs),
            // Every place on the map, the weapon range and the enemy lab. For new ground.
            Map.entry("boards", buttons -> {
                boards();
                LabScripts.range(buttons);
                LabScripts.lab(buttons);
            }),
            // The playground's menu: its key in every place, clicks, the search, and out of a run.
            Map.entry("menu", MenuScript::menu),
            // Our building blocks beside the materials of both worlds, and what moves.
            Map.entry("blocks", BuildingScript::blocks),
            // Layer 3's final bosses, driven down the street of the finale's board.
            Map.entry("machines", EndingScript::machines),
            // All seven chests, opened, emptied and refused with the real use key, close-up shots.
            Map.entry("chests", ChestScript::chests),
            // The same row with the Greed modifier: chests a friend took, and one of our own.
            Map.entry("greed", ChestScript::greed),
            // The gong, the mountain and the weapon shrine, each at work, close-up shots.
            Map.entry("shrines", ShrineScript::shrines),
            // What an item in a chest says for itself, above the hotbar and, sneaking, on its card.
            Map.entry("item_lines", ChestScript::lines),
            // A full pack at a chest and in front of an item on the ground: the swap window, with the real mouse.
            Map.entry("swap", ChestScript::swap),
            // The lift plot, up and down once each, and that there is only ever one lift.
            Map.entry("chairlift", PhysicsScripts::chairlift),
            // The mail tubes: to the end and back, out at the stop between, and an address picked by hand.
            Map.entry("tubes", TubeScript::tubes),
            // The same on every line of the hub's new land.
            Map.entry("hub_tubes", TubeScript::hub),
            // The paper plane: clicked and flown in the playground, and from the hub's ledge.
            Map.entry("plane", PlaneScript::plane),
            Map.entry("plane_hub", PlaneScript::hub),
            // All four shopkeepers at their counters, doing everything they do.
            Map.entry("shopkeepers", ShopScripts::shopkeepers),
            // The map icons of shops and shrines, four at a time on the locator bar.
            Map.entry("icons", PlaygroundSelfTest::icons),
            // The two shops on The Terraces.
            Map.entry("shop", ShopScripts::shop),
            // The four peoples of the layers on their board, then The Terraces and The Sandbox: their shop, and everybody who lives there.
            Map.entry("locals", LocalScripts::locals),
            // The playtest stats board: a made-up run, both report pages, the last run.
            Map.entry("stats", StatsCheck::buttons),
            // The buttons that lead to both hubs, and the one that leads back.
            Map.entry("hub", HubScript::hub),
            // The hub's PvP arena: the board with a made-up score, into the ring and out.
            Map.entry("arena", ArenaScript::arena),
            // The worktables on the hub's path, as a player finds them at each point, and the sheet coming off.
            Map.entry("miniatures", MiniatureScript::miniatures),
            // The new hub's campfire and post office in both versions: everybody is there and talks, and a letter with a made-up address.
            Map.entry("people", HubPeopleScript::people),
            // Our people talking with each other on the page PEOPLE TALKING, from behind and through the player's eyes: talk_*.png.
            Map.entry("talk", TalkScript::talk),
            // The music board: every moment's song, a boss's rounds, a small fight, and the jukebox by hand.
            Map.entry("music", MusicScript::music),
            // Who lives in the Old Town, the stall, the bridge, the mine and on the jetty.
            Map.entry("old_town", HubPeopleScript::oldTown),
            Map.entry("indoors", HubPeopleScript::indoors),
            // Claude himself, walking about in the hub: at every chore, then with people and at the gate.
            Map.entry("host", HubHostScript::chores),
            Map.entry("host_people", HubHostScript::people),
            // And coming along into a run.
            Map.entry("follower", FollowerScript::along),
            Map.entry("keeper_preview", FollowerScript::keeperPreview),
            // The first arrival in a run: the local by the way in runs up to him and says what to do.
            Map.entry("welcome", FollowerScript::welcome),
            Map.entry("host_chat", HubHostScript::chat),
            // The board OLD TOWN: each button leads to its own place in the hub.
            Map.entry("old_town_board", OldTownScript::oldTown),
            // Our camera: V and F5, the view over the shoulder in the open, moving and at a wall, the shakes, every film and skipping one, a boss coming in.
            Map.entry("camera", CameraScript::camera),
            // Every boss's film on the board BOSS INTROS, and skipping one.
            Map.entry("intros", CameraScript::intros),
            // Every boss's film where the boss really comes in.
            Map.entry("intro_arenas", CameraScript::introArenas),
            // The player's body from over the shoulder: steps to every side, the Blade's hits, every button of the board, a ride through a tube.
            Map.entry("motion", MotionScript::motion),
            // The same body for a clip: walking, jumping and stairs, a lever and a door, a gun, the Blade while walking, from behind and from the front.
            Map.entry("motion_film", MotionScript::film),
            // Our moves over the pack's own: while standing, jumping, sneaking, running and riding, from the side and the front.
            Map.entry("motion_mix", MotionScript::mix),
            // The view from the side: the pointer onto seven targets with a gun and a wand, a lever, a pause, and out of it again.
            Map.entry("side", SideScript::side),
            // Guns, a wand, a scope, the chairlift and a Guardian with the view over the shoulder on.
            Map.entry("camera_use", CameraScript::use),
            // Its crosshair and its camera beside a physics object.
            Map.entry("camera_bodies", CameraScript::bodies),
            // Tool Use from behind: the crosshair looks through the crate in hand, and the throw goes where it points.
            Map.entry("camera_tool", CameraScript::tool),
            // The hub's workbench: every dial a step and back, by hand.
            Map.entry("bench", BenchScript::bench),
            // The crosshair with each kind of thing in hand: shooting, reloading, hits, a crate for Tool Use, the Hookshot's marks, the view over the shoulder.
            Map.entry("crosshair", CrosshairScript::crosshair),
            // The Hookshot range, with the marks, the model and a full crossing.
            Map.entry("hookshot", HookshotScript::hookshot),
            // The small enemies posed side by side, then each one attacking and dying, close-up shots.
            Map.entry("enemies", LabScripts::enemies),
            // Force Push, Attention Head and Backprop at work, from your eyes and from outside.
            Map.entry("firstlot", FirstLotScript::firstLot),
            // The look of every melee and thrown weapon: in hand, from outside, swung, in the slots and on the ground.
            Map.entry("held", HeldScript::held),
            // Every melee weapon swinging and using its skill, in named pictures. KC_HELD=ids for some.
            Map.entry("melee_fx", MeleeFxScript::shots),
            // The great moves of the four Legendary melee weapons, each once among enemies, from behind.
            Map.entry("great_moves", GreatMovesScript::greatMoves),
            // Zero Latency alone, filmed: the ghost of the chain, a perfect draw and a later one.
            Map.entry("zero_latency", GreatMovesScript::zeroLatency),
            Map.entry("weapon_trials", GreatMovesScript::weaponTrials),
            Map.entry("zero_latency_eyes", GreatMovesScript::zeroLatencyEyes),
            Map.entry("more_melee", GreatMovesScript::moreMelee),
            // Reply All in front of Spinners that shoot, from your eyes and from the front, then all the way round.
            Map.entry("reply_all", FirstLotScript::replyAll),
            Map.entry("chains", FirstLotScript::chains),
            // Our own guns with shots of their own: held, fired at a crowd, reloaded, from your eyes and from the front.
            Map.entry("own_guns", FirstLotScript::ownGuns),
            // The items that answer a hit: Circuit Breaker, Failover Necklace and the rest.
            Map.entry("defence", FirstLotScript::defence),
            Map.entry("builds", FirstLotScript::builds),
            // Every spell in the pool, cast at living targets, close-up shots.
            Map.entry("spells", SpellScript::spells),
            // The three magic styles photographed, pose by pose.
            Map.entry("magic", MagicPoseScript::poses),
            // A robot chains double jumps down the lane and round the jump course (client/dev/JumpRobot).
            Map.entry("jumps", MoveScripts::jumps),
            // The third swing leaps where the movement keys point (client/dev/BladeRobot).
            Map.entry("blade", MoveScripts::blade),
            // The progress board: what a player keeps between runs, on a copy.
            Map.entry("progress", ProfileScript::progress),
            // The item unlocks: earning one, all of them, whose items a run gives, and the way to the storage hall.
            Map.entry("unlocks", UnlockScript::unlocks),
            // The trade-in machine: asked, traded, another offered, with the real use key and a weapon in hand.
            Map.entry("trade_in", TradeInScript::trade),
            // Just the items console and a Hookshot ride.
            Map.entry("items", ItemScripts::items),
            Map.entry("pack", ItemScripts::pack),
            // The Hotfix held down in a real client's hand, Patches, an Update and the healing passives.
            Map.entry("healing", HotfixScript::healing),
            // Every part of the HUD, the inventory and the party list, for the screenshots.
            Map.entry("hud", ItemScripts::hud),
            // Our chat: lines coming in, open with a command half typed, scrolled, and in the layout screen.
            Map.entry("chat", ItemScripts::chat),
            // Just the room shots, for looking at a kit change in a minute.
            Map.entry("rooms", RoomScripts::rooms),
            // Just Tool Use, with a real client player holding the item.
            Map.entry("physics", PhysicsScripts::toolUse),
            // A crate walked along by a real client, and the pose for it.
            Map.entry("push", WalkPushScript::push),
            // Just the weapon loot console, the shrine and Token Stream in hand.
            Map.entry("weapons", ItemScripts::weapons),
            // Layouts of The Firework Shed played from door to wool, KC_LAYOUTS of them.
            Map.entry("sets", SetScripts::shed),
            Map.entry("sand", SetScripts::sand),
            // The physics toys: pushes barrels, tips the stone, crosses it, rides the swing and lets go.
            Map.entry("toys", ToyScript::toys),
            Map.entry("ropes", RopeScript::ropes),
            // The Subagents: each at its work, on the shoulder, knocked out and back.
            Map.entry("subagents", SubagentScript::subagents),
            // The ranch's sewing room: a click on each thing in it, pieces made, raised and dyed as the screen asks for it, and every page.
            Map.entry("sewing", SewingScript::sewing),
            // The rack with every piece in every tier, and each whole Grand outfit on four abilities.
            Map.entry("grand", SewingScript::grand),
            // What was made in Blockbench for it: the room at each level, and the three pieces of clothing in every tier.
            Map.entry("sewmodels", SewingScript::models),
            // The ranch: a full one, taking one along with a real click, what floats over it, and home again.
            Map.entry("ranch", RanchScript::ranch),
            // The four play things at each level, all of them or one alone.
            Map.entry("play", buttons -> RanchScript.play(buttons, com.killclaude.ranch.play.PlayModule.THINGS)),
            Map.entry("play_trampoline", buttons -> RanchScript.play(buttons, List.of(com.killclaude.ranch.Building.TRAMPOLINE))),
            Map.entry("play_stage", buttons -> RanchScript.play(buttons, List.of(com.killclaude.ranch.Building.SPARRING_STAGE))),
            Map.entry("play_pool", buttons -> RanchScript.play(buttons, List.of(com.killclaude.ranch.Building.SWIMMING_POOL))),
            Map.entry("play_railway", buttons -> RanchScript.play(buttons, List.of(com.killclaude.ranch.Building.RAILWAY))),
            // A person on the play things: bouncing, climbing, sliding, diving, ringing, riding.
            Map.entry("play_use", RanchScript::use),
            // What the pets do at home, one after the other. KC_LIFE picks some.
            Map.entry("life", LifeScript::life),
            // What a person does with them, with real clicks and a gun in hand: fetch, a toss, the seesaw, the swing and the crates.
            Map.entry("life_hands", LifeHandsScript::hands),
            // What a won branch and boss pay for the ranch, and the book's page about it.
            Map.entry("materials", RanchScript::materials),
            // The garden at the ranch: nothing, one, three and six ripe on every bed, picked with real clicks, and a cast from the dock.
            Map.entry("garden", GardenScript::garden),
            // The rancher's book: what he says to somebody new, and one taken along, named, dressed and painted from it. Each of its pages.
            Map.entry("book", RanchScript::book),
            // The kitchen in the ranch house: a click on its stove, every state of its screen, and dishes cooked in it.
            Map.entry("kitchen", KitchenScript::kitchen),
            // A lost Subagent in a run: each task with real clicks.
            Map.entry("lost", LostScript::lost),
            // Weapons used on the crates of the physics toys.
            Map.entry("pushes", PushScript::pushes),
            // The sand yacht: a ride with each sail, a fall overboard, and the bell.
            Map.entry("yacht", YachtScript::yacht),
            // The sand turtle: its hill, waking it, a lap on its back with the chest, getting off, and the bell.
            Map.entry("turtle", TurtleScript::turtle),
            // The turning page: from above, ridden from every corner, its puzzle, and on enemies.
            Map.entry("page", PageScript::page),
            // Its puzzle rooms, solved with real clicks, the last one with a weapon in hand.
            Map.entry("page_rooms", PageRoomScript::rooms),
            // The loose sled: down the whole run with real keys.
            Map.entry("sled", SlideScript::sled),
            // Its crates.
            Map.entry("yacht_tow", YachtScript::tow),
            // Its winch and bell with a gun in hand.
            Map.entry("yacht_armed", YachtScript::armed),
            // The torpedo tubes: there, back, and letting go on the way.
            Map.entry("torpedo", TorpedoScript::torpedo),
            // From the board into The Sandbox, on foot from the way in to the castle, and back.
            Map.entry("sandbox", SandboxScript::walk),
            // The Frontier: its land in pictures, a horse under real keys, and The Derby ridden. One heat by itself: frontier_heat_<n>.
            Map.entry("frontier", FrontierScript::all),
            Map.entry("frontier_land", FrontierScript::land),
            Map.entry("frontier_locals", FrontierScript::locals),
            // A horse left alone walks to a post, and the three wools: the lamps, the flash flood, the whistle.
            Map.entry("frontier_wools", FrontierScript::wools),
            Map.entry("frontier_gallery", FrontierScript::gallery),
            Map.entry("frontier_tin", FrontierScript::tin),
            Map.entry("frontier_sets", FrontierScript::sets),
            Map.entry("frontier_breeds", FrontierScript::breeds),
            Map.entry("frontier_heats", FrontierScript::heats),
            Map.entry("frontier_gate", FrontierScript::gate), Map.entry("frontier_duel", FrontierScript::duel), Map.entry("frontier_host", FrontierScript::host), Map.entry("frontier_booth", FrontierScript::booth),
            Map.entry("frontier_heat_1", b -> FrontierScript.heat(b, 1)),
            Map.entry("frontier_heat_2", b -> FrontierScript.heat(b, 2)),
            Map.entry("frontier_heat_3", b -> FrontierScript.heat(b, 3)),
            // Every branch and boss button of every world, there and back. One world by itself: world_<id>.
            Map.entry("worlds", b -> com.killclaude.layout.Layers.ALL.forEach(layer -> WorldsScript.world(b, layer))),
            Map.entry("worlds_on", b -> com.killclaude.layout.Layers.ALL.forEach(layer -> WorldsScript.on(b, layer))),
            Map.entry("world_terraces", b -> WorldsScript.world(b, com.killclaude.layout.Layers.get("terraces"))),
            Map.entry("world_sandbox", b -> WorldsScript.world(b, com.killclaude.layout.Layers.get("sandbox"))),
            Map.entry("world_cold_storage", b -> WorldsScript.world(b, com.killclaude.layout.Layers.get("cold_storage"))),
            // Every button along one street, the way everything() does it.
            Map.entry("street_worlds", b -> plots(b, com.killclaude.playground.District.WORLDS)),
            Map.entry("street_hub", b -> plots(b, com.killclaude.playground.District.HUB)),
            Map.entry("street_ending", b -> plots(b, com.killclaude.playground.District.ENDING)),
            Map.entry("street_plots", b -> plots(b, com.killclaude.playground.District.PLOTS)),
            // Walking Cold Storage on foot from its board.
            Map.entry("next_worlds", NextWorldsScript::visit),
            // The end of the game: a Guardian driven through walls, and the big arm run up.
            Map.entry("ending", EndingScript::ending),
            // The last fight from its first card to the ground of the mended town, and home. Parts of it: last_mecha, last_tower, last_blow.
            Map.entry("last_fight", b -> LastFightRobot.play(b, "table")),
            Map.entry("last_mecha", b -> LastFightRobot.play(b, "mecha")),
            Map.entry("last_tower", b -> LastFightRobot.play(b, "tower")),
            Map.entry("last_blow", b -> LastFightRobot.play(b, "blow")),
            // The Long Way Home, every stretch from its own button, with real keys.
            Map.entry("road", RoadScript::road),
            // Everything the main areas want clicked, with a sword and with a thrown item in hand.
            Map.entry("run_armed", ArmedScript::clicks),
            // The Play a run console, the class button and the way out.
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

        for (String id : new String[] {"blade", "revolver", "wand"}) press(buttons, "sets/" + id, 10);
        for (PlacedButton b : PlaygroundBuilder.placedButtons()) {
            if (Set.of("guns", "magic", "melee", "melee_uncommon", "melee_rare", "melee_legendary").contains(b.board())) press(buttons, b.key(), 6);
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
        for (String id : new String[] {"wall_kick", "slam", "leap", "lend", "none", "all", "air_jump", "tail_call", "course"}) {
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
        icons(buttons);
        press(buttons, "moves/none", 10);

        ItemScripts.items(buttons);
        LabScripts.range(buttons);
        LabScripts.lab(buttons);
        for (com.killclaude.playground.District d : com.killclaude.playground.District.values()) if (d == com.killclaude.playground.District.WORLDS || d.ordinal() >= com.killclaude.playground.District.HUB.ordinal()) plots(buttons, d);
        RoomScripts.rooms(buttons);

                press(buttons, "player/rebuild", 40);
        view(20, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
    }

    /** From where each district's Go to button puts you, then each board from five blocks in front of it, then all of it from above. */
    private static void boards() {
        for (com.killclaude.playground.District d : com.killclaude.playground.District.values()) {
            then(20, player -> PlaygroundBuilder.arrive(player, d));
            then(20, player -> KillClaude.LOGGER.info("[selftest] at district {}", d));
        }
        for (Board board : PlaygroundBuilder.layout().boards()) {
            if (board.plot() == null) continue;
            then(20, player -> PlaygroundBuilder.toBoard(player, board.station().id()));
            then(20, player -> KillClaude.LOGGER.info("[selftest] at {}, where the menu opens {}", board.station().id(), com.killclaude.playground.menu.PlaygroundMenu.here(player).station().id()));
        }
        for (String shot : new String[] {"line_up/near", "line_up/far"}) {
            then(40, player -> PlaygroundBuilder.placedButtons().stream().filter(b -> b.key().equals(shot)).findFirst().ifPresent(b -> b.button().action().accept(player)));
        }
        view(60, 20.0, Playground.STAND_Y + 100, 10.0, 180, 89, true);
        view(60, 0.0, Playground.STAND_Y + 45, -95.0, 0, 35, true);
        view(60, 0.0, Playground.STAND_Y + 40, 125.0, 180, 35, true);
    }

    /** Presses every button under a tab, so that a new feature is covered without a line here. */
    private static void plots(Map<String, PlacedButton> buttons, com.killclaude.playground.District street) {
        for (Board board : PlaygroundBuilder.layout().boards()) {
            if (board.station().district() != street) continue;
            // Their buttons lead elsewhere, and each has a part of its own: worlds, next_worlds, last_fight.
            if (board.station() instanceof com.killclaude.playground.stations.WorldStation || "last_fight".equals(board.station().id())) continue;
            for (PlacedButton b : board.buttons()) {
                // These leave the playground. The hub's board has a robot of its own (KC_SELFTEST_ONLY=hub), and so have the miniature worlds (miniatures), the way home (road), the Old Town (old_town_board), the PvP arena (arena) and the room sets (sets).
                if (b.command().contains("killclaude run ") || List.of("claude/paid", "claude/run", "claude/dare", "claude/swap", "claude/delivery", "claude/rival", "claude/house").contains(b.key()) || b.key().startsWith("hub/") || b.key().startsWith("road/") || b.key().startsWith("miniatures/") || b.key().startsWith("old_town/") || b.key().startsWith("hub_arena/") || b.key().startsWith("room_sets/") || b.key().startsWith("sand_works/")) continue;
                then(20, player -> PlaygroundBuilder.toBoard(player, board.station().id()));
                press(buttons, b.key(), 40);
                // Some start a run or lead to the hub, and the next button is here.
                then(1, player -> {
                    if (!Playground.isPlayground(player.level()) || com.killclaude.run.RunManager.busy()) com.killclaude.run.RunManager.quit();
                });
                // For good, because the hub's land may still be going up and takes them a little later.
                int[] here = {0}, wanted = {10};
                RunScripts.until(b.key() + " and back", 900, player -> {
                    boolean back = Playground.isPlayground(player.level()) && !com.killclaude.run.RunManager.busy();
                    if (!Playground.isPlayground(player.level())) {
                        wanted[0] = 100;
                        if (here[0]-- % 20 == 0) Playground.enter(player);
                    }
                    if (back) here[0] = Math.max(1, here[0] + 1);
                    return back && here[0] > wanted[0];
                });
            }
        }
    }

    /** What the robot on the client should do: null, "run", "single", "double", "chain", "early", "back", "late", "slam", "climb", "course" or "rope". */
    public static volatile String jumping;
    /** The movement keys the client holds for the Blade's third swing, "" for none, null for no swinging (client/dev/BladeRobot). */
    public static volatile String bladeKeys;

    /** A picture the self-test client takes now, under this name after "magic_". */
    public static volatile String snap;
    /** The client plays left-handed. */
    public static volatile boolean leftHanded;

    static void look(ServerPlayer player, Vec3 at) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }

    /** What the client should do with the playground's menu, once: "key", "type <words>", "enter" or a button to click. And the page it shows, "" while it is closed. */
    public static volatile String menuDo = "", menuShows = "";
    /** The client holds the player list key. */
    public static volatile boolean holdList;
    /** The client shows the inventory: 0 not, 1 with the mouse away, 2 with it on a passive, 3 on a slot for ammo, 4 clicks a passive with the right button, 5 on the weapon in hand. 6 is the pause screen, for two seconds: the script stands still with the game. */
    public static volatile int openInventory;
    /** The HUD's layout screen: 1 opens it, 2 moves and sizes a part, 3 puts everything back and closes it. 0 when done. */
    public static volatile int openLayout;
    /** The chat: 1 opens it on a command and types a letter, 2 empties the row and scrolls up, 3 closes it, 4 moves and sizes it in the layout screen, 5 opens it there, 6 puts it back. 0 when done. */
    public static volatile int openChat;

    /** The swap window: the inventory slot the mouse is on, or -1, and whether it is clicked there. */
    public static volatile int swapSlot = -1;
    public static volatile boolean swapClick;

    /** Read by the self-test client, which presses the real use key while it is set. */
    public static volatile boolean holdUse;
    /** The movement keys a script holds down for the real client: any of w, a, s, d, g for sprint, j for jump, u for a right click and f for a left one, held, r for a right click as the mouse gives it. Pressed once: 1, k (the use key), v (our view), 5 (F5) and J (jump). */
    public static volatile String walk = "";
    /** What the client looks through: "shoulder", "film" or Minecraft's camera type. */
    public static volatile String viewNow = "";
    /** Blocks from the player's eyes to what the crosshair of the view over the shoulder sits on, and to the camera. */
    public static volatile double aimNow, cameraNow;
    /** The block the client's crosshair is on, or null. */
    public static volatile BlockPos crosshair;
    /** The walk-backwards key. */
    public static volatile boolean holdBack;
    /** The run self-test walks and jumps with these. */
    public static volatile boolean holdForward, holdJump, holdSneak;
    /** Screenshots five times a second instead of one. */
    public static volatile boolean closeUp;
    /** How many there are by now: the number of the next one. */
    public static volatile int pictures;
    /** A picture by this name, now. */
    public static volatile String shot;
    /** Behind or through the player's eyes, with the game's own camera. Null: as the client was started. */
    public static volatile Boolean ourView;
    /** Only the pictures that are asked for by name. */
    public static volatile boolean namedOnly;
    /** A script wants one picture now, under this name. */
    public static volatile String shotName;
    /** A picture every second tick, for a clip. */
    public static volatile boolean filming;

    /** Where the self-test client keeps its crosshair while this is set, in the world. */
    public static volatile java.util.function.Supplier<Vec3> aimAt;
    /** Seen from the side: what the client's pointer is on, or null in another view. And the way its player looks. */
    public static volatile Vec3 pointerNow, lookNow;
    /** Seen from the side: the client moves its pointer as a mouse moved this far would, once. */
    public static volatile double[] mouseMove;

    private static void icons(Map<String, PlacedButton> buttons) {
        for (String id : new String[] {"shops", "shrines"}) {
            view(40, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
            press(buttons, "locator/" + id, 15);
            then(100, player -> KillClaude.LOGGER.info("[selftest] the {} icons are up", id));
        }
        press(buttons, "locator/clear", 15);
    }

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

    /** Presses a button as the menu does, for the real player. */
    static void press(Map<String, PlacedButton> buttons, String key, int delayAfter) {
        if (!buttons.containsKey(key)) {
            then(0, p -> KillClaude.LOGGER.error("[selftest] FAIL no such button {}", key));
            return;
        }
        then(4, player -> {});
        then(delayAfter, player -> {
            if (!Playground.isPlayground(player.level())) {
                KillClaude.LOGGER.error("[selftest] FAIL {}: the player is in {}", key, player.level().dimension().location());
                return;
            }
            var result = com.killclaude.playground.menu.PlaygroundMenu.run(player, key);
            KillClaude.LOGGER.info("[selftest] {} -> success {} | {} | {}", key, result.success() ? 1 : 0, result.says().getString(), buttons.get(key).command());
        });
    }
}
