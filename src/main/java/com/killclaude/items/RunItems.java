package com.killclaude.items;

import com.killclaude.items.tool.Tool;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.ranch.food.Meals;
import java.util.EnumSet;
import java.util.Set;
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

    /** What {@link #reset} takes away, for a player who may come back into the same run. */
    public record Kept(int tokens, int containers, Set<Tool> tools) {
        public Kept paid(int more) {
            return new Kept(tokens + more, containers, tools);
        }
    }

    public static Kept keep(ServerPlayer player) {
        Set<Tool> tools = EnumSet.noneOf(Tool.class);
        for (Tool tool : Tool.values()) if (ToolServer.owns(player, tool)) tools.add(tool);
        return new Kept(Tokens.balance(player), Hearts.containers(player), tools);
    }

    /** After {@link #reset} and once the inventory is back, or they get their tools twice. */
    public static void giveBack(ServerPlayer player, Kept kept) {
        Tokens.giveBack(player, kept.tokens());
        Hearts.restore(player, kept.containers());
        for (Tool tool : kept.tools()) ToolServer.grant(player, tool);
        // Their health is set next, and it needs every heart to be there.
        Meals.apply(player, true);
        ItemServer.applyNow(player);
    }

    static boolean hasAny(ServerPlayer player) {
        return ItemServer.has(player) || ToolServer.has(player) || player.hasData(ItemModule.HEARTS.get()) || player.hasData(ItemModule.TOKENS.get());
    }
}
