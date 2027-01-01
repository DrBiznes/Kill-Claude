package com.killclaude.world.hub;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.LoadingBar;
import com.killclaude.run.RunManager;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The hub's land in the world (docs/HUB.md §8): when each version is put down, the speed on it, and fetching back
 * whoever got out. The life on it is in {@link Hub}.
 */
final class LandWalk {
    private LandWalk() {}

    /** Nobody gets below the sea floor or this far past the current by walking or swimming. */
    private static final int LOST = Homestead.SEA - 24;
    /** Speed II: two steps of the beacon. One was "a little", and james asked for a bit more (2026-12-29). */
    private static final int HUB_SPEED = 1;
    private static final double GONE = Homestead.CURRENT + 10;
    private static final long SLICE = 40_000_000;
    /** Ticks between two chunks of the version nobody stands in yet: while somebody is in the hub, and during a run. */
    private static final int IDLE_PACE = 3, RUN_PACE = 10;

    private static final Map<UUID, Boolean> WAITING = new HashMap<>();
    /** Of those, who wants to stand at the gate and not on the landing. */
    private static final java.util.Set<UUID> GATE = new java.util.HashSet<>();
    /** What is being written into the world, or null for a version that stands. */
    private static final Map<Boolean, SiteStamper> WORK = new HashMap<>();

    /** What those who wait see of it, for each version. */
    private static final Map<Boolean, LoadingBar> BARS = new HashMap<>();

    /** The version to put down in the background, or null. */
    private static @Nullable Boolean next;

    static void init(IEventBus bus) {
        // After Home, which marks a new save. The world's loading screen is still up here, so that is where the first wait belongs.
        bus.addListener(EventPriority.LOWEST, (ServerStartedEvent event) -> {
            MinecraftServer server = event.getServer();
            if (!Home.isHome(server)) return;
            boolean after = Home.claudeSaved(server);
            finish(server.getLevel(HubLayout.LAND.dimension(after)), after);
            // The first win leads straight to the other one.
            if (!after) prepare(true);
        });
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener(EventPriority.HIGH, LandWalk::onUseBlock);
        // The fields in the hub are for looking at, and people jump.
        bus.addListener((BlockEvent.FarmlandTrampleEvent event) -> {
            if (event.getLevel() instanceof ServerLevel level && Hub.isHub(level)) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            WAITING.clear();
            GATE.clear();
            PRACTICE.clear();
            GOAL.clear();
            WORK.clear();
            BARS.clear();
            next = null;
        });
    }

    /** To Claude at the gate, as soon as the first version stands. */
    private static final Set<java.util.UUID> GOAL = new java.util.HashSet<>();
    private static final Set<java.util.UUID> PRACTICE = new java.util.HashSet<>();

    static void enterAtPractice(ServerPlayer player) {
        enter(player, false);
        PRACTICE.add(player.getUUID());
    }

    static void enterAtGoal(ServerPlayer player) {
        enterAtGate(player);
        GOAL.add(player.getUUID());
    }

    static void enterAtGate(ServerPlayer player) {
        enter(player, false);
        GATE.add(player.getUUID());
    }

    static void enter(ServerPlayer player, boolean after) {
        GOAL.remove(player.getUUID());
        PRACTICE.remove(player.getUUID());
        GATE.remove(player.getUUID());
        Levels.get(id(after));
        WAITING.put(player.getUUID(), after);
        BARS.values().forEach(bar -> bar.hide(player));
        BARS.computeIfAbsent(after, k -> LoadingBar.of(Component.translatable("killclaude.loading.hub"))).show(player);
    }

    /** Puts that version down a chunk at a time while other things go on, so that nobody waits for it later. */
    static void prepare(boolean after) {
        Levels.get(id(after));
        next = after;
    }

    private static void prepareMore(MinecraftServer server) {
        if (stands(next)) {
            next = null;
            return;
        }
        // A run that is being put down needs every tick for itself.
        if (RunManager.busy() && RunManager.current() == null) return;
        if (server.getPlayerCount() == 0 || server.getTickCount() % (RunManager.busy() ? RUN_PACE : IDLE_PACE) != 0) return;
        ServerLevel level = server.getLevel(HubLayout.LAND.dimension(next));
        if (level != null && Levels.get(id(next)).isDone()) work(level, next, SiteStamper::workQuietly);
    }

