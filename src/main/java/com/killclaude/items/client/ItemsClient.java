package com.killclaude.items.client;

import com.killclaude.KcIds;
import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.tool.HookLoose;
import com.killclaude.net.KcNetwork;
import java.util.Set;
import com.killclaude.items.TokensPayload;
import com.killclaude.items.swap.client.SwapClient;
import com.killclaude.items.worn.client.WornClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the items module: the Hookshot's reel and rope, its aim mark, and the Token count. */
public final class ItemsClient {
    private ItemsClient() {}

    /** As many as art/gui/ui_sprites.py draws. */
    private static final int TOKEN_LETTERS = 5;

    public static void init(IEventBus modBus) {
        WornClient.init(modBus);
        PackSlots.init();
        SwapClient.init(modBus);
        TierLook.init(modBus);
        modBus.addListener(ProcParticle::register);
        TokensPayload.onReceive = ItemHud::set;
        KcNetwork.onHookLoose = payload -> HookLoose.told(payload.bodies());
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ItemModule.HOOK_ENTITY.get(), HookRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent event) -> {
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, KcIds.id("hook_aim"), HookReticle::render);
            event.registerAbove(VanillaGuiLayers.HOTBAR, KcIds.id("tokens"), ItemHud::renderTokens);
        });
        modBus.addListener((RegisterItemDecorationsEvent event) -> event.register(ItemModule.HOTFIX.get(), ItemsClient::charges));
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(HookRenderer.HOOK));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ItemProperties.register(ItemModule.HOOKSHOT.get(), KcIds.id("fired"), (stack, level, holder, seed) -> HookClient.fired(stack, holder));
            ItemProperties.register(ItemModule.HOTFIX.get(), KcIds.id("empty"), (stack, level, holder, seed) -> Hotfix.of(stack).charges() == 0 ? 1 : 0);
            // Which letter a Token is. On the ground the seed is the entity's id, so each drop spells something else.
            ItemProperties.register(ItemModule.TOKEN_COIN.get(), KcIds.id("letter"),
                    (stack, level, holder, seed) -> Math.floorMod(seed, TOKEN_LETTERS) / (float) TOKEN_LETTERS);
        }));
        // Drinking slows you less than vanilla does: the game takes a fifth of the keys right after this, so they go in larger.
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            if (!event.getEntity().isUsingItem() || !event.getEntity().getUseItem().is(ItemModule.HOTFIX.get()) || event.getEntity().isPassenger()) return;
            event.getInput().forwardImpulse *= ItemTuning.HOTFIX_DRINK_SPEED / 0.2f;
            event.getInput().leftImpulse *= ItemTuning.HOTFIX_DRINK_SPEED / 0.2f;
        });
        NeoForge.EVENT_BUS.addListener(HookClient::fov);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> HookClient.preTick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> HookClient.updateAim());
        com.killclaude.camera.client.CameraClient.pull(HookClient::lookFor);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            HookClient.reset();
            HookLoose.told(Set.of());
            ItemHud.set(0);
        });
    }

    /** Its drinks, where a stack has its count. Red when there are none. */
    private static boolean charges(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
        int charges = Hotfix.of(stack).charges();
        String text = Integer.toString(charges);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.drawString(font, text, x + 17 - font.width(text), y + 9, charges == 0 ? 0xFFFF5555 : 0xFFFFFFFF, true);
        g.pose().popPose();
        return true;
    }
}
