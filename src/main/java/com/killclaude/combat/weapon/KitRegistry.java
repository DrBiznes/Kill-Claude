package com.killclaude.combat.weapon;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Kit weapon items. Other modules look these up by {@link KcIds}, not through this class. */
public final class KitRegistry {
    private KitRegistry() {}

    public enum Weapon { NONE, BLADE }

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<Item> BLADE = ITEMS.register(KcIds.BLADE.getPath(),
            () -> new KitWeaponItem(new Item.Properties().stacksTo(1)));

    static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(KitRegistry::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BLADE);
        }
    }

    public static Weapon weaponOf(ItemStack stack) {
        if (stack.isEmpty()) return Weapon.NONE;
        if (stack.is(BLADE.get())) return Weapon.BLADE;
        return Weapon.NONE;
    }

    /** The weapon in the main hand; the off hand never counts. */
    public static Weapon heldWeapon(Player player) {
        return weaponOf(player.getMainHandItem());
    }
}
