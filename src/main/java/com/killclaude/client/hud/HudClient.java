package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.fx.DamageNumbers;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.client.map.Minimap;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.net.HitFeedbackPayload;
import com.killclaude.net.KcNetwork;
import dev.diorama.Diorama;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** HUD layers (crosshair widgets, vignette), damage numbers, client hit-stop. OWNER: HUD agent. */
public final class HudClient {
    private HudClient() {}

    private static ClientLevel lastLevel;

    /** In a run's world without being in its party. A ghost is in it. */
    public static boolean watching() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isSpectator() && mc.player.level().dimension() == KcIds.RUN && !HudState.hud().party().isEmpty()
                && HudState.hud().party().stream().noneMatch(member -> member.id().equals(mc.player.getUUID()));
    }

    /** While our inventory or pause screen is open: they stand where the party, the map and the difficulty are, and show the same. */
    static boolean covered() {
        return Minecraft.getInstance().screen instanceof InventoryScreen || Minecraft.getInstance().screen instanceof PauseScreen pause && pause.showsPauseMenu();
    }

    /** Iron's Arms writes above the hotbar for every shot that cost nothing. With a Retry its tile says that already. */
    private static void shortMessage(ClientChatReceivedEvent.System event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isOverlay() && player != null && event.getMessage().getContents() instanceof TranslatableContents text
                && text.getKey().equals("irons_artifice.tooltip.refunded_ammo") && player.getInventory().contains(new ItemStack(ItemModule.item(Passive.RETRY)))) event.setCanceled(true);
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, HudClient::registerLayers);

        KcNetwork.onHitFeedback = HudClient::onHitFeedback;
        KcNetwork.onLocator = LocatorBar::accept;
        KcNetwork.onHud = HudState::accept;
        KcNetwork.onToolGrip = payload -> Crosshair.grip(payload.grip());
        KcNetwork.onBuilds = HudState::accept;
        KcNetwork.onRunStatus = HudState::accept;
        KcNetwork.onProc = ProcHud::accept;
        KcNetwork.onSay = ClaudeBox::accept;
        KcNetwork.onOffer = OfferHud::accept;
        KcNetwork.onRunScreen = RunOver::accept;
        HudLayout.load();
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(OfferHud.ACCEPT);
            event.register(OfferHud.DECLINE);
        });

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(RenderGuiLayerEvent.Pre.class, VanillaHudHider::onLayerPre);
        bus.addListener(RenderGuiLayerEvent.Post.class, VanillaHudHider::onLayerPost);
        bus.addListener(RenderGuiEvent.Post.class, VanillaHudHider::onGuiPost);
        bus.addListener(CustomizeGuiOverlayEvent.BossEventProgress.class, FightBars::onBar);
        // Last, so that nobody can cancel the layer after we have moved it.
        bus.addListener(EventPriority.LOWEST, RenderGuiLayerEvent.Pre.class, HudClient::makeRoom);
        bus.addListener(EventPriority.HIGHEST, RenderGuiLayerEvent.Post.class, HudClient::madeRoom);
        // After what we draw over the map, which belongs to it.
        bus.addListener(EventPriority.LOWEST, RenderGuiLayerEvent.Post.class, e -> {
            if (e.getName().equals(Diorama.id("minimap"))) e.getGuiGraphics().pose().popPose();
        });
        bus.addListener(RenderTooltipEvent.Color.class, HudClient::tooltip);
        bus.addListener(RenderLevelStageEvent.class, DamageNumbers::render);
        bus.addListener(RenderLevelStageEvent.class, ScreenPoint::capture);
        // No recipes or advancements in this game, and they would cover the map.
        bus.addListener(ToastAddEvent.class, e -> {
            if (e.getToast() instanceof RecipeToast || e.getToast() instanceof AdvancementToast) e.setCanceled(true);
        });
        bus.addListener(ViewportEvent.ComputeCameraAngles.class, ImpactFx::onCameraAngles);
        bus.addListener(ViewportEvent.ComputeFov.class, ImpactFx::onComputeFov);
        bus.addListener(ClientChatReceivedEvent.System.class, HudClient::shortMessage);
        // Claude's hints in the chat name buttons too.
        bus.addListener(ClientChatReceivedEvent.System.class, e -> e.setMessage(KeyCaps.fill(e.getMessage())));
        bus.addListener(ClientTickEvent.Pre.class, e -> ImpactFx.preTick());
        bus.addListener(ClientTickEvent.Post.class, e -> postTick());
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            clearAll();
            RunOver.forget();
        });
        bus.addListener(InputEvent.Key.class, OfferHud::onKey);
        bus.addListener(RenderGuiLayerEvent.Pre.class, Titles::onLayer);
        bus.addListener(ScreenEvent.Render.Post.class, Titles::overScreen);
    }

    private static void registerLayers(RegisterGuiLayersEvent event) {
        event.wrapLayer(VanillaGuiLayers.CROSSHAIR, Crosshair::over);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, KcIds.id("hurt_vignette"), CombatHud::renderVignette);
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, KcIds.id("combat_hud"), CombatHud::renderHud);
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, KcIds.id("locator_bar"), CombatHud::renderLocator);
        event.registerAbove(VanillaGuiLayers.TAB_LIST, KcIds.id("party_list"), CombatHud::renderPartyList);
        event.registerAboveAll(KcIds.id("passed"), Passed::layer);
        event.registerAboveAll(KcIds.id("titles"), Titles::layer);
    }

    /** Vanilla's effect icons start in the corner the map and the difficulty stand in: they go under both. The item you pick is named over the name of a place. */
    private static void makeRoom(RenderGuiLayerEvent.Pre event) {
        if (covered() && (event.getName().equals(VanillaGuiLayers.EFFECTS) || event.getName().equals(Diorama.id("minimap")))) {
            event.setCanceled(true);
            return;
        }
        // Diorama draws the map, so its place comes from the settings and only its depth from here.
        if (event.getName().equals(Diorama.id("minimap"))) {
            event.getGuiGraphics().pose().pushPose();
            HudLayout.Part.MAP.raise(event.getGuiGraphics());
            return;
        }
        if (event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) {
            event.getGuiGraphics().pose().pushPose();
            if (LocatorBar.naming()) event.getGuiGraphics().pose().translate(0, -11, 0);
            return;
        }
        if (!event.getName().equals(VanillaGuiLayers.EFFECTS)) return;
        event.getGuiGraphics().pose().pushPose();
        if (!CombatHud.active(Minecraft.getInstance())) return;
        int down = DifficultyFace.shown() ? DifficultyFace.top() + DifficultyFace.HEIGHT + 1 : Minimap.bottom(0) + GoalLine.room();
        event.getGuiGraphics().pose().translate(0, down + ClaudeBox.height(), 0);
    }

    private static void madeRoom(RenderGuiLayerEvent.Post event) {
        if (event.getName().equals(VanillaGuiLayers.EFFECTS) || event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) event.getGuiGraphics().pose().popPose();
    }

    private static void tooltip(RenderTooltipEvent.Color event) {
        ItemStack stack = event.getItemStack();
        int edge = stack.isEmpty() || stack.getRarity() == Rarity.COMMON ? Ui.EDGE : Ui.rarity(stack);
        event.setBackground(0xF01F1E1D);
        event.setBorderStart(edge);
        event.setBorderEnd(edge);
    }

    /** Runs on the client main thread (KcNetwork contract). */
    private static void onHitFeedback(HitFeedbackPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !CombatZones.isCombatZone(mc.player)) return;
        DamageNumbers.spawn(payload);
        ImpactFx.onHit(payload, mc.player.getId());
        com.killclaude.items.fx.client.ItemFxClient.onHit(payload);
        Crosshair.onHit(payload, mc.player.getId());
    }

    private static void postTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != lastLevel) {
            // Dimension change, respawn into another level, or disconnect.
            lastLevel = mc.level;
            clearAll();
        }
        ImpactFx.postTick();
        // How the run went, once the hub is there and nothing else is open. The credits come after it.
        if (RunOver.hasResults() && mc.player != null && mc.screen == null && mc.getOverlay() == null) mc.setScreen(new ResultsScreen(RunOver.results()));
        if (!mc.isPaused()) {
            DamageNumbers.tick();
            Crosshair.tick();
        }
    }

    private static void clearAll() {
        DamageNumbers.clear();
        ImpactFx.reset();
        CombatHud.reset();
        Crosshair.reset();
        LocatorBar.reset();
        HudState.reset();
        ProcHud.reset();
        DifficultyFace.reset();
        ClaudeBox.reset();
        GoalLine.reset();
        OfferHud.reset();
        Titles.reset();
        Passed.reset();
        GhostHud.reset();
        RunOver.left();
        VanillaHudHider.restoreIndicator();
    }
}
