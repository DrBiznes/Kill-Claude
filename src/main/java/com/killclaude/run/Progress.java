package com.killclaude.run;

import com.killclaude.combat.Move;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What the party has done in a run as a whole, and all of it that a run has to remember beyond its levels. What happened at
 * one spot of a level is in {@link com.killclaude.run.save.Facts} instead. {@link Run} is the only one that changes it.
 *
 * <p>Plain fields, because the clock changes every tick. Nothing here may point at a player, an entity or a level.
 */
final class Progress implements SavePart {
    /** Of this run and no other. It stays the same when the run is left and opened again. */
    @Saved("progress")
    UUID run = UUID.randomUUID();
    /** What the big chest teaches. Null only until {@link Run} has drawn it. */
    @Saved("progress")
    @Nullable Move prize;
    /** What the big chests of earlier layers taught. */
    @Saved("progress")
    final Set<Move> taught = EnumSet.noneOf(Move.class);
    /** Branches whose wool was taken and not placed yet, in the order they were taken. */
    @Saved("progress")
    final Set<String> held = new LinkedHashSet<>();
    /** Monument slot to branch, in the order they were placed. */
    @Saved("progress")
    final Map<Integer, String> placed = new LinkedHashMap<>();
    @Saved("progress")
    boolean bigChestOpen;
    @Saved("progress")
    final Set<UUID> hadBigChest = new HashSet<>();
    /** Who has paid for a chest. */
    @Saved("progress")
    final Set<UUID> bought = new HashSet<>();
    /** How long the run has lasted. */
    @Saved("progress")
    int ticks;
    /** Past choosing a starting set: somebody has been in a branch. */
    @Saved("progress")
    boolean wingsEntered;
    /** Second chances left. Only somebody who plays alone has one. */
    @Saved("progress")
    int drafts;
    /** Branches whose wool was taken, and ticks spent in the main area: what makes a layer harder. */
    @Saved("progress")
    int branches, clock;
    /** Wools that were placed in earlier layers. */
    @Saved("progress")
    int woolsBefore;
    /** How hard the run is. Picked before it starts and never changed in it. */
    @Saved("progress")
    Temperature temperature = Temperature.WARM;
    /** How often the last fight was made harder at a mountain shrine. */
    @Saved("progress")
    int mountains;
    // For the results.
    @Saved("progress")
    int kills, chests, rooms;
    @Saved("progress")
    final List<Component> finds = new ArrayList<>();

    Progress(Move prize) {
        this.prize = prize;
    }

    /** Whether this branch is done: its wool is in somebody's hands or on the monument. */
    boolean isDone(String wing) {
        return held.contains(wing) || placed.containsValue(wing);
    }

    // ---- Saving ----------------------------------------------------------------------------------

    /** Another number whenever something happened. The clock doesn't count. */
    int changes() {
        return Objects.hash(held, placed, bigChestOpen, hadBigChest, bought, wingsEntered, drafts, branches, mountains, kills, chests, rooms);
    }

    @Override
    public String id() {
        return "progress";
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Run", run);
        if (prize != null) tag.putString("Prize", prize.name().toLowerCase(Locale.ROOT));
        ListTag taughtTag = new ListTag();
        taught.forEach(move -> taughtTag.add(StringTag.valueOf(move.name().toLowerCase(Locale.ROOT))));
        tag.put("Taught", taughtTag);
        tag.putInt("WoolsBefore", woolsBefore);
        ListTag heldTag = new ListTag(), placedTag = new ListTag(), findsTag = new ListTag();
        held.forEach(wing -> heldTag.add(StringTag.valueOf(wing)));
        placed.forEach((slot, wing) -> {
            CompoundTag one = new CompoundTag();
            one.putInt("Slot", slot);
            one.putString("Branch", wing);
            placedTag.add(one);
        });
        finds.forEach(name -> findsTag.add(StringTag.valueOf(Component.Serializer.toJson(name, registries))));
        tag.put("Held", heldTag);
        tag.put("Placed", placedTag);
        tag.put("Finds", findsTag);
        tag.putBoolean("BigChest", bigChestOpen);
        tag.put("HadBigChest", ids(hadBigChest));
        tag.put("Bought", ids(bought));
        tag.putBoolean("Entered", wingsEntered);
        tag.putInt("Drafts", drafts);
        tag.putInt("Branches", branches);
        tag.putInt("Clock", clock);
        tag.putInt("Mountains", mountains);
        tag.putString("Temperature", temperature.id());
        tag.putInt("Kills", kills);
        tag.putInt("Chests", chests);
        tag.putInt("Rooms", rooms);
        tag.putInt("Ticks", ticks);
        return tag;
    }

