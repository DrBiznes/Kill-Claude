package com.killclaude.run;

import com.killclaude.items.PackRules;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Things on the ground that belong to somebody: loot meant for one player, and what a player threw down. In no pack, so the save has
 * to know them, also where their chunk is asleep. Whoever comes back finds theirs at their feet. Server thread only.
 */
final class Ground implements SavePart {
    /**
     * @param shared put down by its owner, so that anyone may take it, and not loot meant for them alone
     * @param fresh  loot that came down since the last fight began: its owner may not have had the time to pick it up
     */
    private record Lying(UUID owner, ItemStack stack, boolean shared, boolean fresh) {}

    @NotSaved("the world")
    private final ServerLevel level;
    @Saved("ground")
    private final Map<UUID, Lying> lying = new LinkedHashMap<>();
    /** Of players who are not back yet. */
    @Saved("ground")
    private final Map<UUID, List<Lying>> waiting = new HashMap<>();

    @NotSaved("nothing is saved during the last fight")
    private boolean lastFight;

    Ground(ServerLevel level) {
        this.level = level;
    }

    void lastFightBegins() {
        lastFight = true;
    }

    void joined(ItemEntity item) {
        UUID owner = item.getTarget() != null ? item.getTarget() : item.getOwner() instanceof ServerPlayer thrower ? thrower.getUUID() : null;
        boolean shared = item.getTarget() == null;
        if (owner != null) lying.put(item.getUUID(), new Lying(owner, item.getItem().copy(), shared, lastFight && !shared));
    }

    void left(ItemEntity item) {
        Entity.RemovalReason why = item.getRemovalReason();
        // Without a reason its chunk only fell asleep.
        if (why != null && why.shouldDestroy()) lying.remove(item.getUUID());
        else lying.computeIfPresent(item.getUUID(), (id, was) -> new Lying(was.owner(), item.getItem().copy(), was.shared(), was.fresh()));
    }

    /** What was lying around when the run was left, back to its owner. */
    void giveBack(ServerPlayer player) {
        List<Lying> mine = waiting.remove(player.getUUID());
        if (mine == null) return;
        for (Lying one : mine) {
            ItemEntity item = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), one.stack(), 0, 0.1, 0);
            // An item thrown down before they were personal is its owner's again.
            if (one.shared() && !PackRules.isPersonal(one.stack())) item.setThrower(player);
            else item.setTarget(player.getUUID());
            item.setPickUpDelay(10);
            item.setUnlimitedLifetime();
            item.addTag(Site.RUN_TAG);
            level.addFreshEntity(item);
        }
    }

    @Override
    public String id() {
        return "ground";
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        return save(registries, false);
    }

    /** What they left lying in the layer stays there. */
    @Override
    public CompoundTag carry(HolderLookup.Provider registries) {
        return save(registries, true);
    }

    private CompoundTag save(HolderLookup.Provider registries, boolean onlyFresh) {
        ListTag list = new ListTag();
        lying.forEach((id, item) -> {
            if (!onlyFresh || item.fresh()) add(list, item, level.getEntity(id) instanceof ItemEntity here ? here.getItem() : item.stack(), registries);
        });
        waiting.values().forEach(items -> items.forEach(item -> add(list, item, item.stack(), registries)));
        CompoundTag tag = new CompoundTag();
        tag.put("Items", list);
        return tag;
    }

    private static void add(ListTag list, Lying item, @Nullable ItemStack stack, HolderLookup.Provider registries) {
        if (stack == null || stack.isEmpty()) return;
        CompoundTag one = new CompoundTag();
        one.putUUID("Owner", item.owner());
        if (item.shared()) one.putBoolean("Shared", true);
        one.put("Item", stack.save(registries));
        list.add(one);
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        Map<UUID, List<Lying>> read = new HashMap<>();
        for (Tag one : tag.getList("Items", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) one;
            // One that is no longer in the game is left out.
            ItemStack.parse(registries, item.getCompound("Item")).ifPresent(stack -> read.computeIfAbsent(item.getUUID("Owner"), k -> new ArrayList<>())
                    .add(new Lying(item.getUUID("Owner"), stack, item.getBoolean("Shared"), false)));
        }
        waiting.clear();
        waiting.putAll(read);
    }
}
