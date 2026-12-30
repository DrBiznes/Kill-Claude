package com.killclaude.items.tool;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.PackRules;
import com.killclaude.rooms.level.Site;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Who owns which tool. A granted tool can't be thrown away and comes back if it is lost, so a room
 * that needs it can't soft-lock (COMBAT §2.7). In a run it is only lent, for as long as somebody is in its branch. A tool item nobody granted (creative, a playground
 * loadout) works the same but isn't protected. Run state, in memory. Server thread only.
 */
public final class ToolServer {
    private ToolServer() {}

    private static final int RESTORE_INTERVAL = 20;
    private static final Map<UUID, EnumSet<Tool>> OWNED = new HashMap<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener(ToolServer::onToss);
        // Jumping off a grip: the client has already moved, the rope follows.
        Combat.api().registerTrigger(TriggerType.ON_JUMP, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) HookEntity.jumpedOff(player);
        });
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            HookEntity.drop(player);
            HookLoose.forget(player);
        });
    }

    /** Gives one player their own copy. In a run {@link #lend} decides, and takes back what was granted otherwise. */
    public static void grant(ServerPlayer player, Tool tool) {
        if (!CombatZones.isCombatZone(player)) return;
        OWNED.computeIfAbsent(player.getUUID(), id -> EnumSet.noneOf(Tool.class)).add(tool);
        restore(player, tool);
    }

    /**
     * What the place a player is in lends them, asked every tick of a run. Anything else they own is taken back, wherever they
     * carry it: a tool stays in its branch.
     *
     * @param tool null outside a branch with a tool, and before it was taken from its stand
     */
    public static void lend(ServerPlayer player, @Nullable Tool tool) {
        if (tool != null && !owns(player, tool)) grant(player, tool);
        EnumSet<Tool> owned = OWNED.get(player.getUUID());
        for (Tool other : Tool.values()) {
            if (other == tool) continue;
            boolean had = owned != null && owned.remove(other);
            // One that lay in a chest or on the ground turns up later.
            if (had || player.tickCount % RESTORE_INTERVAL == 0) takeBack(player, other);
            if (had) player.displayClientMessage(Component.translatable("killclaude.tool.back", other.item().getDescription()), true);
        }
        if (owned != null && owned.isEmpty()) OWNED.remove(player.getUUID());
    }

    private static void takeBack(ServerPlayer player, Tool tool) {
        if (player.getInventory().clearOrCountMatchingItems(stack -> stack.is(tool.item()), -1, player.inventoryMenu.getCraftSlots()) == 0) return;
        // Off the rope before it goes.
        HookEntity.drop(player);
        // What made room for it comes back: there is a slot for it now.
        for (ItemEntity item : player.serverLevel().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> player.getUUID().equals(e.getTarget()) && e.getTags().contains(Site.RUN_TAG))) {
            item.teleportTo(player.getX(), player.getY() + 0.5, player.getZ());
        }
        player.containerMenu.broadcastChanges();
        player.inventoryMenu.slotsChanged(player.getInventory());
    }

    public static boolean owns(ServerPlayer player, Tool tool) {
        EnumSet<Tool> owned = OWNED.get(player.getUUID());
        return owned != null && owned.contains(tool);
    }

    public static boolean has(ServerPlayer player) {
        return OWNED.containsKey(player.getUUID());
    }

    /** Ends ownership. The item itself goes with the run inventory. */
    public static void forget(ServerPlayer player) {
        OWNED.remove(player.getUUID());
        HookEntity.drop(player);
    }

    public static void tick(ServerPlayer player) {
        HookLoose.tick(player);
        EnumSet<Tool> owned = OWNED.get(player.getUUID());
        if (owned == null || player.tickCount % RESTORE_INTERVAL != 0) return;
        for (Tool tool : owned) restore(player, tool);
    }

    private static void restore(ServerPlayer player, Tool tool) {
        Inventory inv = player.getInventory();
        if (player.containerMenu.getCarried().is(tool.item()) || inv.contains(stack -> stack.is(tool.item()))) return;
        ItemStack stack = new ItemStack(tool.item());
        if (PackRules.hasRoom(inv, stack)) {
            if (inv.add(stack)) player.inventoryMenu.broadcastChanges();
            return;
        }
        // A branch can't be played without its tool, so the last thing on the hotbar makes room. It lies at their feet, theirs alone,
        // and comes after them when the tool is handed back.
        int last = Inventory.getSelectionSize() - 1;
        ItemStack out = inv.getItem(last);
        inv.setItem(last, stack);
        PackRules.give(player, out);
        player.sendSystemMessage(Component.translatable("killclaude.tool.room", out.getHoverName(), stack.getHoverName()));
        player.inventoryMenu.broadcastChanges();
    }

    private static void onToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getEntity().getItem();
        for (Tool tool : Tool.values()) {
            if (!stack.is(tool.item()) || !owns(player, tool)) continue;
            event.setCanceled(true);
            player.getInventory().add(stack);
            player.inventoryMenu.sendAllDataToRemote();
            return;
        }
    }

    public static void clear() {
        OWNED.clear();
        HookEntity.clearAll();
        HookshotItem.clearCargo();
        HookLoose.clear();
    }
}
