package com.killclaude.lobby.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.camera.client.EntranceFilm;
import com.killclaude.camera.client.GateFilm;
import com.killclaude.client.menu.Menus;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyPayload;
import com.killclaude.world.Home;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.gate.client.GateClient;
import com.killclaude.world.hub.opening.client.OpeningClient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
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
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;

/** The client's side of the lobby: the fixed camera, the screen over it, and the invite button elsewhere. */
public final class LobbyClient {
    private LobbyClient() {}

    private static List<LobbyPayload.Member> members = List.of();
    private static List<LobbyPayload.Person> everyone = List.of();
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
            everyone = payload.everyone();
            go = payload.go();
        };
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            members = List.of();
            everyone = List.of();
            camera = null;
            turned = 0;
            InviteLink.reset();
            LobbyScreen.pretend = null;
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
        // Whoever watches has no place in the row, and stays out of the picture.
        bus.addListener((RenderPlayerEvent.Pre event) -> {
            if (camera != null && members.stream().noneMatch(member -> member.id().equals(event.getEntity().getUUID()))) event.setCanceled(true);
        });
        bus.addListener((RenderGuiLayerEvent.Pre event) -> {
            // A run may take them straight out of here, and then its light closes over this too.
            if (camera != null && !event.getName().equals(com.killclaude.client.chat.KcChat.LAYER) && !event.getName().equals(GateClient.VEIL)) event.setCanceled(true);
        });
        // Above our buttons, or they hide its last line.
        bus.addListener((CustomizeGuiOverlayEvent.Chat event) -> {
            if (waiting() && camera != null) event.setPosY(event.getPosY() - LobbyScreen.chatLift());
        });
    }

    /** How far down the camera looks: it depends on how high the window is (LobbyStage.pitch). */
    static float pitch() {
        return LobbyStage.pitch(Minecraft.getInstance().getWindow().getGuiScaledHeight());
    }

    /** Where the first starting item is on the lobby's screen, in its own pixels, for a robot to point at; null without that screen. */
    public static int @Nullable [] firstItem() {
        return Minecraft.getInstance().screen instanceof LobbyScreen lobby ? new int[] {lobby.slotsX + 8, lobby.slotsY + 8} : null;
    }

    /**
     * For pictures (dev): a party and an invite that are made up. The server's next word about the row puts the real one back.
     *
     * @param watching names of those who watch
     * @param button what the big button does
     * @param invite how the invite plate looks, or null for how it is
     */
    public static void pretend(List<LobbyPayload.Member> party, List<String> watching, LobbyPayload.Go button, @Nullable InviteLink.State invite, boolean copied) {
        if (net.neoforged.fml.loading.FMLEnvironment.production) return;
        members = party;
        everyone = java.util.stream.Stream.concat(party.stream().map(m -> new LobbyPayload.Person(m.id(), m.name(), true, m.host())),
                watching.stream().map(name -> new LobbyPayload.Person(java.util.UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)), name, false, false))).toList();
        go = button;
        LobbyScreen.pretend = invite;
        LobbyScreen.pretendCopied = copied;
    }

    /** What the big button does. */
    public static LobbyPayload.Go go() {
        return go;
    }

    static List<LobbyPayload.Member> members() {
        return members;
    }

    static List<LobbyPayload.Person> everyone() {
        return everyone;
    }

    /** True while the lobby has the camera, the way in included. */
    public static boolean filming() {
        return camera != null || CameraClient.plays(EntranceFilm.class);
    }

    /** True while this player waits with their party. */
    public static boolean waiting() {
        return !everyone.isEmpty();
    }

    /** Whether the class screen is up, not a loading screen, and its big button does something. */
    public static boolean canGo() {
        return Minecraft.getInstance().screen instanceof LobbyScreen && go != LobbyPayload.Go.WAIT;
    }

    /** Is this a host who wants company? Singleplayer stays closed until they press Invite friends in the pause menu. */
    static boolean inviting() {
        return InviteLink.canHost() && (Home.door() != Home.Door.SOLO || InviteLink.state() != InviteLink.State.CLOSED);
    }

    private static void tick() {
        InviteLink.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (everyone.isEmpty() || !Hub.isHub(mc.level)) {
            boolean goesOn = everyone.isEmpty() && camera != null && camera.level() == mc.level;
            leave(mc);
            // The gate may have taken them straight from here.
            if (goesOn && !CameraClient.plays(GateFilm.class)) {
                turned = 1;
                CameraClient.play(new EntranceFilm(LobbyStage.CAMERA, pitch(), LobbyStage.CAMERA_YAW, (float) LobbyStage.CAMERA_FOV));
            }
            if (turned > 0) turnRound(mc);
            return;
        }
        turned = 0;
        if (camera == null || camera.level() != mc.level) camera = makeCamera(mc);
        // Arriving in a dimension hands the view back to the player.
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
        // The window may have changed its size.
        camera.setXRot(pitch());
        camera.xRotO = camera.getXRot();
        for (AbstractClientPlayer player : mc.level.players()) {
            if (members.stream().anyMatch(member -> member.id().equals(player.getUUID()))) player.setYBodyRot(player.getYHeadRot());
        }
        // Nothing moves a player who waits, also not the fall through a chunk that has not come yet: the game does not send where
        // its player is while it looks through another camera, so the server would never put them back.
        for (LobbyPayload.Member member : members) {
            if (!member.id().equals(mc.player.getUUID())) continue;
            Vec3 spot = LobbyStage.spot(member.place());
            mc.player.setPos(spot);
            // And nothing turns them: what the game was sent while it joined may come after the server lined them up.
            mc.player.setXRot(0);
            mc.player.setYRot(LobbyStage.WAIT_YAW);
            mc.player.setYHeadRot(LobbyStage.WAIT_YAW);
            mc.player.setYBodyRot(LobbyStage.WAIT_YAW);
            mc.player.setOldPosAndRot();
            mc.player.setDeltaMovement(Vec3.ZERO);
        }
        if (mc.screen == null) {
            // A new player reads what Claude wrote before anything else.
            Screen first = OpeningClient.before(Menus.saved());
            mc.setScreen(first != null ? first : new LobbyScreen());
        }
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
        entity.moveTo(LobbyStage.CAMERA.x, LobbyStage.CAMERA.y, LobbyStage.CAMERA.z, LobbyStage.CAMERA_YAW, pitch());
        return entity;
    }

    /** Whether the pause menu offers it: also to a host who came in by Singleplayer and wants company after all. */
    public static boolean canInvite() {
        return InviteLink.canHost();
    }

    /** What the button there does. */
    public static void invite(Button pressed) {
        if (InviteLink.state() == InviteLink.State.OPEN) {
            InviteLink.copyAddress();
            pressed.setMessage(Component.translatable("killclaude.lobby.invite.copied"));
        } else {
            InviteLink.open();
            // Back to the game, where the line about the code shows up.
            Minecraft.getInstance().setScreen(null);
        }
    }
}
