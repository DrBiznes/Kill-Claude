package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.fx.DamageNumbers;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.CombatZones;
import com.killclaude.net.HitFeedbackPayload;
import com.killclaude.net.KcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** HUD layers (crosshair widgets, vignette), damage numbers, client hit-stop. OWNER: HUD agent. */
public final class HudClient {
    private HudClient() {}

    private static ClientLevel lastLevel;

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, HudClient::registerLayers);

        KcNetwork.onHitFeedback = HudClient::onHitFeedback;
        KcNetwork.onLocator = LocatorBar::accept;

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(RenderGuiLayerEvent.Pre.class, VanillaHudHider::onLayerPre);
        bus.addListener(RenderGuiLayerEvent.Post.class, VanillaHudHider::onLayerPost);
        bus.addListener(RenderGuiEvent.Post.class, VanillaHudHider::onGuiPost);
        bus.addListener(RenderLevelStageEvent.class, DamageNumbers::render);
        bus.addListener(ViewportEvent.ComputeCameraAngles.class, ImpactFx::onCameraAngles);
        bus.addListener(ViewportEvent.ComputeFov.class, ImpactFx::onComputeFov);
        bus.addListener(ClientTickEvent.Pre.class, e -> ImpactFx.preTick());
        bus.addListener(ClientTickEvent.Post.class, e -> postTick());
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> clearAll());
    }

    private static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, KcIds.id("hurt_vignette"), CombatHud::renderVignette);
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, KcIds.id("combat_hud"), CombatHud::renderHud);
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, KcIds.id("locator_bar"), CombatHud::renderLocator);
    }

    /** Runs on the client main thread (KcNetwork contract). */
    private static void onHitFeedback(HitFeedbackPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !CombatZones.isCombatZone(mc.player)) return;
        DamageNumbers.spawn(payload);
        ImpactFx.onHit(payload, mc.player.getId());
    }

    private static void postTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != lastLevel) {
            // Dimension change, respawn into another level, or disconnect.
            lastLevel = mc.level;
            clearAll();
        }
        ImpactFx.postTick();
        if (!mc.isPaused()) DamageNumbers.tick();
    }

    private static void clearAll() {
        DamageNumbers.clear();
        ImpactFx.reset();
        CombatHud.reset();
        LocatorBar.reset();
        VanillaHudHider.restoreIndicator();
    }
}
