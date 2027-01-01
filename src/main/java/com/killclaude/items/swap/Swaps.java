package com.killclaude.items.swap;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.RefillItem;
import com.killclaude.items.StatPreview;
import com.killclaude.net.KcNetwork;
import com.killclaude.stats.StatsRecorder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Making room (docs/COMBAT_AND_ITEMS.md §2.2c). Whoever gives a player something asks {@link #offer} when there is no slot for it; the
 * player picks what it replaces, or leaves it where it is. Nothing is paid, taken or destroyed before they have picked, and one
 * player has one offer at a time. Server thread only, but for {@link #replaces}.
 */
public final class Swaps {
    private Swaps() {}

    /** How far away an item on the ground can be clicked. A bit more than the client's own reach, for lag. */
    private static final double REACH = 6.5;
    private static final int LOOK = 5;

    /**
     * @param there whether it can still be had: asked while the player thinks, and again when they have picked
     * @param take  hands it over, now that there is a slot. It gets what had to go, and says whether anything was given: if not, that comes back
     */
    private record Offer(int id, ServerPlayer player, Level level, ItemStack stack, int price, BooleanSupplier there, Predicate<ItemStack> take) {
        boolean stands() {
            return player.isAlive() && !player.isRemoved() && !player.isSpectator() && player.level() == level && there.getAsBoolean();
        }
    }

    private static final Map<UUID, Offer> OFFERS = new HashMap<>();
    /** What they were last told their numbers would be. */
    private static final Map<UUID, SwapStatsPayload> STATS = new HashMap<>();
    private static int lastId;

    public static void init(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(SwapPayload.TYPE, SwapPayload.CODEC, (payload, ctx) -> SwapPayload.onReceive.accept(payload));
            registrar.playToClient(SwapStatsPayload.TYPE, SwapStatsPayload.CODEC, (payload, ctx) -> SwapStatsPayload.onReceive.accept(payload));
            registrar.playToServer(SwapChoicePayload.TYPE, SwapChoicePayload.CODEC, (payload, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player) choose(player, payload.id(), payload.slot(), payload.item());
            });
            registrar.playToServer(DestroyItemPayload.TYPE, DestroyItemPayload.CODEC, (payload, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player) destroy(player, payload.slot(), payload.item());
            });
            registrar.playToServer(SwapGroundPayload.TYPE, SwapGroundPayload.CODEC, (payload, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player && player.level().getEntity(payload.entity()) instanceof ItemEntity item) fromGround(player, item);
            });
        });
        gameBus.addListener((ServerTickEvent.Post event) -> {
            if (OFFERS.isEmpty() || event.getServer().getTickCount() % LOOK != 0) return;
            for (Offer offer : List.copyOf(OFFERS.values())) {
                if (!offer.stands()) {
                    close(offer.player);
                    continue;
                }
                // The fight goes on round the window, and with it what their numbers are.
                SwapStatsPayload stats = stats(offer);
                if (!stats.equals(STATS.put(offer.player.getUUID(), stats))) KcNetwork.sendToPlayer(offer.player, stats);
            }
        });
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            OFFERS.remove(event.getEntity().getUUID());
            STATS.remove(event.getEntity().getUUID());
        });
        gameBus.addListener((ServerStoppedEvent event) -> {
            OFFERS.clear();
            STATS.clear();
        });
    }

    // ---- What may go ----------------------------------------------------------------------------

    /**
     * Whether what is in this slot can go so that {@code stack} takes its place: an item for an item, and for what is used from the
     * hand something from the hotbar. Never a tool, nor what always comes back, nor Swap Space while its row is in use. Both sides.
     */
    public static boolean replaces(Player player, ItemStack stack, int slot) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize() || slot == Inventory.SLOT_OFFHAND) return false;
        ItemStack old = inventory.getItem(slot);
        if (old.isEmpty() || !PackRules.mayGo(player, slot, stack) || com.killclaude.utility.freetrial.Loans.isLoan(old)) return false;
        ItemKind kind = ItemKind.of(old);
        if (ItemKind.of(stack) == ItemKind.PASSIVE) return kind == ItemKind.PASSIVE && !holdsRow(player, old);
        return asks(stack) && Inventory.isHotbarSlot(slot) && kind != ItemKind.TOOL && !(old.getItem() instanceof ItemKind.Bound);
    }

    /** Things worth a question. Not ammo, and not what is used up as it arrives. */
    private static boolean asks(ItemStack stack) {
        ItemKind kind = ItemKind.of(stack);
        return kind == ItemKind.PASSIVE || kind.inHand && !kind.inPack && !(stack.getItem() instanceof RefillItem);
    }

    /** Its row would close over what is in it. */
    private static boolean holdsRow(Player player, ItemStack old) {
        if (!old.is(ItemModule.item(Passive.SWAP_SPACE))) return false;
        for (int i = PackRules.ROW_FROM; i < PackRules.ROW_FROM + PackRules.ROW; i++) {
            ItemStack in = player.getInventory().getItem(i);
            if (!in.isEmpty() && in != old) return true;
        }
        return false;
    }

    /** Whether there is no slot for this, and something that could go for it. */
    public static boolean needed(ServerPlayer player, ItemStack stack) {
        if (!PackRules.apply(player) || !asks(stack) || PackRules.hasRoom(player.getInventory(), stack)) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (replaces(player, stack, i)) return true;
        return false;
    }

    // ---- Offering -------------------------------------------------------------------------------

    /**
     * Asks the player what this should replace. The last offer, if there is one, is off.
     *
     * @param price only shown. Whoever offers takes it in {@code take}
     * @param there see {@link Offer}
     * @param take  see {@link Offer}
     */
    public static void offer(ServerPlayer player, ItemStack stack, int price, BooleanSupplier there, Predicate<ItemStack> take) {
        Offer offer = new Offer(++lastId, player, player.level(), stack.copy(), price, there, take);
        OFFERS.put(player.getUUID(), offer);
        tell(offer);
    }

    private static void tell(Offer offer) {
        KcNetwork.sendToPlayer(offer.player, new SwapPayload(offer.id, offer.stack, offer.price));
        SwapStatsPayload stats = stats(offer);
        STATS.put(offer.player.getUUID(), stats);
        KcNetwork.sendToPlayer(offer.player, stats);
    }

    /** What their numbers would be after each swap they can make. */
    private static SwapStatsPayload stats(Offer offer) {
        ServerPlayer player = offer.player;
        StatPreview preview = new StatPreview(player);
        Map<Integer, StatPreview.Numbers> after = new HashMap<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (replaces(player, offer.stack, slot)) after.put(slot, preview.after(slot, offer.stack, offer.price));
        }
        return new SwapStatsPayload(offer.id, preview.now(), after);
    }

    /** The offer this player is thinking about, or 0. */
    public static int current(ServerPlayer player) {
        Offer offer = OFFERS.get(player.getUUID());
        return offer == null ? 0 : offer.id;
    }

    /** What they would get, or nothing. */
    public static ItemStack offered(ServerPlayer player) {
        Offer offer = OFFERS.get(player.getUUID());
        return offer == null ? ItemStack.EMPTY : offer.stack;
    }

    /** They leave it where it is. */
    public static void leave(ServerPlayer player) {
        if (OFFERS.containsKey(player.getUUID())) close(player);
    }

    private static void close(ServerPlayer player) {
        OFFERS.remove(player.getUUID());
        KcNetwork.sendToPlayer(player, new SwapPayload(SwapPayload.CLOSE, ItemStack.EMPTY, 0));
    }

    /** @return true if they have swapped */
    public static boolean choose(ServerPlayer player, int id, int slot, Item seen) {
        Offer offer = OFFERS.get(player.getUUID());
        // An answer to one that is over: the window for the next one is already on its way.
        if (offer == null || offer.id != id) return false;
        if (slot == SwapChoicePayload.LEAVE || offer.player != player || !offer.stands()) {
            close(player);
            return false;
        }
        Inventory inventory = player.getInventory();
        if (!replaces(player, offer.stack, slot) || !inventory.getItem(slot).is(seen)) {
            // Something else is there by now, so they look again.
            tell(offer);
            return false;
        }
        ItemStack old = inventory.getItem(slot);
        boolean dropped = ItemKind.of(old) != ItemKind.PASSIVE;
        inventory.setItem(slot, ItemStack.EMPTY);
        // Handing it over may bring the next offer, so this one is over first.
        OFFERS.remove(player.getUUID());
        boolean given = offer.take.test(old);
        if (!given) {
            if (inventory.getItem(slot).isEmpty()) inventory.setItem(slot, old);
            else PackRules.give(player, old);
        } else if (dropped) {
            player.drop(old, true);
        } else {
            gone(player, old);
        }
        player.inventoryMenu.broadcastChanges();
        if (!OFFERS.containsKey(player.getUUID())) close(player);
        return given;
    }

    // ---- Destroying -----------------------------------------------------------------------------

    /** Destroys the whole stack in this slot, if it is an item that works by being carried. @return true if it is gone */
    public static boolean destroy(ServerPlayer player, int slot, Item seen) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize() || !PackRules.apply(player) || !player.isAlive() || player.isSpectator()) return false;
        ItemStack old = inventory.getItem(slot);
        if (!old.is(seen) || ItemKind.of(old) != ItemKind.PASSIVE) return false;
        if (holdsRow(player, old)) {
            player.displayClientMessage(Component.translatable("killclaude.swap.row"), true);
            KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
            return false;
        }
        inventory.setItem(slot, ItemStack.EMPTY);
        gone(player, old);
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    private static void gone(ServerPlayer player, ItemStack old) {
        KitFx.sound(player, SoundEvents.ITEM_BREAK, 0.7f, 0.9f);
        StatsRecorder.destroyed(player, old);
    }

    // ---- From the ground ------------------------------------------------------------------------

    /** A click on an item that lies there. With room it is picked up as if they had walked over it. */
    public static void fromGround(ServerPlayer player, ItemEntity item) {
        ItemStack lying = item.getItem();
        if (ItemKind.of(lying) != ItemKind.PASSIVE || !PackRules.apply(player) || !canHave(player, item)) return;
        if (needed(player, lying)) offer(player, lying, 0, () -> canHave(player, item) && ItemStack.isSameItemSameComponents(item.getItem(), lying), old -> pickUp(player, item));
        else pickUp(player, item);
    }

    private static boolean canHave(ServerPlayer player, ItemEntity item) {
        return item.isAlive() && !item.hasPickUpDelay() && item.level() == player.level() && item.distanceToSqr(player.getEyePosition()) < REACH * REACH
                && (item.getTarget() == null || item.getTarget().equals(player.getUUID())) && !PackRules.belongsToAnother(player, item);
    }

    private static boolean pickUp(ServerPlayer player, ItemEntity item) {
        int before = item.getItem().getCount();
        item.playerTouch(player);
        return !item.isAlive() || item.getItem().getCount() < before;
    }
}
