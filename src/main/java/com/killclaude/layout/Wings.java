package com.killclaude.layout;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.rooms.content.onboarding.Containment;
import com.killclaude.rooms.content.onboarding.LineOfSight;
import com.killclaude.rooms.content.onboarding.LoadTest;
import com.killclaude.rooms.content.onboarding.MovingParts;
import com.killclaude.rooms.content.sets.firework.FireworkShed;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Every branch of The Terraces, one entry each, and which of them a run gets (docs/FIRST_PLAYABLE.md §3). A new one is its
 * level or building, its entry here, its front on the map (BranchFronts) and its text.
 */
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

    private static final Map<String, Wing> ALL = new LinkedHashMap<>();

    private static void wing(String id, @Nullable Supplier<Site> level, ResourceLocation boss, Block wool, int color, String says) {
        ALL.put(id, new Wing(id, level, boss, wool, color, says));
    }

    static {
        wing("moving_parts", MovingParts::build, KcIds.STATIONMASTER, Blocks.LIGHT_BLUE_WOOL, 0x7FC8F0,
                "A garden railway. Decks, lifts and a turntable that keep moving over a drop. Boss: the Stationmaster, hit from behind.");
        wing("containment", Containment::build, KcIds.HALL_MONITOR, Blocks.PINK_WOOL, 0xF29AB8,
                "A walled playground. Locked rooms full of enemies, little jumping. Boss: the Hall Monitor, who runs into posts.");
        wing("load_test", LoadTest::build, KcIds.DOCKHAND, Blocks.YELLOW_WOOL, 0xF7D04A,
                "A quay warehouse. Push heavy crates onto plates. Boss: the Dockhand, who throws crates.");
        wing("line_of_sight", LineOfSight::build, KcIds.STARGAZER, Blocks.PURPLE_WOOL, 0xA66BE0,
                "An observatory in a cliff. Swing over gaps with the Hookshot. Boss: the Stargazer, hooked by its handles.");
        wing("drop_tower", null, KcIds.HIGH_STRIKER, Blocks.CYAN_WOOL, 0x35B5B5,
                "A fairground ride. Climb it, then drop on things. Boss: the High Striker, beaten by falling on its pad.");
        wing("greenhouse", null, KcIds.GARDENER, Blocks.LIME_WOOL, 0x86D43A,
                "A dome with a round garden in a pond. Valves flood it, and you swim up to thirsty flowers. Boss: the Gardener, hit while it drinks.");
    }

    /**
     * No run is dealt one of these yet, only the playground starts them: the one made from a set's rooms, anew for every seed
     * ({@link com.killclaude.rooms.sets.Layouts}), and The Sandbox's, until a run gets that far.
     */
    private static final Map<String, Wing> MADE = Map.of("firework_shed", new Wing("firework_shed", () -> Levels.get("firework_shed").join(), EnemyEntities.PARTY_POPPER.id(), Blocks.ORANGE_WOOL, 0xF2913D,
            FireworkShed.SET.says()),
            "hourglass", new Wing("hourglass", null, KcIds.id("egg_timer"), Blocks.WHITE_WOOL, 0xF4EAD2,
                    "An hourglass as tall as a tower. You fight on sand that runs out under you; wheels fill it and lift you again. Boss: the Egg Timer, stuck in the neck when it stands on the ring as the sand goes."));

    public static List<Wing> all() {
        return List.copyOf(ALL.values());
    }

    /** The Sandbox's, for practice: no run is dealt them yet. */
    public static List<Wing> sandbox() {
        return MADE.values().stream().filter(Wing::building).sorted(java.util.Comparator.comparing(Wing::id)).toList();
    }

    /** The main area to practise a branch from: a building stands on its own layer's. */
    public static String mapOf(String wing) {
        return sandbox().stream().anyMatch(w -> w.id().equals(wing)) ? "sandbox" : "terraces";
    }

    /** Whether this build still has it: a saved run may be older. */
    public static boolean exists(String id) {
        return ALL.containsKey(id);
    }

    public static Wing get(String id) {
        Wing wing = ALL.containsKey(id) ? ALL.get(id) : MADE.get(id);
        if (wing == null) throw new IllegalArgumentException("No wing " + id);
        return wing;
    }

    public static List<String> sealed() {
        return ALL.values().stream().filter(w -> !w.building()).map(Wing::id).toList();
    }

    public static List<String> buildings() {
        return ALL.values().stream().filter(Wing::building).map(Wing::id).toList();
    }

    /**
     * Deals wings to a hub's slots: three open. A slot named after a wing always holds that wing;
     * the others take sealed wings that have no slot of their own.
     *
     * @return slot to wing id; a slot that stays shut is missing
     */
    public static Map<String, String> deal(List<String> slots, long seed) {
        Random random = new Random(seed ^ 0x3A11);
        List<String> open = new ArrayList<>(slots);
        while (open.size() > 3) open.remove(random.nextInt(open.size()));
        List<String> pool = new ArrayList<>(sealed());
        pool.removeAll(slots);
        Collections.shuffle(pool, random);
        Map<String, String> out = new LinkedHashMap<>();
        for (String slot : open) out.put(slot, ALL.containsKey(slot) || MADE.containsKey(slot) ? slot : pool.remove(pool.size() - 1));
        return out;
    }
}
