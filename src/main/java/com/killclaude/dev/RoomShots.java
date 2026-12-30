package com.killclaude.dev;

import com.killclaude.rooms.text.TextModule;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SignBlock;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.rooms.RoomLibrary;
import com.killclaude.rooms.RoomReview;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.rooms.lift.Lifts;
import com.killclaude.world.Playground;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Photo mode (ROOM_KIT §9c), on when {@code -Dkillclaude.dev.roomShots=<room id|all>} is set (by
 * {@code gradlew roomShots [-Proom=<id>]}). For every skin of every chosen room it stamps the room on
 * the playground's review pad, flies a spectator to each camera, and asks the client for a
 * screenshot, saved as {@code build/room-review/<layer>/<room>/shot_<camera>.png}. Then the game
 * closes. Cameras are the room's own {@code camera(...)} markers, one from inside every socket and
 * one from a high corner.
 *
 * <p>Singleplayer only: the server half talks to the client half ({@code client/dev/RoomShotsClient})
 * through the fields here, which works because the integrated server shares the client's JVM.
 */
public final class RoomShots {
    private RoomShots() {}

    private static final @Nullable String TARGET = System.getProperty("killclaude.dev.roomShots");
    public static final boolean ENABLED = TARGET != null && !TARGET.isBlank();
    private static final String REVIEW_DIR = System.getProperty("killclaude.bake.review", "build/room-review");
    private static final double EYE_HEIGHT = 1.62;

    /** A screenshot the server wants. The client saves it there and sets this back to null. */
    public static volatile @Nullable Path pendingShot;
    /** The script is over: the client may close the game. */
    public static volatile boolean finished;

    private record Step(int delay, Consumer<ServerPlayer> action) {}

    private static final Queue<Step> STEPS = new ArrayDeque<>();
    /** A level's chairlifts run in its pictures. Nothing else of a run does. */
    private static final List<Lifts> LIFTS = new ArrayList<>();
    private static boolean started;
    private static int wait;
    private static int shots;

    public static void register(IEventBus forgeBus) {
        if (ENABLED) forgeBus.addListener(RoomShots::onServerTick);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (finished || pendingShot != null) return;
        MinecraftServer server = event.getServer();
        ServerPlayer player = server.getPlayerList().getPlayers().stream()
                .filter(p -> started || Playground.isPlayground(p.level())).findFirst().orElse(null);
        if (player == null) return;
        if (!started) {
            started = true;
            script(server);
            wait = 60;
            KillClaude.LOGGER.info("[roomShots] starting, {} steps", STEPS.size());
        }
        LIFTS.forEach(Lifts::tick);
        if (wait-- > 0) return;
        Step step = STEPS.poll();
        if (step == null) {
            finished = true;
            KillClaude.LOGGER.info("[roomShots] DONE: {} screenshots in {}", shots, Path.of(REVIEW_DIR).toAbsolutePath());
            return;
        }
        try {
            step.action().accept(player);
        } catch (RuntimeException e) {
            KillClaude.LOGGER.error("[roomShots] step threw", e);
        }
        wait = step.delay();
    }

    private record Camera(String name, Vec3 eye, Vec3 lookAt) {}

    /** The client half works wherever the script has taken the player. */
    public static boolean started() {
        return started;
    }

    private static void look(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 at) {
        Vec3 look = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
        player.teleportTo(level, eye.x, eye.y - EYE_HEIGHT, eye.z, Set.of(), yaw, pitch);
    }

