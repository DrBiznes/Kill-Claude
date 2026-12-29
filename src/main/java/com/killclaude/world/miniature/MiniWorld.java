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
 * @param place which of the workshop's places its table stands on ({@code HubWorlds.PLACES}). The first world has the middle of the back wall
 * @param layer which layer of a run it can be, from 1. Several worlds can be the same one
 */
public record MiniWorld(String id, int place, int layer) {
    /** In the order they are played. The hub's tables remember a world by its place in here, so a new one goes at the end. */
    public static final List<MiniWorld> ALL = List.of(new MiniWorld("terraces", 3, 1), new MiniWorld("sandbox", 2, 2),
            new MiniWorld("cold_storage", 1, 3), new MiniWorld("cache", 5, 3),
            new MiniWorld("fine_print", 6, 3), new MiniWorld("frontier", 4, 2));

    /** What a player gets to see on a table: something under a sheet, the model with a part missing, all of it. */
    public static final int COVERED = 0, UNFINISHED = 1, FINISHED = 2;

    /** Whether a player finds this table: it is theirs already, or a run can take them there next. Otherwise its place is a cluttered bench, so nobody can count what is still to come. */
    public static boolean stands(int world, Worlds mine) {
        if (world < 0 || world >= ALL.size()) return false;
        MiniWorld it = ALL.get(world);
        return it.layer == 1 || mine.hasVisited(it.id) || ALL.stream().anyMatch(before -> before.layer == it.layer - 1 && mine.hasVisited(before.id));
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