    /** The clock and the branches stay, because the run gets harder all the way. What belongs to one layer begins anew. */
    @Override
    public CompoundTag carry(HolderLookup.Provider registries) {
        CompoundTag tag = save(registries);
        if (bigChestOpen) tag.getList("Taught", Tag.TAG_STRING).add(StringTag.valueOf(prize.name().toLowerCase(Locale.ROOT)));
        for (String key : List.of("Prize", "Held", "Placed", "BigChest", "HadBigChest", "Entered", "Mountains")) tag.remove(key);
        tag.putInt("WoolsBefore", woolsBefore + placed.size());
        return tag;
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        List<String> heldRead = new ArrayList<>();
        for (Tag wing : tag.getList("Held", Tag.TAG_STRING)) heldRead.add(wing.getAsString());
        Map<Integer, String> placedRead = new LinkedHashMap<>();
        for (Tag one : tag.getList("Placed", Tag.TAG_COMPOUND)) placedRead.put(((CompoundTag) one).getInt("Slot"), ((CompoundTag) one).getString("Branch"));
        List<Component> findsRead = new ArrayList<>();
        for (Tag name : tag.getList("Finds", Tag.TAG_STRING)) {
            Component text = Component.Serializer.fromJson(name.getAsString(), registries);
            if (text != null) findsRead.add(text);
        }
        Set<UUID> hadRead = ids(tag, "HadBigChest"), boughtRead = ids(tag, "Bought");
        ListTag taughtRead = tag.getList("Taught", Tag.TAG_STRING);
        prize = null;
        for (Move move : Move.values()) {
            if (move.name().equalsIgnoreCase(tag.getString("Prize"))) prize = move;
            if (taughtRead.contains(StringTag.valueOf(move.name().toLowerCase(Locale.ROOT)))) taught.add(move);
        }
        woolsBefore = tag.getInt("WoolsBefore");
        run = tag.getUUID("Run");
        held.addAll(heldRead);
        placed.putAll(placedRead);
        finds.addAll(findsRead);
        hadBigChest.addAll(hadRead);
        bought.addAll(boughtRead);
        bigChestOpen = tag.getBoolean("BigChest");
        wingsEntered = tag.getBoolean("Entered");
        drafts = tag.getInt("Drafts");
        branches = tag.getInt("Branches");
        clock = tag.getInt("Clock");
        mountains = tag.getInt("Mountains");
        temperature = Temperature.byId(tag.getString("Temperature"));
        kills = tag.getInt("Kills");
        chests = tag.getInt("Chests");
        rooms = tag.getInt("Rooms");
        ticks = tag.getInt("Ticks");
    }

    private static ListTag ids(Set<UUID> players) {
        ListTag list = new ListTag();
        players.forEach(id -> list.add(NbtUtils.createUUID(id)));
        return list;
    }

    private static Set<UUID> ids(CompoundTag tag, String key) {
        Set<UUID> out = new HashSet<>();
        for (Tag id : tag.getList(key, Tag.TAG_INT_ARRAY)) out.add(NbtUtils.loadUUID(id));
        return out;
    }
}