    /**
     * {@code level:<id>[/<camera>]}: a whole sculpted level from its own cameras, saved under {@code levels/<id>/}. {@code level:<id>/texts} looks
     * at everything that hangs in the air to be read, and {@code level:<id>/signs} at every sign, as somebody does who stands before it.
     * {@code level:<id>/borders} looks out over all four edges, once from near each edge and once from high over the middle (docs/SKIES.md).
     * {@code level:<id>/ropes} looks closely at both ends of every rope and chain. One more part keeps those with one of these in their key: {@code level:terraces/signs/shop,desk}.
     */
    private static void levelScript(MinecraftServer server, String target) {
        String[] parts = target.split("/");
        List<String> ids = parts[0].equals("all") ? Levels.ids() : List.of(parts[0].split(","));
        // All of them before anyone looks: a client keeps the chunks it has already been sent.
        STEPS.add(new Step(5, player -> {
            player.setGameMode(GameType.SPECTATOR);
            for (String id : ids) {
                Site site = Levels.get(id).join();
                ServerLevel level = server.getLevel(site.dimension);
                new SiteStamper(level, site).work(Long.MAX_VALUE);
                LIFTS.add(new Lifts(level, site));
            }
        }));
        for (String id : ids) {
            Site site = Levels.get(id).join();
            ServerLevel level = server.getLevel(site.dimension);
            Vec3 last = null;
            boolean texts = parts.length > 1 && parts[1].equals("texts"), signs = parts.length > 1 && parts[1].equals("signs"), borders = parts.length > 1 && parts[1].equals("borders");
            boolean ropes = parts.length > 1 && parts[1].equals("ropes");
            for (Site.Camera camera : ropes ? ropeEnds(site) : borders ? borders(site) : texts || signs ? readers(site, signs) : site.cameras) {
                if (parts.length > 2 && java.util.Arrays.stream(parts[2].split(",")).noneMatch(camera.name()::contains)) continue;
                if (!texts && !signs && !borders && !ropes && parts.length > 1 && !List.of(parts[1].split(",")).contains(camera.name())) continue;
                // Far from the last one, the client has a whole view of chunks to receive and build.
                int settle = last == null || last.distanceTo(camera.eye()) > 48 ? 260 : 60;
                last = camera.eye();
                STEPS.add(new Step(settle, player -> look(player, level, site.world(camera.eye()), site.world(camera.look()))));
                STEPS.add(new Step(4, player -> {
                    shots++;
                    pendingShot = Path.of(REVIEW_DIR, "levels", id, camera.name() + ".png");
                }));
            }
        }
    }

    private static List<Site.Camera> borders(Site site) {
        List<Site.Camera> out = new ArrayList<>();
        int[] b = site.volume.bounds();
        double feet = site.arrivals.values().iterator().next().pos().y, midX = (b[0] + b[3]) / 2.0, midZ = (b[2] + b[5]) / 2.0;
        for (int high = 0; high < 2; high++) for (Direction way : Direction.Plane.HORIZONTAL) {
            double part = high == 1 ? 0 : 0.72, x = midX + way.getStepX() * part * (b[3] - b[0]) / 2, z = midZ + way.getStepZ() * part * (b[5] - b[2]) / 2, y = feet + (high == 1 ? 70 : 3);
            while (y < 250 && !(site.volume.isOpen((int) x, (int) y - 1, (int) z) && site.volume.isOpen((int) x, (int) y, (int) z) && site.volume.isOpen((int) x, (int) y + 2, (int) z))) y++;
            Vec3 eye = new Vec3(x, y + 1, z);
            out.add(new Site.Camera((high == 1 ? "high_" : "edge_") + way.getName(), eye, eye.add(way.getStepX() * 40, high == 1 ? -14 : 1, way.getStepZ() * 40)));
        }
        return out;
    }

