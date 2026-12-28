package com.killclaude.lobby.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.camera.client.EntranceFilm;
import com.killclaude.camera.client.GateFilm;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyPayload;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.gate.client.GateClient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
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
    private static LobbyPayload.Go go = LobbyPayload.Go.WAIT;
    /** Client-only entity the game looks through. While it is the camera, vanilla ignores movement keys. */
    private static @Nullable Entity camera;
    /** How long the player takes to turn round once they go on, while {@link EntranceFilm} brings the camera to them. */
    private static final int TURN_TICKS = 16;
    /** Ticks since this player went on; 0 while they pick. */
    private static int turned;

    public static void init() {
        KcNetwork.onLobby = payload -> {
            members = payload.members();
            go = payload.go();
        };
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            members = List.of();
            camera = null;
            turned = 0;
            InviteLink.reset();
        });
        bus.addListener((ViewportEvent.ComputeFov event) -> {
            if (camera != null) event.setFOV(LobbyStage.CAMERA_FOV);
        });
        bus.addListener((RenderHandEvent event) -> {
            if (camera != null) event.setCanceled(true);
        });
        // The screen writes the names.
        bus.addListener((RenderNameTagEvent event) -> {
            if (camera != null) event.setCanRender(TriState.FALSE);
        });
        bus.addListener((RenderGuiLayerEvent.Pre event) -> {
            // A run may take them straight out of here, and then its light closes over this too.
            if (camera != null && !event.getName().equals(VanillaGuiLayers.CHAT) && !event.getName().equals(GateClient.VEIL)) event.setCanceled(true);
        });
        // Above our buttons, or they hide its last line.
        bus.addListener((CustomizeGuiOverlayEvent.Chat event) -> {
            if (waiting() && camera != null) event.setPosY(event.getPosY() - LobbyScreen.CHAT_LIFT);
        });
        bus.addListener(LobbyClient::addInviteButton);
    }

    /** What the big button does. */
    public static LobbyPayload.Go go() {
        return go;
    }

    static List<LobbyPayload.Member> members() {
        return members;
    }

    /** True while the lobby has the camera, the way in included. */
    public static boolean filming() {
        return camera != null || CameraClient.plays(EntranceFilm.class);
    }

    /** True while this player waits with their party. */
    public static boolean waiting() {
        return !members.isEmpty();
    }

    /** Is this a host who wants company? Singleplayer stays closed until they press Invite friends in the pause menu. */
    static boolean inviting() {
        return InviteLink.canHost() && (Home.door() != Home.Door.SOLO || InviteLink.state() != InviteLink.State.CLOSED);
    }

    private static void tick() {
        InviteLink.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (members.isEmpty() || !Hub.isHub(mc.level)) {
            boolean goesOn = members.isEmpty() && camera != null && camera.level() == mc.level;
            leave(mc);
            // The gate may have taken them straight from here.
            if (goesOn && !CameraClient.plays(GateFilm.class)) {
                turned = 1;
                CameraClient.play(new EntranceFilm(LobbyStage.CAMERA, LobbyStage.CAMERA_PITCH, LobbyStage.CAMERA_YAW, (float) LobbyStage.CAMERA_FOV));
            }
            if (turned > 0) turnRound(mc);
            return;
        }
        turned = 0;
        if (camera == null || camera.level() != mc.level) camera = makeCamera(mc);
        // Arriving in a dimension hands the view back to the player.
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
        for (AbstractClientPlayer player : mc.level.players()) {
            if (members.stream().anyMatch(member -> member.id().equals(player.getUUID()))) player.setYBodyRot(player.getYHeadRot());
        }
        if (mc.screen == null) mc.setScreen(new LobbyScreen());
        if (inviting() && InviteLink.state() == InviteLink.State.CLOSED && !mc.getSingleplayerServer().isPublished()) InviteLink.open();
    }

    /** From the camera to the hub. */
    private static void turnRound(Minecraft mc) {
        float yaw = (float) Mth.lerp(ease((float) turned / TURN_TICKS), LobbyStage.WAIT_YAW, LobbyStage.GO_YAW);
        mc.player.setXRot(0);
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);
        mc.player.setYBodyRot(yaw);
        turned = turned < TURN_TICKS ? turned + 1 : 0;
    }

    private static double ease(float t) {
        return Mth.smoothstep(Mth.clamp(t, 0, 1));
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

    /** For a host who came in by Singleplayer and wants company after all: the pause menu's top right corner. */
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
