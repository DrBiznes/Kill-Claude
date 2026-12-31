package com.killclaude.combat.gun.own.edgecase;

import static com.killclaude.combat.gun.own.edgecase.EdgeCaseTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.ShotMath;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A die that flies straight, turns off walls at the nearest enemy and off an enemy at the next one. Each straight piece of its way stays as a line of light
 * ({@link EdgeCase#line}). It shows how often it has bounced: one more point each time.
 */
public class DieShot extends OwnShot {
    /** Where the line it is drawing starts, for its renderer. */
    private static final EntityDataAccessor<Vector3f> LEG = SynchedEntityData.defineId(DieShot.class, EntityDataSerializers.VECTOR3);

    /** Whom it has hit since the last wall. */
    private final Set<Integer> struck = new HashSet<>();
    /** Once it has hopped off an enemy it never hits in full again. */
    private int bounces, strikes, hops;
    private boolean hopping;

    public DieShot(EntityType<? extends DieShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LEG, new Vector3f());
    }

    /** Both sides. */
    public Vec3 leg() {
        return new Vec3(entityData.get(LEG));
    }

    @Override
    protected double speed() {
        return DIE_SPEED;
    }

    @Override
    protected boolean joins(ServerPlayer owner) {
        entityData.set(LEG, GunFx.muzzle(owner).toVector3f());
        if (Charge.add(owner, EdgeCase.GUN)) EdgeCase.shut(owner, gun, damage);
        return true;
    }

    private double worth() {
        return damage * (1 + Math.min(BANK_MAX, BANK_PER_BOUNCE * bounces));
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = crossed(owner, from, end, DIE_HALF).stream().filter(e -> !struck.contains(e.getId())).min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
        if (target != null) strike(level, owner, target, target.getBoundingBox().inflate(DIE_HALF).clip(from, end).orElse(from));
        else if (wall != null) bounce(level, owner, wall, end);
        else setPos(to);
        if (tickCount > DIE_LIFE) discard();
    }

    private void strike(ServerLevel level, ServerPlayer owner, LivingEntity target, Vec3 at) {
        // The line goes through the body, or it would hang in front of it.
        Vec3 middle = target.getBoundingBox().getCenter(), way = getDeltaMovement().normalize();
        draw(owner, middle);
        setPos(middle);
        struck.add(target.getId());
        if (hopping) {
            splash(owner, target, damage * HOP_PART, way.scale(0.1));
            hops++;
        } else {
            strikes++;
            hit(owner, target, worth(), way.scale(0.25), 2);
        }
        rolled(level, at.subtract(way.scale(0.3)), 1.5f);
        if (strikes >= DIE_STRIKES || hops >= DIE_HOPS) {
            discard();
            return;
        }
        LivingEntity next = next(level, owner, middle, HOP_RANGE);
        if (next == null) return;
        hopping = true;
        head(next);
    }

    private void bounce(ServerLevel level, ServerPlayer owner, BlockHitResult wall, Vec3 at) {
        Vec3 way = getDeltaMovement();
        LooseHits.shot(level, wall, way, LooseHits.byDamage(worth()), owner);
        draw(owner, at);
        if (++bounces > DIE_BOUNCES) {
            GunFx.show(level, GunSprite.of(EdgeCase.GUN, "shards", 7, 1.2f), at);
            discard();
            return;
        }
        Vec3 out = SableBridge.toWorldDirection(level, wall.getLocation(), Vec3.atLowerCornerOf(wall.getDirection().getNormal())).normalize();
        Vec3 from = at.add(out.scale(DIE_HALF));
        setPos(from);
        setDeltaMovement(way.subtract(out.scale(way.dot(out) * 2)));
        struck.clear();
        rolled(level, from, 1.3f);
        LivingEntity best = next(level, owner, from, BANK_RANGE);
        if (best != null) head(best);
    }

    private void head(LivingEntity target) {
        setDeltaMovement(target.getBoundingBox().getCenter().subtract(position()).normalize().scale(DIE_SPEED));
        hasImpulse = true;
    }

    /** The nearest it sees and has not hit since the last wall. One that hangs on no line yet comes first: that makes the web wide. */
    private @Nullable LivingEntity next(ServerLevel level, ServerPlayer owner, Vec3 from, double range) {
        return ShotMath.enemiesNear(owner, from, range).stream().filter(e -> !struck.contains(e.getId()))
                .filter(e -> level.clip(new ClipContext(from, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS)
                .min(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().distanceTo(from) + (EdgeCase.caught(owner, e) ? range : 0))).orElse(null);
    }

    private void draw(ServerPlayer owner, Vec3 to) {
        EdgeCase.line(owner, leg(), to);
        entityData.set(LEG, to.toVector3f());
    }

    /** A burst, the face it shows now, and a note that climbs with it. */
    private void rolled(ServerLevel level, Vec3 at, float size) {
        int face = Math.min(6, bounces + 1);
        GunFx.show(level, GunSprite.of(EdgeCase.GUN, "shards", 7, size), at);
        if (bounces > 0) GunFx.show(level, GunSprite.of(EdgeCase.GUN, "face_" + face, 14, 0.75f).growing(1.25f), at.add(0, 0.55, 0));
        // A scale of five notes.
        int[] scale = {0, 2, 4, 7, 9, 12};
        GunFx.sound(level, at, EdgeCase.BOUNCE, 0.8f, (float) Math.pow(2, (scale[face - 1] - 5) / 12.0));
    }
}