    /** Close to both ends of every rope and chain the level hangs, from the side with the most room: what holds each end. */
    private static List<Site.Camera> ropeEnds(Site site) {
        List<Site.Camera> out = new ArrayList<>();
        for (var entry : site.volume.blockEntities().long2ObjectEntrySet()) {
            BlockPos at = BlockPos.of(entry.getLongKey());
            if (!site.authored(at).is(com.killclaude.physics.rope.RopeModule.BLOCK.get())) continue;
            Vec3[] ends = com.killclaude.physics.rope.RopeBlockEntity.ends(at, entry.getValue());
            for (int e = 0; e < 2; e++) {
                Vec3 end = ends[e], along = ends[1 - e].subtract(end).normalize(), best = null;
                double most = -1;
                for (int i = 0; i < 16; i++) for (int tilt = -1; tilt <= 1; tilt++) {
                    Vec3 way = Vec3.directionFromRotation(tilt * 25, i * 22.5f).add(along.scale(0.6)).normalize();
                    double room = 0;
                    while (room < 3.5) {
                        BlockPos p = BlockPos.containing(end.add(way.scale(room + 0.9)));
                        if (!site.volume.isOpen(p.getX(), p.getY(), p.getZ())) break;
                        room += 0.25;
                    }
                    if (room <= most) continue;
                    most = room;
                    best = end.add(way.scale(Math.max(room + 0.4, 1.3)));
                }
                if (best != null) out.add(new Site.Camera("rope_" + at.getX() + "_" + at.getY() + "_" + at.getZ() + (e == 0 ? "_a" : "_b"), best, end));
            }
        }
        return out;
    }

    /** Before each text or sign, on the side with the most room. A sign is looked at from its front. */
    private static List<Site.Camera> readers(Site site, boolean signs) {
        List<Site.Camera> out = new ArrayList<>();
        for (var entry : site.volume.blockEntities().long2ObjectEntrySet()) {
            BlockPos at = BlockPos.of(entry.getLongKey());
            BlockState state = site.authored(at);
            if (signs ? !(state.getBlock() instanceof SignBlock) : !state.is(TextModule.BLOCK.get())) continue;
            Vec3 middle = Vec3.atCenterOf(at).add(0, signs ? 0 : 0.25, 0), best = null;
            double most = -1, reach = signs ? 3 : 5;
            for (int i = 0; i < 16; i++) {
                double turn = i * 22.5;
                if (signs && Math.abs(Mth.wrapDegrees(turn - ((SignBlock) state.getBlock()).getYRotationDegrees(state))) > 1) continue;
                Vec3 out1 = Vec3.directionFromRotation(signs ? -20 : 0, (float) turn);
                double room = 0;
                while (room < reach) {
                    BlockPos p = BlockPos.containing(middle.add(out1.scale(room + 0.5)));
                    if (!p.equals(at) && !site.volume.isOpen(p.getX(), p.getY(), p.getZ())) break;
                    room += 0.25;
                }
                if (room <= most) continue;
                most = room;
                best = middle.add(out1.scale(Math.max(room - 0.25, 1.2)));
            }
            if (best == null) continue;
            String key = entry.getValue().contains("key") ? entry.getValue().getString("key") : entry.getValue().getCompound("front_text").getList("messages", 8).getString(0).replaceAll(".*\"translate\":\"|\\.1\"}", "");
            out.add(new Site.Camera(key.replace("killclaude.", "") + "_" + at.getX() + "_" + at.getY() + "_" + at.getZ(), best, middle));
        }
        return out;
    }

    /** The minimap in the levels ({@code map:<id>,...}), and how much it costs: {@code client/dev/MapProbe}. */
    public static final boolean MAP = ENABLED && TARGET.startsWith("map:");
    /** What the map probe should measure now, or null. Named after the spot. */
    public static volatile @Nullable String measuring;

    /** Whether the big map should be open now. {@code client/dev/MapProbe} presses its key. */
    public static volatile boolean bigMap;

