package com.killclaude.rooms.content.frontier.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.content.frontier.SpurPayload;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.client.StickRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public final class FrontierClient {
    private FrontierClient() {}

    /** On a horse the sprint key is a carrot. Presses are counted off the horse too, so that none are saved up for it. */
    private static void spur() {
        Minecraft mc = Minecraft.getInstance();
        boolean pressed = false;
        while (mc.options.keySprint.consumeClick()) pressed = true;
        if (pressed && mc.player != null && mc.screen == null && mc.player.getVehicle() instanceof FrontierHorse) PacketDistributor.sendToServer(SpurPayload.INSTANCE);
    }

    /** The horse's carrots and the key that feeds it one, over the hotbar while you ride. */
    private static void carrots(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof FrontierHorse horse)) return;
        Component words = Fonts.small(Component.literal(horse.carrots() + "  ").append(mc.options.keySprint.getTranslatedKeyMessage()));
        int wide = 18 + mc.font.width(words), x = (g.guiWidth() - wide) / 2, y = g.guiHeight() - 92;
        g.renderItem(new ItemStack(FrontierModule.CARROT.get()), x, y - 4);
        g.drawString(mc.font, words, x + 18, y - 1, horse.carrots() == 0 ? 0xFF8080 : horse.bursting() ? 0xFFD060 : 0xFFFFFF, true);
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> spur());
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.HOTBAR, KcIds.id("frontier_carrots"), (g, delta) -> carrots(g)));
        // The horse is Minecraft's own (james, 2026-12-28).
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(FrontierModule.HORSE.get(), HorseRenderer::new);
            event.registerEntityRenderer(FrontierModule.FUSE_STICK.get(), StickRenderer::new);
            event.registerEntityRenderer(FrontierModule.MAIL_SACK.get(), SackRenderer::new);
            event.registerEntityRenderer(FrontierModule.PASSER.get(), PasserRenderer::new);
            event.registerEntityRenderer(FrontierModule.TIN.get(), context -> new TinRenderer(context, false));
            event.registerEntityRenderer(FrontierModule.TIN_MACHINE.get(), context -> new TinRenderer(context, true));
        });
    }
}
