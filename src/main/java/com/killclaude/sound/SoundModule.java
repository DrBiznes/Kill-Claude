package com.killclaude.sound;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Wires the music and the jukebox. */
public final class SoundModule {
    private SoundModule() {}

    /** Wired by {@code client/SoundClient}. */
    public static volatile Consumer<MusicPayload> onMusic = payload -> {};

    /** Wired by {@code client/Ambience}, like what follows. */
    public static volatile Consumer<AirPayload> onAir = payload -> {};

    /** The water and the air around the player, and how much room they have, for the robots. */
    public static volatile Supplier<String> ambient = () -> "";

    /** Wired by {@code client/GameMusic}. */
    public static volatile Consumer<VictoryPayload> onVictory = payload -> {};

    /** What really sounds on this computer: a track's id, with +1, +2 for each round it has climbed, or empty. For the robots; assigned by {@code client/SoundClient}. */
    public static volatile Supplier<String> sounding = () -> "";
    /** Where a boss's film has the fight's song on this computer: NONE, PLACE or RISES (docs/SOUND.md §3c). For the robots. */
    public static volatile Supplier<String> entrance = () -> "NONE";

    public static void init(IEventBus modBus) {
        KcSounds.init(modBus);
        Jukebox.init(modBus);
        modBus.addListener(SoundModule::registerPayloads);
        Conductor.init(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> Jukebox.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Jukebox.stopped());
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(MusicPayload.TYPE, MusicPayload.CODEC, (payload, ctx) -> onMusic.accept(payload));
        registrar.playToClient(AirPayload.TYPE, AirPayload.CODEC, (payload, ctx) -> onAir.accept(payload));
        registrar.playToClient(VictoryPayload.TYPE, VictoryPayload.CODEC, (payload, ctx) -> onVictory.accept(payload));
        registrar.playToServer(JukeboxPayload.TYPE, JukeboxPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Jukebox.use(player, payload.at(), payload.track());
        });
    }
}