    /**
     * {@code map:<id>[/<spot>+<spot>][,<id>]}: with the HUD on, a picture at each arrival and in each fight's room, saved under {@code map/<id>/},
     * then a flight at sprinting speed between them, and last the big map ({@code big.png}). The client logs what each costs.
     */
    private static void mapScript(MinecraftServer server, String target) {
        // terraces/gate_greenhouse+in,moving_parts: only some of the spots.
        var only = new java.util.LinkedHashMap<String, List<String>>();
        for (String part : target.split(",")) only.put(part.split("/")[0], part.contains("/") ? List.of(part.split("/")[1].split("\\+")) : List.of());
        List<String> ids = List.copyOf(only.keySet());
        STEPS.add(new Step(5, player -> {
            player.setGameMode(GameType.SPECTATOR);
            for (String id : ids) {
                Site site = Levels.get(id).join();
                new SiteStamper(server.getLevel(site.dimension), site).work(Long.MAX_VALUE);
            }
        }));
        for (String id : ids) {
            Site site = Levels.get(id).join();
            ServerLevel level = server.getLevel(site.dimension);
            var spots = new java.util.LinkedHashMap<String, Vec3>();
            site.arrivals.forEach((name, arrival) -> spots.put(name, arrival.pos()));
            for (Site.Fight fight : site.fights) {
                if (!fight.spawns().isEmpty()) spots.put("fight_" + fight.id(), fight.spawns().getFirst().pos());
            }
            if (!only.get(id).isEmpty()) spots.keySet().retainAll(only.get(id));
            STEPS.add(new Step(0, player -> {
                com.killclaude.run.MapFeed.standIn = site;
                com.killclaude.run.HudFeed.extraDifficulty = 1.6;
                com.killclaude.run.Locator.removeAll("map_shots");
                site.wools.forEach((wing, at) -> mark(level, "wool_" + wing, com.killclaude.run.Locator.Kind.BRANCH, site.world(Vec3.atCenterOf(at)), 0xF2A0C8));
                site.arrivals.forEach((name, arrival) -> {
                    if (name.startsWith("gate_")) mark(level, name, com.killclaude.run.Locator.Kind.BRANCH, site.world(arrival.pos()), 0xF2C84B);
                });
                if (!site.monument.isEmpty()) mark(level, "monument", com.killclaude.run.Locator.Kind.MONUMENT, site.world(Vec3.atCenterOf(site.monument.getFirst())), 0xFFFFFF);
                mark(level, "friend", com.killclaude.run.Locator.Kind.TEAMMATE, site.world(site.arrivals.values().iterator().next().pos().add(9, 0, 4)), 0xFFFFFF);
            }));
            int flights = 0;
            boolean first = true;
            Vec3 before = null;
            for (var spot : spots.entrySet()) {
                Vec3 at = site.world(spot.getValue()).add(0, EYE_HEIGHT, 0);
                // Two flights tell enough.
                if (before != null && before.distanceTo(at) < 200 && flights++ < 2) {
                    // 5.6 blocks a second.
                    Vec3 from = before;
                    int ticks = Math.min(200, (int) (from.distanceTo(at) / 0.28));
                    STEPS.add(new Step(0, player -> measuring = id + "/to_" + spot.getKey()));
                    for (int t = 1; t <= ticks; t++) {
                        double part = (double) t / ticks;
                        STEPS.add(new Step(0, player -> look(player, level, from.lerp(at, part), at.add(0.1, 0, 0.1))));
                    }
                    STEPS.add(new Step(0, player -> measuring = null));
                }
                STEPS.add(new Step(first ? 300 : 80, player -> look(player, level, at, at.add(1, -0.1, 1))));
                STEPS.add(new Step(40, player -> measuring = id + "/at_" + spot.getKey()));
                STEPS.add(new Step(4, player -> {
                    measuring = null;
                    shots++;
                    pendingShot = Path.of(REVIEW_DIR, "map", id, spot.getKey() + ".png");
                }));
                before = at;
                first = false;
            }
            STEPS.add(new Step(60, player -> bigMap = true));
            STEPS.add(new Step(40, player -> measuring = id + "/big"));
            STEPS.add(new Step(4, player -> {
                measuring = null;
                shots++;
                pendingShot = Path.of(REVIEW_DIR, "map", id, "big.png");
            }));
            STEPS.add(new Step(5, player -> bigMap = false));
        }
    }

