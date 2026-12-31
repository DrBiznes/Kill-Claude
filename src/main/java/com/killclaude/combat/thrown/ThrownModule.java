package com.killclaude.combat.thrown;

import com.killclaude.KillClaude;
import com.killclaude.items.Tier;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What one throws (docs/m1b/arsenal.md §4 and §4c): the thrown weapons. */
public final class ThrownModule {
    private ThrownModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<CherryPicksItem> CHERRY_PICKS = ITEMS.register("cherry_picks",
            () -> new CherryPicksItem(new Item.Properties().stacksTo(1).rarity(Tier.COMMON.rarity())));
    public static final DeferredItem<ThrowExceptionItem> THROW_EXCEPTION = ITEMS.register("throw_exception",
            () -> new ThrowExceptionItem(new Item.Properties().stacksTo(1).rarity(Tier.UNCOMMON.rarity())));

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> ThrowExceptionItem.forget(event.getEntity().getUUID()));
    }
}
