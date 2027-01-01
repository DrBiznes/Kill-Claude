package com.killclaude.rooms.chest;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.items.swap.Swaps;
import com.killclaude.net.KcNetwork;
import com.killclaude.physics.SableBridge;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What is in the chests of one place, for each player on their own (docs/CHESTS.md §3), or with Greed for the first who pays (docs/MODIFIERS.md §3). Opening rolls and pays once, and is written
 * down before anything is shown; what a player doesn't take stays in there for them until the place is gone. Nothing of it is ever
 * an entity, so nothing can be left behind, seen or taken by somebody else. Server thread only.
 */
public final class Chests implements SavePart {
    /**
     * @param id     of its own among these chests, authored, never a position
     * @param pos    in the world, or in the grid of the physics body it stands on
     * @param shines whether a shaft of light shows it from far off until it is opened. Not the hidden ones
     */
    public record Spot(String id, ChestKind kind, BlockPos pos, Direction facing, boolean shines) {}

    /** Whose chests these are: a level of a run, or the playground. */
    public interface Host {
        ServerLevel level();

        /** Everyone who can have something in them, wherever they are. */
        List<ServerPlayer> party();

        /** Whether this player is where the chests are, and so has to know about them. */
        boolean here(ServerPlayer player);

        /** Whether they have opened it. The host keeps that, because it outlives what was inside. */
        boolean had(Spot spot, UUID player);

        void setHad(Spot spot, ServerPlayer player);

        /** What this one costs each player, in Tokens. */
        int price(Spot spot);

        /** Takes the price. @return why it stays shut, or null */
        @Nullable Component pay(ServerPlayer player, Spot spot);

        /** @param lean a sort of weapon that is likelier than usual, or null */
        List<ItemStack> roll(ServerPlayer player, Spot spot, WeaponLoot.@Nullable Kind lean);

        /**
         * Whether this one opens once, for whoever pays first, and is empty for everybody else from then on: the Greed modifier
         * (docs/MODIFIERS.md §3). Otherwise each player has their own in it.
         */
        default boolean forOne(Spot spot) {
            return false;
        }

        /** Who opened it before anybody else, or null if nobody has. Only asked about one that is {@link #forOne}. */
        default @Nullable UUID first(Spot spot) {
            return null;
        }

        /** One that opens for everybody at once: opens it, with {@link Chests#give}. @return false if this is no such chest */
        default boolean openForAll(ServerPlayer player, Spot spot) {
            return false;
        }

        /** Somebody has opened one, and this is in it. */
        default void opened(ServerPlayer player, Spot spot, List<ItemStack> loot) {}

        /** They took this out. */
        default void took(ServerPlayer player, Spot spot, ItemStack stack) {}
    }

    /** One sort of thing in a chest, however many there are of it. */
    private static final class Entry {
        final int id;
        final ItemStack one;
        int count;

        Entry(int id, ItemStack one, int count) {
            this.id = id;
            this.one = one;
            this.count = count;
        }
    }

    /** One player's share of one chest: what is in it, and what the director wrote on the lid. */
    private static final class Box {
        final List<Entry> entries = new ArrayList<>();
        /** Rolled before it was opened, because a note shows it. */
        boolean rolled;
        @Nullable Component note;
        WeaponLoot.@Nullable Kind lean;

        void fill(List<ItemStack> loot) {
            entries.clear();
            rolled = true;
            for (ItemStack stack : loot) {
                if (stack.isEmpty()) continue;
                Entry same = entries.stream().filter(e -> ItemStack.isSameItemSameComponents(e.one, stack)).findFirst().orElse(null);
                if (same != null) same.count += stack.getCount();
                else entries.add(new Entry(entries.size(), stack.copyWithCount(1), stack.getCount()));
            }
            entries.sort(BEST_LAST);
        }
    }

    /** By tier, and within one a weapon over anything else. Of what has no tier, a heart. The rest stays in the order it was rolled in. */
    private static final Comparator<Entry> BEST_LAST = Comparator.<Entry>comparingInt(e -> tier(e.one)).thenComparing(e -> WeaponLoot.isWeapon(e.one))
            .thenComparing(e -> e.one.is(ItemModule.HEART_PIECE.get()) || e.one.is(ItemModule.HEART_CONTAINER.get()));

    /** Further away than this nobody takes anything: a bit more than an arm's length, for lag. */
    private static final double REACH = 9;
    private static final int LOOK = 10;
    /** Ticks after the first item may come that a chest somebody else took stays lit for the rest. Less than the glow a friend's chest has (ChestView.FRIEND_STAYS), so it goes out and doesn't shut. */
    private static final int TAKEN_SHOWN = 50;

