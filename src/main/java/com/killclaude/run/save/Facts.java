package com.killclaude.run.save;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

/**
 * What has happened in a run: this fight is won, that chest was opened by these players, three smiles were found. All of it
 * is saved without anybody doing more than noting it here. A level is set up from its facts, the same way for a new run
 * (none yet) and one that was left. Server thread only.
 *
 * <p>Names are authored ids, never block positions or entity ids: those change when a level is reworked.
 */
public final class Facts implements SavePart {
    public static final String ID = "facts";

    private final Map<String, Integer> counts = new HashMap<>();
    private final Map<String, Set<UUID>> who = new HashMap<>();
    /** Goes up with every change, so the run knows when there is something new to save. */
    private int changes;

    /** The facts of one place. Kinds are for whoever notes them: "fight", "chest", "smile". */
    public Place at(String place) {
        return new Place(clean(place) + "/");
    }

    public int changes() {
        return changes;
    }

    private static String clean(String name) {
        if (name.isEmpty() || name.indexOf('/') >= 0) throw new IllegalArgumentException("Not a name for a fact: \"" + name + "\"");
        return name;
    }

    public final class Place {
        private final String prefix;

        private Place(String prefix) {
            this.prefix = prefix;
        }

        private String key(String kind, String id) {
            return prefix + clean(kind) + "/" + clean(id);
        }

        /** Notes that it happened. @return true the first time */
        public boolean mark(String kind, String id) {
            if (has(kind, id)) return false;
            set(kind, id, 1);
            return true;
        }

        public boolean has(String kind, String id) {
            return count(kind, id) != 0;
        }

        public int count(String kind, String id) {
            return counts.getOrDefault(key(kind, id), 0);
        }

        public void set(String kind, String id, int value) {
            Integer before = value == 0 ? counts.remove(key(kind, id)) : counts.put(key(kind, id), value);
            if ((before == null ? 0 : before) != value) changes++;
        }

        /** @return the new count */
        public int add(String kind, String id, int more) {
            set(kind, id, count(kind, id) + more);
            return count(kind, id);
        }

        /** Notes that it happened for this player. @return true the first time */
        public boolean mark(String kind, String id, ServerPlayer player) {
            return mark(kind, id, player.getUUID());
        }

        public boolean mark(String kind, String id, UUID player) {
            boolean first = who.computeIfAbsent(key(kind, id), k -> new LinkedHashSet<>()).add(player);
            if (first) changes++;
            return first;
        }

        public boolean has(String kind, String id, ServerPlayer player) {
            return players(kind, id).contains(player.getUUID());
        }

        public Set<UUID> players(String kind, String id) {
            return Collections.unmodifiableSet(who.getOrDefault(key(kind, id), Set.of()));
        }
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag(), countTag = new CompoundTag(), whoTag = new CompoundTag();
        new TreeMap<>(counts).forEach(countTag::putInt);
        new TreeMap<>(who).forEach((key, players) -> {
            ListTag list = new ListTag();
            players.forEach(id -> list.add(NbtUtils.createUUID(id)));
            whoTag.put(key, list);
        });
        tag.put("Counts", countTag);
        tag.put("Players", whoTag);
        return tag;
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        Map<String, Integer> newCounts = new HashMap<>();
        Map<String, Set<UUID>> newWho = new HashMap<>();
        CompoundTag countTag = tag.getCompound("Counts"), whoTag = tag.getCompound("Players");
        for (String key : countTag.getAllKeys()) newCounts.put(key, countTag.getInt(key));
        for (String key : whoTag.getAllKeys()) {
            Set<UUID> players = new LinkedHashSet<>();
            for (Tag id : whoTag.getList(key, Tag.TAG_INT_ARRAY)) players.add(NbtUtils.loadUUID(id));
            newWho.put(key, players);
        }
        counts.clear();
        counts.putAll(newCounts);
        who.clear();
        who.putAll(newWho);
        changes++;
    }
}
