package com.killclaude.net;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers every payload. Handlers are hooks that the owning module assigns during its init, so
 * this class never references module or client code. All handlers run on the main thread of
 * their side.
 *
 * Send with {@code PacketDistributor.sendToServer / sendToPlayer / sendToPlayersTrackingEntityAndSelf}.
 */
public final class KcNetwork {
    private KcNetwork() {}

    public static final String VERSION = "1";

    // Server-side hooks. OWNER: player-kit agent assigns both.
    public static volatile BiConsumer<ActionInputPayload, ServerPlayer> onActionInput = (payload, player) -> {};
    public static volatile BiConsumer<AirJumpPayload, ServerPlayer> onAirJump = (payload, player) -> {};

    // Client-side hooks. Assigned only from client entry code.
    /** OWNER: HUD agent (damage numbers, hit-stop). */
    public static volatile Consumer<HitFeedbackPayload> onHitFeedback = payload -> {};
    /** Wired by KillClaudeClient into ClientCombatState. */
    public static volatile Consumer<CooldownPayload> onCooldown = payload -> {};

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(ActionInputPayload.TYPE, ActionInputPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onActionInput.accept(payload, player);
        });
        registrar.playToServer(AirJumpPayload.TYPE, AirJumpPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) onAirJump.accept(payload, player);
        });
        registrar.playToClient(HitFeedbackPayload.TYPE, HitFeedbackPayload.CODEC, (payload, ctx) -> onHitFeedback.accept(payload));
        registrar.playToClient(CooldownPayload.TYPE, CooldownPayload.CODEC, (payload, ctx) -> onCooldown.accept(payload));
    }
}
