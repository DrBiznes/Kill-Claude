package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.ResidentEntity;
import com.mojang.serialization.Codec;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

/**
 * The rancher's book (docs/SUBAGENTS.md §6a): click him, and one screen has all of yours, the ranch itself, the wanted list
 * and the album. He also says once what the ranch is for, and a few steps stay on the screen until each was done. The screen is {@code client/RanchBookScreen}.
 * Server thread only.
 */
public final class RanchBook {
    private RanchBook() {}

    /** Who answers a click with the book. */
    public static final String RANCHER = "rancher";
    /** He speaks up when somebody new is this near. A bubble can be read from 20. */
    private static final double HEARD = 16;

    /** What the book can do to one of yours. */
    public enum Action { TAKE, HOME, WEAR, PAINT, NAME, PET, CRAFT, WANT }

    /** Its pages, for {@link Open}. The tailor's is no tab: only the bench opens it, until the sewing room is there. */
    public static final String PETS = "pets", RANCH = "ranch", TAILOR = "tailor";

    /**
     * What a player has had of the ranch's lesson. The first two are his, the others the player's, in the order they are shown. A step that
     * belongs to something that isn't built yet is only shown once its module calls {@link #teach}. Its text is
     * {@code killclaude.ranch.lesson.<step>}.
     */
    public enum Step {
        // 4 and 5 were a name tag and the dummy until 0.2.4, and are still set in profiles.
        WELCOMED(0), FIRST(1), BOOK(2), TAKE(3), HARVEST(6), COOK(7), BUILD(8);

        /** Its place in the profile, which never changes and is never given to another. */
        private final int bit;

        Step(int bit) {
            this.bit = bit;
        }
    }

    private static final Set<Step> TAUGHT = EnumSet.of(Step.BOOK, Step.TAKE);

    /** For a feature's {@code init}, on both sides: from now on this step is part of the first visit, also for whoever was through it. */
    public static void teach(Step step) {
        TAUGHT.add(step);
    }

    /** The steps that stay on the screen until they are done, in their order. */
    public static List<Step> shown() {
        return List.copyOf(TAUGHT);
    }

    /** A bit for each {@link Step}; none comes twice. Bits this build doesn't know stay. */
    public static final ProfilePart<Integer> LESSON = new ProfilePart<>("ranch_lesson", 1, Codec.INT, 0);

    /**
     * C2S: something done in the book.
     *
     * @param key  {@link Herd.One#key} of the one it is done to; empty for {@link Action#WANT}
     * @param what the piece of clothing, the paint, the name or the wanted kind's id; putting on what it has on takes it off
     */
    public record Do(Action action, String key, String what) implements CustomPacketPayload {
        private static final int MAX = 64;

