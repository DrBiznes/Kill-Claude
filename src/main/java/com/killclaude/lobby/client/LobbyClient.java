package com.killclaude.lobby.client;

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
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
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
    /** How long the camera takes from its place into the player's own eyes, and how long they take to turn round. */
    private static final int FLIGHT_TICKS = 36, TURN_TICKS = 16;
    /** Ticks since this player went on; 0 while they pick. */
    private static int flight;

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
            flight = 0;
            InviteLink.reset();
        });
        bus.addListener((ViewportEvent.ComputeFov event) -> {
            if (filming()) event.setFOV(Mth.lerp(ease((float) (flight + event.getPartialTick()) / FLIGHT_TICKS), LobbyStage.CAMERA_FOV, event.getFOV()));
        });
        bus.addListener((RenderHandEvent event) -> {
            if (filming()) event.setCanceled(true);
        });
        // Or the last thing on the way in is the inside of their own head.
        bus.addListener((RenderPlayerEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (flight > 0 && camera != null && event.getEntity() == mc.player && camera.position().distanceTo(mc.player.getEyePosition()) < 1.4) event.setCanceled(true);
        });
        // The screen writes the names.
        bus.addListener((RenderNameTagEvent event) -> {
            if (filming()) event.setCanRender(TriState.FALSE);
        });
        bus.addListener((RenderGuiLayerEvent.Pre event) -> {
            // A run may take them straight out of here, and then its light closes over this too.
            if (filming() && !event.getName().equals(VanillaGuiLayers.CHAT) && !event.getName().equals(GateClient.VEIL)) event.setCanceled(true);
        });
        // Above our buttons, or they hide its last line.
        bus.addListener((CustomizeGuiOverlayEvent.Chat event) -> {
            if (waiting() && filming()) event.setPosY(event.getPosY() - LobbyScreen.CHAT_LIFT);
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

    /** True while the lobby has the camera. */
    public static boolean filming() {
        return camera != null;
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
            if (members.isEmpty() && camera != null && camera.level() == mc.level && flight < FLIGHT_TICKS) fly(mc);
            else leave(mc);
            return;
        }
        flight = 0;
        if (camera == null || camera.level() != mc.level) camera = makeCamera(mc);
        // Arriving in a dimension hands the view back to the player.
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
        for (AbstractClientPlayer player : mc.level.players()) {
            if (members.stream().anyMatch(member -> member.id().equals(player.getUUID()))) player.setYBodyRot(player.getYHeadRot());
        }
        if (mc.screen == null) mc.setScreen(new LobbyScreen());
        if (inviting() && InviteLink.state() == InviteLink.State.CLOSED && !mc.getSingleplayerServer().isPublished()) InviteLink.open();
    }

    /** From the place where it filmed the party into the player's eyes, while they turn from it to the hub. */
    private static void fly(Minecraft mc) {
        if (mc.screen instanceof LobbyScreen) mc.setScreen(null);
        flight++;
        double way = ease((float) flight / FLIGHT_TICKS);
        Vec3 at = LobbyStage.CAMERA.lerp(mc.player.getEyePosition(), way);
        camera.setOldPosAndRot();
        camera.setPos(at);
        camera.setXRot((float) Mth.lerp(way, LobbyStage.CAMERA_PITCH, 0));
        float yaw = (float) Mth.lerp(ease((float) flight / TURN_TICKS), LobbyStage.WAIT_YAW, LobbyStage.GO_YAW);
        mc.player.setXRot(0);
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);
        mc.player.setYBodyRot(yaw);
    }

    private static double ease(float t) {
        return Mth.smoothstep(Mth.clamp(t, 0, 1));
    }

    private static void leave(Minecraft mc) {
        flight = 0;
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
