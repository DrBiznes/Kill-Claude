package com.killclaude.layout;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.rooms.content.sandbox.GarbageCollection;
import com.killclaude.rooms.content.sandbox.PullRequest;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sets.Layouts;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** Every branch of every layer, by id. Which layer has which is in {@link Layer}. */
public final class Wings {
    private Wings() {}

    /**
     * @param level the sealed level it is, reached through its front; null for one that stands in the main area
     * @param boss  who waits at its end
     * @param says  one sentence or two for the live director
     */
    public record Wing(String id, @Nullable Supplier<Site> level, ResourceLocation boss, Block wool, int color, String says) {
        /** Stands in the main area itself. */
        public boolean building() {
            return level == null;
        }

        /** Laid out from a set's rooms by the run's seed, so it is another branch every time ({@link Layouts}). */
        public boolean made() {
            return Layouts.has(id);
        }

        public Component title() {
            return Component.translatable("killclaude.wing." + id);
        }
    }

    /** Hidden branches of The Sandbox. They wait here until that layer is in {@link Layers#ALL} and names them itself: only the playground starts them. */
    private static final Map<String, Wing> HIDDEN = new LinkedHashMap<>();

    static {
        HIDDEN.put("garbage_collection", new Wing("garbage_collection", GarbageCollection::build, EnemyEntities.SWEEPER.id(), Blocks.BROWN_WOOL, 0xB07A4A,
                "The inside of a sandcastle. Every anchor crumbles once somebody hangs on it and falls as a weight. Boss: the Sweeper, opened by dropping weights on it."));
        HIDDEN.put("pull_request", new Wing("pull_request", PullRequest::build, EnemyEntities.STACKER.id(), Blocks.RED_WOOL, 0xE0574A,
                "A wall of drawers. Pull them out by their orange handles with the Hookshot and walk on them. Boss: the Stacker, whose stack is pulled out from under it."));
    }

    public static List<Wing> hidden() {
        return List.copyOf(HIDDEN.values());
    }

    public static List<Wing> all() {
        return Layers.ALL.stream().flatMap(layer -> layer.branches().stream()).toList();
    }

    /** The landmark branches of layers no run gets to yet. */
    public static List<Wing> unfinished() {
        return Layers.UNFINISHED.stream().flatMap(layer -> layer.branches().stream()).toList();
    }

    /** Whether this build still has it: a saved run may be older. */
    public static boolean exists(String id) {
        return all().stream().anyMatch(wing -> wing.id().equals(id));
    }

    public static Wing get(String id) {
        if (HIDDEN.containsKey(id)) return HIDDEN.get(id);
        return Stream.concat(all().stream(), Layers.UNFINISHED.stream().flatMap(layer -> layer.branches().stream())).filter(wing -> wing.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No wing " + id));
    }
}