    /** @return true when that version stands */
    private static boolean work(ServerLevel level, boolean after, Predicate<SiteStamper> piece) {
        if (stands(after)) return true;
        if (!piece.test(WORK.computeIfAbsent(after, k -> new SiteStamper(level, Levels.get(id(after)).join())))) return false;
        WORK.put(after, null);
        RanchLook.rebuilt(level.getServer(), after);
        if (Playground.owns(level.getServer())) wayBack(level);
        return true;
    }

    /** Whether that version stands. */
    static boolean stands(boolean after) {
        return WORK.containsKey(after) && WORK.get(after) == null;
    }

    /** For the game's own way in, which can't wait: whatever is still missing, at once. */
    static Site finish(ServerLevel level, boolean after) {
        work(level, after, stamper -> stamper.work(Long.MAX_VALUE));
        return Levels.get(id(after)).join();
    }

    private static String id(boolean after) {
        return after ? "homestead" : "homestead_before";
    }

    private static boolean isLand(Level level) {
        return HubLayout.of(level) == HubLayout.LAND;
    }

    private static boolean onLand(ServerPlayer player) {
        return isLand(player.level());
    }

    private static void tick(MinecraftServer server) {
        if (!WAITING.isEmpty()) build(server);
        if (next != null) prepareMore(server);
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (!onLand(player)) continue;
            if (player.getY() < LOST || Homestead.out(player.getX(), player.getZ()) > GONE) {
                place(player, player.serverLevel(), player.level().dimension() == KcIds.HOMESTEAD);
                player.displayClientMessage(Component.translatable("killclaude.hub.current"), true);
            }
            // The beacon's doing (docs/HUB.md §2).
            if (server.getTickCount() % 20 == 0) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, HUB_SPEED, true, false, false));
        }
    }

    /** A slice of the land each tick, so that the game does not stand still for it. */
    private static void build(MinecraftServer server) {
        for (boolean after : new boolean[] {false, true}) {
            if (!WAITING.containsValue(after)) continue;
            CompletableFuture<Site> plan = Levels.get(id(after));
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            LoadingBar bar = BARS.get(after);
            if (level == null || !plan.isDone()) {
                bar.planning();
                continue;
            }
            if (!work(level, after, stamper -> stamper.work(SLICE))) {
                bar.building(WORK.get(after).progress());
                continue;
            }
            BARS.remove(after).hide();
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
                if (!WAITING.remove(player.getUUID(), after)) continue;
                if (GATE.remove(player.getUUID())) {
                    Hub.toGate(player);
                    if (GOAL.remove(player.getUUID())) com.killclaude.world.hub.opening.Opening.showGoal(player);
                }
                else if (Hub.visit(player, after) && PRACTICE.remove(player.getUUID())) com.killclaude.world.hub.opening.Practice.show(player);
            }
            WAITING.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
    }

    private static void place(ServerPlayer player, ServerLevel level, boolean after) {
        Site site = Levels.get(id(after)).join();
        Site.Arrival in = site.arrivals.get("in");
        Vec3 at = site.world(in.pos());
        player.teleportTo(level, at.x, at.y, at.z, Set.of(), in.yaw(), 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    /** The green button beside the landing. */
    private static BlockPos button() {
        return HubLayout.LAND.world(HubLayout.LAND.back());
    }

    private static void wayBack(ServerLevel level) {
        BlockPos button = button(), sign = button.below().east();
        level.setBlockAndUpdate(button.below(), Blocks.LIME_CONCRETE.defaultBlockState());
        level.setBlockAndUpdate(button, Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        level.setBlockAndUpdate(sign, Blocks.BIRCH_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(Direction.WEST)));
        if (level.getBlockEntity(sign) instanceof SignBlockEntity entity) {
            entity.updateText(text -> text.setMessage(0, Component.translatable("killclaude.hub.sign.playground.1"))
                    .setMessage(1, Component.translatable("killclaude.hub.sign.playground.2")), true);
        }
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!isLand(event.getLevel()) || !event.getPos().equals(button()) || !event.getLevel().getBlockState(event.getPos()).is(Blocks.STONE_BUTTON)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) Hub.toPlayground(player);
    }
}
