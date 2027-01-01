package com.killclaude.items.trade;

import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.Tier;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Yards;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The Copy Press to try without a run. */
@PlaygroundStation
public final class TradeInStation extends BasicStation {
    private static final int WIDTH = 9, DEPTH = 9, MIDDLE = 4;
    /** About what a layer gives: Commons, Uncommons and Rares. */
    private static final int[] A_LAYER = {5, 3, 1};

    public TradeInStation() {
        super("trade_in", "COPY PRESS", District.PLOTS, 11, Blocks.WAXED_CUT_COPPER);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                action("go", "Go to it", "and trade", (player, machine) -> {}),
                action("mine", "Give me some", "a layer's worth", (player, machine) -> give(player)),
                layer(1),
                layer(2),
                layer(3),
                tier("common", "A Common", Tier.COMMON),
                tier("uncommon", "An Uncommon", Tier.UNCOMMON),
                tier("rare", "A Rare", Tier.RARE),
                action("clear", "No passives", "start over", (player, machine) -> clear(player.getInventory())));
    }

    private interface Press {
        void on(ServerPlayer player, TradeInEntity machine);
    }

    private StationButton layer(int layer) {
        return action("layer" + layer, "Layer " + layer + " item", "as in a run", (player, machine) -> another(machine, () -> TradeIn.roll(player.getRandom(), layer)));
    }

    private StationButton tier(String id, String label, Tier tier) {
        return action(id, label, "press for more", (player, machine) -> another(machine, () -> {
            List<Passive> pool = TradeIn.pool(tier);
            return pool.get(player.getRandom().nextInt(pool.size()));
        }));
    }

    /** Every button leads there, because the board is behind you. */
    private StationButton action(String id, String label, String sub, Press press) {
        Consumer<ServerPlayer> go = player -> {
            Plot plot = PlaygroundBuilder.plot(this);
            if (plot == null || !(player.serverLevel().getBlockEntity(machine(plot)) instanceof TradeInEntity machine)) return;
            plot.put(player, MIDDLE + 0.5, 0, MIDDLE - 2.5, 0);
            press.on(player, machine);
        };
        return StationButton.action(id, label, sub, go);
    }

    /** Never the same twice in a row. */
    private static void another(TradeInEntity machine, java.util.function.Supplier<Passive> next) {
        Passive passive = next.get();
        for (int i = 0; i < 20 && passive == machine.shown(); i++) passive = next.get();
        machine.show(passive);
    }

    private static void give(ServerPlayer player) {
        RandomSource random = player.getRandom();
        for (int tier = 0; tier < A_LAYER.length; tier++) {
            List<Passive> pool = TradeIn.pool(Tier.values()[tier]);
            for (int i = 0; i < A_LAYER[tier]; i++) player.getInventory().add(new ItemStack(ItemModule.item(pool.get(random.nextInt(pool.size())))));
        }
        player.inventoryMenu.broadcastChanges();
    }

    private static void clear(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).getItem() instanceof PassiveItem) inventory.setItem(i, ItemStack.EMPTY);
    }

    /** Where it stands. */
    public static BlockPos machine(Plot plot) {
        return plot.at(MIDDLE, 0, MIDDLE);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 5, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (BlockPos pos : BlockPos.betweenClosed(plot.at(MIDDLE - 2, -1, MIDDLE - 2), plot.at(MIDDLE + 2, -1, MIDDLE + 2))) {
            level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        Yards.shrine(level, machine(plot), TradeInModule.BLOCK.get());
        if (level.getBlockEntity(machine(plot)) instanceof TradeInEntity machine) machine.show(TradeIn.roll(level.random, 1));
    }
}