    private static final List<Chests> ALL = new ArrayList<>();

    @NotSaved("made again from the seed")
    private final String id;
    @NotSaved("the level itself")
    private final Host host;
    @NotSaved("made again from the seed")
    private final Map<BlockPos, Spot> spots = new LinkedHashMap<>();
    /** By the chest's id, then by player. */
    @Saved("chest_loot")
    private final Map<String, Map<UUID, Box>> boxes = new HashMap<>();
    /** Who has been told about all of them, and as which body in which world: another one knows nothing any more. */
    @NotSaved("told again")
    private final Map<UUID, Told> told = new HashMap<>();
    @NotSaved("a second long")
    private final List<Later> later = new ArrayList<>();
    @NotSaved("counts from any start")
    private int ticks;

    private record Told(ServerPlayer body, ResourceKey<Level> world) {}

    private record Later(int at, Runnable work) {}

    /** @param id of this place. Hand it to {@code run.keep} if there is a run to keep it with */
    public Chests(String id, Host host) {
        this.id = id;
        this.host = host;
        ALL.add(this);
    }

    /** Puts a chest here. The block is the host's to place. */
    public void add(Spot spot) {
        if (spots.values().stream().anyMatch(s -> s.id().equals(spot.id()))) throw new IllegalArgumentException("Two chests are called " + spot.id());
        spots.put(spot.pos(), spot);
    }

    /** The chest of this id is somewhere else now, or here for the first time. What is in it stays in it. */
    public void move(Spot spot) {
        Spot old = spot(spot.id());
        if (spot.equals(old)) return;
        if (old != null) spots.remove(old.pos());
        spots.put(spot.pos(), spot);
        tellAgain();
    }

    /** They are gone, with whatever was still in them. */
    public void end() {
        ALL.remove(this);
        boxes.clear();
        later.clear();
    }

    static void forgetAll() {
        ALL.clear();
    }

    static void tickAll() {
        for (Chests chests : List.copyOf(ALL)) chests.tick();
    }

    // ---- Asking ---------------------------------------------------------------------------------

    public @Nullable Spot at(BlockPos pos) {
        return spots.get(pos);
    }

    public @Nullable Spot spot(String id) {
        return spots.values().stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }

    public Iterable<Spot> all() {
        return spots.values();
    }

    /** What this player has left in there, in as few stacks as it takes. Empty if they never opened it. */
    public List<ItemStack> left(Spot spot, UUID player) {
        List<ItemStack> out = new ArrayList<>();
        Box box = box(spot, player);
        if (box != null && host.had(spot, player)) for (Entry entry : box.entries) out.add(entry.one.copyWithCount(entry.count));
        return out;
    }

    private @Nullable Box box(Spot spot, UUID player) {
        Map<UUID, Box> here = boxes.get(spot.id());
        return here == null ? null : here.get(player);
    }

    private Box boxOrNew(Spot spot, UUID player) {
        return boxes.computeIfAbsent(spot.id(), k -> new HashMap<>()).computeIfAbsent(player, k -> new Box());
    }

    /** Whoever has emptied this one for everybody else, or null: nobody has, or it was this player, or everyone has their own in it. */
    private @Nullable UUID takenBy(Spot spot, UUID player) {
        if (!host.forOne(spot)) return null;
        UUID first = host.first(spot);
        return first == null || first.equals(player) ? null : first;
    }

    /** Whether somebody else got to this one first, and so it is empty for this player. */
    public boolean gone(Spot spot, UUID player) {
        return takenBy(spot, player) != null;
    }

    private Component goneLine(UUID taker) {
        for (ServerPlayer friend : host.party()) if (friend.getUUID().equals(taker)) return Component.translatable("killclaude.greed.gone", friend.getDisplayName());
        return Component.translatable("killclaude.greed.gone.somebody");
    }

    private static int tier(ItemStack stack) {
        Tier tier = ItemTiers.of(stack);
        return tier == null ? -1 : tier.ordinal();
    }

    /** @param hidden one that no shaft of light shows @param at its middle, in the world */
    public record Unopened(Vec3 at, boolean hidden) {}

