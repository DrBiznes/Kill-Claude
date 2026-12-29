package com.killclaude.physics.rope;

import com.killclaude.physics.SableBridge;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What players see of a rope that {@link Ropes} tied. The server sends once what it is tied to and how long it is; each client
 * hangs it between those ends by itself, wherever they are.
 */
public final class RopeEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> TIED = SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /** Client only. */
    private @Nullable RopeSway sway;

    public RopeEntity(EntityType<? extends RopeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TIED, new CompoundTag());
    }

    void tied(@Nullable UUID bodyA, Vec3 ownA, @Nullable UUID bodyB, Vec3 ownB, double length, RopeLook look) {
        CompoundTag tag = new CompoundTag();
        RopeBlockEntity.write(tag, "a", ownA);
        RopeBlockEntity.write(tag, "b", ownB);
        if (bodyA != null) tag.putUUID("bodyA", bodyA);
        if (bodyB != null) tag.putUUID("bodyB", bodyB);
        tag.putDouble("length", length);
        tag.putInt("look", look.ordinal());
        entityData.set(TIED, tag);
    }

    /** An end in the world, or null while its body isn't known here. */
    private @Nullable Vec3 end(CompoundTag tag, String key, String body, float partial) {
        Vec3 own = RopeBlockEntity.read(tag, key);
        return tag.hasUUID(body) ? SableBridge.onBody(level(), tag.getUUID(body), own, partial) : own;
    }

    /** Whether its first end, or its other one, is tied to a physics body. */
    public boolean onBody(boolean first) {
        return entityData.get(TIED).hasUUID(first ? "bodyA" : "bodyB");
    }

    /** Steep and nearly tight it is drawn straight: a weight that bobs on its rope would make it flap. */
    private static double sag(Vec3 a, Vec3 b, double length) {
        double far = a.distanceTo(b), flat = Math.hypot(b.x - a.x, b.z - a.z);
        double share = Math.max(flat / Math.max(0.01, far * 0.4), (length - far) / (length * 0.15));
        return RopeCurve.sag(a, b, length) * Math.min(1, Math.max(0, share));
    }

    /** Between ticks the ends are where their bodies are drawn. Null while there is nothing to draw. */
    public @Nullable RopeSway hang(float partial) {
        CompoundTag tag = entityData.get(TIED);
        if (!tag.contains("length")) return null;
        Vec3 a = end(tag, "a", "bodyA", partial), b = end(tag, "b", "bodyB", partial);
        if (a == null || b == null) return null;
        double sag = sag(a, b, tag.getDouble("length"));
        // As many points as it needs when it hangs straight down, whatever it does now.
        boolean fresh = sway == null;
        if (fresh) sway = new RopeSway(RopeLook.byId(tag.getInt("look")), a, a.subtract(0, tag.getDouble("length"), 0), 0);
        sway.move(level(), a, b, sag);
        if (fresh) sway.settle();
        return sway;
    }

    @Override
    public void tick() {
        if (!level().isClientSide) return;
        RopeSway rope = hang(1);
        if (rope != null) rope.tick(level());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return sway == null ? super.getBoundingBoxForCulling() : sway.bounds();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
