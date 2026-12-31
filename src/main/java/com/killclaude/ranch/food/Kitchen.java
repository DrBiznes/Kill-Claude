package com.killclaude.ranch.food;

import com.killclaude.KcIds;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.neoforged.neoforge.common.util.TriState;
import com.killclaude.rooms.content.hub.RanchSites;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The kitchen in the ranch house, on the server (docs/RANCH.md §3, §7): cooking for oneself and for a friend. What the screen says counts for
 * nothing: what somebody has and may cook is looked up here. The screen is {@code client/KitchenScreen}.
 */
public final class Kitchen {
    private Kitchen() {}

    /** How far from the stove one still cooks. */
    private static final double REACH = 7;
    /** Offers one player may have waiting. */
    private static final int OFFERS = 6;

    /** What the screen asks for. */
    public enum Action {
        /** Cook that dish, for oneself or for {@link Do#who}. */
        COOK,
        /** Take the waiting meal, or treat, apart again. {@link Do#dish} says which one was seen there. */
        CLEAR,
        /** Have what {@link Do#who} has offered, in place of one's own. */
        TAKE,
        /** Rather not. */
        DECLINE
    }

    /**
     * C2S.
     *
     * @param dish  {@link Dish#id}
     * @param picks {@link Perk#id}s for a feast
     * @param who   whom it is for, or from
     */
    public record Do(Action action, String dish, List<String> picks, Optional<UUID> who) implements CustomPacketPayload {
        private static final int MAX = 32, MANY = 4;

