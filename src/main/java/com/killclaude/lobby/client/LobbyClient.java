package com.killclaude.lobby.client;

import com.killclaude.KcIds;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyPayload;
import com.killclaude.world.Playground;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;

/** The client's side of the lobby: the fixed camera, the screen over it, and the invite button elsewhere. */
public final class LobbyClient {
    private LobbyClient() {}

    private static List<LobbyPayload.Member> members = List.of();
    /** Client-only entity the game looks through. While it is the camera, vanilla ignores movement keys. */
    private static @Nullable Entity camera;

    public static void init() {
        KcNetwork.onLobby = payload -> members = payload.members();
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            members = List.of();
            camera = null;
            InviteLink.reset();
        });
        bus.addListener((ViewportEvent.ComputeFov event) -> {
            if (filming()) event.setFOV(LobbyStage.CAMERA_FOV);
        });
        bus.addListener((RenderHandEvent event) -> {
            if (filming()) event.setCanceled(true);
        });
        // The screen writes the names.
        bus.addListener((RenderNameTagEvent event) -> {
            if (filming()) event.setCanRender(TriState.FALSE);
        });
        bus.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (filming() && !event.getName().equals(VanillaGuiLayers.CHAT)) event.setCanceled(true);
        });
        bus.addListener(LobbyClient::addInviteButton);
    }

    static List<LobbyPayload.Member> members() {
        return members;
    }

    /** True while the lobby has the camera. */
    public static boolean filming() {
        return camera != null;
    }

    private static void tick() {
        InviteLink.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (members.isEmpty() || mc.level.dimension() != KcIds.LOBBY) {
            leave(mc);
            return;
        }
        if (camera == null || camera.level() != mc.level) camera = makeCamera(mc);
        // Arriving in a dimension hands the view back to the player.
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
        for (AbstractClientPlayer player : mc.level.players()) player.setYBodyRot(player.getYHeadRot());
        if (mc.screen == null) mc.setScreen(new LobbyScreen());
        if (InviteLink.canHost() && InviteLink.state() == InviteLink.State.CLOSED && !mc.getSingleplayerServer().isPublished()) InviteLink.open();
    }

    private static void leave(Minecraft mc) {
        if (camera == null) return;
        camera = null;
        mc.setCameraEntity(mc.player);
        if (mc.screen instanceof LobbyScreen) mc.setScreen(null);
    }

    private static Entity makeCamera(Minecraft mc) {
        Entity entity = new Marker(EntityType.MARKER, mc.level);
        entity.moveTo(LobbyStage.CAMERA.x, LobbyStage.CAMERA.y, LobbyStage.CAMERA.z, LobbyStage.CAMERA_YAW, LobbyStage.CAMERA_PITCH);
        return entity;
    }

    /** For a host who came in by Play and wants company after all: the pause menu's top right corner. */
    private static void addInviteButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof PauseScreen pause) || !pause.showsPauseMenu() || !InviteLink.canHost()
                || Playground.owns(Minecraft.getInstance().getSingleplayerServer())) return;
        boolean open = InviteLink.state() == InviteLink.State.OPEN;
        Button button = Button.builder(Component.translatable("killclaude.lobby.invite." + (open ? "copy" : "open")), pressed -> {
            if (InviteLink.state() == InviteLink.State.OPEN) {
                InviteLink.copyAddress();
                pressed.setMessage(Component.translatable("killclaude.lobby.invite.copied"));
            } else {
                InviteLink.open();
                // Back to the game, where e4mc's message shows up.
                Minecraft.getInstance().setScreen(null);
            }
        }).bounds(pause.width - 106, 6, 100, 20).build();
        event.addListener(button);
    }
}
