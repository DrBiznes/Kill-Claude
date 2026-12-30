package com.killclaude.rooms.content.frontier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * A board with chalk on it, the motif of this world (README §1): who is ahead, the mark to beat, what is left. Writing in the
 * air in front of a black board, which a game rewrites as often as it likes.
 */
public final class Boards {
    private Boards() {}

    private static final Map<String, Display.TextDisplay> LIVE = new HashMap<>();

    /**
     * @param id   one board, wherever it is asked for again
     * @param at   the middle of the writing, in the land
     * @param yaw  the way it faces: 0 south, 180 north, 90 west, -90 east
     * @param size 1 is a name tag's
     */
    public static void write(ServerLevel level, String id, Vec3 at, float yaw, float size, List<Component> lines) {
        write(level, id, at, yaw, size, lines, false);
    }

    /** @param turns whether it turns to whoever reads it, as something said does, with a dark ground and a narrow line */
    public static void write(ServerLevel level, String id, Vec3 at, float yaw, float size, List<Component> lines, boolean turns) {
        Display.TextDisplay board = LIVE.get(id);
        if (board == null || !board.isAlive() || board.level() != level) {
            board = EntityType.TEXT_DISPLAY.create(level);
            if (board == null) return;
            Vec3 world = FrontierWalk.world(at.x, at.y, at.z);
            board.moveTo(world.x, world.y, world.z, yaw, 0);
            level.addFreshEntity(board);
            LIVE.put(id, board);
        }
        MutableComponent text = Component.empty();
        for (int i = 0; i < lines.size(); i++) text.append(i == 0 ? Component.empty() : Component.literal("\n")).append(lines.get(i));
        CompoundTag tag = board.saveWithoutId(new CompoundTag());
        tag.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        tag.putString("billboard", turns ? "center" : "fixed");
        tag.putInt("background", turns ? 0xB0000000 : 0);
        tag.putInt("line_width", turns ? 150 : 400);
        tag.putFloat("view_range", 2.5f);
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(size, size, size));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        board.load(tag);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }

    public static void wipe(String id) {
        Display.TextDisplay board = LIVE.remove(id);
        if (board != null) board.discard();
    }

    public static void forget() {
        LIVE.values().forEach(Display.TextDisplay::discard);
        LIVE.clear();
    }

    /** Big words in the middle of the screen, for a count and a result. */
    public static void title(ServerPlayer player, Component big, Component small, int ticks) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(2, ticks, 6));
        player.connection.send(new ClientboundSetSubtitleTextPacket(small));
        player.connection.send(new ClientboundSetTitleTextPacket(big));
    }

    /** 1:02.3 */
    public static String time(int ticks) {
        return String.format(java.util.Locale.ROOT, "%d:%04.1f", ticks / 1200, ticks % 1200 / 20.0);
    }
}
