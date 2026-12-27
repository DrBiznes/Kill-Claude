package com.killclaude.items;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.ItemStack;

/**
 * Heart containers used this run (COMBAT §2.10). The count is a saved attachment, so a relog in the
 * middle of a run keeps it; {@link RunItems#reset} removes it on every way out. Server thread only.
 */
public final class Hearts {
    private Hearts() {}

    private static final ResourceLocation SOURCE = KcIds.id("heart_containers");

    public static int containers(ServerPlayer player) {
        return player.hasData(ItemModule.HEARTS.get()) ? player.getData(ItemModule.HEARTS.get()) : 0;
    }

    public static void addContainer(ServerPlayer player) {
        player.setData(ItemModule.HEARTS.get(), containers(player) + 1);
        apply(player);
        // The zone rules copy the stat to vanilla max health at the end of the tick; heal to it now.
        double max = Combat.api().stats(player).get(Stat.MAX_HEALTH);
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
        ItemServer.healToFull(player);
        if (attribute == null || attribute.getValue() >= max) player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(FoodConstants.MAX_FOOD);
        // Never more than the food bar holds.
        player.getFoodData().setSaturation(FoodConstants.MAX_FOOD);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 12, 0.5, 0.5, 0.5, 0);
        KitFx.sound(player, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.2f);
    }

    /** For someone who comes back into a run: the containers they had, without the fanfare. */
    static void restore(ServerPlayer player, int containers) {
        if (containers <= 0) return;
        player.setData(ItemModule.HEARTS.get(), containers);
        apply(player);
    }

    static void apply(ServerPlayer player) {
        StatSheet sheet = Combat.api().stats(player);
        int n = containers(player);
        if (n > 0) sheet.setModifier(SOURCE, Stat.MAX_HEALTH, StatSheet.Op.ADD, n * ItemTuning.CONTAINER_HP);
        else sheet.removeModifiers(SOURCE);
    }

    static void clear(ServerPlayer player) {
        player.removeData(ItemModule.HEARTS.get());
        Combat.api().stats(player).removeModifiers(SOURCE);
    }

    /** Four Heart Pieces anywhere in the inventory become a container. */
    static void combinePieces(ServerPlayer player, int held) {
        if (held < ItemTuning.PIECES_PER_CONTAINER) return;
        Inventory inv = player.getInventory();
        int left = ItemTuning.PIECES_PER_CONTAINER;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(ItemModule.HEART_PIECE.get())) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        inv.placeItemBackInInventory(new ItemStack(ItemModule.HEART_CONTAINER.get()));
        KitFx.sound(player, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0f, 1.4f);
    }
}
