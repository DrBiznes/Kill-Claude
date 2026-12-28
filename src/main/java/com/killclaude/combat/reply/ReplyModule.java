package com.killclaude.combat.reply;

import com.killclaude.KillClaude;
import com.killclaude.items.Tier;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers Reply All. */
public final class ReplyModule {
    private ReplyModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<ReplyAllItem> REPLY_ALL = ITEMS.register("reply_all",
            () -> new ReplyAllItem(new Item.Properties().stacksTo(1).rarity(Tier.LEGENDARY.rarity())));

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
