package com.killclaude.rooms;

import com.killclaude.KcIds;
import com.killclaude.physics.BodyAssembler;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.world.ArenaSpawner;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The playground's review pad: one baked room at a time, stamped north of the moves course. Behind
 * the Rooms console and the photo mode ({@code gradlew roomShots}).
 */
public final class RoomReview {
    private RoomReview() {}

    /** The room's south edge sits on this line, centred on x = 0. */
    private static final int REVIEW_SOUTH_Z = -62;
    private static final String DATA_NAME = "killclaude_room_review";
    private static final String MARKER_TAG = "kc_room_marker";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Random RANDOM = new Random();
    /** The pad's physics bodies, in {@link PhysicsRegistry}. */
    public static final String OWNER = "room/review";

    public record Loaded(RoomLibrary.Room room, String layer, RoomLibrary.Skin skin, RoomStamper.Placed placed) {
        public Vec3 center(BlockPos local) {
            return Vec3.atCenterOf(placed.toWorld(local));
        }
    }

    /** A load that could not happen, with the message to show. */
    public static final class Problem extends Exception {
        public final Component message;

        Problem(Component message) {
            super(message.getString());
            this.message = message;
        }
    }

    /** What stands on the pad. Memory only: after a restart, load a room again. */
    private static @Nullable Loaded current;
    /** The skin the last room was loaded in: the next room comes up in the same one if it has it. */
    private static String lastLayer = "";

    public static @Nullable Loaded current() {
        return current;
    }

    /**
     * Stamps a room on the pad, replacing the last one.
     *
     * @param layer which skin; null for the skin the last room used, or the next skin if this room is the one loaded
     */
    public static Loaded load(ServerLevel level, String id, @Nullable String layer) throws Problem {
        if (!Playground.isPlayground(level)) throw new Problem(Component.translatable("killclaude.playground.error.not_inside"));
        Optional<RoomLibrary.Room> found = RoomLibrary.load(level.getServer(), id);
        if (found.isEmpty()) throw new Problem(Component.translatable("killclaude.room.error.unknown", id));
        RoomLibrary.Room room = found.get();
        List<String> skinIds = new ArrayList<>(room.skins().keySet());
        String skinId;
        if (layer != null) {
            skinId = layer;
        } else if (current != null && current.room().id().equals(id)) {
            // The same room asked for again: its next skin. This is how the Rooms console switches skins.
            skinId = skinIds.get((skinIds.indexOf(current.layer()) + 1) % skinIds.size());
        } else {
            skinId = skinIds.contains(lastLayer) ? lastLayer : skinIds.isEmpty() ? "" : skinIds.get(0);
        }
        RoomLibrary.Skin skin = room.skins().get(skinId);
        if (skin == null) {
            throw new Problem(Component.translatable("killclaude.room.error.layer", id, skinId, String.join(", ", room.skins().keySet())));
        }

        clearMarkers(level);
        ArenaSpawner.clear(level);
        // Local y = 0 is where feet go; the playground's ground block is one below that.
        BlockPos origin = new BlockPos(-(skin.origin().getX() + skin.size().getX() / 2), Playground.GROUND_Y + 1,
                REVIEW_SOUTH_Z - (skin.origin().getZ() + skin.size().getZ() - 1));
        ReviewState state = level.getDataStorage().computeIfAbsent(ReviewState.FACTORY, DATA_NAME);
        // Bodies first: one left behind would fall onto the bare pad, or sit inside the next room.
        BodyAssembler.remove(level, OWNER, state.box == null ? null : AABB.of(state.box).inflate(4));
        if (state.box != null) restoreGround(level, state.box);
        current = null;
        RoomStamper.Placed placed = RoomStamper.stamp(level, skin, origin);
        state.box = placed == null ? null : placed.box();
        state.setDirty();
        if (placed == null) throw new Problem(Component.translatable("killclaude.room.error.structure", skin.structure().toString()));
        BodyAssembler.assemble(level, room, placed, OWNER);
        current = new Loaded(room, skinId, skin, placed);
        lastLayer = skinId;
        return current;
    }

    /**
     * The room's reset (ROOM_KIT §4d), as far as it exists: bodies out, the room stamped again from
     * its baked structure, bodies built again. No physics state can leave a room unsolvable.
     *
     * @return how many bodies the room has again, or -1 if the structure is gone
     */
    public static int reset(ServerLevel level, Loaded loaded) {
        BodyAssembler.remove(level, OWNER, AABB.of(loaded.placed().box()).inflate(4));
        if (RoomStamper.stamp(level, loaded.skin(), loaded.placed().origin()) == null) return -1;
        return BodyAssembler.assemble(level, loaded.room(), loaded.placed(), OWNER).bodies().size();
    }

    /** Is this block the loaded room's reset button? */
    public static boolean isResetButton(ServerLevel level, BlockPos pos) {
        Loaded loaded = current;
        if (loaded == null || !Playground.isPlayground(level)) return false;
        for (RoomLibrary.Marker marker : loaded.room().markers("reset_button")) {
            if (loaded.placed().toWorld(marker.pos()).equals(pos)) return true;
        }
        return false;
    }

