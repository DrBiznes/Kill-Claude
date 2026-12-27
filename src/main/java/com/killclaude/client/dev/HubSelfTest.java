package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.client.map.Minimap;
import com.killclaude.KillClaude;
import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubPlan;
import com.killclaude.rooms.content.hub.HubRange;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.Home;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.PracticeDummy;
import com.killclaude.world.hub.TrainingGround;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * {@code gradlew runHubSelfTest}: a robot lives through both hubs (docs/HUB.md). It presses Play in a new save, lands in the
 * first hub, walks to the class hall and picks a class, walks to Claude, asks, goes through the gate and into a run, wins it
 * (the exam is handed to it), and comes home to the second hub. On the way it photographs every camera of both, people included.
 * Pictures go to {@code build/selftest/hub/screenshots}; look for {@code [hubTest] PASS}. Delete {@code build/selftest/hub/saves} first ({@code scripts/cloud-client.sh} does).
 */
public final class HubSelfTest {
    private HubSelfTest() {}

    private static final int TIMEOUT = 20 * 240;
    private static final double EYE = 1.62;

    private record Step(String name, BooleanSupplier until, int settle, Runnable then) {}

    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static int waited, settled, stuck;
    private static boolean failed;
    private static Vec3 last = Vec3.ZERO;

