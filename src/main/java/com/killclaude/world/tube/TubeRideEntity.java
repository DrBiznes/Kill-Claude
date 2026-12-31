package com.killclaude.world.tube;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Somebody on their way through a tube, in a carrier of their own. Both sides know where it is from the way and the time it
 * started, so its position is never sent. Sneaking gets you out at the next station, not in the middle of a pipe.
 */
public final class TubeRideEntity extends Entity {
    /** The network, the stops on the way, and the game time it started. */
    private static final EntityDataAccessor<CompoundTag> WAY = SynchedEntityData.defineId(TubeRideEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** From the middle of the pipe down to the seat. */
    public static final double SEAT = 0.6;

    private @Nullable TubePath path;
    private List<Integer> route = List.of();
    private double start;
    /** Client: the game time, without the jumps it makes when the server corrects it. */
    private double clock;

    public TubeRideEntity(EntityType<? extends TubeRideEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static @Nullable TubeRideEntity launch(LivingEntity rider, TubeNet net, List<Integer> route) {
        ServerLevel level = (ServerLevel) rider.level();
        TubeRideEntity ride = new TubeRideEntity(TubeModule.RIDE.get(), level);
        ride.send(route, level.getGameTime());
        ride.follow(net);
        level.addFreshEntity(ride);
        if (rider.startRiding(ride, true)) return ride;
        ride.discard();
        return null;
    }

    private void send(List<Integer> stops, double from) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("stops", stops);
        tag.putDouble("start", from);
        entityData.set(WAY, tag);
    }

    /** Null on a client that has not been told yet. */
    public @Nullable TubePath path() {
        if (path != null) return path;
        TubeNet net = TubeNets.of(level());
        CompoundTag tag = entityData.get(WAY);
        if (net == null || !tag.contains("stops")) return null;
        route = IntStream.of(tag.getIntArray("stops")).boxed().toList();
        start = tag.getDouble("start");
        return path = TubePath.ride(net, route);
    }

    /** The stops on its way. Empty on a client that has not been told yet. */
    public List<Integer> route() {
        return path() == null ? List.of() : route;
    }

    /** How far along its way it is now. */
    public double along(float partialTick) {
        TubePath path = path();
        return path == null ? 0 : path.after((level().isClientSide ? clock : level().getGameTime()) - start - 1 + partialTick);
    }

    private void follow(@Nullable TubeNet net) {
        TubePath path = net == null ? null : path();
        if (path != null) setPos(path.at(along(1)).subtract(0, SEAT, 0));
    }

    @Override
    public void tick() {
        super.tick();
        TubeNet net = TubeNets.of(level());
        if (level().isClientSide) {
            double now = level().getGameTime();
            clock += 1;
            if (Math.abs(now - clock) > 20) clock = now;
            else clock += Mth.clamp((now - clock) * 0.1, -0.5, 0.5);
            follow(net);
            return;
        }
        if (net == null || path() == null || !(getFirstPassenger() instanceof LivingEntity rider)) {
            ejectPassengers();
            discard();
            return;
        }
        follow(net);
        rider.resetFallDistance();
        // Taken here, before the game sees it and lets go of the rider in mid-air.
        if (rider instanceof ServerPlayer player && player.isShiftKeyDown()) {
            player.setShiftKeyDown(false);
            leaveAtNext(player);
        }
        // Over the game's own hint, which says that sneaking lets you out here.
        if (tickCount == 5 && rider instanceof ServerPlayer player) player.displayClientMessage(Component.translatable(route.size() > 2 ? "killclaude.tube.riding" : "killclaude.tube.to", name(net, route.get(route.size() - 1)), Component.keybind("key.sneak")), true);
        double at = along(1);
        if (at >= path.length) {
            letOut(net, rider);
            return;
        }
        if (tickCount % 6 == 0) level().playSound(null, rider.blockPosition(), SoundEvents.COPPER_STEP, SoundSource.PLAYERS, 0.2f, 1.5f);
        if (tickCount % 10 == 0) level().playSound(null, rider.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.15f, 1.7f);
    }

    /** What sneaking does. Too late for the next station, it is the one after. */
    public void leaveAtNext(ServerPlayer rider) {
        TubeNet net = TubeNets.of(level());
        if (net == null || path() == null) return;
        double at = along(1);
        int next = path.nextStop(at);
        if (next >= route.size() - 1) return;
        List<Integer> shorter = route.subList(0, next + 1);
        // Up to that station both ways are the same, so only the clock has to be set.
        send(shorter, level().getGameTime() - TubePath.ride(net, shorter).when(at));
        rider.displayClientMessage(Component.translatable("killclaude.tube.next", name(net, shorter.get(next))), true);
    }

    private void letOut(TubeNet net, LivingEntity rider) {
        TubeNet.Stop stop = net.stops().get(route.get(route.size() - 1));
        rider.stopRiding();
        // The mailman walks to his place by himself.
        if (rider instanceof ServerPlayer player) putDown(player, stop);
        level().playSound(null, rider.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1, 0.8f);
        if (rider instanceof ServerPlayer player) player.displayClientMessage(name(net, route.get(route.size() - 1)), true);
        discard();
    }

    private static void putDown(ServerPlayer rider, TubeNet.Stop stop) {
        Vec3 out = stop.out(), hop = Vec3.atLowerCornerOf(stop.faces().getNormal()).scale(0.15);
        rider.teleportTo(out.x, out.y, out.z);
        rider.setDeltaMovement(hop.x, 0.2, hop.z);
        rider.hurtMarked = true;
        rider.resetFallDistance();
    }

    /** They leave the game inside a tube: they will wake up in front of the station they were going to. */
    void abandon(ServerPlayer rider) {
        TubeNet net = TubeNets.of(level());
        rider.stopRiding();
        if (net != null && path() != null) {
            Vec3 out = net.stops().get(route.get(route.size() - 1)).out();
            rider.setPos(out.x, out.y, out.z);
            rider.setDeltaMovement(Vec3.ZERO);
            rider.resetFallDistance();
        }
        discard();
    }

    static Component name(TubeNet net, int stop) {
        return Component.translatable("killclaude.tube.stop." + net.stops().get(stop).id());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    /** Whatever the server says about the position is older than what we work out here. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WAY, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (WAY.equals(key)) path = null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
