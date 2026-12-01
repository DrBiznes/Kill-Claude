package com.killclaude.combat.weapon;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items and the bolt entity type. Other modules look these up by {@link KcIds}, not through this class. */
public final class KitRegistry {
    private KitRegistry() {}

    public enum Weapon { NONE, BLADE, REPEATER }

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredItem<Item> BLADE = ITEMS.register(KcIds.BLADE.getPath(),
            () -> new KitWeaponItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> REPEATER = ITEMS.register(KcIds.REPEATER.getPath(),
            () -> new KitWeaponItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<EntityType<?>, EntityType<BoltEntity>> BOLT = ENTITY_TYPES.register(KcIds.BOLT.getPath(),
            () -> EntityType.Builder.<BoltEntity>of(BoltEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(6)
                    // The client simulates the flight itself; a bolt lives well under 20 ticks.
                    .updateInterval(20)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(KcIds.BOLT.toString()));

    static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(KitRegistry::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BLADE);
            event.accept(REPEATER);
        }
    }

    public static Weapon weaponOf(ItemStack stack) {
        if (stack.isEmpty()) return Weapon.NONE;
        if (stack.is(BLADE.get())) return Weapon.BLADE;
        if (stack.is(REPEATER.get())) return Weapon.REPEATER;
        return Weapon.NONE;
    }

    /** The weapon in the main hand; the off hand never counts. */
    public static Weapon heldWeapon(Player player) {
        return weaponOf(player.getMainHandItem());
    }
}
