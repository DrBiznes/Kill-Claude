package com.killclaude.items;

import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.loot.WeaponLoot;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Our tabs in Minecraft's creative inventory, which the playground opens with E. They fill themselves: the guns and weapons from the loot,
 * everything else from the item registry, so whatever is registered is on exactly one of them ({@code SmokeGameTests}).
 */
public final class CreativeTabs {
    private CreativeTabs() {}

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KillClaude.MODID);

    static void init(IEventBus modBus) {
        tab("guns", () -> loot(true));
        tab("weapons", () -> Stream.concat(loot(false), ours(item -> isWeapon(item) && !inLoot(item))));
        tab("items", () -> ItemModule.passives(Tier.values()).stream());
        tab("supplies", () -> ours(item -> !(item instanceof BlockItem) && !(item instanceof PassiveItem) && !isWeapon(item)));
        tab("blocks", () -> ours(item -> item instanceof BlockItem));
        TABS.register(modBus);
    }

    private static void tab(String id, Supplier<Stream<ItemStack>> all) {
        TABS.register(id, () -> CreativeModeTab.builder().title(Component.translatable("killclaude.tab." + id))
                .icon(() -> all.get().findFirst().orElse(ItemStack.EMPTY))
                .displayItems((show, out) -> all.get().forEach(out::accept)).build());
    }

    /** What our creative tabs hold together. */
    public static List<CreativeModeTab> all() {
        return TABS.getEntries().stream().<CreativeModeTab>map(Supplier::get).toList();
    }

    private static Stream<ItemStack> loot(boolean guns) {
        return WeaponLoot.all().stream().filter(entry -> (entry.kind() == WeaponLoot.Kind.GUN) == guns).map(entry -> entry.stack().get()).filter(stack -> !stack.isEmpty());
    }

    private static boolean inLoot(Item item) {
        return Stream.concat(loot(true), loot(false)).anyMatch(stack -> stack.is(item));
    }

    private static boolean isWeapon(Item item) {
        return item instanceof ActionItem || inLoot(item);
    }

    private static Stream<ItemStack> ours(Predicate<Item> which) {
        return BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(KillClaude.MODID)).filter(which).map(ItemStack::new);
    }
}
