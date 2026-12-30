package com.killclaude.rooms.content.onboarding.built.clock;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One hand of a clock that lies on the floor, at knee height: jump over it. It sweeps along whoever doesn't. {@link Dial} says where it goes.
 * Angles in degrees, with the clock as seen from above, 0 to the east. They only ever grow or shrink, so nobody has to guess which way round it went.
 */
public class ClockHandEntity extends Entity {
    /** How high over the floor somebody has to be. */
    public static final double HIGH = 0.8;
    static final ResourceLocation HIT = KcIds.id("clock_hand");
    private static final double WIDE = 0.45, HUB = 1.2;
    private static final float TICK_DAMAGE = 6, LEAP_DAMAGE = 16, PLAYER_DAMAGE = 3;
    private static final int AGAIN = 14;

    private static final EntityDataAccessor<Float> DATA_ANGLE = SynchedEntityData.defineId(ClockHandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(ClockHandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_LEAPS = SynchedEntityData.defineId(ClockHandEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HARMS = SynchedEntityData.defineId(ClockHandEntity.class, EntityDataSerializers.BOOLEAN);

    /** Things that are swept in a way of their own. */
    public interface Swept {
        /** @param leap whether somebody rang for it. @return whether that is all there is to it */
        boolean onHand(ClockHandEntity hand, boolean leap, @Nullable ServerPlayer by);
    }

    private double target;
    private double leapt;
    private double speed;
    private boolean harmless;
    private @Nullable ServerPlayer by;
    private final Map<UUID, Integer> struck = new HashMap<>();
    private float shown, shownBefore;
    private boolean seen;

    public ClockHandEntity(EntityType<? extends ClockHandEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static ClockHandEntity lay(ServerLevel level, Vec3 centre, double angle, double length, boolean harmless) {
        ClockHandEntity out = new ClockHandEntity(ClockModule.HAND.get(), level);
        out.moveTo(centre.x, centre.y, centre.z, 0, 0);
        out.target = angle;
        out.harmless = harmless;
        out.entityData.set(DATA_ANGLE, (float) angle);
        out.entityData.set(DATA_LENGTH, (float) length);
        out.entityData.set(DATA_HARMS, !harmless);
        level.addFreshEntity(out);
        return out;
    }

    public double angle() {
        return entityData.get(DATA_ANGLE);
    }

    public float length() {
        return entityData.get(DATA_LENGTH);
    }

    public boolean leaps() {
        return entityData.get(DATA_LEAPS);
    }

    /** A hand of a fight, which sweeps and hurts. A puzzle's only points, and looks different so nobody takes one for the other. */
    public boolean harms() {
        return entityData.get(DATA_HARMS);
    }

    public float shown(float partialTick) {
        return Mth.lerp(partialTick, shownBefore, shown);
    }

    boolean still() {
        return Math.abs(target - angle()) < 1e-3;
    }

    /** One step of the clock's own time. */
    void step(double degrees, double speed) {
        if (leaps()) return;
        target += degrees;
        this.speed = speed;
    }

    /** How many degrees it has come since the bell. */
    public double came() {
        return Math.abs(angle() - leapt);
    }

    /** Leaps on from {@code from}, wherever it lay. */
    void jump(double from, double degrees, double speed, @Nullable ServerPlayer by) {
        entityData.set(DATA_ANGLE, (float) from);
        target = from;
        leap(degrees, speed, by);
    }

    /** Somebody rang. */
    void leap(double degrees, double speed, @Nullable ServerPlayer by) {
        leapt = angle();
        target += degrees;
        this.speed = speed;
        this.by = by;
        struck.clear();
        entityData.set(DATA_LEAPS, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            shownBefore = seen ? shown : (float) angle();
            shown = (float) angle();
            seen = true;
            return;
        }
        if (still()) {
            if (leaps()) entityData.set(DATA_LEAPS, false);
            return;
        }
        double from = angle(), left = target - from, to = Math.abs(left) <= speed ? target : from + Math.signum(left) * speed;
        entityData.set(DATA_ANGLE, (float) to);
        if (!harmless) sweep(level, from, to);
    }

    private void sweep(ServerLevel level, double from, double to) {
        double mid = (from + to) / 2, half = Math.abs(to - from) / 2, length = length();
        boolean leap = leaps();
        ServerPlayer by = this.by != null && !this.by.isRemoved() ? this.by : null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(length + 1, 0, length + 1).expandTowards(0, HIGH, 0))) {
            Vec3 off = target.position().subtract(position());
            double far = off.horizontalDistance(), body = target.getBbWidth() / 2;
            if (off.y >= HIGH || far > length + body || far < HUB) continue;
            double slack = Math.toDegrees((WIDE + body) / far);
            if (Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(off.z, off.x)) - mid)) > half + slack) continue;
            Integer last = struck.get(target.getUUID());
            if (last != null && tickCount - last < AGAIN) continue;
            struck.put(target.getUUID(), tickCount);
            if (target instanceof Swept own && own.onHand(this, leap, by)) continue;
            double way = Math.signum(to - from), a = Math.atan2(off.z, off.x);
            Vec3 push = new Vec3(-Math.sin(a) * way, 0, Math.cos(a) * way).scale(leap ? 0.9 : 0.6).add(0, 0.32, 0);
            if (target instanceof ServerPlayer player) {
                if (!player.isSpectator()) Combat.api().damage(DamageEvent.of(null, player, HIT, DamageEvent.Kind.AREA, PLAYER_DAMAGE).noCrit().knockback(push));
            } else if (KitTargeting.isValidTarget(by, target)) {
                Combat.api().damage(DamageEvent.of(leap ? by : null, target, HIT, DamageEvent.Kind.AREA, leap ? LEAP_DAMAGE : TICK_DAMAGE).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH).knockback(push));
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ANGLE, 0f);
        builder.define(DATA_LENGTH, 9f);
        builder.define(DATA_LEAPS, false);
        builder.define(DATA_HARMS, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }
}
