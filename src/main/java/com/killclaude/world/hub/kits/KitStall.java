package com.killclaude.world.hub.kits;

import com.killclaude.KcIds;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubKits;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.TalkingClaude;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The kit pavilion's screen (docs/HUB.md §2b): click any of the three teachers, and one screen has the three starting kits side by
 * side with a button to take one. The teacher of the kit you take says their line. The screen is {@code client/KitScreen}. Server
 * thread only.
 */
public final class KitStall {
    private KitStall() {}

    /** The screen shuts when you are further from the stalls than this. */
    private static final double REACH = 10;
    private static final int MAX = 32;

    /**
     * S2C: the screen, or what it shows now that something was taken.
     *
     * @param mine    the kit they start runs with
     * @param teacher whose face is on it: the one they clicked
     */
    public record Open(String mine, String teacher) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("kit_stall_open"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeUtf(payload.mine, MAX);
            buf.writeUtf(payload.teacher, MAX);
        }, buf -> new Open(buf.readUtf(MAX), buf.readUtf(MAX)));

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** C2S: take this kit. */
    public record Take(String set) implements CustomPacketPayload {
        public static final Type<Take> TYPE = new Type<>(KcIds.id("kit_stall_take"));
        public static final StreamCodec<FriendlyByteBuf, Take> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeUtf(payload.set, MAX), buf -> new Take(buf.readUtf(MAX)));

        @Override
        public Type<Take> type() {
            return TYPE;
        }
    }

    /** Wired by {@code world/hub/client/HubClient}: the kit that is theirs, and the teacher. */
    public static volatile BiConsumer<String, String> onOpen = (mine, teacher) -> {};

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(KcNetwork.VERSION)
                .playToClient(Open.TYPE, Open.CODEC, (payload, ctx) -> onOpen.accept(payload.mine(), payload.teacher()))
                .playToServer(Take.TYPE, Take.CODEC, (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer player) take(player, StartingSet.byId(payload.set()));
                }));
    }

    /** A click on a teacher. */
    public static void open(ServerPlayer player, StartingSet teacher) {
        KcNetwork.sendToPlayer(player, new Open(Loadouts.hasChosen(player) ? Loadouts.get(player).id() : "", teacher.id()));
    }

    /** Whether they are still at the stalls. The same on both sides. */
    public static boolean at(Player player) {
        return HubLayout.of(player.level()) == HubLayout.LAND && player.position().distanceToSqr(HubLayout.LAND.world(HubKits.MIDDLE)) < REACH * REACH;
    }

    /** What the screen's button does, also for the robot: they carry that kit at once, and start runs with it from now on. */
    public static void take(ServerPlayer player, StartingSet set) {
        if (set == null || !at(player) || !player.isAlive()) return;
        boolean same = Loadouts.hasChosen(player) && Loadouts.get(player) == set;
        Loadouts.choose(player, set);
        Component line = Component.translatable("killclaude.hub.teach." + set.id() + (same ? ".again" : ""));
        for (ClaudeEntity teacher : player.serverLevel().getEntitiesOfClass(ClaudeEntity.class, player.getBoundingBox().inflate(2 * REACH), c -> c.role().equals(set.id()))) {
            teacher.getLookControl().setLookAt(player);
            teacher.swing(InteractionHand.MAIN_HAND, true);
            player.sendSystemMessage(Component.translatable("killclaude.hub.says", teacher.getDisplayName(), line));
            if (teacher instanceof TalkingClaude talking) talking.speak(line);
        }
        player.sendSystemMessage(Component.translatable("killclaude.hub.class", set.displayName()).withStyle(ChatFormatting.GRAY));
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 12, 0.4, 0.6, 0.4, 0);
        KcNetwork.sendToPlayer(player, new Open(set.id(), set.id()));
    }
}
