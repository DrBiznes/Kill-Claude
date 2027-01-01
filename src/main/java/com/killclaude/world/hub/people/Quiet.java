package com.killclaude.world.hub.people;

import com.killclaude.KcIds;
import com.killclaude.world.hub.TalkingClaude;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * How little the hub's people say when nobody asked (ROOM_KIT §4c, HUB_PEOPLE §3): one of them at a time within earshot,
 * nothing to somebody who has a screen open, and to each player one line in {@link #BETWEEN} at most. A click is an
 * answer, so none of this holds it back. Server thread only.
 */
public final class Quiet {
    private Quiet() {}

    /** How far a bubble is read from, a little under where it stops being drawn. */
    public static final double EARSHOT = 16;
    /** From one line that a player didn't ask for to the next, whoever says it, in ticks. */
    public static final int BETWEEN = 20 * 20;

    /** Whoever comes back to somebody sooner than this is not greeted again: once a stay in the hub, more or less. */
    public static final int AWAY = 20 * 60 * 10;

    /** When each player was last with each of them, by "player/who". They are not saved and come and go with their chunk, so it is kept here. */
    private static final Map<String, Integer> SEEN = new HashMap<>();
    /** Who has a screen open, as their own game tells it. */
    private static final Set<UUID> READING = new HashSet<>();
    /** When each player was last told something unasked, in the server's ticks. */
    private static final Map<UUID, Integer> TOLD = new HashMap<>();

    /** C2S: this player opened a screen, or shut the last one. */
    public record Reading(boolean open) implements CustomPacketPayload {
        public static final Type<Reading> TYPE = new Type<>(KcIds.id("hub_reading"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reading> CODEC = ByteBufCodecs.BOOL.map(Reading::new, Reading::open).cast();

        @Override
        public Type<Reading> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Reading.TYPE, Reading.CODEC, (payload, ctx) -> reading(ctx.player(), payload.open()));
    }

    public static void reading(Player player, boolean open) {
        if (open) READING.add(player.getUUID());
        else READING.remove(player.getUUID());
    }

    public static boolean reading(Player player) {
        return READING.contains(player.getUUID());
    }

    /** Whether somebody may walk up to this player with a line now. An introduction doesn't wait for {@link #BETWEEN}: it comes once in a life. */
    public static boolean mayTell(TalkingClaude speaker, ServerPlayer player, boolean introduction) {
        if (reading(player) || com.killclaude.world.hub.opening.Opening.atQuay(player) || speaker.talking() || somebodyTalks(speaker)) return false;
        return introduction || player.server.getTickCount() - TOLD.getOrDefault(player.getUUID(), -BETWEEN) >= BETWEEN;
    }

    /** Whether this player has been away from them long enough to be greeted again. */
    public static boolean back(ServerPlayer player, String who) {
        return player.server.getTickCount() - SEEN.getOrDefault(player.getUUID() + "/" + who, -AWAY) >= AWAY;
    }

    /** They were together just now. */
    public static void left(ServerPlayer player, String who) {
        SEEN.put(player.getUUID() + "/" + who, player.server.getTickCount());
    }

    public static void told(ServerPlayer player) {
        TOLD.put(player.getUUID(), player.server.getTickCount());
    }

    /** Anybody with a bubble up within earshot: Claude himself and the pets count too. */
    public static boolean somebodyTalks(TalkingClaude but) {
        return !but.level().getEntitiesOfClass(TalkingClaude.class, but.getBoundingBox().inflate(EARSHOT), r -> r != but && r.isAlive() && r.talking()).isEmpty();
    }

    /** Somebody was asked and answers: the other people within earshot stop. Claude and the pets finish what they say. */
    static void hushRound(ResidentEntity asked) {
        for (ResidentEntity r : asked.level().getEntitiesOfClass(ResidentEntity.class, asked.getBoundingBox().inflate(EARSHOT), r -> r != asked && r.talking())) r.hush();
    }

    public static void left(Player player) {
        READING.remove(player.getUUID());
        TOLD.remove(player.getUUID());
        SEEN.keySet().removeIf(k -> k.startsWith(player.getUUID() + "/"));
    }

    static void forget() {
        READING.clear();
        TOLD.clear();
        SEEN.clear();
    }
}