    /** Puts a player two blocks inside the room's {@code in} socket, looking in. */
    public static void enter(ServerPlayer player, Loaded loaded) {
        RoomLibrary.Socket entry = loaded.room().sockets().getOrDefault("in", loaded.room().sockets().values().stream().findFirst().orElse(null));
        Vec3 at;
        float yaw = 0;
        if (entry != null) {
            // From the socket's mouth through the wall, to two blocks inside the room.
            Direction in = entry.facing().getOpposite();
            at = Vec3.atBottomCenterOf(loaded.placed().toWorld(entry.pos()).relative(in, 5));
            yaw = in.toYRot();
        } else {
            at = Vec3.atBottomCenterOf(loaded.placed().box().getCenter());
        }
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), yaw, 0f);
        player.fallDistance = 0;
        // A room that needs a tool hands it over on the pad: in a run the party would own it already.
        if (loaded.room().requires().contains("tool_use")) {
            ItemStack tool = new ItemStack(PhysicsModule.TOOL_USE.get());
            if (!player.getInventory().contains(tool)) player.getInventory().add(tool);
        }
    }

    // ---- Markers, shown as floating labels ---------------------------------------------------

    /** Shows the loaded room's markers, or hides them if they are showing. @return how many are showing now */
    public static int toggleMarkers(ServerLevel level, Loaded loaded) {
        if (clearMarkers(level) > 0) return 0;
        int shown = 0;
        for (RoomLibrary.Marker marker : loaded.room().markers()) {
            String label = marker.kind() + (marker.mode().isEmpty() ? "" : " " + marker.mode())
                    + (marker.name() != null ? " " + marker.name() : "")
                    + (marker.data().has("hidden") ? " (hidden)" : "");
            if (label(level, loaded.center(marker.pos()), label)) shown++;
        }
        for (var socket : loaded.room().sockets().entrySet()) {
            if (label(level, loaded.center(socket.getValue().pos()).add(0, 1, 0), "socket " + socket.getKey())) shown++;
        }
        return shown;
    }

    private static boolean label(ServerLevel level, Vec3 at, String text) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:text_display");
        tag.putString("text", "{\"text\":\"" + text.replace("\\", "").replace("\"", "'") + "\"}");
        tag.putString("billboard", "center");
        // Read without a presence check: leaving it out logs an error for every label.
        tag.putString("alignment", "center");
        tag.putBoolean("see_through", true);
        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> e);
        if (entity == null) return false;
        entity.moveTo(at.x, at.y, at.z);
        entity.addTag(MARKER_TAG);
        return level.addFreshEntity(entity);
    }

    public static int clearMarkers(ServerLevel level) {
        List<? extends Display.TextDisplay> labels = level.getEntities(EntityTypeTest.forClass(Display.TextDisplay.class), e -> e.getTags().contains(MARKER_TAG));
        labels.forEach(Entity::discard);
        return labels.size();
    }

    // ---- A test wave at the room's spawn markers ---------------------------------------------

    /**
     * Stand-in for the Pacer: Tokens on ground markers, Cursors on air markers, a Spinner on a turret
     * marker, never within six blocks of a player.
     *
     * @return how many spawned
     */
    public static int wave(ServerLevel level, Loaded loaded) {
        int spawned = 0;
        spawned += spawn(level, loaded, "ground", KcIds.TOKEN, 6);
        spawned += spawn(level, loaded, "air", KcIds.CURSOR, 2);
        spawned += spawn(level, loaded, "turret", KcIds.SPINNER, 1);
        return spawned;
    }

    private static int spawn(ServerLevel level, Loaded loaded, String mode, ResourceLocation type, int count) {
        List<RoomLibrary.Marker> markers = new ArrayList<>(loaded.room().markers("spawn"));
        markers.removeIf(marker -> !marker.mode().equals(mode));
        Collections.shuffle(markers, RANDOM);
        int spawned = 0;
        for (RoomLibrary.Marker marker : markers) {
            if (spawned >= count) break;
            Vec3 at = Vec3.atBottomCenterOf(loaded.placed().toWorld(marker.pos()));
            boolean crowded = level.players().stream().anyMatch(player -> player.distanceToSqr(at) < 36);
            if (!crowded && ArenaSpawner.spawnAt(level, type, at)) spawned++;
        }
        return spawned;
    }

    // ---- The pad -----------------------------------------------------------------------------

    /** Puts the flat world back where the last room stood. */
    private static void restoreGround(ServerLevel level, BoundingBox box) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    BlockState want = y > Playground.GROUND_Y ? air
                            : y == Playground.GROUND_Y ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : y == Playground.GROUND_Y - 1 ? Blocks.DIRT.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    if (level.getBlockState(pos.set(x, y, z)) != want) level.setBlock(pos, want, FLAGS);
                }
            }
        }
    }

    /** Where the last reviewed room stands, so the next load can clear it. */
    static final class ReviewState extends SavedData {
        static final SavedData.Factory<ReviewState> FACTORY = new SavedData.Factory<>(ReviewState::new, ReviewState::load);

        @Nullable BoundingBox box;

        static ReviewState load(CompoundTag tag, HolderLookup.Provider registries) {
            ReviewState state = new ReviewState();
            int[] box = tag.getIntArray("box");
            if (box.length == 6) state.box = new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]);
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (box != null) tag.putIntArray("box", new int[] {box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            return tag;
        }
    }
}
