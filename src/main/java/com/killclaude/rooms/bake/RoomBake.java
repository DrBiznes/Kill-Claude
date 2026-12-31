package com.killclaude.rooms.bake;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import com.killclaude.rooms.RoomLibrary;
import com.killclaude.rooms.def.Marker;
import com.killclaude.rooms.def.RoomBuilder;
import com.killclaude.rooms.def.RoomDef;
import com.killclaude.rooms.def.RoomIndex;
import com.killclaude.rooms.def.RoomMeta;
import com.killclaude.rooms.kit.LayerKit;
import com.killclaude.rooms.kit.LayerType;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.kit.Painter;
import com.killclaude.rooms.shell.Dressing;
import com.killclaude.rooms.shell.Shell;
import com.killclaude.rooms.shell.ShellGenerator;
import com.killclaude.rooms.shell.ShellResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * The room bake (ROOM_KIT §1, §9), run by datagen: {@code gradlew roomBake [-Proom=<id>]
 * [-Player=<layer>]}. For every room and every layer type it allows: shell, bespoke pass, dressing,
 * checks, then the structure, the metadata, the map texture and the review folder. Then the
 * re-skin check across the room's skins, and {@code skins.png}. Throws at the end if any room
 * failed, so the Gradle task fails.
 *
 * <p>{@code -Player} writes one skin's structure, map and review folder and leaves the others'
 * files alone. Every skin is still built in memory, so the metadata and the re-skin check are whole.
 */
public final class RoomBake implements DataProvider {
    /** Bake only this room id. Empty: all of them. */
    private static final String ONLY = System.getProperty("killclaude.bake.room", "");
    /** Write only this layer type's skin. Empty: all of them. */
    private static final String ONLY_LAYER = System.getProperty("killclaude.bake.layer", "");
    /** {@code src/generated/resources}, set by the Gradle run. */
    private static final String OUT_DIR = System.getProperty("killclaude.bake.out", "src/generated/resources");
    private static final String REVIEW_DIR = System.getProperty("killclaude.bake.review", "build/room-review");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int REVIEW_SCALE = 12;

    private RoomBake(PackOutput output) {}

    public static void gather(GatherDataEvent event) {
        if (!ClothesViews.WHICH.isEmpty()) {
            event.getGenerator().addProvider(true, new ClothesViews());
            return;
        }
        if (!LevelViews.LEVEL.isEmpty()) {
            event.getGenerator().addProvider(event.includeServer(), new LevelViews());
            return;
        }
        event.getGenerator().addProvider(event.includeServer(), (DataProvider.Factory<RoomBake>) RoomBake::new);
    }

    @Override
    public String getName() {
        return "Kill Claude rooms";
    }

