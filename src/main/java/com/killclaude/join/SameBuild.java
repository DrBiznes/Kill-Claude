package com.killclaude.join;

import com.killclaude.Build;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import io.netty.buffer.ByteBuf;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import net.minecraft.locale.Language;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.payload.ModdedNetworkQueryComponent;
import org.jetbrains.annotations.Nullable;

/**
 * Turns away whoever has another build of the mod than this server, or none. NeoForge would refuse most of them too, but with a
 * list of channels nobody can read, and it lets two builds of one version play together until something breaks.
 *
 * <p>Every client names its channels and their versions before anything else happens. One of ours carries no data: its version is
 * the {@link Build}. {@code mixin.SameBuildMixin} asks here when that list arrives.
 */
public final class SameBuild {
    private SameBuild() {}

    /** Never sent. */
    private record Named() implements CustomPacketPayload {
        static final Type<Named> TYPE = new Type<>(KcIds.id("build"));
        static final StreamCodec<ByteBuf, Named> CODEC = StreamCodec.unit(new Named());

        @Override
        public Type<Named> type() {
            return TYPE;
        }
    }

    public static final ResourceLocation CHANNEL = Named.TYPE.id();

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(Build.NAME).playToClient(Named.TYPE, Named.CODEC, (payload, ctx) -> {}));
    }

    /** @param channels what a NeoForge client says it has. @return why it can't come in, or null if it can */
    public static @Nullable Component refusal(Map<ConnectionProtocol, Set<ModdedNetworkQueryComponent>> channels) {
        boolean has = false;
        for (ModdedNetworkQueryComponent channel : channels.values().stream().flatMap(Collection::stream).toList()) {
            if (channel.id().equals(CHANNEL)) return channel.version().equals(Build.NAME) ? null : say("other", Build.NAME, channel.version());
            has |= channel.id().getNamespace().equals(KillClaude.MODID);
        }
        // From before builds were compared.
        return has ? say("older", Build.NAME) : missing();
    }

    /** For a client without NeoForge, or without the mod. */
    public static Component missing() {
        return say("missing", Build.NAME);
    }

    /** With the words along: a game without the mod has none of our texts. */
    private static MutableComponent say(String what, Object... args) {
        String key = "killclaude.join." + what;
        return Component.translatableWithFallback(key, Language.getInstance().getOrDefault(key), args);
    }
}
