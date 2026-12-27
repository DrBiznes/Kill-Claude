package com.killclaude.rooms.level;

import com.killclaude.director.LootRolls;
import com.killclaude.run.Run;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
final class SiteChests {
    private final LiveSite live;
    private final Site site;
    private final Run run;
    /** The ones that stand here now, by where they stand. */
    private final Map<BlockPos, Site.Chest> placed = new HashMap<>();

    SiteChests(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
    }

    void setup() {
        for (Site.Chest chest : site.chests) if (chest.after() == null && inPlay(chest)) place(chest);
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
    }
}
