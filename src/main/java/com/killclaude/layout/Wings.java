package com.killclaude.layout;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.rooms.content.sets.firework.FireworkShed;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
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

        public Component title() {
            return Component.translatable("killclaude.wing." + id);
        }
    }

    /** Made from a set's rooms, anew for every seed ({@link com.killclaude.rooms.sets.Layouts}). No run is dealt one yet: only the playground starts them. */
    private static final Map<String, Wing> MADE = Map.of("firework_shed", new Wing("firework_shed", () -> Levels.get("firework_shed").join(), EnemyEntities.PARTY_POPPER.id(), Blocks.ORANGE_WOOL, 0xF2913D,
            FireworkShed.SET.says()));

    public static List<Wing> all() {
        return Layers.ALL.stream().flatMap(layer -> layer.branches().stream()).toList();
    }

    /** Whether this build still has it: a saved run may be older. */
    public static boolean exists(String id) {
        return all().stream().anyMatch(wing -> wing.id().equals(id));
    }

    public static Wing get(String id) {
        Wing made = MADE.get(id);
        return made != null ? made : all().stream().filter(wing -> wing.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No wing " + id));
    }
}
