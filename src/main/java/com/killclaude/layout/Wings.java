package com.killclaude.layout;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.rooms.content.sets.sand.SandWorks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sets.Layouts;
import java.util.List;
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
     * @param boss  who waits at its end, or null while its last fight is still an ordinary one
     * @param says  one sentence or two for the live director
     */
    public record Wing(String id, @Nullable Supplier<Site> level, @Nullable ResourceLocation boss, Block wool, int color, String says) {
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

    /** Started from the playground only, until james has played it (docs/sets/SAND_WORKS.md). */
    private static final Wing SAND_WORKS = new Wing(SandWorks.SET.id(), () -> Levels.get(SandWorks.SET.id()).join(), EnemyEntities.CORE_DUMPER.id(), Blocks.MAGENTA_WOOL, 0xC74EBD, SandWorks.SET.says());

    /**
     * Started from the playground only: branches of a world that has no {@link Layer} yet, or that james hasn't played. No run draws one.
     * One line each; {@code host} is the map such a run stands on.
     */
    public record Guest(Wing wing, String host, String world) {}

    /** The Frontier's saloon brawl. Its world has no layer yet, so it stands on another's map (docs/layers/frontier). */
    private static final Wing LAST_CALL = new Wing(com.killclaude.rooms.content.frontier.LastCall.ID, () -> Levels.get(com.killclaude.rooms.content.frontier.LastCall.ID).join(), null, Blocks.BROWN_WOOL, 0x8A5A2B,
            "A bar-room brawl in a saloon. Weapons count for little: the party fights with Tool Use, which grabs and throws the kegs.");

    private static final List<Guest> GUESTS = List.of(
            new Guest(SAND_WORKS, "sandbox", "sandbox"),
            new Guest(LAST_CALL, "sandbox", "frontier"));

    public static List<Guest> guests() {
        return GUESTS;
    }

    /** One that two layers share is in here once. */
    public static List<Wing> all() {
        return Layers.ALL.stream().flatMap(layer -> layer.branches().stream()).distinct().toList();
    }

    /** Whether this build still has it: a saved run may be older. */
    public static boolean exists(String id) {
        return all().stream().anyMatch(wing -> wing.id().equals(id)) || GUESTS.stream().anyMatch(guest -> guest.wing().id().equals(id));
    }

    public static Wing get(String id) {
        for (Guest guest : GUESTS) if (guest.wing().id().equals(id)) return guest.wing();
        return all().stream().filter(wing -> wing.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No wing " + id));
    }
}
