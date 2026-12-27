package com.killclaude.world.tube;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Stepping in: who stands under a pipe, which address they picked, and when it takes them. Server thread only. */
public final class Tubes {
    private Tubes() {}

    /** Ticks on the pad before it takes you: with an address, and without, so that you can still pick one. */
    private static final int READY = 8, ASKING = 40;
    /** Between two riders from one station, so that they don't sit in each other. */
    private static final int APART = 8;
    /** How long an address you picked is good for. */
    private static final int PATIENCE = 20 * 30;

    private record Pick(int from, int to, long until) {}

    private record Wait(int stop, long since) {}

    private static final Map<UUID, Pick> PICKED = new HashMap<>();
    private static final Map<UUID, Wait> WAITING = new HashMap<>();
    /** When a station may take the next, by network and stop. */
    private static final Map<String, Long> BUSY = new HashMap<>();

    static void init(IEventBus bus) {
        bus.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) tick(level);
        });
        // Before the hub, which stops every use of a block.
        bus.addListener(EventPriority.HIGHEST, Tubes::onUseBlock);
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            forget(event.getEntity().getUUID());
            // Before they are saved: nobody wakes up in the air.
            if (event.getEntity() instanceof ServerPlayer player && player.getVehicle() instanceof TubeRideEntity ride) ride.abandon(player);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            PICKED.clear();
            WAITING.clear();
            BUSY.clear();
        });
    }

    private static void forget(UUID id) {
        PICKED.remove(id);
        WAITING.remove(id);
    }

    private static void tick(ServerLevel level) {
        if (level.players().isEmpty()) return;
        TubeNet net = TubeNets.of(level);
        if (net == null) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            int stop = under(net, player);
            if (stop < 0) WAITING.remove(player.getUUID());
            else waits(level, net, player, stop);
        }
    }

    /** The station whose pipe this player stands under, or -1. Sneaking keeps you out, and so does flying. */
    private static int under(TubeNet net, ServerPlayer player) {
        if (player.isSpectator() || player.isPassenger() || !player.isAlive() || player.isShiftKeyDown() || player.getAbilities().flying) return -1;
        for (int i = 0; i < net.stops().size(); i++) {
            Vec3 feet = net.stops().get(i).feet();
            if (Math.abs(player.getY() - feet.y) < 1.5 && Math.hypot(player.getX() - feet.x, player.getZ() - feet.z) < 1.1) return i;
        }
        return -1;
    }

    private static void waits(ServerLevel level, TubeNet net, ServerPlayer player, int stop) {
        long now = level.getGameTime();
        Wait wait = WAITING.get(player.getUUID());
        if (wait == null || wait.stop != stop) WAITING.put(player.getUUID(), wait = new Wait(stop, now));
        Pick pick = PICKED.get(player.getUUID());
        if (pick != null && (pick.from != stop || pick.until < now)) pick = null;
        int to = pick != null ? pick.to : net.usual(stop);
        if (wait.since == now) player.displayClientMessage(Component.translatable(pick != null ? "killclaude.tube.to" : "killclaude.tube.ask", TubeRideEntity.name(net, to)), true);
        Vec3 feet = net.stops().get(stop).feet();
        if (now % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.3, feet.z, 1, 0.5, 0.1, 0.5, 0.01);
        String door = net.id() + stop;
        if (now - wait.since < (pick != null ? READY : ASKING) || BUSY.getOrDefault(door, 0L) > now) return;
        if (send(player, net, stop, to)) BUSY.put(door, now + APART);
    }

    /** Sends a player on their way at once. @return false if no tube leads there */
    public static boolean send(ServerPlayer player, TubeNet net, int from, int to) {
        List<Integer> route = net.route(from, to);
        if (route.size() < 2 || TubeRideEntity.launch(player, net, route) == null) return false;
        forget(player.getUUID());
        Vec3 feet = net.stops().get(from).feet();
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
        level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.2, feet.z, 14, 0.6, 0.1, 0.6, 0.05);
        return true;
    }

    /** An address on a board. Both sides, or the client opens the sign to write on it. */
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        TubeNet net = TubeNets.of(event.getLevel());
        if (net == null) return;
        BlockPos at = event.getPos();
        for (int i = 0; i < net.stops().size(); i++) {
            if (at.distToCenterSqr(net.stops().get(i).feet()) > 36) continue;
            int to = TubeStation.addressAt(net, i, at);
            if (to < 0) continue;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
            PICKED.put(player.getUUID(), new Pick(i, to, player.level().getGameTime() + PATIENCE));
            boolean here = under(net, player) == i;
            player.displayClientMessage(Component.translatable(here ? "killclaude.tube.to" : "killclaude.tube.picked", TubeRideEntity.name(net, to)), true);
            player.playNotifySound(SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 1, 1.2f);
            return;
        }
    }
}
