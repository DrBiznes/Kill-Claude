package com.killclaude.world.hub;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRange;
import com.killclaude.rooms.content.hub.HubRange.Group;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.RangePayloads.Action;
import com.killclaude.world.hub.loadout.TestLoadout;
import com.killclaude.world.hub.people.People;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The practice range (docs/HUB.md §2c): its Claude's screen hands out weapons, passives and kits to try ({@link TestLoadout} holds the rules
 * for what is taken), sets which dummies stand and whether they hit back, and he counts what you do to them, for you and on his board.
 * A few of the best weapons the host has hang behind him, only to look at.
 */
public final class TrainingGround {
    private TrainingGround() {}

    /** Who answers a click with the screen. */
    public static final String KEEPER = "scorekeeper";
    /** A pause this long ends a count. */
    private static final int PAUSE = 40;
    /** A dummy that hit somebody keeps the hub from healing them for this long, so that the hit can be seen. */
    private static final int SORE = 100;

    private record Tally(double damage, int hits, int first, int last) {}

    private static final Map<UUID, Tally> TALLIES = new HashMap<>();
    private static final Map<UUID, Integer> HIT_AT = new HashMap<>();
    /** From the playground: who is on the way to the counter. */
    private static final Set<UUID> GOING = new java.util.HashSet<>();
    /** The dummies that stand, for everybody: it is one field. */
    private static final Set<Group> GROUPS = EnumSet.allOf(Group.class);
    private static boolean hitBack;
    private static int best;
    /** What {@link #stock} hung up last. */
    private static String hung = "";

