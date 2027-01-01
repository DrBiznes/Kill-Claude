package com.killclaude.playground.stations;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.PassiveItem;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Station;
import com.killclaude.playground.Stations;
import com.killclaude.playground.lab.Hands;
import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.modifier.ModifierItem;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Everything the mod registers that no other page has: supplies, tools, what is benched, gun parts and blocks. Nobody lists anything here. A new
 * item or block is on one of these pages as soon as it exists, and {@code PlaygroundGameTests} fails if it isn't.
 */
@PlaygroundStation
public final class RegistryStations implements Stations.Many {
    private static final int AHEAD = 3, REACH = 3;

    @Override
    public List<? extends Station> stations() {
        return List.of(
                new Page("supplies", "SUPPLIES", 40, Blocks.BARREL, () -> items(item -> ours(item) && plain(item) && stacks(item))),
                new Page("tools", "TOOLS + BENCHED", 41, Blocks.SMITHING_TABLE, () -> items(item -> ours(item) && plain(item) && !stacks(item))),
                new Page("gun_parts", "GUN PARTS", 42, Blocks.IRON_BLOCK, () -> items(item -> item instanceof ModifierItem)),
                new Page("iron", "IRON'S ARMS", 43, Blocks.ANVIL, () -> items(item -> of(item, IronsArtifice.MODID) && !(item instanceof ModifierItem))),
                new Page("our_blocks", "OUR BLOCKS", 44, Blocks.BRICKS, () -> items(item -> ours(item) && item instanceof BlockItem)),
                new Page("level_blocks", "BLOCKS OF LEVELS", 45, Blocks.CHISELED_STONE_BRICKS, RegistryStations::blocks));
    }

    private static final class Page extends BasicStation {
        private final Supplier<List<StationButton>> all;

        Page(String id, String title, int order, Block colour, Supplier<List<StationButton>> all) {
            super(id, title, District.LOOT, order, colour);
            this.all = all;
        }

        @Override
        public List<StationButton> buttons() {
            return all.get();
        }
    }

    private static boolean of(Item item, String mod) {
        return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(mod);
    }

    private static boolean ours(Item item) {
        return of(item, KillClaude.MODID);
    }

    private static boolean stacks(Item item) {
        return item.getDefaultMaxStackSize() > 1;
    }

    /** On none of the pages for blocks, gun parts, passives or weapons. */
    private static boolean plain(Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).getPath();
        return !(item instanceof BlockItem) && !(item instanceof ModifierItem) && !(item instanceof PassiveItem) && !(item instanceof com.killclaude.utility.UtilityItem) && WeaponLoot.all().stream().noneMatch(entry -> entry.id().equals(id));
    }

    private static List<StationButton> items(Predicate<Item> which) {
        return BuiltInRegistries.ITEM.stream().filter(which).map(item -> {
            int count = item instanceof BlockItem ? item.getDefaultMaxStackSize() : Math.min(4, item.getDefaultMaxStackSize());
            return StationButton.action(BuiltInRegistries.ITEM.getKey(item).getPath(), StationButton.fit(new ItemStack(item).getHoverName().getString(), StationButton.LABEL),
                    count == 1 ? "" : "x" + count, player -> Hands.give(player, new ItemStack(item, count))).with(() -> new ItemStack(item));
        }).toList();
    }

    /** They have no item, because only levels place them. */
    private static List<StationButton> blocks() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(KillClaude.MODID) && !(block.asItem() instanceof BlockItem)).map(block -> {
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            // Nobody but testers ever sees their names, so few have one.
            String name = Component.translatableWithFallback(block.getDescriptionId(), StationButton.words(id)).getString();
            return StationButton.action(id, StationButton.fit(name, StationButton.LABEL), "set down ahead", player -> setDown(player, block));
        }).toList();
    }

    /** In the first free spot in front of them. */
    private static void setDown(ServerPlayer player, Block block) {
        for (int i = 0; i < REACH; i++) {
            BlockPos at = player.blockPosition().relative(player.getDirection(), AHEAD + i);
            if (!player.serverLevel().getBlockState(at).isAir()) continue;
            player.serverLevel().setBlockAndUpdate(at, block.defaultBlockState());
            return;
        }
        player.displayClientMessage(Component.translatable("killclaude.playground.error.no_room"), true);
    }
}
