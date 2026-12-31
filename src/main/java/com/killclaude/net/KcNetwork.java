package com.killclaude.net;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers every payload. Handlers are hooks that the owning module assigns during its init, so
 * this class never references module or client code. All handlers run on the main thread of
 * their side.
 *
 * Send S2C with {@link #sendToPlayer}; C2S with {@code PacketDistributor.sendToServer}.
 */
public final class KcNetwork {
    private KcNetwork() {}

    public static final String VERSION = "1";

    // Server-side hooks. OWNER: player-kit agent assigns both.
    public static volatile BiConsumer<ActionInputPayload, ServerPlayer> onActionInput = (payload, player) -> {};
    public static volatile BiConsumer<AirJumpPayload, ServerPlayer> onAirJump = (payload, player) -> {};
    /** Client-side. OWNER: the player kit. */
    public static volatile Runnable onAirJumpRefill = () -> {};
    /** OWNER: player-kit agent (movement upgrades). */
    public static volatile BiConsumer<MovePayload, ServerPlayer> onMove = (payload, player) -> {};

    /** Wired by lobby.Lobby. */
    public static volatile BiConsumer<LobbyActionPayload, ServerPlayer> onLobbyAction = (payload, player) -> {};
    /** Wired by world.hub.gate.GateCall. */
    public static volatile BiConsumer<GateActionPayload, ServerPlayer> onGateAction = (payload, player) -> {};
    /** Wired by RunManager: a wool or a socket was clicked. */
    public static volatile BiConsumer<ClickPayload, ServerPlayer> onClick = (payload, player) -> {};
    /** Wired by ending.EndingModule: a mouse button of whoever drives a Guardian. */
    public static volatile BiConsumer<com.killclaude.ending.drive.DrivePayload, ServerPlayer> onDrive = (payload, player) -> {};
    /** Wired by world.hub.Hub. */
    public static volatile BiConsumer<TravelPayload, ServerPlayer> onTravel = (payload, player) -> {};
    /** Wired by subagent.Ranch, like the next. */
    public static volatile BiConsumer<NamePayload, ServerPlayer> onName = (payload, player) -> {};
    public static volatile BiConsumer<RanchPayload, ServerPlayer> onRanch = (payload, player) -> {};
    /** Wired by world.hub.study.Study. */
    public static volatile BiConsumer<StudyAnswerPayload, ServerPlayer> onStudyAnswer = (payload, player) -> {};

    /** Wired by ai.Directors: yes or no to what Claude offers. */
    public static volatile BiConsumer<OfferAnswerPayload, ServerPlayer> onOfferAnswer = (payload, player) -> {};

    // Client-side hooks. Assigned only from client entry code.
    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<OfferPayload> onOffer = payload -> {};
    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<RunScreenPayload> onRunScreen = payload -> {};
    /** Wired by world.hub.study.client.StudyClient. */
    public static volatile Consumer<StudyPayload> onStudy = payload -> {};
    /** Wired by world.hub.study.client.StudyClient. */
    public static volatile Consumer<StudyOfferPayload> onStudyOffer = payload -> {};
    /** OWNER: HUD agent (damage numbers, hit-stop). */
    public static volatile Consumer<HitFeedbackPayload> onHitFeedback = payload -> {};
    /** Wired by KillClaudeClient into ClientCombatState. */
    public static volatile Consumer<CooldownPayload> onCooldown = payload -> {};
    /** Wired by KillClaudeClient into ClientCombatState. */
    public static volatile Consumer<MovesPayload> onMoves = payload -> {};
    /** OWNER: HUD agent (locator bar). */
    public static volatile Consumer<LocatorPayload> onLocator = payload -> {};
    /** Wired by client.ClickClient. */
    public static volatile Consumer<ClickSpotsPayload> onClickSpots = payload -> {};
    /** Wired by client.map.Minimap. */
    public static volatile Consumer<MapViewPayload> onMapView = payload -> {};
    /** Wired by combat.spell.client.SpellFx. */
    public static volatile Consumer<SpellFxPayload> onSpellFx = payload -> {};
    /** Wired by combat.gun.own.client.OwnGunClients. */
    public static volatile Consumer<GunFxPayload> onGunFx = payload -> {};
    /** Wired by items.client.ItemsClient. */
    public static volatile Consumer<HookLoosePayload> onHookLoose = payload -> {};
    /** Wired by lobby.client.LobbyClient. */
    public static volatile Consumer<LobbyPayload> onLobby = payload -> {};

    /** Wired by world.hub.gate.client.GateClient. */
    public static volatile Consumer<GatePayload> onGate = payload -> {};

    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<HudPayload> onHud = payload -> {};
    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<ToolGripPayload> onToolGrip = payload -> {};
    /** Wired by physics/client/ToolUseClient. */
    public static volatile Consumer<ToolHoldPayload> onToolHold = payload -> {};
    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<RunStatusPayload> onRunStatus = payload -> {};
    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<BuildsPayload> onBuilds = payload -> {};
    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<ProcPayload> onProc = payload -> {};

    /** Wired by client.hud.HudClient. */
    public static volatile Consumer<SayPayload> onSay = payload -> {};

    /** Wired by camera.client.CameraClient. */
    public static volatile Consumer<FilmPayload> onFilm = payload -> {};
    /** Wired by camera.Films. */
    public static volatile BiConsumer<FilmSeenPayload, ServerPlayer> onFilmSeen = (payload, player) -> {};
    public static volatile Consumer<SideViewPayload> onSideView = payload -> {};
    public static volatile Consumer<MotionPayload> onMotion = payload -> {};
    public static volatile Consumer<PushingPayload> onPushing = payload -> {};

    /** Wired by client.sky.Skies. */
    public static volatile Consumer<WeatherPayload> onWeather = payload -> {};
    public static volatile Consumer<StormHoldPayload> onStormHold = payload -> {};

    /** Wired by ClickClient. */
    public static volatile Consumer<FireworkPayload> onFirework = payload -> {};

    /**
     * Sends a payload to one player, skipping connections that never negotiated our channels
     * (fake players, game-test players). All server code sends through this.
     */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        com.killclaude.playground.menu.PlaygroundMenu.payloads(registrar);
        registrar.playToServer(ActionInputPayload.TYPE, ActionInputPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onActionInput.accept(payload, player);
        });
        registrar.playToServer(AirJumpPayload.TYPE, AirJumpPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onAirJump.accept(payload, player);
        });
        registrar.playToClient(AirJumpRefillPayload.TYPE, AirJumpRefillPayload.CODEC, (payload, ctx) -> onAirJumpRefill.run());
        registrar.playToServer(MovePayload.TYPE, MovePayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onMove.accept(payload, player);
        });
        registrar.playToServer(LobbyActionPayload.TYPE, LobbyActionPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onLobbyAction.accept(payload, player);
        });
        registrar.playToServer(StudyAnswerPayload.TYPE, StudyAnswerPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onStudyAnswer.accept(payload, player);
        });
        registrar.playToClient(StudyPayload.TYPE, StudyPayload.CODEC, (payload, ctx) -> onStudy.accept(payload));
        registrar.playToClient(StudyOfferPayload.TYPE, StudyOfferPayload.CODEC, (payload, ctx) -> onStudyOffer.accept(payload));
        registrar.playToServer(GateActionPayload.TYPE, GateActionPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onGateAction.accept(payload, player);
        });
        registrar.playToClient(GatePayload.TYPE, GatePayload.CODEC, (payload, ctx) -> onGate.accept(payload));
        registrar.playToClient(LobbyPayload.TYPE, LobbyPayload.CODEC, (payload, ctx) -> onLobby.accept(payload));
        registrar.playToServer(ClickPayload.TYPE, ClickPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onClick.accept(payload, player);
        });
        registrar.playToServer(com.killclaude.ending.drive.DrivePayload.TYPE, com.killclaude.ending.drive.DrivePayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onDrive.accept(payload, player);
        });
        registrar.playToServer(TravelPayload.TYPE, TravelPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onTravel.accept(payload, player);
        });
        registrar.playToServer(NamePayload.TYPE, NamePayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onName.accept(payload, player);
        });
        registrar.playToServer(RanchPayload.TYPE, RanchPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onRanch.accept(payload, player);
        });
        registrar.playToClient(MotionPayload.TYPE, MotionPayload.CODEC, (payload, ctx) -> onMotion.accept(payload));
        registrar.playToClient(PushingPayload.TYPE, PushingPayload.CODEC, (payload, ctx) -> onPushing.accept(payload));
        registrar.playToClient(FilmPayload.TYPE, FilmPayload.CODEC, (payload, ctx) -> onFilm.accept(payload));
        registrar.playToServer(FilmSeenPayload.TYPE, FilmSeenPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onFilmSeen.accept(payload, player);
        });
        registrar.playToClient(SideViewPayload.TYPE, SideViewPayload.CODEC, (payload, ctx) -> onSideView.accept(payload));
        registrar.playToClient(FireworkPayload.TYPE, FireworkPayload.CODEC, (payload, ctx) -> onFirework.accept(payload));
        registrar.playToClient(WeatherPayload.TYPE, WeatherPayload.CODEC, (payload, ctx) -> onWeather.accept(payload));
        registrar.playToClient(StormHoldPayload.TYPE, StormHoldPayload.CODEC, (payload, ctx) -> onStormHold.accept(payload));
        registrar.playToClient(MovesPayload.TYPE, MovesPayload.CODEC, (payload, ctx) -> onMoves.accept(payload));
        registrar.playToClient(HookLoosePayload.TYPE, HookLoosePayload.CODEC, (payload, ctx) -> onHookLoose.accept(payload));
        registrar.playToClient(LocatorPayload.TYPE, LocatorPayload.CODEC, (payload, ctx) -> onLocator.accept(payload));
        registrar.playToClient(ClickSpotsPayload.TYPE, ClickSpotsPayload.CODEC, (payload, ctx) -> onClickSpots.accept(payload));
        registrar.playToClient(MapViewPayload.TYPE, MapViewPayload.CODEC, (payload, ctx) -> onMapView.accept(payload));
        registrar.playToClient(ToolGripPayload.TYPE, ToolGripPayload.CODEC, (payload, ctx) -> onToolGrip.accept(payload));
        registrar.playToClient(ToolHoldPayload.TYPE, ToolHoldPayload.CODEC, (payload, ctx) -> onToolHold.accept(payload));
        registrar.playToClient(HudPayload.TYPE, HudPayload.CODEC, (payload, ctx) -> onHud.accept(payload));
        registrar.playToClient(RunStatusPayload.TYPE, RunStatusPayload.CODEC, (payload, ctx) -> onRunStatus.accept(payload));
        registrar.playToClient(BuildsPayload.TYPE, BuildsPayload.CODEC, (payload, ctx) -> onBuilds.accept(payload));
        registrar.playToClient(SayPayload.TYPE, SayPayload.CODEC, (payload, ctx) -> onSay.accept(payload));
        registrar.playToClient(OfferPayload.TYPE, OfferPayload.CODEC, (payload, ctx) -> onOffer.accept(payload));
        registrar.playToServer(OfferAnswerPayload.TYPE, OfferAnswerPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onOfferAnswer.accept(payload, player);
        });
        registrar.playToClient(RunScreenPayload.TYPE, RunScreenPayload.CODEC, (payload, ctx) -> onRunScreen.accept(payload));
        registrar.playToClient(ProcPayload.TYPE, ProcPayload.CODEC, (payload, ctx) -> onProc.accept(payload));
        registrar.playToClient(HitFeedbackPayload.TYPE, HitFeedbackPayload.CODEC, (payload, ctx) -> onHitFeedback.accept(payload));
        registrar.playToClient(SpellFxPayload.TYPE, SpellFxPayload.CODEC, (payload, ctx) -> onSpellFx.accept(payload));
        registrar.playToClient(GunFxPayload.TYPE, GunFxPayload.CODEC, (payload, ctx) -> onGunFx.accept(payload));
        registrar.playToClient(CooldownPayload.TYPE, CooldownPayload.CODEC, (payload, ctx) -> onCooldown.accept(payload));
    }
}