    public static void init() {
        if (!Boolean.getBoolean("killclaude.dev.hubSelfTest")) return;
        String land = System.getProperty("killclaude.dev.hubLand", "");
        if (land.isEmpty()) script();
        else land(land.equals("after"));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void script() {
        Minecraft mc = Minecraft.getInstance();
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> press("killclaude.menu.play"));
        step("the first hub", HubSelfTest::inWorld, 200, () -> {
            check(mc.player.level().dimension() == KcIds.HUB_BEFORE, "a new save starts in " + mc.player.level().dimension().location());
        });
        people(KcIds.HUB_BEFORE, 7);
        tour("hub_before");
        travel(Levels.get("hub_before").join(), "claude_house");
        travel(Levels.get("hub_before").join(), "gate");
        server("back to the start", player -> check(Home.toHub(player), "could not go back to the arrival"));
        StartingSet pick = StartingSet.values()[2];
        walk(new Vec3(0.5, 0, 20));
        walk(new Vec3(12, 0, 6));
        walk(new Vec3(22, 0, 0.5));
        walk(HubPlan.teacher(2).add(-2.5, 0, 0));
        talk(pick.id());
        server("the class is mine", player -> {
            check(Loadouts.hasChosen(player) && Loadouts.get(player) == pick, "the teacher did not give me " + pick.id());
            check(player.getInventory().contains(pick.startingItems().get(0)), "my hands are empty after picking " + pick.id());
            check(player.getFoodData().getFoodLevel() == 20 && player.getFoodData().getExhaustionLevel() == 0, "sprinting through the hub makes hungry");
        });
        step("picked", HubSelfTest::inWorld, 10, () -> shot("walk_class"));
        walk(new Vec3(22, 0, 0.5));
        walk(new Vec3(10, 0, -8));
        walk(new Vec3(0.5, 0, -26));
        walk(new Vec3(1.5, 0, -36));
        java.util.UUID[] run = new java.util.UUID[1];
        for (int i = 0; i < 3; i++) talk("host");
        step("the gate is open", HubSelfTest::inWorld, 40, () -> shot("walk_gate"));
        walkUntil(HubPlan.GATE_CENTRE, () -> RunManager.busy());
        step("in a run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> shot("walk_run"));
        server("still that class", player -> {
            check(player.getInventory().contains(pick.startingItems().get(0)), "the run did not start with " + pick.id());
            check(player.getInventory().countItem(net.minecraft.world.item.Items.BREAD) == StartingSet.BREAD, "no bread for the run");
            check(!Home.claudeSaved(player.server), "Claude was saved before the win");
            // Something that is worth keeping.
            run[0] = RunManager.current().id();
            RunManager.current().hub().facts().mark("test", "been");
            RunManager.leave();
        });
        step("left it", () -> inWorld() && !RunManager.busy() && mc.player.level().dimension() == KcIds.HUB_BEFORE, 60, () -> {});
        server("to the host again", player -> {
            check(RunManager.left(player.server) != null, "nothing was kept");
            player.teleportTo(player.serverLevel(), 1.5, player.getY(), -36, Set.of(), 180, 0);
        });
        step("there", HubSelfTest::inWorld, 60, () -> {});
        talk("host");
        step("the gate goes back", HubSelfTest::inWorld, 40, () -> shot("walk_gate_left"));
        walkUntil(HubPlan.GATE_CENTRE, () -> RunManager.busy());
        step("in the same run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> {});
        server("the same one", player -> {
            check(RunManager.current().id().equals(run[0]) && RunManager.current().hub().facts().has("test", "been"), "the gate led to another run");
            check(player.getInventory().contains(pick.startingItems().get(0)), "the pack did not come back");
            RunManager.leave();
        });
        step("left it again", () -> inWorld() && !RunManager.busy() && mc.player.level().dimension() == KcIds.HUB_BEFORE, 60, () -> {});
        server("to the host once more", player -> player.teleportTo(player.serverLevel(), 1.5, player.getY(), -36, Set.of(), 180, 0));
        step("there", HubSelfTest::inWorld, 60, () -> {});
        for (int i = 0; i < 3; i++) talk("host");
        step("thrown away", HubSelfTest::inWorld, 40, () -> shot("walk_thrown_away"));
        server("nothing left", player -> {
            check(RunManager.left(player.server) == null, "the run is still there after asking three times");
            check(RunManager.start(player.server, player.server.getPlayerList().getPlayers(), null, null, null) == null, "a new run did not start");
        });
        step("in a new run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> {});
        // The way home after losing: the first hub again.
        server("lose it", player -> RunManager.quit());
        step("home without a win", () -> inWorld() && !RunManager.busy(), 100, () -> check(mc.player.level().dimension() == KcIds.HUB_BEFORE,
                "leaving a run led to " + mc.player.level().dimension().location()));
        server("another run", player -> check(RunManager.start(player.server, player.server.getPlayerList().getPlayers(), null, null, null) == null, "the second run did not start"));
        step("win it", () -> inWorld() && RunManager.current() != null, 60,
                () -> mc.getSingleplayerServer().execute(() -> RunManager.current().examWon(RunManager.current().hub())));
        step("the second hub", () -> inWorld() && !RunManager.busy() && mc.player.level().dimension() == KcIds.HUB, 45, () -> shot("welcome"));
        people(KcIds.HUB, 11);
        tour("hub");
    }

    /**
     * The new land, while the game still uses the old hub ({@code -Pland=before} or {@code after}): arrive, pick a class, borrow a
     * weapon and lose it again by leaving, hit a dummy, and start a run at the gate. All on foot.
     */
    private static void land(boolean after) {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        ResourceKey<Level> dimension = at.dimension(after);
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> press("killclaude.menu.play"));
        step("the game's hub", HubSelfTest::inWorld, 100, () -> {});
        server("off to the land", player -> Hub.toLand(player, after));
        step("the land", () -> inWorld() && mc.player.level().dimension() == dimension, 100, () -> shot("arrive"));
        Site site = Levels.get(at.id(after)).join();
        server("tour", player -> player.setGameMode(GameType.SPECTATOR));
        step("hide the hud", HubSelfTest::inWorld, 1, () -> mc.options.hideGui = true);
        for (Site.Camera camera : site.cameras) {
            if (java.util.Arrays.stream(System.getProperty("killclaude.dev.hubShots").split(",")).anyMatch(camera.name()::startsWith)) picture("land_" + camera.name(), site, camera.eye(), camera.look());
        }
        // Every second branch, so that the picture shows wool and empty niches.
        List<String> branches = Wings.all().stream().map(Wings.Wing::id).toList();
        server("finish some branches", player -> {
            for (int i = 0; i < branches.size(); i += 2) Branches.finish(player.getUUID(), branches.get(i));
        });
        step("the monument knows", () -> inWorld() && MyProfile.get(Branches.PART).has(branches.getFirst()), 5, () -> {});
        Site.Camera monument = site.cameras.stream().filter(c -> c.name().equals("mono_front")).findFirst().orElseThrow();
        picture("land_wool", site, monument.eye().add(4, 0, -1), monument.look());
        server("count the dummies", player -> {
            Vec3 middle = at.world(HubRange.MIDDLE);
            player.teleportTo(middle.x, middle.y, middle.z);
        });
        step("awake", HubSelfTest::inWorld, 60, () -> {});
        server("all there", player -> {
            int n = player.serverLevel().getEntitiesOfClass(PracticeDummy.class, player.getBoundingBox().inflate(24)).size();
            check(n == at.dummies().size(), n + " practice dummies");
        });
        step("show the hud", HubSelfTest::inWorld, 1, () -> mc.options.hideGui = false);
        server("on foot", player -> {
            player.setGameMode(GameType.ADVENTURE);
            Hub.toLand(player, after);
        });
        travel(site, "lighthouse");
        travel(site, "gate");
        server("back to the landing", player -> {
            Hub.toLand(player, after);
        });
        step("there", () -> inWorld() && mc.player.position().distanceTo(at.world(at.row())) < 3, 40, () -> {});
        StartingSet pick = StartingSet.values()[2];
        along(at, 0.5, 64, 1, 44, 0.5, 28, 0.5, 13.5, 30, 14.5, 38, 14.5, 42.5, 17.5, 44.5, 20.5);
        talk(pick.id());
        server("the class is mine", player -> check(Loadouts.get(player) == pick && player.getInventory().contains(pick.startingItems().get(0)), "the teacher did not give me " + pick.id()));
        along(at, 47, 18.5, 54, 18.5, 60, 14.5, 70, 14.5, 71, -8, 73, -17.5, 78, -17.5);
        int rack = 2;
        Vec3 stand = TrainingGround.before(rack);
        walk(stand);
        step("take one", HubSelfTest::inWorld, 10, () -> {
            var pos = at.world(HubRange.RACKS.get(rack));
            Vec3 eye = mc.player.getEyePosition(), d = Vec3.atCenterOf(pos).subtract(eye);
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.EAST, pos, false));
        });
        int[] had = {0};
        server("borrowed", player -> {
            had[0] = player.getInventory().countItem(TrainingGround.weapons().get(rack).get().getItem());
            check(had[0] > 0, "nothing came off the rack");
        });
        step("in hand", HubSelfTest::inWorld, 15, () -> shot("walk_borrowed"));
        along(at, 78, -17.5, 73, -17.5, 71, -8, 40, -7.5);
        server("given back", player -> check(player.getInventory().countItem(TrainingGround.weapons().get(rack).get().getItem()) < had[0] && !TrainingGround.giveBack(player), "a borrowed weapon left the training ground"));
        along(at, 0.5, -8, 0.5, -31, 0.5, -54, 0.5, -70, 0.5, -84, 3.5, -87);
        for (int i = 0; i < 3; i++) talk("host");
        walk(at.world(new Vec3(0.5, 0, -82)));
        step("the gate is open", HubSelfTest::inWorld, 60, () -> {
            mc.player.setYRot(180);
            mc.player.setXRot(-20);
        });
        step("lit", HubSelfTest::inWorld, 10, () -> shot("walk_gate"));
        walkUntil(at.world(at.gateMiddle()), () -> RunManager.busy());
        step("in a run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> shot("walk_run"));
        server("with that class", player -> check(player.getInventory().contains(pick.startingItems().get(0)), "the run did not start with " + pick.id()));
    }

    /** From spot to spot, x and z in level coordinates. */
    private static void along(HubLayout at, double... xz) {
        for (int i = 0; i < xz.length; i += 2) walk(at.world(new Vec3(xz[i], 0, xz[i + 1])));
    }

    /** Every camera, and then everybody who stands there. */
    private static void tour(String id) {
        Minecraft mc = Minecraft.getInstance();
        server("tour " + id, player -> player.setGameMode(GameType.SPECTATOR));
        Site site = Levels.get(id).join();
        step("hide the hud", HubSelfTest::inWorld, 1, () -> mc.options.hideGui = true);
        for (Site.Camera camera : site.cameras) picture(id + "_" + camera.name(), site, camera.eye(), camera.look());
        picture(id + "_dummies", site, new Vec3(35.5, HubPlan.G + 3, 26), new Vec3(35.5, HubPlan.G + 2, 33));
        server("count the dummies", player -> {
            int n = player.serverLevel().getEntitiesOfClass(PracticeDummy.class, player.getBoundingBox().inflate(24)).size();
            check(n == HubPlan.DUMMIES.length, n + " practice dummies");
        });
        site.labels.forEach((role, at) -> {
            if (id.equals("hub") || role.equals("host") || role.equals("gardener") || role.equals("baker")) {
                Vec3 look = switch (role) {
                    case "baker", "librarian" -> new Vec3(1.5, 1.8, -3.5);
                    case "stargazer", "archivist" -> new Vec3(3.5, 1.8, 1.5);
                    case "fisher" -> new Vec3(-2, 1.8, 3);
                    default -> new Vec3(1, 1.8, 3.5);
                };
                portrait(id + "_who_" + role, role, look);
            }
        });
        picture(id + "_who_teachers", site, HubPlan.teacher(1).add(-6, 2, 3), HubPlan.teacher(1).add(0, 1, 3));
        step("show the hud", HubSelfTest::inWorld, 1, () -> mc.options.hideGui = false);
        server("end of tour", player -> player.setGameMode(GameType.ADVENTURE));
    }

    /** Of somebody, wherever they have walked to. */
    private static void portrait(String name, String role, Vec3 from) {
        Minecraft mc = Minecraft.getInstance();
        server("find " + role, player -> {
            for (var entity : player.serverLevel().getAllEntities()) {
                if (entity instanceof ClaudeEntity claude && claude.role().equals(role)) aim(player, claude.position().add(from), claude.position().add(0, 1.1, 0));
            }
        });
        step(name, () -> inWorld() && mc.levelRenderer.hasRenderedAllSections(), 30, () -> shot(name));
    }

    private static void aim(ServerPlayer player, Vec3 from, Vec3 at) {
        Vec3 d = at.subtract(from);
        player.teleportTo(player.serverLevel(), from.x, from.y - EYE, from.z, Set.of(),
                (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static void picture(String name, Site site, Vec3 eye, Vec3 at) {
        server("go to " + name, player -> aim(player, site.world(eye), site.world(at)));
        step(name, () -> inWorld() && Minecraft.getInstance().levelRenderer.hasRenderedAllSections(), 50, () -> shot(name));
    }

    /** Everybody who should live here turns up. They come once the ground around them is awake, which takes a slow machine a while. */
    private static void people(ResourceKey<Level> dimension, int expected) {
        Minecraft mc = Minecraft.getInstance();
        step(expected + " people in " + dimension.location(), () -> {
            if (!inWorld() || mc.player.level().dimension() != dimension) return false;
            int[] n = {0};
            mc.getSingleplayerServer().submit(() -> {
                for (var entity : mc.getSingleplayerServer().getLevel(dimension).getAllEntities()) if (entity instanceof ClaudeEntity) n[0]++;
            }).join();
            return n[0] == expected;
        }, 20, () -> {});
    }

    private static void talk(String role) {
        Minecraft mc = Minecraft.getInstance();
        step("talk to " + role, HubSelfTest::inWorld, 10, () -> {
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof ClaudeEntity claude) || !claude.skin().equals(role)) continue;
                check(mc.player.canInteractWithEntity(claude, 0), "too far from " + role + ": " + mc.player.position());
                mc.gameMode.interact(mc.player, claude, InteractionHand.MAIN_HAND);
                return;
            }
            check(false, "nobody called " + role);
        });
    }

    private static void walk(Vec3 to) {
        walkUntil(to, () -> to.subtract(Minecraft.getInstance().player.position()).horizontalDistance() < 0.7);
    }

    /** With the real movement keys, jumping when something is in the way. */
    private static void walkUntil(Vec3 to, BooleanSupplier there) {
        Minecraft mc = Minecraft.getInstance();
        step("walk to " + to, () -> {
            if (there.getAsBoolean()) return true;
            if (!inWorld()) return false;
            LocalPlayer player = mc.player;
            Vec3 d = to.subtract(player.position());
            player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            player.setXRot(0);
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
            mc.options.keyJump.setDown(player.horizontalCollision);
            stuck = player.position().distanceToSqr(last) < 1e-4 ? stuck + 1 : 0;
            last = player.position();
            if (stuck == 100) check(false, "stuck at " + last + " on the way to " + to);
            return false;
        }, 1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyJump.setDown(false);
            stuck = 0;
        });
    }

