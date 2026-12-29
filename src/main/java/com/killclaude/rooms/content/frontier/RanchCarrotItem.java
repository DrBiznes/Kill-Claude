package com.killclaude.rooms.content.frontier;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A carrot for the horse you sit on: a burst of speed. You carry six, and one grows back every five seconds (README §3). */
public class RanchCarrotItem extends Item implements com.killclaude.items.ItemKind.Kinded {
    /** Eaten by the horse, and it grows back. */
    @Override
    public com.killclaude.items.ItemKind kind() {
        return com.killclaude.items.ItemKind.CONSUMABLE;
    }

    public static final int MOST = 6, REGROW_TICKS = 100;

    public RanchCarrotItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player.getVehicle() instanceof FrontierHorse horse) || horse.bursting()) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            horse.burst();
            stack.shrink(1);
            level.playSound(null, horse.blockPosition(), SoundEvents.HORSE_EAT, SoundSource.NEUTRAL, 1, 1.2f);
            level.playSound(null, horse.blockPosition(), SoundEvents.HORSE_GALLOP, SoundSource.NEUTRAL, 1, 1.4f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** How many somebody has. */
    public static int count(Player player) {
        return player.getInventory().countItem(FrontierModule.CARROT.get());
    }

    /** Up to {@link #MOST}. */
    public static void give(Player player, int more) {
        int add = Math.min(more, MOST - count(player));
        if (add > 0) player.getInventory().add(new ItemStack(FrontierModule.CARROT.get(), add));
    }

    /** The carrots into the hand, if they are on the hotbar: a rider at the line should not have to look for them. */
    public static void toHand(net.minecraft.server.level.ServerPlayer player) {
        for (int slot = 0; slot < 9; slot++) {
            if (!player.getInventory().getItem(slot).is(FrontierModule.CARROT.get())) continue;
            player.getInventory().selected = slot;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(slot));
            return;
        }
    }

    public static void take(Player player, int fewer) {
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(FrontierModule.CARROT.get()), fewer, player.inventoryMenu.getCraftSlots());
    }
}
