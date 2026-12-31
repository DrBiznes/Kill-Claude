package com.killclaude.ranch.play;

import com.killclaude.ranch.Building;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One car of the little railway. Where it is follows from the line and the game's time, so both sides work it out for themselves and it is never
 * sent. It collides with nothing and nobody can hurt it. Who sits in which of its places is synced.
 */
public final class RailCarEntity extends Entity {
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(RailCarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NUMBER = SynchedEntityData.defineId(RailCarEntity.class, EntityDataSerializers.INT);
    /** The entity ids of who sits in the two places of this car, 0 for nobody. The engine has only the first. */
    private static final EntityDataAccessor<Integer> FRONT = SynchedEntityData.defineId(RailCarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BACK = SynchedEntityData.defineId(RailCarEntity.class, EntityDataSerializers.INT);

    /** Client: how far it has rolled, for the wheels. */
    public float rolled;
    /** How much it turned in this tick, for whoever rides it. */
    private float turned;
    /** Client: the game time, without the jumps it makes when the server corrects it. */
    private double clock;

    public RailCarEntity(EntityType<? extends RailCarEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    /** Put on its place, before it is added. */
    void start(int railway, int number) {
        entityData.set(LEVEL, railway);
        entityData.set(NUMBER, number);
        follow(level().getGameTime());
        yRotO = getYRot();
    }

    public int railway() {
        return entityData.get(LEVEL);
    }

    public int number() {
        return entityData.get(NUMBER);
    }

    public @org.jetbrains.annotations.Nullable RailLine line() {
        return RailLine.of(railway());
    }

    /** The seats of this car, as {@link PlaySpots#seat} numbers them: the first, and how many. */
    public int firstSeat() {
        return railway() == 1 || number() == 0 ? 0 : 2 * number() - 1;
    }

    public int places() {
        return railway() == 1 || number() > 0 ? 2 : 1;
    }

    /** The first car of a train is its engine. The cart of level 1 is not one. */
    private boolean engine() {
        return railway() > 1 && number() == 0;
    }

    private int sitter(int place) {
        return entityData.get(place == 0 ? FRONT : BACK);
    }

    private void seat(int place, int id) {
        entityData.set(place == 0 ? FRONT : BACK, id);
    }

    /** Whether a player sits in that seat of the train, if it is one of this car's. */
    boolean taken(int seat) {
        int place = seat - firstSeat();
        return place >= 0 && place < places() && sitter(place) != 0 && level().getEntity(sitter(place)) instanceof Player one && one.getVehicle() == this;
    }

    private int placeOf(Entity one) {
        for (int place = 0; place < places(); place++) if (sitter(place) == one.getId()) return place;
        return 0;
    }

    private void follow(double time) {
        RailLine line = line();
        if (line == null) return;
        RailLine.Car car = line.car(number(), time);
        Vec3 at = HubLayout.LAND.world(car.feet());
        turned = Mth.wrapDegrees(car.yaw() - getYRot());
        setPos(at.x, at.y, at.z);
        setYRot(car.yaw());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (!Rail.owns(this)) leave();
            else follow(level().getGameTime());
            return;
        }
        double now = level().getGameTime();
        clock += 1;
        if (Math.abs(now - clock) > 20) clock = now;
        else clock += Mth.clamp((now - clock) * 0.1, -0.5, 0.5);
        // The entity tick comes before the world's time goes on, and what is drawn lies between the last tick and this one.
        follow(clock + 2);
        RailLine line = line();
        if (line != null) rolled += (float) line.car(number(), clock + 2).speed();
    }

    /** Sets down whoever rides and is gone. */
    void leave() {
        ejectPassengers();
        discard();
    }

    // ---- Who rides ----------------------------------------------------------------------------------

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || player.isSpectator() || player.getVehicle() == this) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        // The driver's cab is the pets': a person's head would go through its roof.
        if (engine()) return InteractionResult.PASS;
        // The last one first: the pets take the first.
        for (int place = places() - 1; place >= 0; place--) {
            if (taken(firstSeat() + place)) continue;
            seat(place, player.getId());
            if (player.startRiding(this)) return InteractionResult.CONSUME;
            seat(place, 0);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected boolean canAddPassenger(Entity one) {
        return one instanceof Player && !engine() && getPassengers().size() < places();
    }

    @Override
    protected void removePassenger(Entity one) {
        super.removePassenger(one);
        for (int place = 0; place < 2; place++) if (sitter(place) == one.getId()) seat(place, 0);
    }

    /** Exactly on the seat the line's timetable names, turned along in the bends. */
    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (line() == null || !hasPassenger(passenger)) return;
        double time = level().isClientSide ? clock + 2 : level().getGameTime();
        Vec3 seat = HubLayout.LAND.world(PlaySpots.seat(railway(), firstSeat() + placeOf(passenger), time).feet());
        move.accept(passenger, seat.x, seat.y - passenger.getVehicleAttachmentPoint(this).y, seat.z);
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
        if (passenger instanceof LivingEntity living) living.setYBodyRot(getYRot());
    }

    /** Beside the car on the inner side of the line, else on the platform, else the nearest free ground. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity one) {
        RailLine line = line();
        if (line == null) return super.getDismountLocationForPassenger(one);
        double yaw = Math.toRadians(getYRot()), rails = getY() - RailLine.RAIL;
        Vec3 ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 middle = HubLayout.LAND.world(HubRanch.MIDDLE.add(0, 0, railway() == 1 ? 17 : 0));
        if (side.dot(middle.subtract(position())) < 0) side = side.scale(-1);
        Vec3 here = new Vec3(getX(), rails, getZ());
        for (double along : new double[] {0, -0.9, 0.9, -1.8, 1.8}) for (double out : new double[] {1.1, 1.5, 2.1}) {
            Vec3 found = stand(one, here.add(side.scale(out)).add(ahead.scale(along)));
            if (found != null) return found;
        }
        for (PlaySpots.Spot spot : PlaySpots.of(Building.RAILWAY, railway(), PlaySpots.Place.PLATFORM)) {
            Vec3 found = stand(one, HubLayout.LAND.world(spot.feet()));
            if (found != null) return found;
        }
        for (int r = 1; r <= 5; r++) for (int i = 0; i < 16; i++) {
            Vec3 found = stand(one, here.add(Mth.cos(i * Mth.TWO_PI / 16) * r, 0, Mth.sin(i * Mth.TWO_PI / 16) * r));
            if (found != null) return found;
        }
        return here.add(0, 1, 0);
    }

    /** The place at this column where one can stand, up to a step higher, or null. */
    private @org.jetbrains.annotations.Nullable Vec3 stand(LivingEntity one, Vec3 at) {
        EntityDimensions size = one.getDimensions(Pose.STANDING);
        for (double up : new double[] {0, 0.5, 1}) {
            Vec3 feet = at.add(0, up, 0);
            AABB body = size.makeBoundingBox(feet);
            if (level().noCollision(one, body) && !level().noBlockCollision(one, new AABB(body.minX, feet.y - 0.1, body.minZ, body.maxX, feet.y - 0.01, body.maxZ))) return feet;
        }
        return null;
    }

    // ---- Nothing touches it ----------------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity other) {}

    /** Whatever the server says about the place is older than what we work out here. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LEVEL, 0).define(NUMBER, 0).define(FRONT, 0).define(BACK, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
