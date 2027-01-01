package com.killclaude.rooms.level;

import com.killclaude.ranch.Finds;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.subagent.GearSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The wild grove of a level in a run (docs/RANCH.md §2b): its three nodes, each hit a few times with whatever is in the hand. What is in
 * a profile afterwards is {@link Finds}'.
 */
final class Groves {
    private Groves() {}

    /** Two clicks closer together than this are one. */
    private static final int BETWEEN = 6;

    static void setup(LiveSite live) {
        Site.Grove grove = live.site.grove;
        String world = live.run.world().id();
        if (grove == null || GearSet.of(world) == null || Ingredient.of(world) == null) return;
        List<BlockPos> nodes = grove.nodes();
        for (int i = 0; i < nodes.size(); i++) {
            int node = i;
            BlockPos at = nodes.get(i);
            live.set(at, RoomBlocks.GATHER_NODE.get().defaultBlockState());
            live.show(id(node), new ItemStack(icon(world, node)), Vec3.atCenterOf(at), 1.5f);
            live.onClick(at, player -> hit(live, world, node, player));
        }
        live.label("grove", Component.translatable("killclaude.loot.grove"), 0x9BE36D, Vec3.atBottomCenterOf(grove.pos()).add(0, 3.2, 0));
    }

    private static String id(int node) {
        return "grove" + node;
    }

    private static Item icon(String world, int node) {
        if (Site.Grove.food(node)) return Ingredient.of(world).icon();
        return switch (GearSet.of(world)) {
            case GARDENER -> Items.PINK_PETALS;
            case SANDCASTLE -> Items.PRISMARINE_SHARD;
            case DEPUTY -> Items.RAW_IRON;
            case SNOWBOUND -> Items.AMETHYST_SHARD;
            case SCRIBE -> Items.GLOWSTONE_DUST;
        };
    }

    private static void hit(LiveSite live, String world, int node, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        String key = id(node) + "." + player.getUUID();
        int now = player.server.getTickCount();
        if (now - (int) live.memory().getOrDefault(key + ".at", -BETWEEN) < BETWEEN) return;
        live.memory().put(key + ".at", now);
        boolean counts = live.run.counts();
        if (counts && Finds.taken(player, live.run.id(), world, node) || live.memory().containsKey(key + ".done")) {
            player.displayClientMessage(Component.translatable("killclaude.loot.grove.had").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        BlockPos at = live.site.grove.nodes().get(node);
        Vec3 middle = Vec3.atCenterOf(live.site.world(at));
        ItemStack stack = new ItemStack(icon(world, node));
        int hits = (int) live.memory().getOrDefault(key, 0) + 1;
        live.memory().put(key, hits);
        live.level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack), middle.x, middle.y, middle.z, 6 + 4 * hits, 0.25, 0.25, 0.25, 0.08);
        live.level.playSound(null, player.blockPosition(), SoundEvents.CROP_BREAK, SoundSource.PLAYERS, 0.9f, 0.8f + 0.2f * hits);
        if (hits < RanchTuning.NODE_HITS) return;
        live.memory().put(key + ".done", true);
        live.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, middle.x, middle.y, middle.z, 14, 0.5, 0.4, 0.5, 0);
        live.level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.5f);
        if (!counts) {
            player.displayClientMessage(Component.translatable("killclaude.loot.grove.practice"), true);
            return;
        }
        Component got = Finds.take(player, live.run.id(), world, node, Site.Grove.food(node));
        if (got != null) player.sendSystemMessage(Component.translatable("killclaude.loot.grove.got", got).withStyle(ChatFormatting.GOLD));
        // Nothing floats where nobody has anything left.
        if (live.run.party().stream().allMatch(one -> Finds.taken(one, live.run.id(), world, node))) live.hide(id(node));
    }
}