    private static void mark(ServerLevel level, String name, com.killclaude.run.Locator.Kind kind, Vec3 at, int colour) {
        com.killclaude.run.Locator.put("map_shots/" + name, new com.killclaude.run.Locator.Mark(kind, level.dimension(), at, null, null, false,
                net.minecraft.network.chat.Component.literal(name), colour));
    }

    private static void script(MinecraftServer server) {
        if (MAP) {
            mapScript(server, TARGET.substring(4));
            return;
        }
        if (TARGET.startsWith("level:")) {
            levelScript(server, TARGET.substring(6));
            return;
        }
        List<String> ids = "all".equals(TARGET) ? RoomLibrary.ids(server) : List.of(TARGET);
        for (String id : ids) {
            RoomLibrary.Room room = RoomLibrary.load(server, id).orElse(null);
            if (room == null) {
                STEPS.add(new Step(0, p -> KillClaude.LOGGER.error("[roomShots] FAIL no baked room '{}': run gradlew roomBake", id)));
                continue;
            }
            for (String layer : room.skins().keySet()) {
                RoomReview.Loaded[] loaded = new RoomReview.Loaded[1];
                // A long wait after stamping: the client has to receive and build the chunks.
                STEPS.add(new Step(80, player -> {
                    try {
                        loaded[0] = RoomReview.load(player.serverLevel(), id, layer);
                        player.setGameMode(GameType.SPECTATOR);
                        RoomReview.enter(player, loaded[0]);
                    } catch (RoomReview.Problem problem) {
                        KillClaude.LOGGER.error("[roomShots] FAIL {} [{}]: {}", id, layer, problem.getMessage());
                    }
                }));
                for (Camera camera : cameras(room)) {
                    STEPS.add(new Step(30, player -> {
                        if (loaded[0] == null) return;
                        Vec3 origin = Vec3.atLowerCornerOf(loaded[0].placed().origin());
                        look(player, player.serverLevel(), camera.eye().add(origin), camera.lookAt().add(origin));
                    }));
                    STEPS.add(new Step(4, player -> {
                        if (loaded[0] == null) return;
                        shots++;
                        pendingShot = Path.of(REVIEW_DIR, layer, id, "shot_" + camera.name() + ".png");
                    }));
                }
            }
        }
    }

    /** The room's own cameras, then one from two blocks inside every socket and one from a high corner. All room-local. */
    private static List<Camera> cameras(RoomLibrary.Room room) {
        List<Camera> cameras = new ArrayList<>();
        for (RoomLibrary.Marker marker : room.markers("camera")) {
            var look = marker.data().getAsJsonArray("look");
            cameras.add(new Camera(marker.name() == null ? "camera" + cameras.size() : marker.name(), Vec3.atCenterOf(marker.pos()),
                    Vec3.atCenterOf(new BlockPos(look.get(0).getAsInt(), look.get(1).getAsInt(), look.get(2).getAsInt()))));
        }
        for (var socket : room.sockets().entrySet()) {
            Direction in = socket.getValue().facing().getOpposite();
            BlockPos inside = socket.getValue().pos().relative(in, 5).above();
            cameras.add(new Camera("socket_" + socket.getKey(), Vec3.atCenterOf(inside), Vec3.atCenterOf(inside.relative(in, 12))));
        }
        BlockPos min = room.playMin(), max = room.playMax();
        Vec3 corner = new Vec3(min.getX() + 1.5, max.getY() - 0.5, min.getZ() + 1.5);
        Vec3 middle = new Vec3((min.getX() + max.getX() + 1) / 2.0, min.getY() + 1, (min.getZ() + max.getZ() + 1) / 2.0);
        cameras.add(new Camera("corner", corner, middle));
        return cameras;
    }
}