    /**
     * Files are written directly into the project, not through datagen's own output folder: datagen
     * deletes every file there that was not written through its cache this time, which would wipe
     * the other rooms on a one-room bake. Its real output folder is a throwaway under build/.
     */
    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            Path data = Path.of(OUT_DIR, "data", KillClaude.MODID);
            Path assets = Path.of(OUT_DIR, "assets", KillClaude.MODID);
            Path review = Path.of(REVIEW_DIR);
            List<String> failed = new ArrayList<>();
            int baked = 0;
            if (!ONLY_LAYER.isEmpty()) LayerType.byId(ONLY_LAYER);
            java.util.Map<String, String> footprints = new java.util.HashMap<>();
            for (RoomDef def : RoomIndex.all()) {
                String id = def.meta().id;
                if (!ONLY.isEmpty() && !ONLY.equals(id)) continue;
                if (!ONLY_LAYER.isEmpty() && def.meta().layers.stream().noneMatch(layer -> layer.id().equals(ONLY_LAYER))) continue;
                baked++;
                try {
                    Baked result = bake(def, data, assets, review);
                    if (!result.ok()) failed.add(id);
                    String wing = def.meta().wing;
                    if (wing != null) {
                        // Identity (ROOM_KIT §9b): no two rooms of a wing share a floor plan.
                        String twin = footprints.put(wing + "#" + result.footprint(), id);
                        if (twin != null) failed.add(id + " (same footprint as " + twin + " in wing " + wing + ")");
                    }
                } catch (IOException | RuntimeException e) {
                    KillClaude.LOGGER.error("[roomBake] {} threw", id, e);
                    failed.add(id + " (" + e + ")");
                }
            }
            if (baked == 0) {
                throw new IllegalStateException("[roomBake] no room has the id '" + ONLY + "'" + (ONLY_LAYER.isEmpty() ? "" : " and a '" + ONLY_LAYER + "' skin"));
            }
            KillClaude.LOGGER.info("[roomBake] baked {} rooms, {} failed; data in {}, review in {}", baked, failed.size(), data.toAbsolutePath(), review.toAbsolutePath());
            if (!failed.isEmpty()) throw new IllegalStateException("[roomBake] failed: " + failed);
        });
    }

    /**
     * @param ok        no check failed
     * @param footprint a hash of the play volume's floor plan, to catch two rooms of one wing with the same shape
     */
    record Baked(boolean ok, long footprint) {}

    static Baked bake(RoomDef def, Path data, Path assets, Path review) throws IOException {
        RoomMeta meta = def.meta();
        boolean ok = true;
        JsonObject skins = new JsonObject();
        ShellResult last = null;
        RoomBuilder lastBuilder = null;
        List<Reskin.Skin> built = new ArrayList<>();
        List<RoomBuilder> builders = new ArrayList<>();
        // The same in every skin: whatever changes collision rolls on this (ROOM_KIT §5).
        long shapeSeed = Mix.hash(meta.id.hashCode() * 31L, 0, 0, 0);
        for (LayerType layer : meta.layers) {
            LayerKit kit = layer.kit();
            long seed = Mix.hash(meta.id.hashCode() * 31L + layer.id().hashCode(), 0, 0, 0);
            Canvas canvas = new Canvas();
            Painter painter = new Painter(canvas, kit, seed, shapeSeed, meta.depth);
            Shell shell = new Shell();
            def.shape(shell);
            ShellResult result = ShellGenerator.generate(shell, kit, painter);
            RoomBuilder builder = new RoomBuilder(painter, result);
            def.build(builder);
            PhysicsChecks.prepare(canvas, builder);
            int props = Dressing.run(result, painter, builder.keepClearBoxes());
            int lamps = new Lighting(canvas).fill(result, kit.lightFloor());
            BakeReport report = Checks.run(meta, layer.id(), kit, canvas, result, builder, props, lamps);
            built.add(new Reskin.Skin(layer.id(), canvas, result, report));
            builders.add(builder);
            last = result;
            lastBuilder = builder;

            JsonObject skin = new JsonObject();
            skin.addProperty("structure", KillClaude.MODID + ":room/" + layer.id() + "/" + meta.id);
            skin.add("origin", ints(canvas.minX(), canvas.minY(), canvas.minZ()));
            skin.add("size", ints(canvas.sizeX(), canvas.sizeY(), canvas.sizeZ()));
            skins.add(layer.id(), skin);
        }
        Reskin.check(built);
        // Bodies are part of the collision rule: same boxes, cells, masses, joints and paths in every skin.
        List<String> firstBodies = PhysicsChecks.signature(built.get(0).canvas(), builders.get(0));
        for (int i = 1; i < built.size(); i++) {
            List<String> bodies = PhysicsChecks.signature(built.get(i).canvas(), builders.get(i));
            if (bodies.equals(firstBodies)) continue;
            String differs = "the number of bodies, joints and paths";
            for (int line = 0; line < Math.min(bodies.size(), firstBodies.size()); line++) {
                if (!bodies.get(line).equals(firstBodies.get(line))) {
                    differs = firstBodies.get(line) + " in [" + built.get(0).layer() + "], " + bodies.get(line) + " here";
                    break;
                }
            }
            built.get(i).report().add(BakeReport.Level.FAIL, "physics", "bodies differ between skins: " + differs);
        }
        byte[] skinsPng = Renders.png(Renders.skins(built, REVIEW_SCALE));

        for (int i = 0; i < built.size(); i++) {
            Reskin.Skin skin = built.get(i);
            Canvas canvas = skin.canvas();
            ShellResult result = skin.shell();
            BakeReport report = skin.report();
            String layer = skin.layer();
            ok &= !report.failed();
            if (!ONLY_LAYER.isEmpty() && !ONLY_LAYER.equals(layer)) continue;

            write(data.resolve("structure/room/" + layer + "/" + meta.id + ".nbt"), StructureWriter.write(canvas));
            write(assets.resolve("textures/gui/map/rooms/" + layer + "/" + meta.id + ".png"), Renders.png(Renders.plan(canvas, result, 1, false)));

            Path folder = review.resolve(layer).resolve(meta.id);
            write(folder.resolve("report.txt"), report.text().getBytes(StandardCharsets.UTF_8));
            write(folder.resolve("report.json"), GSON.toJson(report.json()).getBytes(StandardCharsets.UTF_8));
            write(folder.resolve("plan.png"), Renders.png(Renders.plan(canvas, result, REVIEW_SCALE, true, builders.get(i).markers(), report.criticalPath)));
            for (Direction side : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                write(folder.resolve("elev_" + side.getName() + ".png"), Renders.png(Renders.elevation(canvas, result, side, REVIEW_SCALE)));
            }
            write(folder.resolve("section_x.png"), Renders.png(Renders.section(canvas, true, (canvas.minZ() + canvas.maxZ()) / 2, REVIEW_SCALE)));
            write(folder.resolve("section_z.png"), Renders.png(Renders.section(canvas, false, (canvas.minX() + canvas.maxX()) / 2, REVIEW_SCALE)));
            write(folder.resolve("skins.png"), skinsPng);
            KillClaude.LOGGER.info("[roomBake] {}", report.text().lines().findFirst().orElse(""));
            for (BakeReport.Line line : report.lines) {
                if (line.level() == BakeReport.Level.FAIL || line.level() == BakeReport.Level.WARN) {
                    KillClaude.LOGGER.warn("[roomBake]   {} {}: {}", line.level(), line.check(), line.message());
                }
            }
        }
        if (last == null) throw new IllegalStateException("The room lists no layer types");

        // The ROOMS §1 fields, then what the game needs to use the room: play bounds, sockets, markers, skins.
        JsonObject json = new JsonObject();
        json.addProperty("id", meta.id);
        json.addProperty("type", meta.type.id());
        if (meta.wing != null) {
            json.addProperty("wing", meta.wing);
            json.addProperty("slot", meta.slot);
            json.addProperty("alt", meta.alt);
        }
        json.add("layers", strings(meta.layers.stream().map(LayerType::id).toList()));
        json.add("requires", strings(meta.requires));
        json.add("teaches", strings(meta.teaches));
        json.add("players", ints(meta.minPlayers, meta.maxPlayers));
        json.addProperty("difficulty", meta.difficulty);
        json.add("hints", strings(meta.hints));
        json.addProperty("depth", meta.depth);
        json.addProperty("unique", meta.unique);
        int[] play = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        long footprint = 0;
        for (ShellResult.ZoneArea area : last.areas) {
            play[0] = Math.min(play[0], area.minX);
            play[1] = Math.min(play[1], area.zone.lo());
            play[2] = Math.min(play[2], area.minZ);
            play[3] = Math.max(play[3], area.maxX);
            play[4] = Math.max(play[4], area.zone.ceiling() - 1);
            play[5] = Math.max(play[5], area.maxZ);
        }
        for (ShellResult.ZoneArea area : last.areas) {
            // Order-free, and relative to the play volume's corner, so the same shape hashes the same anywhere.
            for (int[] column : area.columns) footprint += Mix.hash(0x5EED, column[0] - play[0], 0, column[1] - play[2]);
        }
        json.add("play", ints(play));

        JsonObject sockets = new JsonObject();
        for (ShellResult.Socket socket : last.sockets) {
            JsonObject entry = new JsonObject();
            entry.add("pos", ints(socket.x(), socket.y(), socket.z()));
            entry.addProperty("facing", socket.facing().getName());
            sockets.add(socket.name(), entry);
        }
        json.add("sockets", sockets);

        JsonArray markers = new JsonArray();
        for (Marker marker : lastBuilder.markers()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("kind", marker.kind);
            if (marker.name != null) entry.addProperty("name", marker.name);
            entry.add("pos", ints(marker.x, marker.y, marker.z));
            if (marker.facing != null) entry.addProperty("facing", marker.facing.getName());
            marker.data.forEach((key, value) -> entry.add(key, GSON.toJsonTree(value)));
            markers.add(entry);
        }
        json.add("markers", markers);
        if (!lastBuilder.controllers().isEmpty()) json.add("controllers", GSON.toJsonTree(lastBuilder.controllers()));
        json.add("skins", skins);
        write(data.resolve(RoomLibrary.FOLDER + "/" + meta.id + ".json"), (GSON.toJson(json) + "\n").getBytes(StandardCharsets.UTF_8));
        return new Baked(ok, footprint);
    }

    private static JsonArray strings(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private static JsonArray ints(int... values) {
        JsonArray array = new JsonArray();
        for (int value : values) array.add(value);
        return array;
    }

    private static void write(Path path, byte[] bytes) throws IOException {
        if (Files.exists(path) && Arrays.equals(Files.readAllBytes(path), bytes)) return;
        Files.createDirectories(path.getParent());
        Files.write(path, bytes);
    }
}