    /** Every chest in this player's world that still has something for them to open, for Grep (utility/grep). */
    public static List<Unopened> unopened(ServerPlayer player) {
        List<Unopened> out = new ArrayList<>();
        for (Chests chests : ALL) {
            if (chests.host.level() != player.level() || !chests.host.party().contains(player)) continue;
            for (Spot spot : chests.spots.values()) {
                if (chests.host.had(spot, player.getUUID()) || chests.gone(spot, player.getUUID())) continue;
                out.add(new Unopened(SableBridge.toWorld(player.level(), Vec3.atCenterOf(spot.pos())), !spot.shines()));
            }
        }
        return out;
    }

    // ---- Opening and taking ---------------------------------------------------------------------

    static void clicked(ServerPlayer player, ChestUsePayload click) {
        for (Chests chests : ALL) {
            Spot spot = chests.at(click.pos());
            if (spot == null || chests.host.level() != player.level()) continue;
            if (!chests.reaches(player, spot)) return;
            if (click.what() == ChestUsePayload.OPEN) chests.use(player, spot);
            else chests.take(player, spot, click.what());
            return;
        }
    }

    private boolean reaches(ServerPlayer player, Spot spot) {
        return player.level() == host.level() && player.isAlive() && !player.isSpectator() && host.party().contains(player)
                && player.getEyePosition().distanceToSqr(SableBridge.toWorld(player.level(), Vec3.atCenterOf(spot.pos()))) < REACH * REACH;
    }

    /** A hand on the chest itself. Opens it, if it isn't open yet and they can pay. */
    public void use(ServerPlayer player, Spot spot) {
        if (player.isSpectator() || !host.party().contains(player)) return;
        if (host.had(spot, player.getUUID())) {
            Box box = box(spot, player.getUUID());
            if (box == null || box.entries.isEmpty()) refuse(player, spot, Component.translatable("killclaude.loot.opened"));
            return;
        }
        // Before they pay. The server takes one click after the other, so of two who reach for it the first has it.
        UUID taker = takenBy(spot, player.getUUID());
        if (taker != null) {
            refuse(player, spot, goneLine(taker));
            return;
        }
        Component why = host.pay(player, spot);
        if (why != null) {
            refuse(player, spot, why);
            return;
        }
        if (host.openForAll(player, spot)) return;
        Box box = box(spot, player.getUUID());
        give(player, spot, box != null && box.rolled ? box.entries.stream().map(e -> e.one.copyWithCount(e.count)).toList()
                : host.roll(player, spot, box == null ? null : box.lean));
    }

    /** Opens a chest for this player with this in it, paid or not. Written down here, shown afterwards. */
    public void give(ServerPlayer player, Spot spot, List<ItemStack> loot) {
        if (host.had(spot, player.getUUID()) || gone(spot, player.getUUID())) return;
        Box box = boxOrNew(spot, player.getUUID());
        box.fill(loot);
        host.setHad(spot, player);
        host.opened(player, spot, loot);
        tell(player, spot, ChestPayload.What.OPENS);
        int best = best(box);
        // The big one opens for everybody at once. Any other is shut for the rest, who would take a lid they saw go up for one they
        // had opened themselves (james, 2026-12-29). Only with Greed do they see it, because then it is gone for them too.
        if (spot.kind() != ChestKind.BIG && host.forOne(spot)) showFriends(player, spot, best);
        if (host.forOne(spot)) takenFromTheRest(player, spot);
        // What is only there to choose from is nobody's find yet.
        if (best < Tier.LEGENDARY.ordinal() || spot.kind().chooseOne()) return;
        ItemStack find = box.entries.get(box.entries.size() - 1).one.copy();
        // Not before they have seen it themselves.
        later.add(new Later(ticks + spot.kind().reveal + 38, () -> legendary(player, find)));
    }

    /** Greed: nobody else has anything in it now, a note on its lid least of all. They are told, and once its glow has faded it is empty for them. */
    private void takenFromTheRest(ServerPlayer opener, Spot spot) {
        UUID who = opener.getUUID();
        Map<UUID, Box> here = boxes.get(spot.id());
        if (here != null) here.keySet().removeIf(id -> !id.equals(who));
        Component news = Component.translatable("killclaude.greed.took", opener.getDisplayName(), ChestModule.block(spot.kind()).getName()).withStyle(ChatFormatting.GRAY);
        for (ServerPlayer friend : host.party()) if (!friend.getUUID().equals(who)) friend.sendSystemMessage(news);
        later.add(new Later(ticks + spot.kind().reveal + TAKEN_SHOWN, () -> {
            for (ServerPlayer friend : host.party()) if (!friend.getUUID().equals(who) && host.here(friend)) tell(friend, spot, ChestPayload.What.IS);
        }));
    }

