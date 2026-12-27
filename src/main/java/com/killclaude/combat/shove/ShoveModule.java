package com.killclaude.combat.shove;

import com.killclaude.KillClaude;
import com.killclaude.items.Tier;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers Force Push. */
public final class ShoveModule {
    private ShoveModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<ForcePushItem> FORCE_PUSH = ITEMS.register("force_push",
            () -> new ForcePushItem(new Item.Properties().stacksTo(1).rarity(Tier.RARE.rarity())));

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
