package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What everybody sees of a toy on the meadow, and what a pet sits on while it plays with it. {@link Ball}, {@link Seesaw} and {@link Barrel} move
 * them on the server. Each has one number that says how it is turned, so a pet on it is where the toy is drawn, also between two ticks.
 */
public final class Toy extends Entity {
    public enum Kind { BALL, SEESAW, BARREL }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(Toy.class, EntityDataSerializers.BYTE);
    /** The seesaw's tip in radians, positive with its right end down. How far the barrel has rolled from its middle. */
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(Toy.class, EntityDataSerializers.FLOAT);

    /** On the client: how it was turned at the last tick and is at this one. */
    private float turned, next;
    private boolean ticked;

    public Toy(EntityType<? extends Toy> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    static Toy make(Level level, Kind kind, Vec3 at) {
        Toy toy = new Toy(LifeModule.TOY.get(), level);
        toy.entityData.set(KIND, (byte) kind.ordinal());
        toy.moveTo(at);
        level.addFreshEntity(toy);
        return toy;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(TURN, 0f);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    void turn(double to) {
        entityData.set(TURN, (float) to);
    }

    @Override
    public void tick() {
        // The value for the coming tick has arrived already: what was drawn at the end of the last one is kept beside it.
        turned = ticked ? next : entityData.get(TURN);
        next = entityData.get(TURN);
        ticked = true;
        super.tick();
    }

    /** The way between two ticks, for drawing: the packet may come at any time within one. */
    public float drawn(float partial) {
        return Mth.lerp(partial, turned, next);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof HomePet && getPassengers().size() < (kind() == Kind.SEESAW ? 2 : kind() == Kind.BARREL ? 1 : 0);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (!(passenger instanceof HomePet pet)) return;
        double turn = level().isClientSide ? next : entityData.get(TURN);
        Vec3 at = switch (kind()) {
            case SEESAW -> position().add(Seesaw.seat(pet.seat(), turn));
            // The barrel goes along z, and it is drawn there, not moved.
            case BARREL -> position().add(0, Barrel.SIZE * 2, turn);
            case BALL -> position();
        };
        move.accept(passenger, at.x, at.y, at.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double turn = entityData.get(TURN);
        return switch (kind()) {
            case SEESAW -> position().add((passenger instanceof HomePet pet && pet.seat() == 0 ? -1 : 1) * HubRanch.SEESAW_HALF, 0, 1);
            case BARREL -> position().add(1.1, 0, turn);
            case BALL -> position();
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
