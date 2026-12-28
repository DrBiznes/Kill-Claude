package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.lobby.Lobby;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.run.Says;
import com.killclaude.world.Home;
import com.killclaude.world.hub.Hub;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * How the inventory works, learned by doing it once (docs/STORY.md §2c): Claude gives a new player an item and something to eat, and
 * the inventory shows three short steps until each was done. Only in the hub, where nothing is lost; a run starts with
 * its own things. Nothing waits for it. Server thread only.
 */
public final class Lesson {
    private Lesson() {}

    /** What there is to do, in this order. */
    public enum Step { READ, DESTROY, DROP }

    public static final int ALL = (1 << Step.values().length) - 1;
    /** A Common that shows a number moving among the stats. */
    private static final Passive GIFT = Passive.LOW_LATENCY;
    private static final Item FOOD = Items.COOKIE;

    /** The steps a player has done, a bit for each; it never comes twice. */
    public static final ProfilePart<Integer> PART = new ProfilePart<>("pack_lesson", 1, Codec.intRange(0, ALL), 0);

    /** Who is learning now, and which steps they have done. */
    private static final Map<UUID, Integer> LEARNING = new HashMap<>();

    /** S2C: the steps done so far, or -1 when there is nothing to show. */
    public record State(int done) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(KcIds.id("lesson"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::done, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    /** C2S: this one is done. Only the player's own screen can know, and it matters to nobody else. */
    public record Did(int step) implements CustomPacketPayload {
        public static final Type<Did> TYPE = new Type<>(KcIds.id("lesson_did"));
        public static final StreamCodec<FriendlyByteBuf, Did> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Did::step, Did::new);

        @Override
        public Type<Did> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/LessonClient}. */
    public static volatile Consumer<State> onState = state -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(State.TYPE, State.CODEC, (payload, ctx) -> onState.accept(payload));
        registrar.playToServer(Did.TYPE, Did.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) did(player, payload.step());
        });
    }

    public static boolean learning(ServerPlayer player) {
        return LEARNING.containsKey(player.getUUID());
    }

    /** Claude's gift. Nothing happens for somebody who has had it. */
    static void begin(ServerPlayer player) {
        if (learning(player) || Profiles.get(player, PART) == ALL) return;
        int done = Profiles.get(player, PART);
        LEARNING.put(player.getUUID(), done);
        KcNetwork.sendToPlayer(player, new State(done));
        gift(player, done);
    }

    /** From the playground: all of it once more, wherever they are. */
    public static void show(ServerPlayer player) {
        LEARNING.remove(player.getUUID());
        Profiles.change(player, PART, done -> 0);
        begin(player);
        player.sendSystemMessage(Says.chat(line(), false));
    }

    static Component line() {
        return Component.translatable("killclaude.lesson.gift", Component.keybind("key.inventory"));
    }

    private static void gift(ServerPlayer player, int done) {
        if (!has(done, Step.DESTROY) && player.getInventory().countItem(ItemModule.item(GIFT)) == 0) player.getInventory().add(new ItemStack(ItemModule.item(GIFT)));
        if (!has(done, Step.DROP) && player.getInventory().countItem(FOOD) == 0) player.getInventory().add(new ItemStack(FOOD));
    }

    public static boolean has(int done, Step step) {
        return (done & 1 << step.ordinal()) != 0;
    }

    private static void did(ServerPlayer player, int step) {
        if (step < 0 || step >= Step.values().length || !learning(player)) return;
        int done = LEARNING.merge(player.getUUID(), 1 << step, (a, b) -> a | b);
        Profiles.change(player, PART, before -> before | done);
        KcNetwork.sendToPlayer(player, new State(done));
        if (done == ALL) LEARNING.remove(player.getUUID());
    }

    /** Whoever ran past him, or walked with him before there was a lesson, finds it in the hub all the same. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean hub = Hub.isHub(player.level()) && !Lobby.waiting(player) && !player.isSpectator();
            if (learning(player)) {
                // Another class at the teachers' empties the pack.
                if (hub) gift(player, LEARNING.get(player.getUUID()));
                else if (Home.isHome(server)) stop(player);
            } else if (hub && !Opening.OFF && Home.isHome(server) && Profiles.ready(player) && Profiles.get(player, PART) != ALL && Profiles.get(player, Seen.PART).walked()) {
                begin(player);
                player.sendSystemMessage(Says.chat(line(), false));
            }
        }
    }

    /** Into a run: there is nothing to practise on there. It goes on when they are back. */
    private static void stop(ServerPlayer player) {
        LEARNING.remove(player.getUUID());
        KcNetwork.sendToPlayer(player, new State(-1));
    }

    static void left(UUID player) {
        LEARNING.remove(player);
    }

    static void clear() {
        LEARNING.clear();
    }
}
