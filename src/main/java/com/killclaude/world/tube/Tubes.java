package com.killclaude.world.tube;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Stepping in: who stands in a cabin, which place they picked on the map, and when it takes them. Server thread only. */
public final class Tubes {
    private Tubes() {}

    /** Ticks in the cabin before it takes whoever has picked a place. Whoever hasn't may look at the map as long as they like. */
    private static final int READY = 8;
    /** How near a station you must be to use its map. */
    private static final double NEAR = 9;
    /** Between two riders from one station, so that they don't sit in each other. */
    private static final int APART = 8;
    /** How long a place you picked is good for. */
    private static final int PATIENCE = 20 * 30;

    private record Pick(int from, int to, long until) {}

    private record Wait(int stop, long since) {}

    private static final Map<UUID, Pick> PICKED = new HashMap<>();
    private static final Map<UUID, Wait> WAITING = new HashMap<>();
    /** When a station may take the next, by network and stop. */
    private static final Map<String, Long> BUSY = new HashMap<>();

    static void init(IEventBus bus) {
        bus.addListener((LevelTickEvent.Post event) -> {
            if (!(event.getLevel() instanceof ServerLevel level) || level.players().isEmpty()) return;
            TubeNet net = TubeNets.of(level);
            if (net == null) return;
            tick(level, net);
            Mailman.tick(level, net);
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            forget(event.getEntity().getUUID());
            // Before they are saved: nobody wakes up in the air.
            if (event.getEntity() instanceof ServerPlayer player && player.getVehicle() instanceof TubeRideEntity ride) ride.abandon(player);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            PICKED.clear();
            WAITING.clear();
            BUSY.clear();
            Mailman.forget();
        });
    }

    private static void forget(UUID id) {
        PICKED.remove(id);
        WAITING.remove(id);
    }

    private static void tick(ServerLevel level, TubeNet net) {
        for (ServerPlayer player : List.copyOf(level.players())) {
            int stop = under(net, player);
            if (stop < 0) WAITING.remove(player.getUUID());
            else waits(level, net, player, stop);
        }
    }

    /** The station whose cabin this player stands in, or -1. Sneaking keeps you out, and so does flying. */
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
        if (wait.since == now) player.displayClientMessage(pick != null ? Component.translatable("killclaude.tube.to", TubeRideEntity.name(net, pick.to)) : Component.translatable("killclaude.tube.ask"), true);
        Vec3 feet = net.stops().get(stop).feet();
        if (now % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.3, feet.z, 1, 0.5, 0.1, 0.5, 0.01);
        if (pick == null || now - wait.since < READY || busy(level, net, stop)) return;
        send(player, net, stop, pick.to);
    }

    /** Whether somebody has only just left. */
    static boolean busy(ServerLevel level, TubeNet net, int stop) {
        return BUSY.getOrDefault(net.id() + stop, 0L) > level.getGameTime();
    }

    /** For the mailman: he waits until the cabin is empty. */
    static boolean free(ServerLevel level, TubeNet net, int stop) {
        return !busy(level, net, stop) && level.players().stream().noneMatch(p -> under(net, p) == stop);
    }

    /** What everybody at a station sees and hears when somebody leaves. */
    static void whoosh(ServerLevel level, TubeNet net, int stop) {
        BUSY.put(net.id() + stop, level.getGameTime() + APART);
        Vec3 feet = net.stops().get(stop).feet();
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
        level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.2, feet.z, 14, 0.6, 0.1, 0.6, 0.05);
    }

    /** Sends a player on their way at once. @return false if no tube leads there */
    public static boolean send(ServerPlayer player, TubeNet net, int from, int to) {
        List<Integer> route = net.route(from, to);
        if (route.size() < 2 || TubeRideEntity.launch(player, net, route) == null) return false;
        forget(player.getUUID());
        whoosh(player.serverLevel(), net, from);
        return true;
    }

    /** Somebody clicked a place on the map of the station they are at. */
    public static void pick(ServerPlayer player, int to) {
        TubeNet net = TubeNets.of(player.level());
        if (net == null || player.isSpectator() || player.isPassenger()) return;
        int here = -1;
        double near = NEAR;
        for (int i = 0; i < net.stops().size(); i++) {
            double far = net.stops().get(i).feet().distanceTo(player.position());
            if (far >= near) continue;
            near = far;
            here = i;
        }
        if (here < 0 || to < 0 || to >= net.stops().size() || to == here) return;
        PICKED.put(player.getUUID(), new Pick(here, to, player.level().getGameTime() + PATIENCE));
        player.displayClientMessage(Component.translatable(under(net, player) == here ? "killclaude.tube.to" : "killclaude.tube.picked", TubeRideEntity.name(net, to)), true);
        player.playNotifySound(SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 1, 1.2f);
    }
}
