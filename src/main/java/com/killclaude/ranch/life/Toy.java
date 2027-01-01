package com.killclaude.ranch.life;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What everybody sees of a toy on the meadow, and what a pet sits on while it plays with it. {@link Ball}, {@link Seesaw} and {@link Barrel} move
 * them on the server. Each has one number that says how it is turned, so a pet on it is where the toy is drawn, also between two ticks.
 */
public final class Toy extends Entity {
    /** HAND and SEAT are nothing to see: a pet sits there that somebody holds up ({@link Toss}) or that sits on the swing ({@link Swing}). On a RIDE a person goes down the chute of {@link HaySlide}. */
    public enum Kind { BALL, SEESAW, BARREL, HAND, SEAT, RIDE }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(Toy.class, EntityDataSerializers.BYTE);
    /** The seesaw's tip in radians, positive with its right end down. How far the barrel has rolled from its middle. */
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(Toy.class, EntityDataSerializers.FLOAT);

    /** The entity that holds it, or -1. */
    private static final EntityDataAccessor<Integer> HOLDER = SynchedEntityData.defineId(Toy.class, EntityDataSerializers.INT);
    /** For a SEAT: the block it is on, in the body's own grid. TURN says how far along it. */
    private static final EntityDataAccessor<Optional<BlockPos>> ON = SynchedEntityData.defineId(Toy.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    /** On the server: what a click does. */
    private @Nullable Consumer<ServerPlayer> touch;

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
        builder.define(HOLDER, -1);
        builder.define(ON, Optional.empty());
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
        Vec3 at = carried(1, false);
        if (at != null) setPos(at);
    }

    // ---- In somebody's hands, or on the swing --------------------------------------------------------

    void hold(@Nullable Entity who) {
        entityData.set(HOLDER, who == null ? -1 : who.getId());
    }

    /** @param block of a body, in its own grid @param along how far from its middle, along x */
    void on(BlockPos block, double along) {
        entityData.set(ON, Optional.of(block));
        turn(along);
    }

    /** On both sides: who has it in hand, or null. */
    public @Nullable Entity holder() {
        int id = entityData.get(HOLDER);
        return id < 0 ? null : level().getEntity(id);
    }

    /** On both sides: what this player has in hand, or null. For a click, not for each tick. */
    public static @Nullable Toy heldBy(Player player) {
        for (Toy toy : player.level().getEntitiesOfClass(Toy.class, player.getBoundingBox().inflate(3))) if (toy.holder() == player) return toy;
        return null;
    }

    /**
     * Where whatever carries it has it, as it is drawn in this frame, or null if nothing does. The ball's middle, or a pet's feet.
     *
     * @param ownEyes whoever holds it sees it with their own eyes: then it is where they see it, and not across their crosshair
     */
    public @Nullable Vec3 carried(float partial, boolean ownEyes) {
        Optional<BlockPos> on = entityData.get(ON);
        if (on.isPresent()) {
            UUID body = SableBridge.bodyAt(level(), on.get());
            return body == null ? null : SableBridge.onBody(level(), body, Vec3.atBottomCenterOf(on.get()).add(entityData.get(TURN), 1, 0), partial);
        }
        Entity who = holder();
        if (who == null) return null;
        Vec3 feet = who.getPosition(partial);
        if (!(who instanceof Player player)) return feet.add(0, 0.74 + Ball.SIZE, 0);
        boolean ball = kind() == Kind.BALL;
        if (ownEyes) {
            float pitch = player.getViewXRot(partial), yaw = player.getViewYRot(partial);
            Vec3 way = Vec3.directionFromRotation(pitch, yaw), up = Vec3.directionFromRotation(pitch - 90, yaw), right = way.cross(up);
            Vec3 eye = player.getEyePosition(partial);
            return ball ? eye.add(way.scale(1.25)).add(right.scale(-0.55)).add(up.scale(-0.45)) : eye.add(way.scale(1.7)).add(up.scale(0.42));
        }
        Vec3 way = Vec3.directionFromRotation(0, Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot));
        double high = player.isCrouching() ? 0.3 : 0;
        return ball ? feet.add(way.scale(0.72)).add(0, 1.15 - high, 0) : feet.add(way.scale(0.1)).add(0, player.getBbHeight() + 0.08, 0);
    }

    // ---- Clicked ----------------------------------------------------------------------------------------

    /** Anybody can click on it from now on, whatever they hold. This happens then, on the server. */
    Toy onTouch(Consumer<ServerPlayer> what) {
        touch = what;
        return this;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && touch != null && server.isAlive() && !server.isSpectator()) touch.accept(server);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** The ball's position is its middle, and it is small to aim at. */
    @Override
    protected AABB makeBoundingBox() {
        return entityData != null && kind() == Kind.BALL ? AABB.ofSize(position(), 0.95, 0.95, 0.95) : super.makeBoundingBox();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) setBoundingBox(makeBoundingBox());
    }

    /** The way between two ticks, for drawing: the packet may come at any time within one. */
    public float drawn(float partial) {
        return Mth.lerp(partial, turned, next);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (kind() == Kind.RIDE) return getPassengers().isEmpty();
        return passenger instanceof HomePet && getPassengers().size() < (kind() == Kind.SEESAW ? 2 : kind() == Kind.BALL ? 0 : 1);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (!(passenger instanceof HomePet pet)) {
            if (kind() == Kind.RIDE) super.positionRider(passenger, move);
            return;
        }
        double turn = level().isClientSide ? next : entityData.get(TURN);
        Vec3 at = switch (kind()) {
            case SEESAW -> position().add(Seesaw.seat(pet.seat(), turn));
            // The barrel goes along z, and it is drawn there, not moved.
            case BARREL -> position().add(0, Barrel.SIZE * 2, turn);
            case BALL, HAND, SEAT, RIDE -> position();
        };
        move.accept(passenger, at.x, at.y, at.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double turn = entityData.get(TURN);
        return switch (kind()) {
            case SEESAW -> position().add((passenger instanceof HomePet pet && pet.seat() == 0 ? -1 : 1) * HubRanch.SEESAW_HALF, 0, 1);
            case BARREL -> position().add(1.1, 0, turn);
            case BALL, HAND, SEAT, RIDE -> position();
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return kind() == Kind.BALL && entityData.get(HOLDER) < 0 && !isRemoved();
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
