package com.killclaude.layout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Onboarding's wing pool and which of them a run gets (docs/FIRST_PLAYABLE.md §3). */
public final class Wings {
    private Wings() {}

    /** @param building stands on the Campus itself; otherwise a sealed site of its own, reached by lift */
    public record Wing(String id, boolean building, Block wool, int color) {
        public Component title() {
            return Component.translatable("killclaude.wing." + id);
        }
    }

    private static final Map<String, Wing> ALL = new LinkedHashMap<>();

    private static void wing(String id, boolean building, Block wool, int color) {
        ALL.put(id, new Wing(id, building, wool, color));
    }

    static {
        wing("moving_parts", false, Blocks.LIGHT_BLUE_WOOL, 0x7FC8F0);
        wing("containment", false, Blocks.PINK_WOOL, 0xF29AB8);
        wing("load_test", false, Blocks.YELLOW_WOOL, 0xF7D04A);
        wing("line_of_sight", false, Blocks.PURPLE_WOOL, 0xA66BE0);
        wing("drop_tower", true, Blocks.CYAN_WOOL, 0x35B5B5);
        wing("greenhouse", true, Blocks.LIME_WOOL, 0x86D43A);
    }

    public static Wing get(String id) {
        Wing wing = ALL.get(id);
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
     * Deals wings to a hub's slots: three open. A slot named after a building always holds that
     * building; the others take sealed wings. At least one building is offered where there are any.
     *
     * @return slot to wing id; a slot that stays shut is missing
     */
    public static Map<String, String> deal(List<String> slots, long seed) {
        Random random = new Random(seed ^ 0x3A11);
        List<String> built = new ArrayList<>(), caves = new ArrayList<>();
        for (String slot : slots) (ALL.containsKey(slot) && ALL.get(slot).building() ? built : caves).add(slot);
        List<String> open = new ArrayList<>(slots);
        while (open.size() > 3) open.remove(random.nextInt(open.size()));
        List<String> pool = new ArrayList<>(sealed());
        Collections.shuffle(pool, random);
        Map<String, String> out = new LinkedHashMap<>();
        for (String slot : open) out.put(slot, built.contains(slot) ? slot : pool.remove(pool.size() - 1));
        return out;
    }
}
