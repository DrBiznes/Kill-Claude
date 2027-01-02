package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestModule;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.run.Says;
import com.killclaude.talk.Talk;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.host.HubClaude;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Practice {
    private Practice() {}

    public enum Step { OPEN, READ, TAKE, STACK }

    public static final int ALL = (1 << Step.values().length) - 1;
    public static final int PRICE = 25;
    private static final double FAR = 32;
    public static final BlockPos POS = BlockPos.containing(HubLayout.LAND.world(new Vec3(2, 121, -3)));
    private static final String TAG = "killclaude_practice";
    static final Chests.Spot SPOT = new Chests.Spot("road", ChestKind.SMALL, POS, Direction.SOUTH, false);
    private static final Map<UUID, Student> students = new HashMap<>();
    static Chests chest;
    private static ServerLevel quay;

    private static final class Student {
        int tokens = PRICE;
        int steps;
        int took;
    }

    /** S2C: the steps done so far, or -1 when there is nothing to show. */
    public record State(int done) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(KcIds.id("practice"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::done, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    /** C2S: this one is done. Only the player's own screen can know, and it matters to nobody else. */
    public record Did(int step) implements CustomPacketPayload {
        public static final Type<Did> TYPE = new Type<>(KcIds.id("practice_did"));
        public static final StreamCodec<FriendlyByteBuf, Did> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Did::step, Did::new);

        @Override
        public Type<Did> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/PracticeCard}. */
    public static volatile Consumer<State> onState = state -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(State.TYPE, State.CODEC, (payload, ctx) -> onState.accept(payload));
        registrar.playToServer(Did.TYPE, Did.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) did(player, payload.step());
        });
    }

    public static void show(ServerPlayer player) {
        stop(player);
        begin(player);
    }

    static void begin(ServerPlayer player) {
        if (player.level().dimension() == HubLayout.LAND.dimension(false)) beginHere(player);
    }

    static void beginHere(ServerPlayer player) {
        if (students.containsKey(player.getUUID())) return;
        if (chest == null) {
            quay = player.serverLevel();
            if (quay.getBlockState(POS).is(ChestModule.block(ChestKind.SMALL))) quay.removeBlock(POS, false);
            if (!quay.getBlockState(POS).isAir()) {
                quay = null;
                return;
            }
            chest = new Chests("opening_practice", new QuayChest(quay, SPOT));
            chest.add(SPOT);
            quay.setBlockAndUpdate(POS, ChestModule.block(ChestKind.SMALL).defaultBlockState().setValue(ChestBlock.FACING, SPOT.facing()));
        }
        Student student = new Student();
        students.put(player.getUUID(), student);
        send(player, student);
        say(player, 1);
    }

    static boolean hasThings(ServerPlayer player) {
        return students.containsKey(player.getUUID());
    }

    /** Whether they have opened the chest. */
    static boolean opened(ServerPlayer player) {
        Student student = students.get(player.getUUID());
        return student != null && has(student.steps, Step.OPEN);
    }

    /** Whether they have done every step. */
    static boolean finished(ServerPlayer player) {
        Student student = students.get(player.getUUID());
        return student != null && student.steps == ALL;
    }

    public static void stop(ServerPlayer player) {
        boolean had = students.remove(player.getUUID()) != null;
        strip(player);
        if (!had) return;
        chest.forget(player);
        KcNetwork.sendToPlayer(player, new State(-1));
        if (students.isEmpty()) clear();
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Student student = students.get(player.getUUID());
            // They have gone on: what he lent them stays behind.
            if (student != null && (player.level() != quay || !player.isAlive() || player.isSpectator()
                    || player.position().distanceToSqr(Vec3.atCenterOf(POS)) > FAR * FAR)) stop(player);
            else if (student == null && server.getTickCount() % 20 == 0) strip(player);
        }
        if (chest != null || server.getTickCount() % 20 != 0) return;
        ServerLevel hub = server.getLevel(HubLayout.LAND.dimension(false));
        if (hub != null && hub.hasChunkAt(POS) && hub.getBlockState(POS).is(ChestModule.block(ChestKind.SMALL))) hub.removeBlock(POS, false);
    }

    static void clear() {
        students.clear();
        if (chest != null) chest.end();
        if (quay != null && quay.getBlockState(POS).is(ChestModule.block(ChestKind.SMALL))) quay.removeBlock(POS, false);
        chest = null;
        quay = null;
    }

    public static boolean isPractice(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(TAG);
    }

    private static void strip(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isPractice(inv.getItem(i))) inv.setItem(i, ItemStack.EMPTY);
        }
        if (isPractice(player.containerMenu.getCarried())) player.containerMenu.setCarried(ItemStack.EMPTY);
        if (isPractice(player.inventoryMenu.getCarried())) player.inventoryMenu.setCarried(ItemStack.EMPTY);
    }

    private static void say(ServerPlayer player, int line) {
        Component text = Component.translatable(Stop.BASE + "chest." + line);
        var body = HubClaude.near(player, 18);
        if (body != null) Talk.say(body, text);
        player.sendSystemMessage(Says.chat(text, false));
    }

    public static boolean has(int mask, Step step) {
        return (mask & 1 << step.ordinal()) != 0;
    }

    private static void send(ServerPlayer player, Student student) {
        KcNetwork.sendToPlayer(player, new State(student.steps));
    }

    private static void mark(ServerPlayer player, Step step) {
        Student student = students.get(player.getUUID());
        if (student == null || has(student.steps, step)) return;
        student.steps |= 1 << step.ordinal();
        send(player, student);
        if (student.steps == ALL && !Opening.sendingOff()) say(player, 3);
    }

    private static void did(ServerPlayer player, int ordinal) {
        if (ordinal == Step.READ.ordinal()) mark(player, Step.READ);
        if (ordinal == Step.STACK.ordinal() && player.getInventory().items.stream().anyMatch(s -> s.getCount() >= 2 && isPractice(s))) mark(player, Step.STACK);
    }

    record QuayChest(ServerLevel level, Chests.Spot spot) implements Chests.Host {
        @Override public List<ServerPlayer> party() {
            return level.players().stream().filter(this::here).toList();
        }

        @Override public boolean here(ServerPlayer player) {
            return player.level() == level && students.containsKey(player.getUUID());
        }

        @Override public boolean had(Chests.Spot spot, UUID player) {
            Student student = students.get(player);
            return student != null && has(student.steps, Step.OPEN);
        }

        @Override public void setHad(Chests.Spot spot, ServerPlayer player) {
            mark(player, Step.OPEN);
        }

        @Override public int price(Chests.Spot spot) {
            return PRICE;
        }

        @Override public Component pay(ServerPlayer player, Chests.Spot spot) {
            Student student = students.get(player.getUUID());
            if (student == null || student.tokens < PRICE) return Component.translatable("killclaude.practice.no_tokens");
            student.tokens -= PRICE;
            return null;
        }

        @Override public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.Kind lean) {
            ItemStack pair = new ItemStack(ItemModule.item(Passive.LOW_LATENCY), 2);
            CompoundTag data = new CompoundTag();
            data.putBoolean(TAG, true);
            pair.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            return List.of(pair);
        }

        @Override public void opened(ServerPlayer player, Chests.Spot spot, List<ItemStack> loot) {
            say(player, 2);
        }

        @Override public void took(ServerPlayer player, Chests.Spot spot, ItemStack stack) {
            Student student = students.get(player.getUUID());
            if (student == null) return;
            student.took += stack.getCount();
            if (student.took >= 2) mark(player, Step.TAKE);
        }
    }
}
