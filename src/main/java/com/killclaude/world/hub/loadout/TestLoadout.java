package com.killclaude.world.hub.loadout;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.world.ArenaSession;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What somebody took at the practice range (docs/HUB.md §2c). Every such thing carries {@link #MARK}, so nothing has to be remembered about
 * anybody: clearing is taking away what is marked and handing out the kit. The arena asks {@link #holds} and {@link #clear}.
 */
public final class TestLoadout {
    private TestLoadout() {}

    /** On the item: the id of the weapon or passive it is, or {@link #AMMO} or {@link #KIT}. */
    public static final String MARK = "kc_borrowed";
    private static final String AMMO = "ammo", KIT = "kit";
    /** Bullets a test gun comes with, and is filled up to again each time one is taken. */
    private static final int ROUNDS = 128;

    public static void init(IEventBus bus) {
        // Before the pack's own rule, which would also keep a passive but says something else.
        bus.addListener(EventPriority.HIGH, TestLoadout::onToss);
        bus.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (wontTake(event.getEntity(), event.getTarget())) event.setCanceled(true);
        });
        bus.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (wontTake(event.getEntity(), event.getTarget())) event.setCanceled(true);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) strip(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && strip(player) && Hub.isHub(player.level())) kit(player);
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && !Hub.isHub(player.level())) strip(player);
        });
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
            // Whatever way out of the hub there is that nobody thought of.
            if (!Hub.isHub(player.level())) strip(player);
            // Nothing in the hub opens, but if something ever does, a test thing doesn't go into it.
            else if (player.containerMenu != player.inventoryMenu && holds(player)) player.closeContainer();
        });
    }

    // ---- What is marked -------------------------------------------------------------------------

    /** What a marked stack is: a weapon's or passive's id, or null for anything that is the player's own. Both sides. */
    public static @Nullable String mark(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.contains(MARK) ? null : data.copyTag().getString(MARK);
    }

    public static boolean isTest(ItemStack stack) {
        return mark(stack) != null;
    }

    /** Whether they carry anything from the range. Both sides. */
    public static boolean holds(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (isTest(inv.getItem(i))) return true;
        return isTest(player.containerMenu.getCarried());
    }

    /** How many of a weapon or passive they took. Both sides. */
    public static int count(Player player, String id) {
        Inventory inv = player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (id.equals(mark(inv.getItem(i)))) n += inv.getItem(i).getCount();
        return n;
    }

    private static ItemStack marked(ItemStack stack, String mark) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString(MARK, mark);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    // ---- Taking ---------------------------------------------------------------------------------

    /** Whether the range hands this out to them: their own unlocks, never the host's. */
    public static boolean has(ServerPlayer player, String id) {
        return !ItemPool.lockedFor(player).contains(id);
    }

    /**
     * Takes a weapon with its ammunition, or puts it back if they have it.
     *
     * @return what to tell them, or null if there is no such weapon for them
     */
    public static @Nullable Component weapon(ServerPlayer player, String id) {
        WeaponLoot.Entry entry = WeaponLoot.all().stream().filter(e -> e.id().equals(id)).findFirst().orElse(null);
        if (entry == null || !has(player, id)) return null;
        ItemStack weapon = entry.stack().get();
        Inventory inv = player.getInventory();
        if (remove(player, id, Integer.MAX_VALUE) > 0) {
            if (!holdsGun(player)) remove(player, AMMO, Integer.MAX_VALUE);
            player.inventoryMenu.broadcastChanges();
            return Component.translatable("killclaude.range.back", weapon.getHoverName());
        }
        int slot = PackRules.freeSlot(inv, weapon);
        if (slot < 0) return Component.translatable("killclaude.range.full");
        inv.setItem(slot, marked(weapon, id));
        if (GunKit.isGun(weapon)) for (ItemStack rounds : GunKit.bullets(Math.max(0, ROUNDS - count(player, AMMO)))) inv.add(marked(rounds, AMMO));
        if (Inventory.isHotbarSlot(slot)) {
            inv.selected = slot;
            player.connection.send(new ClientboundSetCarriedItemPacket(slot));
        }
        player.inventoryMenu.broadcastChanges();
        return Component.translatable("killclaude.range.take", weapon.getHoverName());
    }

    /**
     * One more copy of a passive, or one less.
     *
     * @return what to tell them, or null if nothing changed
     */
    public static @Nullable Component item(ServerPlayer player, String id, boolean more) {
        Passive passive = null;
        for (Passive p : Passive.values()) if (p.id.equals(id)) passive = p;
        if (passive == null || !has(player, id)) return null;
        ItemStack one = marked(new ItemStack(ItemModule.item(passive)), id);
        Inventory inv = player.getInventory();
        if (!more) {
            if (remove(player, id, 1) == 0) return null;
            player.inventoryMenu.broadcastChanges();
            return Component.translatable("killclaude.range.copies", one.getHoverName(), count(player, id));
        }
        ItemStack same = null;
        for (int i = 0; i < inv.getContainerSize() && same == null; i++) {
            ItemStack stack = inv.getItem(i);
            if (id.equals(mark(stack)) && stack.getCount() < stack.getMaxStackSize()) same = stack;
        }
        if (same != null) same.grow(1);
        else {
            int slot = PackRules.freeSlot(inv, one);
            if (slot < 0) return Component.translatable("killclaude.range.full");
            inv.setItem(slot, one);
        }
        player.inventoryMenu.broadcastChanges();
        return Component.translatable("killclaude.range.copies", one.getHoverName(), count(player, id));
    }

    /** Another starting kit in place of everything they hold, to try. The one they start runs with stays as it is. */
    public static Component kit(ServerPlayer player, StartingSet set) {
        List<ItemStack> kit = new ArrayList<>();
        for (ItemStack stack : set.startingItems()) kit.add(marked(stack.copy(), KIT));
        ArenaSession.rekit(player, kit);
        return Component.translatable("killclaude.range.kit", set.displayName());
    }

    // ---- Clearing -------------------------------------------------------------------------------

    /** Back to their kit and nothing else, if they had anything from the range. @return whether they had */
    public static boolean clear(ServerPlayer player) {
        if (!holds(player)) return false;
        kit(player);
        return true;
    }

    private static void kit(ServerPlayer player) {
        ArenaSession.rekit(player, Loadouts.get(player).startingItems());
    }

    /** Takes away what is marked and gives nothing. @return whether there was anything */
    private static boolean strip(ServerPlayer player) {
        boolean any = remove(player, null, Integer.MAX_VALUE) > 0;
        if (isTest(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            any = true;
        }
        if (any) player.inventoryMenu.broadcastChanges();
        return any;
    }

    /** @param mark which, or null for all that is marked. @return how many went */
    private static int remove(ServerPlayer player, @Nullable String mark, int most) {
        Inventory inv = player.getInventory();
        int gone = 0;
        for (int i = 0; i < inv.getContainerSize() && gone < most; i++) {
            ItemStack stack = inv.getItem(i);
            String is = mark(stack);
            if (is == null || mark != null && !mark.equals(is)) continue;
            int n = Math.min(stack.getCount(), most - gone);
            stack.shrink(n);
            if (stack.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
            gone += n;
        }
        return gone;
    }

    private static boolean holdsGun(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            String mark = mark(inv.getItem(i));
            if (mark != null && !mark.equals(AMMO) && !mark.equals(KIT) && GunKit.isGun(inv.getItem(i))) return true;
        }
        return false;
    }

    // ---- It stays with them ---------------------------------------------------------------------

    private static void onToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!isTest(stack) || !(event.getPlayer() instanceof ServerPlayer player)) return;
        event.setCanceled(true);
        if (!Hub.isHub(player.level())) return;
        // Never placeItemBackInInventory: with no room it would throw it down again, and that comes back here.
        player.getInventory().add(stack);
        player.inventoryMenu.sendAllDataToRemote();
        player.displayClientMessage(Component.translatable("killclaude.range.stays"), true);
    }

    /** A pet's hands, a frame and a stand are all places to leave a thing. */
    private static boolean wontTake(Player player, Entity target) {
        if (!(target instanceof SubagentEntity || target instanceof ItemFrame || target instanceof ArmorStand)) return false;
        return isTest(player.getItemInHand(InteractionHand.MAIN_HAND)) || isTest(player.getItemInHand(InteractionHand.OFF_HAND));
    }
}
