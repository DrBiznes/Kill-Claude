package com.killclaude.utility.logicbomb.client;

import com.killclaude.KcIds;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.logicbomb.LogicBombItem;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What Logic Bomb draws on the client: the charge as its icon, and the detonator's own icon. */
public final class LogicBombClient {
    private LogicBombClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(LogicBombItem.CHARGE.get(),
                context -> new ThrownItemRenderer<>(context, 0.9f, true)));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(UtilityModule.LOGIC_BOMB.get(), KcIds.id("detonator"),
                (stack, level, holder, seed) -> LogicBombItem.isDetonator(stack) ? 1 : 0)));
    }
}