        public static final Type<Do> TYPE = new Type<>(KcIds.id("ranch_book"));
        public static final StreamCodec<FriendlyByteBuf, Do> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeEnum(payload.action);
            buf.writeUtf(payload.key, MAX);
            buf.writeUtf(payload.what, MAX);
        }, buf -> new Do(buf.readEnum(Action.class), buf.readUtf(MAX), buf.readUtf(MAX)));

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    /**
     * S2C: he opens it for you.
     *
     * @param page {@link #PETS} or another of the pages
     */
    public record Open(String page) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("ranch_book_open"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeUtf(payload.page, 32), buf -> new Open(buf.readUtf(32)));

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/SubagentClient}. */
    public static volatile Consumer<String> onOpen = page -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (payload, ctx) -> onOpen.accept(payload.page));
        registrar.playToServer(Do.TYPE, Do.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) did(player, payload);
        });
    }

    static void init() {
        People.DESKS.put(RANCHER, RanchBook::open);
    }

    public static boolean has(int done, Step step) {
        return (done & 1 << step.bit) != 0;
    }

    /** They have done that now. */
    public static void learned(ServerPlayer player, Step... steps) {
        int bits = 0;
        for (Step step : steps) bits |= 1 << step.bit;
        int more = bits;
        if (Profiles.ready(player) && (Profiles.get(player, LESSON) & more) != more) Profiles.change(player, LESSON, done -> done | more);
    }

    /** For the playground: all of it once more. */
    static void again(ServerPlayer player) {
        Profiles.change(player, LESSON, done -> 0);
    }

    /** A click on the rancher. @return false if they have to talk instead */
    public static boolean open(ServerPlayer player) {
        return open(player, PETS);
    }

    public static boolean open(ServerPlayer player, String page) {
        if (!Profiles.ready(player)) return false;
        learned(player, Step.WELCOMED, Step.BOOK);
        KcNetwork.sendToPlayer(player, new Open(page));
        return true;
    }

    /** What the screen sends, also for the robot. */
    public static void did(ServerPlayer player, Do payload) {
        if (!Ranch.at(player) || !player.isAlive() || !Profiles.ready(player)) return;
        if (payload.action() == Action.HOME) {
            Ranch.home(player);
            return;
        }
        if (payload.action() == Action.WANT) {
            want(player, payload.what());
            return;
        }
        Herd herd = Profiles.get(player, Herd.PART);
        Herd.One one = herd.get(payload.key());
        if (payload.action() == Action.CRAFT) {
            Clothes piece = Clothes.byId(payload.what());
            if (piece != null && piece.set() != null) Ranch.craft(player, one == null || one.isA() == null || one.wrapped() ? null : one, piece);
            return;
        }
        // A new one opens its bundle on the meadow, where everybody sees it.
        if (one == null || one.isA() == null || one.wrapped()) return;
        switch (payload.action()) {
            case TAKE -> Ranch.take(player, one, null);
            case WEAR -> {
                Clothes piece = Clothes.byId(payload.what());
                if (piece != null) Ranch.dress(player, one, piece);
            }
            case PAINT -> {
                SubagentSkin paint = SubagentSkin.byId(payload.what());
                if (paint != null && paint.earned()) Ranch.paint(player, one, paint);
            }
            case NAME -> Ranch.name(player, one, payload.what());
            case PET -> {
                // Those at home are petted in their owner's game alone. The one that is along is real, so everybody sees it.
                SubagentEntity body = Subagents.body(player);
                if (body == null || !one.key().equals(herd.with()) || !Ranch.at(body)) return;
                body.petted(one.trick());
            }
            case HOME, CRAFT, WANT -> {}
        }
    }

    /** The wanted board: the kind this player is after (docs/SUBAGENTS.md §4). The same again is nothing again. Also for tests. */
    public static void want(ServerPlayer player, String kind) {
        SubagentKind wanted = SubagentKind.byId(kind);
        // Everybody starts with a Fork.
        if (wanted == null || wanted == SubagentKind.FORK || !Profiles.ready(player)) return;
        Profiles.change(player, Wanted.PART, old -> old.kind().equals(wanted.id()) ? Wanted.NONE : new Wanted(wanted.id()));
    }

    // ---- What he says to somebody new ------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive() || !Profiles.ready(player) || !Ranch.at(player)) continue;
            int done = Profiles.get(player, LESSON);
            boolean any = !Profiles.get(player, Herd.PART).all().isEmpty();
            if (has(done, Step.WELCOMED) && (!any || has(done, Step.FIRST))) continue;
            ResidentEntity rancher = rancher(player.serverLevel());
            if (rancher == null || rancher.distanceTo(player) > HEARD) continue;
            rancher.face(player.getEyePosition(), 100);
            rancher.speak(Component.translatable("killclaude.ranch.welcome." + (!any ? "none" : has(done, Step.WELCOMED) ? "first" : "some")));
            if (any) learned(player, Step.WELCOMED, Step.FIRST);
            else learned(player, Step.WELCOMED);
        }
    }

    public static @Nullable ResidentEntity rancher(ServerLevel level) {
        for (ResidentEntity one : level.getEntities(People.RESIDENT.get(), r -> r.isAlive() && r.role().equals(RANCHER))) return one;
        return null;
    }
}
