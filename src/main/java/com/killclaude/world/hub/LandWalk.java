package com.killclaude.world.hub;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.world.Playground;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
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
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Walking the hub's new land from the playground while nothing is built on it (docs/HUB.md §7). It stands in the hub
 * dimensions beside the old island. When the hub moves over, this goes and its rules move into {@link Hub}.
 */
final class LandWalk {
    private LandWalk() {}

    /** Below this the clouds have you. The land's own sea ends at {@link Homestead#SEA}. */
    private static final int LOST = 82;
    private static final long SLICE = 40_000_000;

    private static final Map<UUID, Boolean> WAITING = new HashMap<>();
    /** What is being written into the world, or null for a version that stands. */
    private static final Map<Boolean, SiteStamper> WORK = new HashMap<>();

    static void init(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener(EventPriority.HIGH, LandWalk::onUseBlock);
        // The fields in the hub are for looking at, and people jump.
        bus.addListener((BlockEvent.FarmlandTrampleEvent event) -> {
            if (event.getLevel() instanceof ServerLevel level && Hub.isHub(level)) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            WAITING.clear();
            WORK.clear();
        });
    }

    static void enter(ServerPlayer player, boolean after) {
        Levels.get(id(after));
        WAITING.put(player.getUUID(), after);
        player.displayClientMessage(Component.translatable("killclaude.hub.land.wait"), true);
    }

    /** Whether that version stands. */
    static boolean stands(boolean after) {
        return WORK.containsKey(after) && WORK.get(after) == null;
    }

    /** For the game's own way in, which can't wait: whatever is still missing, at once. */
    static Site finish(ServerLevel level, boolean after) {
        Site site = Levels.get(id(after)).join();
        if (!stands(after)) {
            WORK.computeIfAbsent(after, k -> new SiteStamper(level, site)).work(Long.MAX_VALUE);
            WORK.put(after, null);
            if (Playground.owns(level.getServer())) wayBack(level);
        }
        return site;
    }

    private static String id(boolean after) {
        return after ? "homestead" : "homestead_before";
    }

    private static boolean onLand(ServerPlayer player) {
        return Hub.isHub(player.level()) && player.getX() > Homestead.ORIGIN.getX() - 400;
    }

    private static void tick(MinecraftServer server) {
        if (!WAITING.isEmpty()) build(server);
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (!onLand(player)) continue;
            if (player.getY() < LOST) {
                place(player, player.serverLevel(), player.level().dimension() == KcIds.HUB);
                player.displayClientMessage(Component.translatable("killclaude.hub.fell"), true);
            }
            // The beacon's doing (docs/HUB.md §2).
            if (server.getTickCount() % 20 == 0) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false, false));
        }
    }

    /** A slice of the land each tick, so that the game does not stand still for it. */
    private static void build(MinecraftServer server) {
        for (boolean after : new boolean[] {false, true}) {
            if (!WAITING.containsValue(after)) continue;
            CompletableFuture<Site> plan = Levels.get(id(after));
            ServerLevel level = server.getLevel(after ? KcIds.HUB : KcIds.HUB_BEFORE);
            if (level == null || !plan.isDone()) continue;
            if (!WORK.containsKey(after)) WORK.put(after, new SiteStamper(level, plan.join()));
            SiteStamper stamper = WORK.get(after);
            if (stamper != null) {
                if (!stamper.work(SLICE)) continue;
                WORK.put(after, null);
                if (Playground.owns(server)) wayBack(level);
            }
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
                if (WAITING.remove(player.getUUID(), after)) Hub.visit(player, HubLayout.LAND, after);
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
        if (!Hub.isHub(event.getLevel()) || !event.getPos().equals(button()) || !event.getLevel().getBlockState(event.getPos()).is(Blocks.STONE_BUTTON)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) Hub.toPlayground(player);
    }
}
