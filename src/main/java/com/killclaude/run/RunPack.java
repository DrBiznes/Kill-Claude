package com.killclaude.run;

import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.RunItems;
import java.util.Set;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Everything one player has in a run, as plain data: a copy that outlives the player object. Not where they are or whether
 * they are a ghost, which {@link Run} decides when they come back. Server thread only.
 *
 * @param oldMoves from a save made when moves were no items yet. Whoever gets the pack back gets the items for them
 */
public record RunPack(ListTag inventory, int selected, RunItems.Kept items, Set<Move> oldMoves, float health) {
    /** Copies, and takes nothing away. */
    public static RunPack of(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        // A Free Trial's loan is never part of it.
        ListTag saved = com.killclaude.utility.freetrial.Loans.unlent(inventory.save(new ListTag()), player.registryAccess());
        return new RunPack(saved, inventory.selected, RunItems.keep(player), Set.of(), player.getHealth());
    }

    public RunPack paid(int tokens) {
        return new RunPack(inventory, selected, items.paid(tokens), oldMoves, health);
    }

    /** The same with full health. */
    RunPack healed() {
        return new RunPack(inventory, selected, items, oldMoves, 1e6f);
    }

    /** The same without Tokens: they stay in the layer they were won in (GAME_DESIGN §2a). */
    RunPack broke() {
        return new RunPack(inventory, selected, items.paid(-items.tokens()), oldMoves, health);
    }

    /** Replaces what the player has. They must be in the run's dimension already, or tools don't take. */
    public void giveTo(ServerPlayer player) {
        RunItems.reset(player);
        // So that what they had doesn't count as just found.
        MoveServer.forget(player);
        player.getInventory().load(inventory);
        player.getInventory().selected = selected;
        player.connection.send(new ClientboundSetCarriedItemPacket(selected));
        RunItems.giveBack(player, items);
        oldMoves.forEach(move -> PackRules.give(player, new ItemStack(ItemModule.item(Passive.of(move)))));
        player.setHealth(Math.clamp(health, 1, player.getMaxHealth()));
        player.inventoryMenu.broadcastChanges();
    }
}
