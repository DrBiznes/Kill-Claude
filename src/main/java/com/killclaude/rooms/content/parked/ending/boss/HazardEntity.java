package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.EndingModule;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Site;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Something on the floor of the last fight that hurts, or is about to. Both sides work out from its age where it is, so what a
 * player sees is what hits them. White is where it will be, red is where it is.
 */
public final class HazardEntity extends Entity {
    public enum Kind {
        /** A strip that fills up. Only shows; whatever falls on it does the hurting. a: length, width, ticks. */
        STRIP,
        /** Runs outwards along the floor: jump. a: blocks a tick, how far. */
        RING,
        /** Something comes down here. a: radius, ticks until then, {@link Falls}. */
        DISC,
        /** Every other square burns. a: size of one, how far they go, which ones. b: ticks of warning, ticks of fire. */
        SQUARES,
        /** Goes round over the floor. a: length, how high it reaches, ticks. b: from, to, and whether it is a {@link Sweeps}. */
        BEAM
    }

    public enum Falls { CRATE, SLAB, FIST, DELETE }

    public enum Sweeps { LIGHT, HAND }

    /** How far out a beam begins. */
    public static final double BEAM_FROM = 7;
    private static final int FALL = 14;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(HazardEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_A = SynchedEntityData.defineId(HazardEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_B = SynchedEntityData.defineId(HazardEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable ActorEntity owner;
    private String what = "hazard";
    private double damage;
    private @Nullable Runnable landed;
    private final Set<UUID> hit = new HashSet<>();

    public HazardEntity(EntityType<? extends HazardEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    public static HazardEntity spawn(ActorEntity owner, Kind kind, Vec3 at, float yaw, Vector3f a, Vector3f b, String what, double damage) {
        HazardEntity hazard = new HazardEntity(EndingModule.HAZARD.get(), owner.level());
        hazard.entityData.set(DATA_KIND, (byte) kind.ordinal());
        hazard.entityData.set(DATA_A, a);
        hazard.entityData.set(DATA_B, b);
        hazard.owner = owner;
        hazard.what = what;
        hazard.damage = damage;
        hazard.setPos(at);
        hazard.setYRot(yaw);
        hazard.addTag(Site.RUN_TAG);
        owner.level().addFreshEntity(hazard);
        return hazard;
    }

    /** What happens when something has come down here. */
    public HazardEntity then(Runnable landed) {
        this.landed = landed;
        return this;
    }

    // ---------------------------------------------------------------- where it is

    public Kind kind() {
        return Kind.values()[Mth.clamp(this.entityData.get(DATA_KIND), 0, Kind.values().length - 1)];
    }

    public Vector3f a() {
        return this.entityData.get(DATA_A);
    }

    public Vector3f b() {
        return this.entityData.get(DATA_B);
    }

    public double ring(float age) {
        return age * a().x;
    }

    /** Which way a beam points at that age, in degrees. */
    public float beam(float age) {
        return Mth.lerp(Mth.clamp(age / a().z, 0, 1), b().x, b().y);
    }

    /** How high what comes down is over the floor. */
    public float fall(float age) {
        float left = a().y - age;
        return left > FALL ? -1 : 24 * Math.max(0, left) / FALL;
    }

    public boolean burns(int column, int row) {
        return Math.floorMod(column + row, 2) == (int) a().z;
    }

    /** How far a beam gets before something real is in its way. */
    public double reach(float yaw, double height) {
        Vec3 way = Vec3.directionFromRotation(0, yaw), from = position().add(way.scale(BEAM_FROM)).add(0, height, 0), to = position().add(way.scale(a().x)).add(0, height, 0);
        HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? a().x : SableBridge.toWorld(level(), hit.getLocation()).subtract(position()).horizontalDistance();
    }

    private int life() {
        return switch (kind()) {
            case STRIP -> (int) a().z;
            case RING -> (int) (a().y / a().x);
            case DISC -> (int) a().y + 4;
            case SQUARES -> (int) (b().x + b().y);
            case BEAM -> (int) a().z;
        };
    }

    // ---------------------------------------------------------------- whom it hurts

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (this.owner == null || this.owner.isRemoved() || this.tickCount > life()) {
            discard();
            return;
        }
        float age = this.tickCount;
        if (kind() == Kind.DISC && age == (int) a().y && this.landed != null) this.landed.run();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || this.hit.contains(player.getUUID())) continue;
            Vec3 to = player.position().subtract(position());
            double far = to.horizontalDistance();
            boolean hurts = switch (kind()) {
                case STRIP -> false;
                case RING -> to.y < 0.7 && to.y > -1 && Math.abs(far - ring(age)) < 0.5 + a().x / 2;
                case DISC -> age == (int) a().y && far < a().x + 0.2 && to.y > -1 && to.y < 3.5;
                case SQUARES -> age >= b().x && age % 5 == 0 && to.y < 0.4 && to.y > -1 && far < a().y
                        && burns(Mth.floor(to.x / a().x), Mth.floor(to.z / a().x));
                case BEAM -> to.y < a().y && to.y > -1.5 && far > BEAM_FROM - 1.5 && far < a().x && crossed(to, age) && reach(yaw(to), 0.6) > far - 0.4;
            };
            if (!hurts) continue;
            // Fire hurts for as long as one stands in it.
            if (kind() != Kind.SQUARES) this.hit.add(player.getUUID());
            Vec3 out = far < 0.1 ? Vec3.ZERO : to.multiply(1, 0, 1).normalize();
            this.owner.strike(player, KcIds.id(this.what), this.damage, kind() == Kind.SQUARES ? new Vec3(0, 0.25, 0) : out.scale(0.6).add(0, 0.4, 0));
        }
    }

    private static float yaw(Vec3 to) {
        return (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
    }

    /** Whether it went over them in the last tick. A little early and a little late count as well: it is as wide as a person. */
    private boolean crossed(Vec3 to, float age) {
        float at = yaw(to), before = beam(age - 1), now = beam(age), wide = (float) Math.toDegrees(0.4 / Math.max(1, to.horizontalDistance()));
        float from = Mth.wrapDegrees(at - Math.min(before, now)), length = Math.abs(now - before);
        return from >= -wide && from <= length + wide;
    }

    // ---------------------------------------------------------------- being an entity

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_A, new Vector3f(1, 1, 1));
        builder.define(DATA_B, new Vector3f());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(40);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 120 * 120;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