    private void legendary(ServerPlayer player, ItemStack find) {
        host.party().forEach(p -> p.sendSystemMessage(Component.translatable("killclaude.chest.legendary", player.getDisplayName(), find.getDisplayName()).withColor(Tier.LEGENDARY.color)));
    }

    /** How it looks to the others when this player opens one: a glow, and nothing of what is in it. */
    void showFriends(ServerPlayer opener, Spot spot, int tier) {
        for (ServerPlayer friend : host.party()) if (friend != opener && host.here(friend)) asFriend(friend, spot, tier);
    }

    void asFriend(ServerPlayer friend, Spot spot, int tier) {
        KcNetwork.sendToPlayer(friend, new ChestPayload(spot.pos(), ChestPayload.What.FRIEND, false, tier, List.of(), null, host.price(spot), spot.shines()));
    }

    private static int best(Box box) {
        return box.entries.isEmpty() ? -1 : tier(box.entries.get(box.entries.size() - 1).one);
    }

    /** @param what an entry's id, or {@link ChestUsePayload#ALL}. What finds no room stays where it is */
    public void take(ServerPlayer player, Spot spot, int what) {
        Box box = box(spot, player.getUUID());
        if (box == null || player.isSpectator() || !host.had(spot, player.getUUID())) return;
        boolean choice = spot.kind().chooseOne() && box.entries.size() > 1;
        if (choice && what == ChestUsePayload.ALL) return;
        boolean full = false, any = false;
        Entry noRoom = null;
        // The best first, in case there isn't room for everything.
        for (Entry entry : List.copyOf(box.entries).reversed()) {
            if (what != ChestUsePayload.ALL && entry.id != what) continue;
            int took = 0;
            while (entry.count > 0) {
                int most = Math.min(entry.count, entry.one.getMaxStackSize());
                ItemStack stack = entry.one.copyWithCount(most);
                player.getInventory().add(stack);
                entry.count -= most - stack.getCount();
                took += most - stack.getCount();
                if (stack.isEmpty()) continue;
                full = true;
                if (noRoom == null && (what != ChestUsePayload.ALL || !ItemKind.of(stack).inHand || WeaponLoot.isWeapon(stack)) && Swaps.needed(player, stack)) noRoom = entry;
                break;
            }
            if (entry.count == 0) box.entries.remove(entry);
            if (took == 0) continue;
            any = true;
            host.took(player, spot, entry.one.copyWithCount(took));
            if (!spot.kind().chooseOne()) continue;
            box.entries.clear();
            if (tier(entry.one) == Tier.LEGENDARY.ordinal()) legendary(player, entry.one.copy());
            break;
        }
        if (noRoom != null) swap(player, spot, box, noRoom, what == ChestUsePayload.ALL);
        else if (full) player.displayClientMessage(Component.translatable("killclaude.chest.full").withStyle(ChatFormatting.RED), true);
        if (any) player.inventoryMenu.broadcastChanges();
        tell(player, spot, ChestPayload.What.IS);
    }

    /** There is no slot for this one: they say what it replaces, and until then it waits in the chest. If they wanted everything, the rest comes next. */
    private void swap(ServerPlayer player, Spot spot, Box box, Entry entry, boolean all) {
        Swaps.offer(player, entry.one.copyWithCount(entry.count), 0, () -> box(spot, player.getUUID()) == box && box.entries.contains(entry) && reaches(player, spot), old -> {
            int before = entry.count;
            take(player, spot, entry.id);
            if (entry.count == before) return false;
            if (all && !box.entries.isEmpty()) take(player, spot, ChestUsePayload.ALL);
            return true;
        });
    }

