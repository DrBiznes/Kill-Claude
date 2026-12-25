package com.killclaude.items;

import com.killclaude.items.tool.ToolServer;
import net.minecraft.server.level.ServerPlayer;

/** Everything the items module remembers about a player's run, in one place to undo. */
public final class RunItems {
    private RunItems() {}

    /**
     * Clears used heart containers, Tokens, granted tools and running heals. The run module calls this
     * at run start and run end; leaving a combat zone does it too. Items in the inventory are not
     * touched: what they do ends when they leave it.
     */
    public static void reset(ServerPlayer player) {
        ToolServer.forget(player);
        Hearts.clear(player);
        Tokens.clear(player);
        ItemServer.forget(player);
    }

    static boolean hasAny(ServerPlayer player) {
        return ItemServer.has(player) || ToolServer.has(player) || player.hasData(ItemModule.HEARTS.get()) || player.hasData(ItemModule.TOKENS.get());
    }
}
