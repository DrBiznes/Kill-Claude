package com.killclaude.run.save;

import com.killclaude.KillClaude;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * A whole run at one moment: which run it is, what each {@link SavePart} gave, and what each player had. The party is saved
 * together, so an item handed over is in one pack or the other and never in both.
 *
 * @param layer   from 1 up
 * @param dealt   entrance to branch id, as dealt: the seed builds the branch again, and new branches in the pool don't change an old run
 * @param players each player's pack, also of those who are away
 */
public record RunSave(String modVersion, int layer, String map, long seed, Map<String, String> dealt, Map<String, Part> parts, Map<UUID, CompoundTag> players) {
    /** Of the file itself. Goes up only if a build can't read what an older one wrote. */
    public static final int FORMAT = 1;

    public record Part(int version, CompoundTag data) {}

    /** Asks every part. One that throws is left out and logged; the rest is still worth having. */
    public static Map<String, Part> collect(Collection<? extends SavePart> parts, HolderLookup.Provider registries) {
        Map<String, Part> out = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (SavePart part : parts) {
            if (!seen.add(part.id())) throw new IllegalArgumentException("Two parts of a save are called " + part.id());
            try {
                out.put(part.id(), new Part(part.version(), part.save(registries)));
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("[save] part {} could not be saved", part.id(), e);
            }
        }
        return out;
    }

    /**
     * Hands every part what it saved. A part that isn't in the save stays as new.
     *
     * @return ids of the parts that could not be read
     */
    public List<String> restore(Collection<? extends SavePart> into, HolderLookup.Provider registries) {
        List<String> failed = new ArrayList<>();
        for (SavePart part : into) {
            Part saved = parts.get(part.id());
            if (saved == null) continue;
            try {
                if (saved.version() > part.version()) throw new IllegalStateException("saved by a newer build, version " + saved.version());
                part.load(saved.data().copy(), saved.version(), registries);
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("[save] part {} could not be read; the run goes on without it", part.id(), e);
                failed.add(part.id());
            }
        }
        return failed;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag(), partTag = new CompoundTag(), playerTag = new CompoundTag();
        tag.putInt("Format", FORMAT);
        tag.putString("ModVersion", modVersion);
        tag.putInt("Layer", layer);
        tag.putString("Map", map);
        tag.putLong("Seed", seed);
        // A list, because the order of the entrances counts and a compound has none.
        ListTag order = new ListTag();
        dealt.forEach((slot, branch) -> {
            CompoundTag one = new CompoundTag();
            one.putString("Slot", slot);
            one.putString("Branch", branch);
            order.add(one);
        });
        tag.put("Dealt", order);
        parts.forEach((id, part) -> {
            CompoundTag one = new CompoundTag();
            one.putInt("Version", part.version());
            one.put("Data", part.data());
            partTag.put(id, one);
        });
        tag.put("Parts", partTag);
        players.forEach((id, pack) -> playerTag.put(id.toString(), pack));
        tag.put("Players", playerTag);
        return tag;
    }

    /** @throws IllegalArgumentException if this is not a run this build can open */
    public static RunSave fromTag(CompoundTag tag) {
        int format = tag.getInt("Format");
        if (format < 1 || format > FORMAT) throw new IllegalArgumentException("Unknown save format " + format);
        if (!tag.contains("Map", Tag.TAG_STRING) || !tag.contains("Seed", Tag.TAG_LONG)) throw new IllegalArgumentException("Not a saved run");
        Map<String, String> dealt = new LinkedHashMap<>();
        for (Tag one : tag.getList("Dealt", Tag.TAG_COMPOUND)) dealt.put(((CompoundTag) one).getString("Slot"), ((CompoundTag) one).getString("Branch"));
        Map<String, Part> parts = new LinkedHashMap<>();
        CompoundTag partTag = tag.getCompound("Parts");
        for (String id : partTag.getAllKeys()) parts.put(id, new Part(partTag.getCompound(id).getInt("Version"), partTag.getCompound(id).getCompound("Data")));
        Map<UUID, CompoundTag> players = new LinkedHashMap<>();
        CompoundTag playerTag = tag.getCompound("Players");
        for (String id : playerTag.getAllKeys()) players.put(UUID.fromString(id), playerTag.getCompound(id));
        return new RunSave(tag.getString("ModVersion"), tag.getInt("Layer"), tag.getString("Map"), tag.getLong("Seed"), dealt, parts, players);
    }
}