    private void refuse(ServerPlayer player, Spot spot, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.RED), true);
        tell(player, spot, ChestPayload.What.REFUSES);
    }

    // ---- For the director -----------------------------------------------------------------------

    /**
     * His note on a chest, for one player (docs/AI_DIRECTOR.md §4). Price, kind and the odds of a tier stay as they are. One for each
     * chest and player: a new one takes the place of the last.
     *
     * @param text what it says
     * @param lean a sort of weapon that is likelier than usual if the chest holds one, or null
     * @param show they see what is in it before they pay. It is rolled now, and that is what they get
     * @return false if there is no such chest, or they have opened it already, or somebody else took it
     */
    public boolean note(String chest, ServerPlayer player, Component text, WeaponLoot.@Nullable Kind lean, boolean show) {
        Spot spot = spot(chest);
        if (spot == null || host.had(spot, player.getUUID()) || gone(spot, player.getUUID())) return false;
        Box box = boxOrNew(spot, player.getUUID());
        box.note = text;
        box.lean = lean;
        box.rolled = false;
        box.entries.clear();
        if (show) box.fill(host.roll(player, spot, lean));
        tell(player, spot, ChestPayload.What.IS);
        return true;
    }

    // ---- Telling --------------------------------------------------------------------------------

    private void tell(ServerPlayer player, Spot spot, ChestPayload.What what) {
        // One that somebody else took is open and empty: that is how a chest looks that has nothing left for you.
        boolean gone = gone(spot, player.getUUID());
        Box box = gone ? null : box(spot, player.getUUID());
        List<ChestPayload.Item> items = box == null ? List.of() : box.entries.stream().map(e -> new ChestPayload.Item(e.id, e.one, e.count)).toList();
        KcNetwork.sendToPlayer(player, new ChestPayload(spot.pos(), what, gone || host.had(spot, player.getUUID()), box == null ? -1 : best(box), items, box == null ? null : box.note, host.price(spot), spot.shines()));
    }

    /** As if this player had never touched any of them. The host has to forget it too. */
    public void forget(ServerPlayer player) {
        boxes.values().forEach(players -> players.remove(player.getUUID()));
        if (host.here(player)) for (Spot spot : spots.values()) tell(player, spot, ChestPayload.What.IS);
    }

    /** Everything again, for whoever is here: something about all of them has changed. */
    public void tellAgain() {
        told.clear();
    }

    private void tick() {
        ticks++;
        for (Later l : List.copyOf(later)) {
            if (ticks < l.at()) continue;
            later.remove(l);
            l.work().run();
        }
        if (ticks % LOOK != 0) return;
        List<ServerPlayer> party = host.party();
        told.keySet().removeIf(who -> party.stream().noneMatch(p -> p.getUUID().equals(who) && host.here(p)));
        for (ServerPlayer player : party) {
            Told now = new Told(player, player.level().dimension());
            if (!host.here(player) || now.equals(told.put(player.getUUID(), now))) continue;
            for (Spot spot : spots.values()) tell(player, spot, ChestPayload.What.IS);
        }
    }

    // ---- Saving ---------------------------------------------------------------------------------

    @Override
    public String id() {
        return "chest_loot." + id;
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        boxes.forEach((chest, players) -> {
            CompoundTag all = new CompoundTag();
            players.forEach((player, box) -> {
                if (box.entries.isEmpty() && box.note == null) return;
                CompoundTag one = new CompoundTag();
                one.putBoolean("Rolled", box.rolled);
                if (box.note != null) one.putString("Note", Component.Serializer.toJson(box.note, registries));
                if (box.lean != null) one.putString("Lean", box.lean.name());
                ListTag items = new ListTag();
                for (Entry entry : box.entries) {
                    CompoundTag item = new CompoundTag();
                    item.put("Item", entry.one.save(registries));
                    item.putInt("Count", entry.count);
                    items.add(item);
                }
                one.put("Items", items);
                all.put(player.toString(), one);
            });
            if (!all.isEmpty()) tag.put(chest, all);
        });
        return tag;
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        Map<String, Map<UUID, Box>> read = new HashMap<>();
        for (String chest : tag.getAllKeys()) {
            CompoundTag all = tag.getCompound(chest);
            for (String player : all.getAllKeys()) {
                CompoundTag one = all.getCompound(player);
                Box box = new Box();
                box.rolled = one.getBoolean("Rolled");
                if (one.contains("Note")) box.note = Component.Serializer.fromJson(one.getString("Note"), registries);
                for (WeaponLoot.Kind kind : WeaponLoot.Kind.values()) if (kind.name().equals(one.getString("Lean"))) box.lean = kind;
                for (Tag t : one.getList("Items", Tag.TAG_COMPOUND)) {
                    CompoundTag item = (CompoundTag) t;
                    // One that is no longer in the game is left out.
                    ItemStack.parse(registries, item.getCompound("Item")).ifPresent(stack -> box.entries.add(new Entry(box.entries.size(), stack, item.getInt("Count"))));
                }
                read.computeIfAbsent(chest, k -> new HashMap<>()).put(UUID.fromString(player), box);
            }
        }
        boxes.clear();
        boxes.putAll(read);
    }
}
