package com.killclaude.physics.torpedo;

import com.killclaude.camera.Films;
import com.killclaude.combat.arsenal.DelayedHits;
import net.minecraft.core.particles.ParticleTypes;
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
 * A torpedo with somebody on it. Both sides know where it is from its way and the time it was fired, so its position is never
 * sent. Before the shot, sneaking gets you out again. In the air you let go, keep your speed, and the torpedo flies on alone.
 */
public final class TorpedoEntity extends Entity {
    /** Its way and the game time it is fired. */
    private static final EntityDataAccessor<CompoundTag> WAY = SynchedEntityData.defineId(TorpedoEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** From climbing in to the shot. */
    static final int LOAD = 34;

    private @Nullable Tube tube;
    private double fired;
    /** Client: the game time, without the jumps it makes when the server corrects it. */
    private double clock;
    /** Server: whose bodies its remains are, and who was on it. */
    private String owner = "";
    private @Nullable ServerPlayer rider;

    public TorpedoEntity(EntityType<? extends TorpedoEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static @Nullable TorpedoEntity load(ServerPlayer player, Tube tube, String owner) {
        ServerLevel level = player.serverLevel();
        TorpedoEntity made = new TorpedoEntity(TorpedoModule.TORPEDO.get(), level);
        CompoundTag tag = new CompoundTag();
        double[] n = {tube.seat().x, tube.seat().y, tube.seat().z, tube.land().x, tube.land().y, tube.land().z, tube.speed().x, tube.speed().y, tube.speed().z};
        for (int i = 0; i < n.length; i++) tag.putDouble("n" + i, n[i]);
        tag.putInt("ticks", tube.ticks());
        tag.putDouble("fired", level.getGameTime() + LOAD);
        made.entityData.set(WAY, tag);
        made.owner = owner;
        made.rider = player;
        made.follow();
        level.addFreshEntity(made);
        // Looking out of the tube.
        player.teleportTo(level, made.getX(), made.getY(), made.getZ(), tube.yaw(), 4);
        if (player.startRiding(made, true)) return made;
        made.discard();
        return null;
    }

    /** Null on a client that has not been told yet. */
    public @Nullable Tube tube() {
        if (tube != null) return tube;
        CompoundTag tag = entityData.get(WAY);
        if (!tag.contains("ticks")) return null;
        double[] n = new double[9];
        for (int i = 0; i < n.length; i++) n[i] = tag.getDouble("n" + i);
        fired = tag.getDouble("fired");
        return tube = new Tube("", new Vec3(n[0], n[1], n[2]), new Vec3(n[3], n[4], n[5]), new Vec3(n[6], n[7], n[8]), tag.getInt("ticks"));
    }

    /** Ticks since the shot; less than 0 before it. */
    public double flown(float partialTick) {
        return tube() == null ? -LOAD : (level().isClientSide ? clock : level().getGameTime()) - fired - 1 + partialTick;
    }

    private void follow() {
        Tube tube = tube();
        if (tube != null) setPos(tube.at(flown(1)).add(0, Tube.SADDLE, 0));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            double now = level().getGameTime();
            clock += 1;
            if (Math.abs(now - clock) > 20) clock = now;
            else clock += Mth.clamp((now - clock) * 0.1, -0.5, 0.5);
            follow();
            return;
        }
        Tube tube = tube();
        if (tube == null) {
            discard();
            return;
        }
        follow();
        double flown = flown(1);
        boolean on = getFirstPassenger() instanceof ServerPlayer;
        if (flown < 0) {
            if (!on) discard();
            else ready(level, (int) Math.round(-flown));
            return;
        }
        if (flown < 1) shoot(level, tube);
        if (rider != null && on) rider.resetFallDistance();
        Vec3 tail = tube.at(flown - 0.7);
        level.sendParticles(ParticleTypes.CLOUD, tail.x, tail.y, tail.z, 2, 0.15, 0.15, 0.15, 0.01);
        level.sendParticles(ParticleTypes.BUBBLE_POP, tail.x, tail.y, tail.z, 4, 0.4, 0.4, 0.4, 0.02);
        if ((int) flown % 7 == 3) level.playSound(null, blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.4f, 0.7f);
        if (flown < tube.ticks()) return;
        Vec3 way = Tube.way(tube.speed(), tube.ticks());
        if (on && getFirstPassenger() instanceof ServerPlayer player) letOff(player, tube, way);
        Spent.leave(level, owner, tube.land().add(0, 0.9, 0).add(new Vec3(way.x, 0, way.z).normalize().scale(2.5)), way, rider);
        discard();
    }

    /** Three pings and a clang. */
    private void ready(ServerLevel level, int left) {
        if (left == LOAD - 2) level.playSound(null, blockPosition(), SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 1.5f, 0.6f);
        if (left == 27 || left == 18 || left == 9) level.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.4f, left == 9 ? 1.6f : 0.9f);
        // Over the game's own hint about sneaking, which comes first.
        if (left == LOAD - 5 && rider != null) rider.displayClientMessage(Component.translatable("killclaude.torpedo.ready", Component.keybind("key.sneak")), true);
    }

    private void shoot(ServerLevel level, Tube tube) {
        Vec3 mouth = tube.seat().add(tube.speed().normalize().scale(Tube.LONG));
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.2f, 0.7f);
        level.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2.5f, 0.6f);
        level.sendParticles(ParticleTypes.EXPLOSION, mouth.x, mouth.y, mouth.z, 3, 0.8, 0.8, 0.8, 0);
        level.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 40, 1, 1, 1, 0.25);
        if (rider != null) Films.shake(rider, 1);
    }

    private static void letOff(ServerPlayer player, Tube tube, Vec3 way) {
        player.stopRiding();
        Vec3 land = tube.land();
        player.teleportTo(land.x, land.y, land.z);
        Vec3 on = new Vec3(way.x, 0, way.z).normalize().scale(0.35);
        player.setDeltaMovement(on.x, 0.3, on.z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    /** They leave the game on it: they will wake up where it was going. */
    void abandon(ServerPlayer player) {
        player.stopRiding();
        if (tube() == null) return;
        Vec3 land = tube().land();
        player.setPos(land.x, land.y, land.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private static void fling(Entity who, Vec3 way) {
        who.setDeltaMovement(way);
        who.hurtMarked = true;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        Tube tube = tube();
        double flown = flown(1);
        if (level().isClientSide || tube == null || flown < 1 || flown >= tube.ticks()) return;
        Vec3 on = Tube.way(tube.speed(), flown).scale(0.8);
        fling(passenger, on);
        // Their own game drops a push that comes before the news that they are off.
        DelayedHits.later(2, () -> {
            if (!passenger.isRemoved() && !passenger.isPassenger() && !passenger.onGround()) fling(passenger, on);
        });
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Tube tube = tube();
        // Not back into the cradle, or it would load them again.
        return tube != null && flown(1) < 0 ? tube.behind() : passenger.position().add(0, 0.4, 0);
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
        if (WAY.equals(key)) tube = null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
