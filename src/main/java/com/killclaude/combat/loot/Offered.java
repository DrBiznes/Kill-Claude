package com.killclaude.combat.loot;

import com.killclaude.run.RunManager;
import com.killclaude.run.save.SavePart;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The weapons a run has rolled for each player so far, whether they took them or not (docs/TIERS.md §3). {@link WeaponLoot} looks
 * here so that a chest doesn't hold again what the last one held and was left in it. One list for the whole run. Server thread only.
 */
public final class Offered {
    private Offered() {}

    private static final Map<UUID, Set<String>> SEEN = new HashMap<>();

    /** What this player has been offered in the run that is on. Empty for nobody in particular. */
    static Set<String> of(@Nullable Player player) {
        return player == null ? Set.of() : SEEN.getOrDefault(player.getUUID(), Set.of());
    }

    /** Only in a run: the playground and the tests roll for the same player thousands of times. */
    static void note(@Nullable Player player, String weapon) {
        if (player != null && RunManager.current() != null) remember(player, weapon);
    }

    /** As {@link #note}, run or not: for tests. */
    public static void remember(Player player, String weapon) {
        SEEN.computeIfAbsent(player.getUUID(), id -> new LinkedHashSet<>()).add(weapon);
    }

    public static void forget(Player player) {
        SEEN.remove(player.getUUID());
    }

    /** A run begins, new or again, or goes on into its next layer. Keep the part before anything is rolled. */
    public static SavePart begin() {
        SEEN.clear();
        return new SavePart() {
            @Override
            public String id() {
                return "offered";
            }

            @Override
            public CompoundTag save(HolderLookup.Provider registries) {
                CompoundTag tag = new CompoundTag();
                SEEN.forEach((id, weapons) -> {
                    ListTag list = new ListTag();
                    weapons.forEach(weapon -> list.add(StringTag.valueOf(weapon)));
                    tag.put(id.toString(), list);
                });
                return tag;
            }

            /** One run, one list, however many layers. */
            @Override
            public CompoundTag carry(HolderLookup.Provider registries) {
                return save(registries);
            }

            @Override
            public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
                Map<UUID, Set<String>> read = new HashMap<>();
                for (String id : tag.getAllKeys()) {
                    Set<String> weapons = new LinkedHashSet<>();
                    for (Tag weapon : tag.getList(id, Tag.TAG_STRING)) weapons.add(weapon.getAsString());
                    read.put(UUID.fromString(id), weapons);
                }
                SEEN.clear();
                SEEN.putAll(read);
            }
        };
    }
}
