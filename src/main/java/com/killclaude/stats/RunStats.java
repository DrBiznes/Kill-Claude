package com.killclaude.stats;

import com.google.gson.JsonObject;
import com.killclaude.run.Run;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * The totals of a run so far. They are in its save, so somebody who quits inside a branch and goes back to before it has the totals of
 * that moment again. Server thread only.
 */
public final class RunStats implements SavePart {
    static final String PART = "stats";

    /** Of the run's file, without the folder. It goes on in the same one after a break. */
    @Saved(PART)
    String file;
    @Saved(PART)
    private final Map<UUID, PlayerStats> players = new LinkedHashMap<>();
    /** What belongs to nobody in particular. */
    @Saved(PART)
    Tally party = new Tally();
    /** Ticks in the layers before this one. A run's own clock starts over in each. */
    @Saved(PART)
    int before;

    RunStats(String file) {
        this.file = file;
    }

    /** Of this run, also once it is over and until the next one starts, or null. */
    public static @Nullable RunStats of(Run run) {
        return StatsRecorder.statsOf(run);
    }

    /** Null for somebody who was never in it. */
    public @Nullable PlayerStats player(UUID id) {
        return players.get(id);
    }

    PlayerStats playerOrNew(UUID id) {
        return players.computeIfAbsent(id, i -> new PlayerStats("P" + (players.size() + 1)));
    }

    Map<UUID, PlayerStats> players() {
        return players;
    }

    /** Without the players' ids: this goes into the file. */
    JsonObject toJson() {
        JsonObject out = new JsonObject(), all = new JsonObject();
        players.values().forEach(player -> {
            JsonObject places = new JsonObject();
            player.places.forEach((place, tally) -> places.add(place, tally.toJson()));
            all.add(player.tag, places);
        });
        out.add("players", all);
        out.add("party", party.toJson());
        return out;
    }

    // ---- Saving ----------------------------------------------------------------------------------

    @Override
    public String id() {
        return PART;
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("File", file);
        ListTag list = new ListTag();
        players.forEach((id, player) -> {
            CompoundTag one = new CompoundTag(), places = new CompoundTag();
            one.putUUID("Id", id);
            one.putString("Tag", player.tag);
            player.places.forEach((place, tally) -> places.put(place, tally.toTag()));
            one.put("Places", places);
            list.add(one);
        });
        tag.put("Players", list);
        tag.put("Party", party.toTag());
        tag.putInt("Before", before);
        return tag;
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        Map<UUID, PlayerStats> read = new LinkedHashMap<>();
        for (Tag one : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag from = (CompoundTag) one, places = from.getCompound("Places");
            PlayerStats player = new PlayerStats(from.getString("Tag"));
            for (String place : places.getAllKeys()) player.places.put(place, Tally.fromTag(places.getCompound(place)));
            read.put(from.getUUID("Id"), player);
        }
        Tally shared = Tally.fromTag(tag.getCompound("Party"));
        // Only a plain name: it becomes a path.
        if (tag.getString("File").matches("[A-Za-z0-9_-]+\\.jsonl")) file = tag.getString("File");
        players.clear();
        players.putAll(read);
        party = shared;
        before = tag.getInt("Before");
    }
}
