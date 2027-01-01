package com.killclaude.ranch.sewing;

import com.killclaude.KcIds;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

/**
 * What the server does in the sewing room (docs/RANCH.md §5): it sews and dyes, and takes what that costs. Putting something on and the three
 * paints are the rancher's book's ({@link com.killclaude.subagent.RanchBook}). None of it makes a Subagent any better at anything.
 */
public final class Sewing {
    private Sewing() {}

    public enum Action { SEW, DYE }

    /**
     * C2S: something done in the sewing room.
     *
     * @param key  {@link Herd.One#key} of the pet the screen shows, or empty; needed for a dye
     * @param what the piece's id, or for a dye the {@link Clothes.Slot}'s name
     * @param how  the {@link ClothesTier} it should have after, so that the same asked for twice is done once; or the dye, empty to wash
     * @param world whose cloth is used for a hat or scarf that belongs to no outfit, else empty
     */
    public record Do(Action action, String key, String what, String how, String world) implements CustomPacketPayload {
        private static final int MAX = 64;

        public static final Type<Do> TYPE = new Type<>(KcIds.id("ranch_sewing"));
        public static final StreamCodec<FriendlyByteBuf, Do> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeEnum(payload.action);
            for (String text : new String[] {payload.key, payload.what, payload.how, payload.world}) buf.writeUtf(text, MAX);
        }, buf -> new Do(buf.readEnum(Action.class), buf.readUtf(MAX), buf.readUtf(MAX), buf.readUtf(MAX), buf.readUtf(MAX)));

        public static Do sew(String pet, Clothes piece, ClothesTier to, @Nullable GearSet cloth) {
            return new Do(Action.SEW, pet, piece.id(), to.id(), cloth == null ? "" : cloth.world());
        }

        public static Do dye(String pet, Clothes.Slot slot, @Nullable DyeColor dye) {
            return new Do(Action.DYE, pet, slot.name().toLowerCase(Locale.ROOT), dye == null ? "" : dye.getName(), "");
        }

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    /** S2C: open the screen on this page. */
    public record Open(SewingSpot page) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("ranch_sewing_open"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeEnum(payload.page), buf -> new Open(buf.readEnum(SewingSpot.class)));

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /**
     * S2C, to all who are near: one of the four things in the room is being used.
     *
     * @param how    the animation
     * @param colour of the dye or the cloth, or 0 for the one there is
     */
    public record Used(SewingSpot spot, String how, int colour) implements CustomPacketPayload {
        public static final Type<Used> TYPE = new Type<>(KcIds.id("ranch_sewing_used"));
        public static final StreamCodec<FriendlyByteBuf, Used> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeEnum(payload.spot);
            buf.writeUtf(payload.how, 16);
            buf.writeInt(payload.colour);
        }, buf -> new Used(buf.readEnum(SewingSpot.class), buf.readUtf(16), buf.readInt()));

        @Override
        public Type<Used> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/SewingClient}. */
    public static volatile Consumer<Used> onUsed = used -> {};

    /** Wired by {@code client/SewingClient}. */
    public static volatile Consumer<SewingSpot> onOpen = page -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (payload, ctx) -> onOpen.accept(payload.page));
        registrar.playToClient(Used.TYPE, Used.CODEC, (payload, ctx) -> onUsed.accept(payload));
        registrar.playToServer(Do.TYPE, Do.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) did(player, payload);
        });
    }

    static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        SewingSpot spot = SewingSpot.of(event.getLevel(), event.getPos());
        if (spot == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) {
            open(player, spot);
            if (spot == SewingSpot.POT) used(player, spot, "stir", 0);
            if (spot == SewingSpot.MIRROR) used(player, spot, "tilt", 0);
        }
    }

    private static void used(ServerPlayer player, SewingSpot spot, String how, int colour) {
        Vec3 at = Vec3.atCenterOf(HubLayout.LAND.world(spot.at()));
        PacketDistributor.sendToPlayersNear(player.serverLevel(), null, at.x, at.y, at.z, 48, new Used(spot, how, colour));
    }

    public static void open(ServerPlayer player, SewingSpot page) {
        if (Profiles.ready(player)) KcNetwork.sendToPlayer(player, new Open(page));
    }

    /** How good this player's own sewing room is. What stands in the hub is the host's. */
    public static int level(ServerPlayer player) {
        return Profiles.get(player, Built.PART).level(Building.SEWING_ROOM);
    }

    /** What the screen sends, also for the robot. */
    public static void did(ServerPlayer player, Do payload) {
        if (!Ranch.at(player) || !player.isAlive() || !Profiles.ready(player)) return;
        switch (payload.action()) {
            case SEW -> {
                Clothes piece = Clothes.byId(payload.what());
                ClothesTier to = Stream.of(ClothesTier.values()).filter(tier -> tier.id().equals(payload.how())).findFirst().orElse(null);
                if (piece == null || to == null || !sew(player, piece, to, GearSet.of(payload.world()))) return;
                RanchBook.learned(player, RanchBook.Step.SEW);
                if (piece.set() == null) used(player, SewingSpot.LOOM, "weave", GearSet.of(payload.world()).colour().getTextureDiffuseColor());
                else used(player, SewingSpot.MACHINE, "sew", 0);
                boolean set = piece.set() != null && piece.set().pieces().stream().allMatch(other -> {
                    ClothesTier tier = Profiles.get(player, Gear.PART).tier(other);
                    return tier != null && tier.compareTo(to) >= 0;
                });
                sound(player, set ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.UI_LOOM_TAKE_RESULT, 1.1f);
                // On at once, if it isn't, on the one that is looked at.
                Herd.One one = pet(player, payload.key());
                if (one != null && one.outfit().piece(piece.slot()) != piece) Ranch.dress(player, one, piece);
                Ranch.redress(player);
                String way = to == ClothesTier.PLAIN ? "made" : "raised";
                tell(player, set ? Component.translatable("killclaude.sewing.whole." + to.id(), piece.set().title()) : Component.translatable("killclaude.sewing." + way, piece.title(), to.title()));
            }
            case DYE -> {
                Clothes.Slot slot = Stream.of(Clothes.Slot.values()).filter(one -> one.name().toLowerCase(Locale.ROOT).equals(payload.what())).findFirst().orElse(null);
                DyeColor dye = payload.how().isEmpty() ? null : DyeColor.byName(payload.how(), null);
                if (slot == null || dye == null && !payload.how().isEmpty() || !dye(player, payload.key(), slot, dye)) return;
                if (dye != null) RanchBook.learned(player, RanchBook.Step.DYE);
                used(player, SewingSpot.POT, "dip", dye == null ? 0 : dye.getTextureDiffuseColor());
                sound(player, dye == null ? SoundEvents.GENERIC_SPLASH : SoundEvents.DYE_USE, dye == null ? 1.3f : 1);
                Ranch.redress(player);
                tell(player, Component.translatable(dye == null ? "killclaude.sewing.washed" : "killclaude.sewing.dyed"));
            }
        }
    }

    /**
     * Makes or raises a piece and takes what it costs, wherever the player stands: for tests too.
     *
     * @return whether that was done. Not if their sewing room is too small, they can't pay, or it is that well sewn already
     */
    public static boolean sew(ServerPlayer player, Clothes piece, ClothesTier to, @Nullable GearSet cloth) {
        if (!Profiles.ready(player) || level(player) < GearSet.room(piece, to)) return false;
        Gear before = Profiles.get(player, Gear.PART);
        // One from the shop, from before pieces were sewn, is as good.
        if (piece.set() == null && Ranch.owns(Profiles.get(player, Herd.PART), before, piece)) return false;
        Profiles.change(player, Gear.PART, gear -> gear.sew(piece, to, cloth));
        return before.tier(piece) != to && Profiles.get(player, Gear.PART).tier(piece) == to;
    }

    /**
     * Dyes what a pet wears in one place, for one dye flower. Washing it out costs nothing, and the colour it has already is no dye.
     *
     * <p>The colour comes first and the flower after, both on this thread. So a second click finds the colour there and pays nothing, and each of
     * the two changes is made once however often a connection is lost ({@link Profiles}).
     */
    public static boolean dye(ServerPlayer player, String key, Clothes.Slot slot, @Nullable DyeColor dye) {
        Herd.One one = Profiles.ready(player) ? pet(player, key) : null;
        if (one == null || Profiles.get(player, Gear.PART).dye(key, slot) == dye) return false;
        // Nothing on there: a flower would be gone for nothing one can see.
        if (dye != null && (one.outfit().piece(slot) == null || Profiles.get(player, Pantry.PART).count(Ingredient.DYE_FLOWER) < 1)) return false;
        Profiles.change(player, Gear.PART, gear -> gear.dyed(key, slot, dye));
        if (Profiles.get(player, Gear.PART).dye(key, slot) != dye) return false;
        if (dye != null) Profiles.change(player, Pantry.PART, pantry -> pantry.plus(Ingredient.DYE_FLOWER, -1));
        return true;
    }

    /** One of theirs that is here and unpacked, or null. */
    private static Herd.@Nullable One pet(ServerPlayer player, String key) {
        Herd.One one = Profiles.get(player, Herd.PART).get(key);
        return one == null || one.isA() == null || one.wrapped() ? null : one;
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    private static void tell(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
