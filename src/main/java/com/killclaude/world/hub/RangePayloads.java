package com.killclaude.world.hub;

import com.killclaude.KcIds;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What goes between the practice range's Claude and his screen ({@code client/RangeScreen}). */
public final class RangePayloads {
    private RangePayloads() {}

    /** What the screen can ask for. */
    public enum Action { WEAPON, MORE, LESS, KIT, DUMMIES, HIT_BACK, CLEAR }

    /**
     * C2S: something clicked on the screen.
     *
     * @param what the id of the weapon, passive, kit or group of dummies
     */
    public record Do(Action action, String what) implements CustomPacketPayload {
        private static final int MAX = 64;

        public static final Type<Do> TYPE = new Type<>(KcIds.id("range_do"));
        public static final StreamCodec<FriendlyByteBuf, Do> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeEnum(payload.action);
            buf.writeUtf(payload.what, MAX);
        }, buf -> new Do(buf.readEnum(Action.class), buf.readUtf(MAX)));

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    /**
     * S2C: how the range is set, for everybody there.
     *
     * @param open       he opens his screen for you
     * @param everything whether he hands out all there is, as in the playground, and not only what you have unlocked
     * @param groups     a bit for each {@code HubRange.Group} of dummies that stands
     */
    public record State(boolean open, boolean everything, int groups, boolean hitBack) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(KcIds.id("range_state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeBoolean(payload.open);
            buf.writeBoolean(payload.everything);
            buf.writeVarInt(payload.groups);
            buf.writeBoolean(payload.hitBack);
        }, buf -> new State(buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean()));

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    /** S2C: your last count at the dummies, and the best a second anybody had since the game started. */
    public record Score(int hits, int damage, int aSecond, int best) implements CustomPacketPayload {
        public static final Type<Score> TYPE = new Type<>(KcIds.id("range_score"));
        public static final StreamCodec<FriendlyByteBuf, Score> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeVarInt(payload.hits);
            buf.writeVarInt(payload.damage);
            buf.writeVarInt(payload.aSecond);
            buf.writeVarInt(payload.best);
        }, buf -> new Score(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Score> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/HubClient}. */
    public static volatile Consumer<State> onState = state -> {};
    public static volatile Consumer<Score> onScore = score -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(State.TYPE, State.CODEC, (payload, ctx) -> onState.accept(payload));
        registrar.playToClient(Score.TYPE, Score.CODEC, (payload, ctx) -> onScore.accept(payload));
        registrar.playToServer(Do.TYPE, Do.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) TrainingGround.did(player, payload);
        });
    }
}