    /** M, and a click on one of the places on the map. */
    private static void travel(Site site, String id) {
        Minecraft mc = Minecraft.getInstance();
        int place = site.places.stream().map(Site.Place::id).toList().indexOf(id);
        step("open the map", HubSelfTest::inWorld, 5, () -> net.minecraft.client.KeyMapping.click(dev.diorama.DioramaClient.OPEN_MAP.getKey()));
        step("the map", () -> mc.screen != null, 40, () -> shot("map_" + id));
        step("click " + id, () -> mc.screen != null, 5, () -> check(Minimap.click(place), id + " can't be clicked on the map"));
        step("at " + id, HubSelfTest::inWorld, 40, () -> {
            double off = site.world(site.places.get(place).way()).distanceTo(mc.player.position());
            check(off < 6, "a click on " + id + " led " + off + " blocks from it");
            shot("travel_" + id);
        });
    }

    private static void server(String name, Consumer<ServerPlayer> what) {
        Minecraft mc = Minecraft.getInstance();
        step(name, HubSelfTest::inWorld, 5, () -> mc.getSingleplayerServer().execute(() -> what.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())));
    }

    private static void step(String name, BooleanSupplier until, int settle, Runnable then) {
        STEPS.add(new Step(name, until, settle, then));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.screen == null && mc.hasSingleplayerServer();
    }

    private static void tick() {
        Step step = STEPS.peek();
        if (step == null) return;
        if (!step.until().getAsBoolean()) {
            settled = 0;
            if (++waited > TIMEOUT) {
                check(false, "timed out at '" + step.name() + "', screen " + Minecraft.getInstance().screen);
                finish();
            }
            return;
        }
        if (++settled < step.settle()) return;
        waited = settled = 0;
        STEPS.poll();
        KillClaude.LOGGER.info("[hubTest] {}", step.name());
        step.then().run();
        if (STEPS.isEmpty()) finish();
    }

    private static void finish() {
        STEPS.clear();
        KillClaude.LOGGER.info("[hubTest] {}", failed ? "FAIL" : "PASS");
        Minecraft.getInstance().stop();
    }

    private static void press(String key) {
        for (GuiEventListener widget : Minecraft.getInstance().screen.children()) {
            if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                button.onPress();
                return;
            }
        }
        check(false, "no button " + key);
    }

    private static void check(boolean ok, String problem) {
        if (ok) return;
        failed = true;
        KillClaude.LOGGER.error("[hubTest] FAIL {}", problem);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), text -> {});
    }
}