    static void init(IEventBus modBus, IEventBus bus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> RangePayloads.register(event.registrar(KcNetwork.VERSION)));
        People.DESKS.put(KEEPER, TrainingGround::open);
        TestLoadout.init(bus);
        bus.addListener(TrainingGround::onDamage);
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer().getTickCount(), event.getServer().getPlayerList().getPlayers()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            TALLIES.remove(event.getEntity().getUUID());
            HIT_AT.remove(event.getEntity().getUUID());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            TALLIES.clear();
            HIT_AT.clear();
            GOING.clear();
            GROUPS.addAll(EnumSet.allOf(Group.class));
            hitBack = false;
            best = 0;
            hung = "";
        });
    }

    private static Vec3 middle() {
        return HubLayout.LAND.world(HubRange.MIDDLE);
    }

    /** At the range, near enough for his screen. */
    public static boolean here(net.minecraft.world.entity.player.Player player) {
        return Hub.isHub(player.level()) && player.position().subtract(middle()).horizontalDistance() < HubRange.REACH;
    }

    // ---- His screen -----------------------------------------------------------------------------

    /** A click on him. */
    public static boolean open(ServerPlayer player) {
        KcNetwork.sendToPlayer(player, state(player, true));
        return true;
    }

    private static RangePayloads.State state(ServerPlayer player, boolean open) {
        int bits = 0;
        for (Group group : GROUPS) bits |= 1 << group.ordinal();
        return new RangePayloads.State(open, ItemPool.lockedFor(player).isEmpty(), bits, hitBack);
    }

    /** What the screen sends, also for the robot and the tests. */
    public static void did(ServerPlayer player, RangePayloads.Do payload) {
        if (!here(player) || !player.isAlive() || player.isSpectator()) return;
        Component said = switch (payload.action()) {
            case WEAPON -> TestLoadout.weapon(player, payload.what());
            case MORE -> TestLoadout.item(player, payload.what(), true);
            case LESS -> TestLoadout.item(player, payload.what(), false);
            case KIT -> {
                StartingSet set = StartingSet.byId(payload.what());
                yield set == null ? null : TestLoadout.kit(player, set);
            }
            case CLEAR -> TestLoadout.clear(player) ? Component.translatable("killclaude.range.cleared") : null;
            case DUMMIES -> {
                for (Group group : Group.values()) {
                    if (!group.id().equals(payload.what())) continue;
                    if (!GROUPS.remove(group)) GROUPS.add(group);
                    else away(player.serverLevel(), group);
                }
                yield null;
            }
            case HIT_BACK -> {
                hitBack = !hitBack;
                yield null;
            }
        };
        if (said != null) player.displayClientMessage(said, true);
        if (payload.action() == Action.DUMMIES || payload.action() == Action.HIT_BACK) {
            for (ServerPlayer other : player.serverLevel().players()) if (here(other)) KcNetwork.sendToPlayer(other, state(other, false));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 0.8f, payload.action() == Action.CLEAR || payload.action() == Action.LESS ? 0.8f : 1.2f);
    }

    // ---- The dummies ----------------------------------------------------------------------------

    /** Whether this dummy stands just now. {@link Hub} puts up those that do. */
    static boolean stands(HubLayout.Dummy post) {
        Group group = HubRange.group(post);
        return group == null || GROUPS.contains(group);
    }

    private static void away(ServerLevel level, Group group) {
        for (PracticeDummy dummy : level.getEntities(Hub.DUMMY.get(), d -> true)) {
            for (HubLayout.Dummy post : HubLayout.LAND.dummies()) if (HubRange.group(post) == group && dummy.standsFor(HubLayout.LAND.world(post.at()))) dummy.discard();
        }
    }

    static boolean hitsBack() {
        return hitBack;
    }

    /** A dummy got one in. */
    static void struck(ServerPlayer player) {
        HIT_AT.put(player.getUUID(), player.server.getTickCount());
    }

    /** Whether a dummy hit them a moment ago. The hub waits with making them whole. */
    static boolean sore(ServerPlayer player) {
        Integer at = HIT_AT.get(player.getUUID());
        return at != null && player.server.getTickCount() - at < SORE;
    }

    // ---- On the wall ----------------------------------------------------------------------------

    /** What hangs behind him: the rarest weapons the host has unlocked. Only to look at. */
    public static List<Supplier<ItemStack>> shown(MinecraftServer server) {
        Set<String> locked = ItemPool.lockedFor(server);
        return WeaponLoot.all().stream().filter(entry -> !locked.contains(entry.id())).sorted(Comparator.comparing(WeaponLoot.Entry::tier).reversed()).limit(HubRange.RACKS.size()).map(WeaponLoot.Entry::stack).toList();
    }

    /** Hangs up what is not hanging. Called now and then while somebody is on the land. */
    static void stock(ServerLevel level) {
        Vec3 wall = HubLayout.LAND.world(Vec3.atCenterOf(HubRange.RACKS.getFirst()));
        if (HubRange.RACKS.stream().anyMatch(p -> !level.isPositionEntityTicking(HubLayout.LAND.world(p)))) return;
        List<ItemStack> weapons = shown(level.getServer()).stream().map(Supplier::get).toList();
        String now = level.dimension().location() + " " + weapons.stream().map(stack -> stack.getHoverName().getString()).toList();
        var hanging = level.getEntities(EntityTypeTest.forClass(Display.ItemDisplay.class), AABB.ofSize(wall, 8, 8, 60), e -> e.getType() == HubShows.RACKED.get());
        if (hanging.size() == weapons.size() && now.equals(hung)) return;
        hung = now;
        hanging.forEach(net.minecraft.world.entity.Entity::discard);
        for (int i = 0; i < weapons.size(); i++) HubShows.hang(level, HubLayout.LAND.world(Vec3.atCenterOf(HubRange.RACKS.get(i))).add(0.57, 0, 0), weapons.get(i));
    }

    // ---- Keeping score --------------------------------------------------------------------------

    private static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof PracticeDummy dummy) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        int now = player.server.getTickCount();
        Tally old = TALLIES.getOrDefault(player.getUUID(), new Tally(0, 0, now, now));
        TALLIES.put(player.getUUID(), new Tally(old.damage() + event.getNewDamage(), old.hits() + 1, old.first(), now));
        // The ranch's dummy never hits back.
        if (hitBack && !com.killclaude.subagent.Ranch.at(dummy)) dummy.answer(player);
    }

    private static void tick(int now, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (GOING.contains(player.getUUID()) && Hub.isHub(player.level())) {
                GOING.remove(player.getUUID());
                Vec3 at = before();
                player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), 90, 5);
            }
            Tally tally = TALLIES.get(player.getUUID());
            if (tally == null || now - tally.last() <= PAUSE) continue;
            TALLIES.remove(player.getUUID());
            double seconds = Math.max(1, (tally.last() - tally.first()) / 20.0);
            int damage = (int) Math.round(tally.damage()), aSecond = (int) Math.round(tally.damage() / seconds);
            player.displayClientMessage(Component.translatable("killclaude.hub.training.score", tally.hits(), damage, String.format(Locale.ROOT, "%d", aSecond)), true);
            boolean record = aSecond > best && !com.killclaude.subagent.Ranch.at(player);
            if (record) best = aSecond;
            if (!com.killclaude.subagent.Ranch.at(player)) KcNetwork.sendToPlayer(player, new RangePayloads.Score(tally.hits(), damage, aSecond, best));
            if (!Hub.isHub(player.level()) || com.killclaude.subagent.Ranch.at(player)) continue;
            write(player.serverLevel(), HubRange.BOARD_LAST, "last", player.getDisplayName(), tally.hits(), damage, aSecond);
            if (record) write(player.serverLevel(), HubRange.BOARD_BEST, "best", player.getDisplayName(), tally.hits(), damage, aSecond);
        }
    }

    /** His board is two signs, and he writes on them. */
    private static void write(ServerLevel level, BlockPos board, String which, Component who, int hits, int damage, int aSecond) {
        BlockPos at = HubLayout.LAND.origin().offset(board);
        if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof SignBlockEntity sign)) return;
        sign.updateText(text -> text.setMessage(0, Component.translatable("killclaude.range.board." + which)).setMessage(1, who)
                .setMessage(2, Component.translatable("killclaude.range.board.hits", hits, damage)).setMessage(3, Component.translatable("killclaude.range.board.a_second", aSecond)), true);
        level.sendBlockUpdated(at, sign.getBlockState(), sign.getBlockState(), 3);
    }

    /** From the playground: straight to his counter. */
    static void visit(ServerPlayer player, boolean after) {
        GOING.add(player.getUUID());
        Hub.toLand(player, after);
    }

    /** For the tests: back to how a new game has it. */
    public static void reset() {
        GROUPS.addAll(EnumSet.allOf(Group.class));
        hitBack = false;
    }

    /** For the tests. */
    public static boolean standing(Group group) {
        return GROUPS.contains(group);
    }

    /** For the robot: where to stand to click him, in the world. */
    public static Vec3 before() {
        return HubLayout.LAND.world(new Vec3(HubRange.KEEPER.x + 2, HubRange.KEEPER.y, HubRange.KEEPER.z));
    }

    /** For the tests: the last hit of a dummy on this player, or null. */
    public static @Nullable Integer struckAt(ServerPlayer player) {
        return HIT_AT.get(player.getUUID());
    }
}
