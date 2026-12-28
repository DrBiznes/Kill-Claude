package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KcIds;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.LoadingBar;
import com.killclaude.run.RunManager;
import com.killclaude.world.ArenaSession;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Walking Cold Storage from the playground, with nothing alive in it. Goes once a run can lead there. */
public final class ColdStorageWalk {
    private ColdStorageWalk() {}

    private static final long SLICE = 40_000_000;
    /** Feet position of the button that leads back, inside the open entry shed beside the way in. */
    private static final BlockPos BACK = new BlockPos(3, 68, 132);

    /** Who is waiting, and where they want to go. */
    private static final Map<UUID, String> WAITING = new HashMap<>();
    private static SiteStamper work;
    /** What those who wait see, while somebody does. */
    private static LoadingBar bar;
    private static boolean stands;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ColdStorageWalk::onUseBlock);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            WAITING.clear();
            bar = null;
            work = null;
            stands = false;
        });
    }

    static void enter(ServerPlayer player, String visit) {
        // A run needs the dimension for itself.
        if (RunManager.busy()) {
            player.displayClientMessage(Component.translatable("killclaude.cold_storage.busy"), true);
            return;
        }
        Levels.get("cold_storage");
        WAITING.put(player.getUUID(), visit);
        if (bar == null) bar = LoadingBar.of(Layers.get("cold_storage").title());
        bar.show(player);
        player.displayClientMessage(Component.translatable("killclaude.cold_storage.wait"), true);
    }

    private static boolean walks(ServerPlayer player) {
        return player.level().dimension() == KcIds.RUN && !RunManager.busy() && Levels.at(KcIds.RUN, player.position()) == site();
    }

    /** Null until somebody has asked for it. */
    private static Site site() {
        return stands ? Levels.get("cold_storage").join() : null;
    }

    private static void tick(MinecraftServer server) {
        if (!WAITING.isEmpty()) build(server);
        if (!stands) return;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (!walks(player)) continue;
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(ColdStorage.ORIGIN));
            if (site().pits.stream().anyMatch(pit -> pit.contains(at.x, at.y, at.z))) place(player, ColdStorage.VISITS.get("in"));
        }
    }

    /** A slice of the land each tick, so that the game does not stand still for it. */
    private static void build(MinecraftServer server) {
        CompletableFuture<Site> plan = Levels.get("cold_storage");
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null || RunManager.busy()) {
            arrived();
            return;
        }
        if (!plan.isDone()) {
            bar.planning();
            return;
        }
        if (!stands) {
            if (work == null) work = new SiteStamper(level, plan.join());
            if (!work.work(SLICE)) {
                bar.building(work.progress());
                return;
            }
            work = null;
            stands = true;
            wayBack(level);
        }
        WAITING.forEach((id, visit) -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) return;
            Site.Arrival to = ColdStorage.VISITS.get(visit);
            ArenaSession.enter(player, null, level, site().world(to.pos()), to.yaw());
        });
        arrived();
    }

    private static void arrived() {
        WAITING.clear();
        bar.hide();
        bar = null;
    }

    private static void place(ServerPlayer player, Site.Arrival to) {
        Vec3 at = site().world(to.pos());
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), to.yaw(), 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    /** The green button beside the way in. A run takes it away again when it puts the level right. */
    private static void wayBack(ServerLevel level) {
        BlockPos button = ColdStorage.ORIGIN.offset(BACK), sign = button.below().west();
        level.setBlockAndUpdate(button.below(), Blocks.LIME_CONCRETE.defaultBlockState());
        level.setBlockAndUpdate(button, Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        level.setBlockAndUpdate(sign, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(Direction.NORTH)));
        if (level.getBlockEntity(sign) instanceof SignBlockEntity entity) {
            entity.updateText(text -> text.setMessage(0, Component.translatable("killclaude.hub.sign.playground.1"))
                    .setMessage(1, Component.translatable("killclaude.hub.sign.playground.2")), true);
        }
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.dimension() != KcIds.RUN || !event.getPos().equals(ColdStorage.ORIGIN.offset(BACK)) || !level.getBlockState(event.getPos()).is(Blocks.STONE_BUTTON)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && walks(player)) ArenaSession.leave(player);
    }
}
