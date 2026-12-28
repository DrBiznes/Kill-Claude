package com.killclaude.rooms.level;

import com.killclaude.run.Run;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/**
 * Players on the zip lines of a {@link LiveSite}. Server thread only.
 */
final class ZipRides {
    private static final double SPEED = 0.8;

    private record Ride(UUID seat, Site.Zip zip, int start) {}

    private final LiveSite live;
    private final Site site;
    private final Run run;
    private final ServerLevel level;
    private final Map<UUID, Ride> rides = new HashMap<>();

    ZipRides(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
        this.level = live.level;
    }

    void start(ServerPlayer player, Site.Zip zip) {
        if (player.isPassenger()) return;
        ArmorStand seat = EntityType.ARMOR_STAND.create(level);
        if (seat == null) return;
        Vec3 at = site.world(zip.from());
        seat.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        seat.setInvisible(true);
        seat.setNoGravity(true);
        seat.setInvulnerable(true);
        seat.addTag(Site.RUN_TAG);
        CompoundTag tag = new CompoundTag();
        seat.addAdditionalSaveData(tag);
        tag.putBoolean("Marker", true);
        seat.readAdditionalSaveData(tag);
        level.addFreshEntity(seat);
        player.startRiding(seat, true);
        rides.put(player.getUUID(), new Ride(seat.getUUID(), zip, live.ticks()));
        level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1f, 0.7f);
    }

    void tick() {
        for (Iterator<Map.Entry<UUID, Ride>> it = rides.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            Ride ride = entry.getValue();
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            // Asked from whoever sits on it first: the level doesn't know a seat whose chunk is still loading, and the ride would never end.
            Entity under = player == null ? null : player.getVehicle();
            Entity seat = under != null && under.getUUID().equals(ride.seat()) ? under : level.getEntity(ride.seat());
            Vec3 from = site.world(ride.zip().from()), to = site.world(ride.zip().to());
            double t = Math.min(1, (live.ticks() - ride.start()) * SPEED / from.distanceTo(to));
            boolean off = seat == null || player == null || player.getVehicle() != seat;
            if (!off) {
                Vec3 at = from.lerp(to, t);
                seat.setPos(at.x, at.y, at.z);
                player.resetFallDistance();
                if (live.ticks() % 8 == 0) level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.5f, 1.4f);
            }
            if (!off && t < 1) continue;
            it.remove();
            if (player != null && !off) {
                player.stopRiding();
                run.teleport(player, to, player.getYRot());
            }
            if (seat != null) seat.discard();
        }
    }

    void end() {
        for (Ride ride : rides.values()) {
            Entity seat = level.getEntity(ride.seat());
            if (seat != null) seat.discard();
        }
        rides.clear();
    }
}
