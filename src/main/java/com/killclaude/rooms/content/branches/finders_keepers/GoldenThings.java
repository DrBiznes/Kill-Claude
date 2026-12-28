package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.KillClaude;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The five things on the plinth, as items: that is what an Evictor steals. Their models are written by {@code art/items/golden_things.py}. */
public final class GoldenThings {
    private GoldenThings() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<Item> SPOON = thing("spoon");
    public static final DeferredItem<Item> DUCK = thing("duck");
    public static final DeferredItem<Item> CROWN = thing("crown");
    public static final DeferredItem<Item> TROPHY = thing("trophy");
    public static final DeferredItem<Item> TEAPOT = thing("teapot");

    public static final List<DeferredItem<Item>> ALL = List.of(SPOON, DUCK, CROWN, TROPHY, TEAPOT);

    private static DeferredItem<Item> thing(String name) {
        return ITEMS.registerSimpleItem("golden_" + name, new Item.Properties().stacksTo(1));
    }

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    /** One of them lying still at a spot, for good. It can be picked up, or no thief would take it. */
    public static ItemEntity put(Level level, Item thing, Vec3 at) {
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(thing), 0, 0, 0);
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
        return item;
    }
}
