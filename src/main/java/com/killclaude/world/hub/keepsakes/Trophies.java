package com.killclaude.world.hub.keepsakes;

import com.killclaude.meta.unlock.Deed;
import com.killclaude.meta.unlock.Unlocked;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The milestones on a page of the storekeeper's ledger ({@code meta/unlock/client/LedgerScreen}). They stood in the trophy house once. Nothing of them is stored: whoever has done the deed often enough has the
 * trophy, also for what they did before there was one. A new one is a line here and its two texts in {@code hub_milestones.json}.
 */
public final class Trophies {
    private Trophies() {}

    public record Trophy(String id, Deed deed, int times, Supplier<ItemStack> looks) {
        public boolean earned(Unlocked by) {
            return by.count(deed.id()) >= times;
        }

        public Component title() {
            return Component.translatable("killclaude.trophy." + id);
        }

        /** What Claude wrote on the card. */
        public Component card() {
            return Component.translatable("killclaude.trophy." + id + ".card");
        }

        public Component hint() {
            String key = "killclaude.deed." + deed.id();
            return times == 1 ? Component.translatable(key + ".one") : Component.translatable(key, times);
        }
    }

    public static final List<Trophy> ALL = List.of(
            of("first_run", Deed.RUNS, 1, Items.WOODEN_SWORD),
            of("first_down", Deed.DOWNS, 1, Items.RED_BED),
            of("first_branch", Deed.BRANCHES, 1, Items.WHITE_WOOL),
            of("first_boss", Deed.BOSSES, 1, Items.LEAD),
            of("first_win", Deed.WINS, 1, Items.CAKE),
            of("ten_runs", Deed.RUNS, 10, Items.IRON_BOOTS),
            of("twenty_downs", Deed.DOWNS, 20, Items.FEATHER),
            of("ten_branches", Deed.BRANCHES, 10, Items.SHEARS),
            of("ten_bosses", Deed.BOSSES, 10, Items.SADDLE),
            of("five_wins", Deed.WINS, 5, Items.CLOCK),
            of("close_calls", Deed.CLOSE_CALLS, 5, Items.EGG),
            of("air_kills", Deed.AIR_KILLS, 100, Items.PHANTOM_MEMBRANE),
            of("spell_kills", Deed.SPELL_KILLS, 200, Items.ENCHANTED_BOOK),
            of("golden_chests", Deed.GOLDEN_CHESTS, 5, Items.GOLDEN_CARROT),
            of("shrines", Deed.SHRINES, 10, Items.BELL),
            of("eight_weapons", Deed.WEAPONS_CARRIED, 8, Items.BUNDLE));

    private static Trophy of(String id, Deed deed, int times, Item looks) {
        return new Trophy(id, deed, times, () -> new ItemStack(looks));
    }
}
