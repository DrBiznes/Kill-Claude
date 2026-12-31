package com.killclaude.utility.safemode;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.rooms.level.Site;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The dome of a Safe Mode: a half ball on the floor. It only stops what comes in from outside, so a shot fired inside it leaves.
 * Only enemy shots ({@link KcEnemyProjectile}): bodies, blades and whatever a boss does by itself go through.
 */
public class SafeModeDomeEntity extends Entity {
    public static final double RADIUS = 4;
    public static final int LASTS = 140;
    /** It blinks for this long before it goes. */
    public static final int FADES = 30;
    /** Still inside the floor: a ground wave runs a hand above it. */
    private static final double BELOW = 0.5;

    public SafeModeDomeEntity(EntityType<? extends SafeModeDomeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    static boolean raise(ServerLevel level, Vec3 at) {
        SafeModeDomeEntity dome = new SafeModeDomeEntity(SafeModeItem.DOME.get(), level);
        dome.setPos(at);
        dome.addTag(Site.RUN_TAG);
        return level.addFreshEntity(dome);
    }

    /** Whether a point is inside this dome. */
    public boolean holds(Vec3 point) {
        return point.y >= getY() - BELOW && point.distanceToSqr(position()) <= RADIUS * RADIUS;
    }

    /** Whether a flight from one point to the other comes in from outside. */
    boolean entered(Vec3 from, Vec3 to) {
        if (holds(from)) return false;
        Vec3 way = to.subtract(from);
        double length = way.lengthSqr();
        double t = length < 1e-9 ? 1 : Math.clamp(position().subtract(from).dot(way) / length, 0, 1);
        return holds(from.add(way.scale(t))) || holds(to);
    }

    /** Whether a dome that will stay a while already stands over this spot. */
    static boolean covered(ServerLevel level, Vec3 at) {
        return !level.getEntitiesOfClass(SafeModeDomeEntity.class, new AABB(at, at).inflate(RADIUS),
                dome -> dome.tickCount < LASTS - FADES && dome.position().distanceTo(at) < RADIUS / 2).isEmpty();
    }

    static boolean stopsBefore(Entity shot) {
        if (!(shot instanceof KcEnemyProjectile) || !(shot.level() instanceof ServerLevel level)) return false;
        Vec3 from = shot.getBoundingBox().getCenter();
        return stops(level, shot, from, from.add(shot.getDeltaMovement()));
    }

    static void stopsAfter(Entity shot) {
        if (!(shot instanceof KcEnemyProjectile) || !(shot.level() instanceof ServerLevel level) || shot.isRemoved()) return;
        Vec3 to = shot.getBoundingBox().getCenter();
        stops(level, shot, to.subtract(shot.position().subtract(shot.xo, shot.yo, shot.zo)), to);
    }

    private static boolean stops(ServerLevel level, Entity shot, Vec3 from, Vec3 to) {
        for (SafeModeDomeEntity dome : level.getEntitiesOfClass(SafeModeDomeEntity.class, new AABB(from, to).inflate(RADIUS))) {
            if (!dome.entered(from, to)) continue;
            KitFx.particles(level, KitFx.TEAL, from, 6, 0.15, 0);
            KitFx.sound(level, from, SoundEvents.AMETHYST_BLOCK_HIT, 1.2f, 1.6f);
            shot.discard();
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (this.tickCount == LASTS - FADES) KitFx.sound(server, position(), SoundEvents.NOTE_BLOCK_BIT.value(), 1.0f, 0.8f);
        if (this.tickCount >= LASTS) {
            KitFx.sound(server, position(), SoundEvents.BEACON_DEACTIVATE, 1.2f, 1.5f);
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
