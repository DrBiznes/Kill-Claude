package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class FirstTimes {
    public enum Card { SHOP, OFFER, WOOL }
    private record Shown(Run run, Card card, int expires) {}
    private record Wool(Run run, String branch) {}

    private static final ProfilePart<Integer> SEEN = new ProfilePart<>("first_run_cards", 1, Codec.intRange(0, 7), 0);
    private static final Map<UUID, Shown> showing = new HashMap<>();
    private static final Map<UUID, Wool> wool = new HashMap<>();

    private FirstTimes() {}

    public record Hint(int card) implements CustomPacketPayload {
        public static final Type<Hint> TYPE = new Type<>(KcIds.id("first_run_card"));
        public static final StreamCodec<FriendlyByteBuf, Hint> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Hint::card, Hint::new);

        @Override public Type<Hint> type() {
            return TYPE;
        }
    }

    public static volatile Consumer<Hint> onHint = hint -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Hint.TYPE, Hint.CODEC, (payload, ctx) -> onHint.accept(payload));
    }

    static void init() {
        RunEvents.listen((run, event) -> {
            if (!run.counts()) return;
            if (event instanceof RunEvent.WoolTaken taken) wool.put(taken.player(), new Wool(run, taken.branch()));
            else if (event instanceof RunEvent.WoolPlaced placed) {
                for (ServerPlayer player : run.party()) {
                    Wool pending = wool.get(player.getUUID());
                    if (pending == null || pending.run() != run || !pending.branch().equals(placed.branch())) continue;
                    wool.remove(player.getUUID());
                    dismiss(player, Card.WOOL);
                }
            }
        });
    }

    public static void consider(ServerPlayer player, Card card) {
        if (Opening.OFF || !Profiles.ready(player)) return;
        Run run = RunManager.current();
        boolean eligible = run != null && run.counts() && run.has(player) && run.outcome() == null && player.isAlive() && !player.isSpectator();
        if (!eligible || !canShow(Profiles.get(player, SEEN), card, showing.containsKey(player.getUUID()), fighting(run, player))) return;
        Profiles.change(player, SEEN, bits -> bits | 1 << card.ordinal());
        showing.put(player.getUUID(), new Shown(run, card, player.server.getTickCount() + 200));
        preview(player, card);
    }

    static boolean canShow(int seen, Card card, boolean busy, boolean fighting) {
        return !busy && !fighting && (seen & 1 << card.ordinal()) == 0;
    }

    private static boolean fighting(Run run, ServerPlayer player) {
        var site = run.siteOf(player);
        return site == null || site.fighting() || run.sites().stream().anyMatch(s -> s.fightNear(player.position(), 16));
    }

    static void tick(MinecraftServer server) {
        Run run = RunManager.current();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            Shown shown = showing.get(id);
            if (shown != null && (shown.run() != run || !run.has(player) || !player.isAlive()
                    || player.isSpectator() || run.outcome() != null || server.getTickCount() >= shown.expires() || fighting(run, player))) dismiss(player, shown.card());
            Wool pending = wool.get(id);
            if (pending == null) continue;
            if (pending.run() != run || run.outcome() != null) wool.remove(id);
            else consider(player, Card.WOOL);
        }
    }

    public static void dismiss(ServerPlayer player, Card card) {
        Shown shown = showing.get(player.getUUID());
        if (shown == null || shown.card() != card) return;
        showing.remove(player.getUUID());
        KcNetwork.sendToPlayer(player, new Hint(-1));
    }

    static void left(UUID id) {
        showing.remove(id);
        wool.remove(id);
    }

    static void clear() {
        showing.clear();
        wool.clear();
    }

    public static void preview(ServerPlayer player, Card card) {
        KcNetwork.sendToPlayer(player, new Hint(card.ordinal()));
    }
}
