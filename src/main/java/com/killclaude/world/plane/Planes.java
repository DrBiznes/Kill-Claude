package com.killclaude.world.plane;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.hub.HubLedge;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/** Where paper planes wait: one on every pad while somebody is near, and a new one soon after each has left. Server thread only. */
public final class Planes {
    private Planes() {}

    /** Where a plane waits and which way it will be thrown. */
    public record Pad(Vec3 at, float yaw) {}

    /** The pads of a dimension, and how far from where a plane may go before the wind brings it round. */
    public record Field(List<Pad> pads, Vec3 middle, double reach) {
        public Field moved(Vec3 by) {
            return new Field(pads.stream().map(p -> new Pad(p.at().add(by), p.yaw())).toList(), middle.add(by), reach);
        }
    }

    /** Planes in the overworld, for a game test: its server has none of our dimensions. */
    public static volatile @Nullable Field onTrial;

    /** A plane is put out when somebody comes this near, and taken in when everybody is further than twice that. */
    private static final double NEAR = 48;
    /** Ticks from one leaving to the next lying ready, so that a party goes one after another. */
    static final int REFILL = 30;

    /** When a pad was last seen with a plane on it, by dimension and pad. */
    private static final Map<String, Long> FULL = new HashMap<>();

    /** The same on both sides, from code alone. Null where there are none. */
    public static @Nullable Field field(Level level) {
        if (onTrial != null && level.dimension() == Level.OVERWORLD) return onTrial;
        if (level.dimension() == KcIds.PLAYGROUND) return PlanePlot.field();
        return level.dimension() == KcIds.HOMESTEAD || level.dimension() == KcIds.HOMESTEAD_BEFORE ? HubLedge.inWorld() : null;
    }

    static void init(IEventBus bus) {
        bus.addListener((LevelTickEvent.Post event) -> {
            if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 5 != 0) return;
            Field field = field(level);
            if (field != null) tick(level, field);
        });
        // Before they are saved: nobody wakes up in the air.
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.getVehicle() instanceof PaperPlaneEntity plane) plane.abandon(player);
        });
        bus.addListener((ServerStoppedEvent event) -> FULL.clear());
    }

    private static void tick(ServerLevel level, Field field) {
        long now = level.getGameTime();
        for (int i = 0; i < field.pads().size(); i++) {
            Pad pad = field.pads().get(i);
            String key = level.dimension().location() + "#" + i;
            double nearest = level.players().stream().filter(p -> !p.isSpectator()).mapToDouble(p -> p.position().distanceTo(pad.at())).min().orElse(Double.MAX_VALUE);
            List<PaperPlaneEntity> waiting = level.getEntities(PlaneModule.PLANE.get(), new AABB(pad.at(), pad.at()).inflate(1.5), plane -> !plane.isFlying());
            if (nearest > NEAR * 2) {
                waiting.forEach(PaperPlaneEntity::discard);
                FULL.remove(key);
            } else if (!waiting.isEmpty()) FULL.put(key, now);
            else if (nearest < NEAR && now - FULL.getOrDefault(key, -1000L) >= REFILL && level.isLoaded(net.minecraft.core.BlockPos.containing(pad.at()))) {
                PaperPlaneEntity.park(level, pad);
                FULL.put(key, now);
            }
        }
    }

    /** The plane that waits on a pad, or null. */
    public static @Nullable PaperPlaneEntity waiting(ServerLevel level, Pad pad) {
        return level.getEntities(PlaneModule.PLANE.get(), new AABB(pad.at(), pad.at()).inflate(1.5), plane -> !plane.isFlying()).stream().findFirst().orElse(null);
    }

    /** Puts somebody into the plane on a pad and throws it, with a new plane if none waits. For buttons and robots. */
    public static boolean launch(ServerPlayer player, Pad pad) {
        PaperPlaneEntity plane = waiting(player.serverLevel(), pad);
        if (plane == null) plane = PaperPlaneEntity.park(player.serverLevel(), pad);
        player.stopRiding();
        player.teleportTo(player.serverLevel(), pad.at().x, pad.at().y, pad.at().z, java.util.Set.of(), pad.yaw(), 0);
        return plane.board(player);
    }
}
