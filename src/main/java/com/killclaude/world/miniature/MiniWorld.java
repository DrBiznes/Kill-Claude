package com.killclaude.world.miniature;

import com.killclaude.KcIds;
import com.killclaude.meta.Worlds;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * A world with a model of its own on a worktable. A new one needs a line in {@link #ALL}, the model {@code world_<id>} with the
 * animations {@code idle} (finished) and {@code unfinished}, a picture and a name.
 *
 * @param id   the map's id, as in {@link Worlds}
 * @param plot the hub's plot its table stands on
 */
public record MiniWorld(String id, String plot) {
    /** In the order they are played. */
    public static final List<MiniWorld> ALL = List.of(new MiniWorld("terraces", "table_1"), new MiniWorld("sandbox", "table_2"));

    /** What a player gets to see on a table: something under a sheet, the model with a part missing, all of it. */
    public static final int COVERED = 0, UNFINISHED = 1, FINISHED = 2;

    /** Whether a player finds this table at all: it is theirs already, or the next one. Nobody can count what is still to come. */
    public static boolean stands(int world, Worlds mine) {
        return world >= 0 && world < ALL.size() && (world == 0 || mine.hasVisited(ALL.get(world).id) || mine.hasVisited(ALL.get(world - 1).id));
    }

    public int earned(Worlds mine) {
        return mine.hasBeaten(id) ? FINISHED : mine.hasVisited(id) ? UNFINISHED : COVERED;
    }

    /** What Claude called it when he made it. */
    public Component name() {
        return Component.translatable("killclaude.miniature." + id);
    }

    public ResourceLocation model() {
        return KcIds.id("world_" + id);
    }

    /** 64 by 64, a picture taken in the world, as Minecraft does for its own list. */
    public ResourceLocation icon() {
        return KcIds.id("textures/gui/world/" + id + ".png");
    }
}
