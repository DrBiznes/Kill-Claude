package com.killclaude.rooms.bake;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import com.killclaude.rooms.RoomLibrary;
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
 * The room bake (ROOM_KIT §1, §9), run by datagen: {@code gradlew roomBake [-Proom=<id>]}. For
 * every room and every layer type it allows: shell, bespoke pass, dressing, checks, then the
 * structure, the metadata, the map texture and the review folder. Throws at the end if any room
 * failed, so the Gradle task fails.
 */
public final class RoomBake implements DataProvider {
    /** Bake only this room id. Empty: all of them. */
    private static final String ONLY = System.getProperty("killclaude.bake.room", "");
    /** {@code src/generated/resources}, set by the Gradle run. */
    private static final String OUT_DIR = System.getProperty("killclaude.bake.out", "src/generated/resources");
    private static final String REVIEW_DIR = System.getProperty("killclaude.bake.review", "build/room-review");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int REVIEW_SCALE = 12;

    private RoomBake(PackOutput output) {}

    public static void gather(GatherDataEvent event) {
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
            for (RoomDef def : RoomIndex.all()) {
                String id = def.meta().id;
                if (!ONLY.isEmpty() && !ONLY.equals(id)) continue;
                baked++;
                try {
                    if (!bake(def, data, assets, review)) failed.add(id);
                } catch (IOException | RuntimeException e) {
                    KillClaude.LOGGER.error("[roomBake] {} threw", id, e);
                    failed.add(id + " (" + e + ")");
                }
            }
            if (baked == 0) throw new IllegalStateException("[roomBake] no room has the id '" + ONLY + "'");
            KillClaude.LOGGER.info("[roomBake] baked {} rooms, {} failed; data in {}, review in {}", baked, failed.size(), data.toAbsolutePath(), review.toAbsolutePath());
            if (!failed.isEmpty()) throw new IllegalStateException("[roomBake] failed: " + failed);
        });
    }

    /** @return false if a check failed */
    static boolean bake(RoomDef def, Path data, Path assets, Path review) throws IOException {
        RoomMeta meta = def.meta();
        boolean ok = true;
        JsonObject skins = new JsonObject();
        ShellResult last = null;
        for (LayerType layer : meta.layers) {
            LayerKit kit = layer.kit();
            long seed = Mix.hash(meta.id.hashCode() * 31L + layer.id().hashCode(), 0, 0, 0);
            Canvas canvas = new Canvas();
            Painter painter = new Painter(canvas, kit, seed, meta.depth);
            Shell shell = new Shell();
            def.shape(shell);
            ShellResult result = ShellGenerator.generate(shell, kit, painter);
            def.build(new RoomBuilder(painter, result));
            int props = Dressing.run(result, painter);
            int lamps = new Lighting(canvas).fill(result, kit.lightFloor());
            BakeReport report = Checks.run(meta, layer.id(), kit, canvas, result, props, lamps);
            ok &= !report.failed();
            last = result;

            write(data.resolve("structure/room/" + layer.id() + "/" + meta.id + ".nbt"), StructureWriter.write(canvas));
            write(assets.resolve("textures/gui/map/rooms/" + layer.id() + "/" + meta.id + ".png"), Renders.png(Renders.plan(canvas, result, 1, false)));

            Path folder = review.resolve(layer.id()).resolve(meta.id);
            write(folder.resolve("report.txt"), report.text().getBytes(StandardCharsets.UTF_8));
            write(folder.resolve("report.json"), GSON.toJson(report.json()).getBytes(StandardCharsets.UTF_8));
            write(folder.resolve("plan.png"), Renders.png(Renders.plan(canvas, result, REVIEW_SCALE, true)));
            for (Direction side : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                write(folder.resolve("elev_" + side.getName() + ".png"), Renders.png(Renders.elevation(canvas, result, side, REVIEW_SCALE)));
            }
            write(folder.resolve("section_x.png"), Renders.png(Renders.section(canvas, true, (canvas.minZ() + canvas.maxZ()) / 2, REVIEW_SCALE)));
            write(folder.resolve("section_z.png"), Renders.png(Renders.section(canvas, false, (canvas.minX() + canvas.maxX()) / 2, REVIEW_SCALE)));
            KillClaude.LOGGER.info("[roomBake] {}", report.text().lines().findFirst().orElse(""));
            for (BakeReport.Line line : report.lines) {
                if (line.level() == BakeReport.Level.FAIL || line.level() == BakeReport.Level.WARN) {
                    KillClaude.LOGGER.warn("[roomBake]   {} {}: {}", line.level(), line.check(), line.message());
                }
            }

            JsonObject skin = new JsonObject();
            skin.addProperty("structure", KillClaude.MODID + ":room/" + layer.id() + "/" + meta.id);
            skin.add("origin", ints(canvas.minX(), canvas.minY(), canvas.minZ()));
            skin.add("size", ints(canvas.sizeX(), canvas.sizeY(), canvas.sizeZ()));
            skins.add(layer.id(), skin);
        }

        JsonObject json = new JsonObject();
        json.addProperty("id", meta.id);
        json.addProperty("type", meta.type);
        JsonArray layers = new JsonArray();
        meta.layers.forEach(layer -> layers.add(layer.id()));
        json.add("layers", layers);
        json.addProperty("depth", meta.depth);
        json.addProperty("unique", meta.unique);
        JsonObject sockets = new JsonObject();
        if (last != null) {
            for (ShellResult.Socket socket : last.sockets) {
                JsonObject entry = new JsonObject();
                entry.add("pos", ints(socket.x(), socket.y(), socket.z()));
                entry.addProperty("facing", socket.facing().getName());
                sockets.add(socket.name(), entry);
            }
        }
        json.add("sockets", sockets);
        json.add("skins", skins);
        write(data.resolve(RoomLibrary.FOLDER + "/" + meta.id + ".json"), (GSON.toJson(json) + "\n").getBytes(StandardCharsets.UTF_8));
        return ok;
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
