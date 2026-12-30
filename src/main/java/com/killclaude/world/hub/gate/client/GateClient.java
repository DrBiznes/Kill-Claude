package com.killclaude.world.hub.gate.client;

import dev.diorama.Diorama;
import com.killclaude.KcIds;
import com.killclaude.net.GateActionPayload;
import com.killclaude.net.GateActionPayload.Action;
import com.killclaude.net.GatePayload;
import com.killclaude.net.GatePayload.Member;
import com.killclaude.net.GatePayload.Phase;
import com.killclaude.net.KcNetwork;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.gate.GateCall;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** What this player knows of the call at the gate, and the ready key. */
public final class GateClient {
    private GateClient() {}

    /** A key of our own (docs/COMBAT_AND_ITEMS.md §2): it works in the hub only, while a run is called. */
    /** The light over the screen, as a layer of the HUD. */
    public static final ResourceLocation VEIL = KcIds.id("gate_veil");
    public static final KeyMapping READY = new KeyMapping(GateCall.READY_KEY, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_Y, "key.categories.killclaude");

    private static GatePayload now = GatePayload.NONE;

    public static void init(IEventBus modBus) {
        // The map is another mod's layer and comes after ours, so it goes once the light has reached its corner.
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (Veil.overCorners() && event.getName().equals(Diorama.id("minimap"))) event.setCanceled(true);
        });
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(READY));
        modBus.addListener((RegisterDimensionTransitionScreenEvent event) -> event.registerIncomingEffect(KcIds.RUN, Veil::screen));
        modBus.addListener((RegisterGuiLayersEvent event) -> {
            event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, KcIds.id("gate_call"), (g, delta) -> CallHud.render(g));
            // Under the titles: the name of the world is read on it.
            event.registerBelow(VanillaGuiLayers.TITLE, VEIL, (g, delta) -> Veil.render(g));
        });
        KcNetwork.onGate = GateClient::accept;
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener(GateLight::render);
        bus.addListener(Inbox::render);
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            now = GatePayload.NONE;
            GateLight.reset();
            Veil.reset();
        });
    }

    public static GatePayload now() {
        return now;
    }

    static @Nullable Member me() {
        Minecraft mc = Minecraft.getInstance();
        for (Member member : now.members()) if (mc.player != null && member.id().equals(mc.player.getUUID())) return member;
        return null;
    }

    /** For the robots too. */
    public static void send(GateActionPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private static void accept(GatePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        GatePayload old = now;
        now = payload;
        if (payload.phase() == Phase.LEAVING && old.phase() != Phase.LEAVING) {
            // Whatever they were reading, they are going now.
            if (mc.screen != null && !mc.isPaused()) mc.setScreen(null);
            Veil.close();
            return;
        }
        if (payload.phase() == Phase.CALLED && old.phase() == Phase.QUIET) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 1));
        for (Member member : payload.members()) {
            if (payload.phase() == Phase.CALLED && old.phase() == Phase.CALLED && member.ready() && old.members().stream().anyMatch(m -> m.id().equals(member.id()) && !m.ready()))
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f, 0.7f));
        }
        if (payload.open() && !old.open() && payload.phase() != Phase.LEAVING && mc.screen == null) mc.setScreen(new GateScreen());
        else if (!payload.open() && mc.screen instanceof GateScreen) mc.setScreen(null);
    }

    static void toggleReady() {
        Member me = me();
        if (me == null || me.host() || now.phase() != Phase.CALLED) return;
        send(new GateActionPayload(me.ready() ? Action.NOT_READY : Action.READY));
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Veil.tick(mc);
        if (mc.level == null || mc.player == null) return;
        while (READY.consumeClick()) if (Hub.isHub(mc.level)) toggleReady();
        if (!mc.isPaused()) GateLight.tick(mc.level);
    }
}
