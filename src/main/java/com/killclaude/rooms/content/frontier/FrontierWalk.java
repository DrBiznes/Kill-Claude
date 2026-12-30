package com.killclaude.rooms.content.frontier;

import com.killclaude.KcIds;
import com.killclaude.layout.Layer;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.LoadingBar;
import com.killclaude.run.Run;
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
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.item.ItemStack;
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

/**
 * The Frontier from the playground, while no run leads there: the land stamped into the run world, a horse for everybody who
 * comes, and its games (README §5). Goes once the layer can be won.
 */
public final class FrontierWalk {
    private FrontierWalk() {}

    private static final long SLICE = 40_000_000;
    /** Feet position of the button that leads back, beside the stage stop. */
    private static final BlockPos BACK = new BlockPos(5, Frontier.FLOOR + 2, 170);
    private static final Variant[] COATS = {Variant.CHESTNUT, Variant.WHITE, Variant.CREAMY, Variant.DARK_BROWN};

    /** Who is waiting, and where they want to go. */
    private static final Map<UUID, String> WAITING = new HashMap<>();
    /** Everybody's horse, while they are here. */
    private static final Map<UUID, FrontierHorse> HORSES = new HashMap<>();
    /** What somebody came to do, once they are there. */
    private static final Map<UUID, java.util.function.Consumer<ServerPlayer>> THEN = new HashMap<>();
    private static SiteStamper work;
    private static LoadingBar bar;
    private static boolean stands;
    private static int ticks;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(FrontierWalk::onUseBlock);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            WAITING.clear();
            THEN.clear();
            HORSES.clear();
            bar = null;
            work = null;
            stands = false;
            Derby.forget();
            FewShot.forget();
        });
    }

    public static void enter(ServerPlayer player, String visit) {
        // A run needs the dimension for itself.
        if (RunManager.busy()) {
            player.displayClientMessage(Component.translatable("killclaude.frontier.busy"), true);
            return;
        }
        Levels.get(Frontier.ID);
        WAITING.put(player.getUUID(), visit);
        if (bar == null) bar = LoadingBar.of(Component.translatable("killclaude.map.frontier"));
        bar.show(player);
        player.displayClientMessage(Component.translatable("killclaude.frontier.wait"), true);
    }

    /** Goes there first, if need be, and then does it. */
    public static void then(ServerPlayer player, String visit, java.util.function.Consumer<ServerPlayer> what) {
        if (walks(player)) {
            what.accept(player);
            return;
        }
        THEN.put(player.getUUID(), what);
        enter(player, visit);
    }

    public static boolean walks(ServerPlayer player) {
        if (player.level().dimension() != KcIds.RUN) return false;
        Run run = run();
        if (run != null) return !player.isSpectator() && run.siteOf(player) == run.hub();
        return stands && !RunManager.busy() && Levels.at(KcIds.RUN, player.position()) == site();
    }

    /** The run that is on this land now, or null. Then its party are the ones who walk here. */
    static Run run() {
        Run run = RunManager.current();
        return run != null && run.hub() != null && Layer.of(run.map()).equals(Frontier.ID) ? run : null;
    }

    /** Everybody who is in The Frontier now. */
    public static List<ServerPlayer> walkers(MinecraftServer server) {
        return server.getPlayerList().getPlayers().stream().filter(FrontierWalk::walks).toList();
    }

    /** Null until somebody has asked for it. */
    public static Site site() {
        Run run = run();
        return run != null ? run.hub().site : stands ? Levels.get(Frontier.ID).join() : null;
    }

    /** A place in the land, in the world. */
    public static Vec3 world(double x, double y, double z) {
        return new Vec3(x + Frontier.ORIGIN.getX(), y + Frontier.ORIGIN.getY(), z + Frontier.ORIGIN.getZ());
    }

    /** A place in the world, in the land. */
    public static Vec3 local(Vec3 world) {
        return world.subtract(Vec3.atLowerCornerOf(Frontier.ORIGIN));
    }

    private static void tick(MinecraftServer server) {
        if (!WAITING.isEmpty()) build(server);
        Run run = run();
        if (!stands && run == null) return;
        ticks++;
        ServerLevel level = server.getLevel(KcIds.RUN);
        List<ServerPlayer> here = walkers(server);
        for (ServerPlayer player : here) {
            Vec3 at = local(player.position());
            if (run == null && site().pits.stream().anyMatch(pit -> pit.contains(at.x, at.y, at.z))) place(player, Frontier.VISITS.get("in"));
        }
        // A horse whose rider has gone home goes too.
        HORSES.entrySet().removeIf(entry -> {
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (owner != null && walks(owner) && entry.getValue().isAlive()) return false;
            entry.getValue().discard();
            return true;
        });
        if (level != null) Posts.tick(level, here);
        Storms.tick(run, here);
        if (level != null) Derby.tick(level, here);
        Run now = run;
        if (level != null) Derby.host(level, here, now == null || !Derby.champion() && !now.isDone(FrontierRun.DERBY), player -> {
            if (now != null) FrontierRun.startDerby(now.hub(), player);
            else if (FewShot.phase() == FewShot.Phase.IDLE || FewShot.phase() == FewShot.Phase.OVER) Derby.start(level, Derby.openHeat(), walkers(server));
        });
        if (level != null) FewShot.tick(level, here);
        // A run tells the music itself (FrontierRun); on the playground's walk it is told here.
        if (now == null && (FewShot.phase() == FewShot.Phase.COUNT || FewShot.phase() == FewShot.Phase.ROUND)) com.killclaude.sound.Conductor.walkGame(here, Frontier.ID, FrontierRun.FEW_SHOT);
        if (level != null) FewShot.host(level, here, now == null || !FewShot.champion() && !now.isDone(FrontierRun.FEW_SHOT), player -> {
            if (now != null) FrontierRun.startFewShot(now.hub(), player);
            else if (Derby.phase() == Derby.Phase.IDLE || Derby.phase() == Derby.Phase.OVER) FewShot.start(level, FewShot.openRound(), walkers(server));
        });
        if (run != null) FrontierRun.tick(run, here);
    }

    /** A slice of the land each tick, so that the game does not stand still for it. */
    private static void build(MinecraftServer server) {
        CompletableFuture<Site> plan = Levels.get(Frontier.ID);
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null || RunManager.busy()) {
            THEN.clear();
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
            Site.Arrival to = Frontier.VISITS.get(visit);
            if (walks(player)) place(player, to);
            else ArenaSession.enter(player, List.of(), level, site().world(to.pos()), to.yaw());
            // At the stage stop it is tied to the rail. Anywhere else it came with you.
            Vec3 beside = visit.equals("in") ? new Vec3(-7.5, Frontier.FLOOR + 1, 156.5) : to.pos().add(2.5, 0, 0);
            horse(level, player).moveTo(site().world(beside).x, site().world(beside).y, site().world(beside).z, to.yaw(), 0);
        });
        List<UUID> came = List.copyOf(WAITING.keySet());
        arrived();
        for (UUID id : came) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            java.util.function.Consumer<ServerPlayer> what = THEN.remove(id);
            if (player != null && what != null && walks(player)) what.accept(player);
        }
        return;
    }

    /** The player's own horse, made if it isn't there. */
    public static FrontierHorse horse(ServerLevel level, ServerPlayer player) {
        FrontierHorse horse = HORSES.get(player.getUUID());
        if (horse != null && horse.isAlive() && horse.level() == level) return horse;
        horse = new FrontierHorse(FrontierModule.HORSE.get(), level);
        horse.setVariant(COATS[Math.floorMod(HORSES.size(), COATS.length)]);
        horse.setPos(player.position());
        level.addFreshEntity(horse);
        HORSES.put(player.getUUID(), horse);
        return horse;
    }

    /** The horse somebody has here already, or null. */
    static FrontierHorse horseOrNull(ServerPlayer player) {
        FrontierHorse horse = HORSES.get(player.getUUID());
        return horse != null && horse.isAlive() ? horse : null;
    }

    static void callHorse(ServerPlayer player) {
        if (!walks(player)) {
            enter(player, "in");
            return;
        }
        FrontierHorse horse = horse(player.serverLevel(), player);
        if (player.getVehicle() == horse) return;
        horse.ejectPassengers();
        Vec3 beside = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
        horse.moveTo(beside.x, player.getY() + 0.2, beside.z, player.getYRot(), 0);
    }

    static void carrots(ServerPlayer player) {
        if (walks(player)) RanchCarrotItem.give(player, RanchCarrotItem.MOST);
    }

    private static void arrived() {
        WAITING.clear();
        bar.hide();
        bar = null;
    }

    static void place(ServerPlayer player, Site.Arrival to) {
        Vec3 at = site().world(to.pos());
        player.stopRiding();
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), to.yaw(), 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    /** The green button beside the way in. A run takes it away again when it puts the level right. */
    private static void wayBack(ServerLevel level) {
        BlockPos button = Frontier.ORIGIN.offset(BACK), sign = button.below().east();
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
        if (level.dimension() != KcIds.RUN || !event.getPos().equals(Frontier.ORIGIN.offset(BACK)) || !level.getBlockState(event.getPos()).is(Blocks.STONE_BUTTON)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && walks(player)) ArenaSession.leave(player);
    }
}