        public static final Type<Do> TYPE = new Type<>(KcIds.id("ranch_kitchen"));
        public static final StreamCodec<FriendlyByteBuf, Do> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeEnum(payload.action);
            buf.writeUtf(payload.dish, MAX);
            buf.writeVarInt(payload.picks.size());
            payload.picks.forEach(pick -> buf.writeUtf(pick, MAX));
            buf.writeOptional(payload.who, (to, id) -> to.writeUUID(id));
        }, buf -> {
            Action action = buf.readEnum(Action.class);
            String dish = buf.readUtf(MAX);
            List<String> picks = new ArrayList<>();
            for (int i = 0, n = Math.min(MANY, buf.readVarInt()); i < n; i++) picks.add(buf.readUtf(MAX));
            return new Do(action, dish, List.copyOf(picks), buf.readOptional(from -> from.readUUID()));
        });

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    /** What a friend would cook for somebody who has something waiting already. Nothing is paid before they take it. */
    public record Offer(UUID from, String name, Plate plate) {
        static final StreamCodec<FriendlyByteBuf, Offer> CODEC = StreamCodec.ofMember((offer, buf) -> {
            buf.writeUUID(offer.from);
            buf.writeUtf(offer.name, 64);
            buf.writeUtf(offer.plate.dish(), Do.MAX);
            buf.writeCollection(offer.plate.picks(), (to, pick) -> to.writeUtf(pick, Do.MAX));
        }, buf -> new Offer(buf.readUUID(), buf.readUtf(64), new Plate(buf.readUtf(Do.MAX), buf.readList(from -> from.readUtf(Do.MAX)))));
    }

    /** S2C: all that friends offer this player now. @param open whether the screen opens */
    public record Table(boolean open, List<Offer> offers) implements CustomPacketPayload {
        public static final Type<Table> TYPE = new Type<>(KcIds.id("ranch_kitchen_table"));
        public static final StreamCodec<FriendlyByteBuf, Table> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeBoolean(payload.open);
            buf.writeCollection(payload.offers, (to, offer) -> Offer.CODEC.encode(buf, offer));
        }, buf -> new Table(buf.readBoolean(), buf.readList(from -> Offer.CODEC.decode(buf))));

        @Override
        public Type<Table> type() {
            return TYPE;
        }
    }

    /** S2C: somebody has just cooked, for whoever stands near enough to watch. */
    public record Cooking() implements CustomPacketPayload {
        public static final Type<Cooking> TYPE = new Type<>(KcIds.id("ranch_kitchen_cooking"));
        public static final StreamCodec<FriendlyByteBuf, Cooking> CODEC = StreamCodec.unit(new Cooking());

        @Override
        public Type<Cooking> type() {
            return TYPE;
        }
    }

    /** How near one sees the stove and its pot at work. */
    private static final double WATCHED = 32;

    /** Wired by {@code client/FoodClient}. */
    public static volatile Consumer<Table> onTable = table -> {};
    /** Wired by {@code client/KitchenArt}. */
    public static volatile Runnable onCooking = () -> {};

    /** By who they are for, the oldest first. */
    private static final Map<UUID, List<Offer>> OFFERED = new HashMap<>();

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Table.TYPE, Table.CODEC, (payload, ctx) -> onTable.accept(payload));
        registrar.playToClient(Cooking.TYPE, Cooking.CODEC, (payload, ctx) -> onCooking.run());
        registrar.playToServer(Do.TYPE, Do.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) did(player, payload);
        });
    }

    static void init(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, Kitchen::onUseBlock);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) left(player);
        });
        bus.addListener((ServerStoppedEvent event) -> OFFERED.clear());
    }

    /** On both sides: whether the stove stands there, or what is on it. */
    public static boolean stoveAt(Level level, BlockPos at) {
        if (HubLayout.of(level) != HubLayout.LAND) return false;
        return RanchKitchen.STOVE.stream().anyMatch(one -> HubLayout.LAND.world(one).equals(at));
    }

    /** On both sides: whether this player stands in the kitchen. */
    public static boolean at(Player player) {
        return Ranch.at(player) && player.getEyePosition().distanceTo(Vec3.atCenterOf(HubLayout.LAND.world(RanchKitchen.STOVE.getFirst()))) < REACH;
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        // The kitchen's barrels are furniture, in creative too.
        BlockPos at = event.getPos().subtract(BlockPos.containing(HubLayout.LAND.world(Vec3.ZERO)));
        if (HubLayout.of(event.getLevel()) == HubLayout.LAND && RanchSites.of(Building.KITCHEN).has(at.getX(), at.getY(), at.getZ())
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BarrelBlock) event.setUseBlock(TriState.FALSE);
        if (!stoveAt(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) open(player);
    }

    public static void open(ServerPlayer player) {
        if (Profiles.ready(player)) table(player, true);
    }

    /** What the screen sends, also for the robot. */
    public static void did(ServerPlayer player, Do payload) {
        if (!player.isAlive() || player.isSpectator() || !at(player) || !Profiles.ready(player)) return;
        Dish dish = Dish.byId(payload.dish());
        if (dish == null) return;
        switch (payload.action()) {
            case COOK -> {
                Plate plate = Plate.of(dish, payload.picks().stream().map(Perk::byId).filter(Objects::nonNull).toList());
                if (plate == null) return;
                ServerPlayer friend = payload.who().map(player.server.getPlayerList()::getPlayer).orElse(null);
                if (payload.who().isEmpty() || friend == player) cook(player, plate);
                else if (friend != null) give(player, friend, plate);
            }
            case CLEAR -> clear(player, dish);
            case TAKE, DECLINE -> payload.who().ifPresent(from -> answer(player, from, dish, payload.action() == Action.TAKE));
        }
    }

    // ---- The rules, wherever the player stands. Public for tests ---------------------------------------

    /** The level of their own kitchen counts, not of the one they stand in. */
    public static boolean may(ServerPlayer player, Dish dish) {
        return Profiles.get(player, Built.PART).level(Building.KITCHEN) >= dish.kitchen();
    }

    /** For the player's own next run. What waited there is taken apart first and may be used again. @return whether it is cooked */
    public static boolean cook(ServerPlayer player, Plate plate) {
        Dish dish = plate.isA();
        if (dish == null || !may(player, dish) || !Profiles.get(player, Pantry.PART).clear(dish.treat()).affords(dish)) return false;
        Profiles.change(player, Pantry.PART, pantry -> pantry.cook(plate));
        RanchBook.learned(player, RanchBook.Step.COOK);
        tell(player, Component.translatable(dish.treat() ? "killclaude.ranch.kitchen.cooked.treat" : "killclaude.ranch.kitchen.cooked", plate.title()));
        steam(player, dish);
        return true;
    }

    /** What is waiting becomes ingredients again. @param seen so that a click that comes twice does nothing else */
    public static boolean clear(ServerPlayer player, Dish seen) {
        Plate waiting = Profiles.get(player, Pantry.PART).waiting(seen.treat()).orElse(null);
        if (waiting == null || waiting.isA() != seen) return false;
        Profiles.change(player, Pantry.PART, pantry -> pantry.clear(seen.treat()));
        tell(player, Component.translatable("killclaude.ranch.kitchen.cleared", waiting.title()));
        sound(player, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.9f);
        return true;
    }

    /** How cooking for a friend went. */
    public enum Gave { NO, SERVED, OFFERED }

    /** From one's own pantry, onto a friend's table. If something stands there already they are asked, and nothing is paid until they say yes. */
    public static Gave give(ServerPlayer from, ServerPlayer to, Plate plate) {
        Dish dish = plate.isA();
        if (dish == null || from == to || !Profiles.ready(to) || !may(from, dish) || !Profiles.get(from, Pantry.PART).affords(dish)) return Gave.NO;
        if (Profiles.get(to, Pantry.PART).waiting(dish.treat()).isEmpty()) {
            hand(from, to, plate);
            return Gave.SERVED;
        }
        List<Offer> offers = OFFERED.computeIfAbsent(to.getUUID(), id -> new ArrayList<>());
        // Another one in the place of what they offered before.
        offers.removeIf(offer -> offer.from().equals(from.getUUID()) && offer.plate().isA().treat() == dish.treat());
        if (offers.size() >= OFFERS) return Gave.NO;
        offers.add(new Offer(from.getUUID(), from.getGameProfile().getName(), plate));
        table(to, false);
        to.sendSystemMessage(Component.translatable("killclaude.ranch.kitchen.offer", from.getDisplayName(), plate.title(), plate.gives()).withStyle(ChatFormatting.GOLD));
        tell(from, Component.translatable("killclaude.ranch.kitchen.offered", to.getDisplayName(), plate.title()));
        sound(from, SoundEvents.BUNDLE_INSERT, 1);
        return Gave.OFFERED;
    }

    private static void hand(ServerPlayer from, ServerPlayer to, Plate plate) {
        Dish dish = plate.isA();
        Profiles.change(from, Pantry.PART, pantry -> pantry.spend(dish));
        Profiles.change(to, Pantry.PART, pantry -> pantry.serve(plate));
        RanchBook.learned(from, RanchBook.Step.COOK);
        tell(from, Component.translatable("killclaude.ranch.kitchen.gave", to.getDisplayName(), plate.title()));
        to.sendSystemMessage(Component.translatable(dish.treat() ? "killclaude.ranch.kitchen.got.treat" : "killclaude.ranch.kitchen.got", from.getDisplayName(), plate.title(), plate.gives()).withStyle(ChatFormatting.GOLD));
        steam(from, dish);
        to.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1);
    }

    /** @return whether they have it now */
    public static boolean answer(ServerPlayer player, UUID from, Dish dish, boolean take) {
        List<Offer> offers = OFFERED.getOrDefault(player.getUUID(), List.of());
        Offer offer = offers.stream().filter(one -> one.from().equals(from) && one.plate().isA() == dish).findFirst().orElse(null);
        if (offer == null) return false;
        offers.remove(offer);
        table(player, false);
        ServerPlayer cook = player.server.getPlayerList().getPlayer(from);
        if (cook == null) return false;
        if (!take) {
            tell(cook, Component.translatable("killclaude.ranch.kitchen.declined", player.getDisplayName(), offer.plate().title()));
            return false;
        }
        // They may have cooked something else of it meanwhile.
        if (!Profiles.get(cook, Pantry.PART).affords(dish)) {
            tell(player, Component.translatable("killclaude.ranch.kitchen.late", cook.getDisplayName(), offer.plate().title()));
            return false;
        }
        hand(cook, player, offer.plate());
        return true;
    }

    public static List<Offer> offers(ServerPlayer player) {
        return List.copyOf(OFFERED.getOrDefault(player.getUUID(), List.of()));
    }

    private static void left(ServerPlayer player) {
        OFFERED.remove(player.getUUID());
        OFFERED.forEach((id, offers) -> {
            if (!offers.removeIf(offer -> offer.from().equals(player.getUUID()))) return;
            ServerPlayer to = player.server.getPlayerList().getPlayer(id);
            if (to != null) table(to, false);
        });
    }

    private static void table(ServerPlayer player, boolean open) {
        KcNetwork.sendToPlayer(player, new Table(open, offers(player)));
    }

    // ---- What it looks and sounds like ----------------------------------------------------------------

    /** Everybody in the kitchen sees the stove at work. */
    private static void steam(ServerPlayer player, Dish dish) {
        sound(player, dish.treat() ? SoundEvents.GENERIC_EAT : SoundEvents.SMOKER_SMOKE, 1.1f);
        sound(player, SoundEvents.VILLAGER_WORK_BUTCHER, 1.2f);
        if (HubLayout.of(player.level()) != HubLayout.LAND) return;
        Vec3 pot = Vec3.atCenterOf(HubLayout.LAND.world(RanchKitchen.STOVE.getFirst())).add(0, 0.9, 0);
        player.serverLevel().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pot.x, pot.y, pot.z, 5, 0.15, 0.1, 0.15, 0.008);
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, pot.x, pot.y, pot.z, 8, 0.4, 0.3, 0.4, 0);
        for (ServerPlayer one : player.serverLevel().players()) {
            if (one.position().distanceTo(pot) < WATCHED) KcNetwork.sendToPlayer(one, new Cooking());
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    private static void tell(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
