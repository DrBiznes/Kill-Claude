package com.killclaude.combat.arsenal.client;

import com.killclaude.KillClaude;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ChakramEntity;
import com.killclaude.combat.thrown.ChakramItem;
import com.killclaude.combat.thrown.ThrownModule;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the arsenal: action-item input and the renderers for chakrams, grenades and spell bolts. */
public final class ArsenalClient {
    private ArsenalClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ArsenalClient::registerRenderers);
        modBus.addListener(ArsenalClient::setup);
        com.killclaude.combat.spell.client.SpellFx.init();
        modBus.addListener(BladeHandClient::register);
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> ActionInputClient.onInteractionKey(e));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ActionInputClient.postTick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ActionInputClient.reset());
    }

    /** Every Chakram tier: {@code killclaude:thrown} is 1 while its disc is in flight (hollow hotbar icon). */
    private static void setup(FMLClientSetupEvent event) {
        ResourceLocation thrown = ResourceLocation.fromNamespaceAndPath(KillClaude.MODID, "thrown");
        event.enqueueWork(() -> BuiltInRegistries.ITEM.stream().filter(i -> i instanceof ChakramItem).forEach(item ->
                ItemProperties.register(item, thrown, (stack, level, holder, seed) ->
                        holder != null && holder.level() != null && ChakramEntity.clientOut(holder, item, holder.level().getGameTime()) ? 1f : 0f)));
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThrownModule.CHAKRAM_ENTITY.get(), ChakramRenderer::new);
        event.registerEntityRenderer(ThrownModule.GRENADE_ENTITY.get(), ThrownItemRenderer::new);
        // The companion wolf is a vanilla wolf to look at (teal collar from CompanionWolf).
        event.registerEntityRenderer(com.killclaude.combat.summon.SummonModule.COMPANION_WOLF.get(), WolfRenderer::new);
        // Spell bolts have no renderer: combat.spell.client draws them with the other effects.
        event.registerEntityRenderer(SpellModule.BOLT_ENTITY.get(), NoopRenderer::new);
    }
}
