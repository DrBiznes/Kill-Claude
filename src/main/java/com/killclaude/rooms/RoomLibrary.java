package com.killclaude.rooms;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.killclaude.KillClaude;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

/**
 * Baked room metadata, read from {@code data/killclaude/kc_room/<id>.json}. This and
 * {@link RoomStamper} are all the game needs of a room: no kit, shell or room code runs in play.
 */
public final class RoomLibrary {
    private RoomLibrary() {}

    public static final String FOLDER = "kc_room";

    /**
     * @param structure the structure template to stamp
     * @param origin    room-local position of the structure's minimum corner
     */
    public record Skin(ResourceLocation structure, BlockPos origin, Vec3i size) {}

    /**
     * @param pos    room-local: the middle floor-level block of the opening, at its outer mouth
     * @param facing out of the room
     */
    public record Socket(BlockPos pos, Direction facing) {}

    /**
     * @param kind   spawn, chest, pickup, hint_sign, reset_button, respawn, anchor, camera, body, joint or path
     * @param pos    room-local
     * @param data   the marker's other fields as baked: {@code mode}, {@code hidden}, {@code key}, {@code look}, {@code zone}
     */
    public record Marker(String kind, @Nullable String name, BlockPos pos, @Nullable Direction facing, JsonObject data) {
        public String mode() {
            return data.has("mode") ? data.get("mode").getAsString() : "";
        }
    }

    /**
     * @param type    dev, combat, puzzle, parkour or treasure
     * @param playMin,playMax room-local corners of the play volume (the envelope is outside them)
     * @param requires tools and moves the party must own, such as {@code tool_use}
     */
    public record Room(String id, String type, BlockPos playMin, BlockPos playMax, Map<String, Skin> skins, Map<String, Socket> sockets,
            List<Marker> markers, List<String> requires) {
        public List<Marker> markers(String kind) {
            return markers.stream().filter(marker -> marker.kind().equals(kind)).toList();
        }
    }

    public static Optional<Room> load(MinecraftServer server, String id) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(KillClaude.MODID, FOLDER + "/" + id + ".json");
        Optional<Resource> resource = server.getResourceManager().getResource(file);
        if (resource.isEmpty()) return Optional.empty();
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            Map<String, Skin> skins = new LinkedHashMap<>();
            for (var entry : json.getAsJsonObject("skins").entrySet()) {
                JsonObject skin = entry.getValue().getAsJsonObject();
                skins.put(entry.getKey(), new Skin(ResourceLocation.parse(skin.get("structure").getAsString()),
                        pos(skin.getAsJsonArray("origin")), pos(skin.getAsJsonArray("size"))));
            }
            Map<String, Socket> sockets = new LinkedHashMap<>();
            for (var entry : json.getAsJsonObject("sockets").entrySet()) {
                JsonObject socket = entry.getValue().getAsJsonObject();
                Direction facing = Direction.byName(socket.get("facing").getAsString());
                if (facing == null) throw new IllegalStateException("bad facing");
                sockets.put(entry.getKey(), new Socket(pos(socket.getAsJsonArray("pos")), facing));
            }
            List<Marker> markers = new ArrayList<>();
            for (var element : json.getAsJsonArray("markers")) {
                JsonObject marker = element.getAsJsonObject();
                markers.add(new Marker(marker.get("kind").getAsString(), marker.has("name") ? marker.get("name").getAsString() : null,
                        pos(marker.getAsJsonArray("pos")), marker.has("facing") ? Direction.byName(marker.get("facing").getAsString()) : null, marker));
            }
            List<String> requires = new ArrayList<>();
            if (json.has("requires")) json.getAsJsonArray("requires").forEach(entry -> requires.add(entry.getAsString()));
            JsonArray play = json.getAsJsonArray("play");
            return Optional.of(new Room(id, json.get("type").getAsString(),
                    new BlockPos(play.get(0).getAsInt(), play.get(1).getAsInt(), play.get(2).getAsInt()),
                    new BlockPos(play.get(3).getAsInt(), play.get(4).getAsInt(), play.get(5).getAsInt()), skins, sockets, markers, requires));
        } catch (Exception e) {
            KillClaude.LOGGER.error("Could not read room metadata {}", file, e);
            return Optional.empty();
        }
    }

    /** Every baked room id, sorted. */
    public static List<String> ids(MinecraftServer server) {
        List<String> ids = new ArrayList<>();
        String prefix = FOLDER + "/", suffix = ".json";
        for (ResourceLocation file : server.getResourceManager().listResources(FOLDER, path -> path.getPath().endsWith(suffix)).keySet()) {
            if (!file.getNamespace().equals(KillClaude.MODID)) continue;
            String path = file.getPath();
            ids.add(path.substring(prefix.length(), path.length() - suffix.length()));
        }
        ids.sort(null);
        return ids;
    }

    private static BlockPos pos(JsonArray array) {
        return new BlockPos(array.get(0).getAsInt(), array.get(1).getAsInt(), array.get(2).getAsInt());
    }
}
