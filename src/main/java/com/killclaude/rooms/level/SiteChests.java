package com.killclaude.rooms.level;

import com.killclaude.director.LootRolls;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The chests authored into a level: there from the start or once a fight is won, and filled when somebody first opens one.
 * Loot that is rolled for a run instead is in {@link SiteLoot}. Server thread only.
 */
final class SiteChests implements SavePart {
    @NotSaved("made again from the seed")
    private final LiveSite live;
    @NotSaved("made again from the seed")
    private final Site site;
    @NotSaved("made again from the seed")
    private final Run run;
    /** The ones that stand here now, by where they stand. */
    @NotSaved("put back from the facts")
    private final Map<BlockPos, Site.Chest> placed = new HashMap<>();
    /** What was still lying in each filled one when its chunk was last awake, by the chest's id. */
    @Saved("chests")
    private final Map<String, List<ItemStack>> left = new HashMap<>();

    SiteChests(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
        run.keep(this);
    }

    void setup() {
        for (Site.Chest chest : site.chests) {
            if (chest.after() != null && !live.isCleared(chest.after()) || !inPlay(chest)) continue;
            place(chest);
            List<ItemStack> stacks = left.get(chest.id());
            if (stacks == null || !(live.level.getBlockEntity(site.world(chest.pos())) instanceof Container container)) continue;
            for (int i = 0; i < Math.min(stacks.size(), container.getContainerSize()); i++) container.setItem(i, stacks.get(i).copy());
        }
    }

    /** Notes what is left in the filled ones. Never wakes a chunk: nobody can have taken anything out of a sleeping one. */
    void look() {
        for (Site.Chest chest : placed.values()) {
            BlockPos at = site.world(chest.pos());
            if (!live.facts().has("chest", chest.id()) || !live.level.isLoaded(at) || !(live.level.getBlockEntity(at) instanceof Container container)) continue;
            List<ItemStack> stacks = new ArrayList<>();
            for (int i = 0; i < container.getContainerSize(); i++) stacks.add(container.getItem(i).copy());
            left.put(chest.id(), stacks);
        }
    }

    @Override
    public String id() {
        return "chests." + site.id;
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        look();
        CompoundTag tag = new CompoundTag();
        left.forEach((id, stacks) -> {
            ListTag list = new ListTag();
            for (int i = 0; i < stacks.size(); i++) {
                if (stacks.get(i).isEmpty()) continue;
                CompoundTag one = new CompoundTag();
                one.putInt("Slot", i);
                one.put("Item", stacks.get(i).save(registries));
                list.add(one);
            }
            tag.put(id, list);
        });
        return tag;
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        Map<String, List<ItemStack>> read = new HashMap<>();
        for (String id : tag.getAllKeys()) {
            List<ItemStack> stacks = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
            for (Tag one : tag.getList(id, Tag.TAG_COMPOUND)) {
                CompoundTag item = (CompoundTag) one;
                int slot = item.getInt("Slot");
                if (slot >= 0 && slot < stacks.size()) ItemStack.parse(registries, item.getCompound("Item")).ifPresent(stack -> stacks.set(slot, stack));
            }
            read.put(id, stacks);
        }
        left.clear();
        left.putAll(read);
    }

    /** The chests that come out once this fight is won. */
    void appearAfter(String fight) {
        for (Site.Chest chest : site.chests) {
            if (!fight.equals(chest.after()) || !inPlay(chest)) continue;
            place(chest);
            Vec3 at = site.world(Vec3.atCenterOf(chest.pos()));
            live.level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 20, 0.4, 0.4, 0.4, 0.02);
            live.sound(chest.pos(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 1.2f);
        }
    }

    /** Fills a chest the first time somebody clicks it. @return whether one stands here */
    boolean use(ServerPlayer player, BlockPos local) {
        Site.Chest chest = placed.get(local);
        if (chest == null) return false;
        fill(player, chest);
        return true;
    }

    private boolean inPlay(Site.Chest chest) {
        return chest.poi() == null || run.livePoi(chest.poi());
    }

    private void place(Site.Chest chest) {
        BlockState state = (chest.source() == LootRolls.Source.HIDDEN_CHEST ? Blocks.BARREL.defaultBlockState()
                : Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, chest.facing()));
        live.set(chest.pos(), state);
        placed.put(chest.pos(), chest);
    }

    private void fill(ServerPlayer player, Site.Chest chest) {
        if (live.facts().has("chest", chest.id()) || !(live.level.getBlockEntity(site.world(chest.pos())) instanceof Container container)) return;
        live.facts().mark("chest", chest.id());
        List<ItemStack> loot = LootRolls.roll(player, chest.source(), chest.tier(), run.seed() ^ (site.id + chest.id()).hashCode());
        int slot = 13 - loot.size() / 2;
        for (ItemStack stack : loot) container.setItem(slot++, stack);
        run.countChest(loot);
        run.tellGot(player, RunEvent.Source.LEVEL_CHEST, chest.id(), 0, loot);
        look();
    }
}
