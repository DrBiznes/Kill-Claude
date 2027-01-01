package com.killclaude.world.hub.host;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubHost;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.world.hub.Hub;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Wiring, and the way in for everybody else: who Claude is near, and what became of the last run. Server thread only. */
public final class HubClaude {
    private HubClaude() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<HostEntity>> HOST = ENTITIES.register("host",
            () -> EntityType.Builder.of(HostEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave()
                    .clientTrackingRange(8).build("killclaude:host"));

    /** One for each version of the hub. He is in the one where the players are. */
    private static final Map<Boolean, Mind> MINDS = new HashMap<>();
    /** From the playground: what he is to be doing when this player gets there. */
    private static final Map<UUID, Chore> GOING = new HashMap<>();
    /** How the last run ended, until he has said something about it. */
    private static @Nullable Run.Outcome ended;

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(HOST.get(),
                Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1).build()));
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Over over && run.counts() && (over.outcome() == Run.Outcome.WON || over.outcome() == Run.Outcome.WIPED)) ended = over.outcome();
        });
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener(HubClaude::onUseBlock);
        // Before the world is saved for the last time.
        bus.addListener((ServerStoppingEvent event) -> MINDS.values().forEach(Mind::tidy));
        bus.addListener((ServerStoppedEvent event) -> {
            MINDS.clear();
            GOING.clear();
            ended = null;
        });
    }

    /** Claude, if he is within so many blocks of this player and in his body, or null. */
    public static @Nullable HostEntity near(ServerPlayer player, double blocks) {
        Mind mind = mind(player.serverLevel());
        HostEntity body = mind == null ? null : mind.body();
        return body != null && body.distanceTo(player) <= blocks ? body : null;
    }

    /**
     * He shows somebody the way: stands at {@code from} until he may go on, then walks from stop to stop, whether or not they follow,
     * and after the last one goes back to his own day. Meanwhile nothing else calls him away. World coordinates,
     * on the ground. Not saved.
     *
     * @param reached  told the number of each stop when he gets there
     * @param mayGoOn  asked at the start and at every stop until it is true
     */
    public static void lead(ServerLevel hub, Vec3 from, List<Vec3> stops, IntConsumer reached, BooleanSupplier mayGoOn) {
        Mind mind = wake(hub);
        if (mind != null) mind.lead(from, stops, reached, mayGoOn);
    }

    /** He goes back to his own day at once. */
    public static void stopLeading(ServerLevel hub) {
        Mind mind = mind(hub);
        if (mind != null) mind.stopLeading();
    }

    /** What he is up to in this version of the hub, or null for a level that is none or doesn't stand yet. */
    private static @Nullable Mind wake(ServerLevel level) {
        if (!Hub.isHub(level)) return null;
        boolean after = level.dimension() == HubLayout.LAND.dimension(true);
        Site site = Hub.ready(after) ? Levels.get(HubLayout.LAND.id(after)).getNow(null) : null;
        return site == null ? null : MINDS.computeIfAbsent(after, k -> new Mind(level, site, after));
    }

    private static @Nullable Mind mind(ServerLevel level) {
        for (Mind mind : MINDS.values()) if (mind.level == level) return mind;
        return null;
    }

    /** Whether he is at the gate and within so many blocks of this player. */
    public static boolean atGate(ServerPlayer player, double blocks) {
        HostEntity claude = near(player, blocks);
        return claude != null && atGate(claude);
    }

    static boolean atGate(HostEntity claude) {
        Mind mind = mind((ServerLevel) claude.level());
        return mind != null && mind.atGate();
    }

    static void clicked(ServerPlayer player, HostEntity claude) {
        Mind mind = mind(player.serverLevel());
        if (mind != null) mind.clicked(player, claude);
    }

    private static void tick(MinecraftServer server) {
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            if (level == null || level.players().isEmpty()) continue;
            Mind mind = wake(level);
            if (mind == null) continue;
            if (!GOING.isEmpty()) for (ServerPlayer player : List.copyOf(level.players())) {
                Chore chore = GOING.remove(player.getUUID());
                if (chore != null) mind.show(player, chore);
            }
            if (ended != null && !mind.leading() && mind.welcome(ended)) ended = null;
            mind.tick();
        }
    }

    // ---- The bell -------------------------------------------------------------------------------

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (HubLayout.of(event.getLevel()) != HubLayout.LAND || !event.getPos().equals(HubLayout.LAND.world(HubHost.BELL))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) ring(player);
    }

    /** Somebody rings the bell at the gate: he comes running, and then it is as if they had clicked him. */
    public static void ring(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos at = HubLayout.LAND.world(HubHost.BELL);
        if (level.getBlockState(at).getBlock() instanceof BellBlock bell) bell.attemptToRing(level, at, null);
        Mind mind = wake(level);
        if (mind != null) mind.ring(player);
        com.killclaude.world.hub.opening.Opening.rang(player);
    }

    // ---- For the playground ---------------------------------------------------------------------

    /** Takes a player to him, with him at this chore. */
    public static void visit(ServerPlayer player, Chore chore, boolean after) {
        GOING.put(player.getUUID(), chore);
        Hub.toLand(player, after);
    }

    /** As if a run had just ended, for whoever arrives next. */
    static void pretend(Run.Outcome outcome) {
        ended = outcome;
    }

    /** For the robot. */
    public static String where(ServerPlayer player) {
        Mind mind = mind(player.serverLevel());
        return mind == null ? "nowhere" : mind.toString();
    }
}
