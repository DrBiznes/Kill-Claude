package com.killclaude.combat.gun.own.notfound;

import static com.killclaude.combat.gun.own.notfound.NotFoundTuning.*;

import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.Comparator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 404: a bullet that vanishes in front of you and turns up behind the back of the enemy nearest to there. Walls and shields don't stop it.
 * If there is nobody to find, the round goes back into the magazine. Every fourth that finds somebody comes as three digits from three sides, and they are not found either
 * for a moment.
 */
public class LostShot extends OwnShot {
    /** Seen by the client, which draws nothing while it is gone, and leaves a deleting one to {@code NotFoundClient}. */
    public enum State { OUT, GONE, BACK, DELETING }

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(LostShot.class, EntityDataSerializers.BYTE);

    private static final GunSprite PORTAL_IN = GunSprite.of(NotFound.GUN, "portal", 9, 0.8f), PORTAL_OUT = GunSprite.of(NotFound.GUN, "portal", 10, 1.9f);
    private static final float LOST_DELETE_SHOWN = (float) (LOST_DELETE_RADIUS * 2 / 1.2);

    private int next = LOST_AFTER;
    private @Nullable LivingEntity target;
    private boolean deletes;

    public LostShot(EntityType<? extends LostShot> type, Level level) {
        super(type, level);
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    @Override
    protected double speed() {
        return LOST_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        switch (state()) {
            case OUT -> {
                Vec3 from = position(), to = from.add(getDeltaMovement());
                BlockHitResult wall = wall(from, to);
                setPos(wall == null ? to : world(wall));
                if (wall != null || tickCount >= next) vanish(level, owner);
            }
            case GONE -> {
                if (tickCount < next) return;
                // They may have fallen in the meantime.
                if (!there(owner, target)) target = nearest(owner);
                if (target == null) {
                    notFound(owner);
                    return;
                }
                Vec3 back = behind(target);
                setPos(back);
                setDeltaMovement(middle(target).subtract(back).normalize());
                next = tickCount + LOST_SHOWS;
                if (deletes) {
                    entityData.set(STATE, (byte) State.DELETING.ordinal());
                    GunFx.tell(owner, NotFound.GUN, NotFound.DELETE, middle(target), back, 1, target);
                    GunFx.sound(level, back, NotFound.FOUND, 1.2f, 0.7f);
                    return;
                }
                entityData.set(STATE, (byte) State.BACK.ordinal());
                GunFx.show(level, PORTAL_OUT, back);
                GunFx.show(level, GunSprite.of(NotFound.GUN, "square", 9, 0.12f), back, 5, 0.25, 0.05);
                GunFx.sound(level, back, NotFound.FOUND, 0.9f, 1.2f);
            }
            case BACK -> {
                if (!there(owner, target)) {
                    discard();
                    return;
                }
                if (tickCount < next) return;
                arrive(level, owner, target);
                discard();
            }
            case DELETING -> {
                if (!there(owner, target)) {
                    discard();
                    return;
                }
                if (tickCount == next) arrive(level, owner, target);
                if (tickCount < next + LOST_DELETE_AFTER || !there(owner, target)) return;
                delete(level, owner, target);
                discard();
            }
        }
    }

    private void arrive(ServerLevel level, ServerPlayer owner, LivingEntity target) {
        Vec3 at = middle(target);
        // First the look: a kill has its own on top.
        GunFx.tell(owner, NotFound.GUN, NotFound.SLIP, at, at, 1, target);
        GunFx.show(level, GunSprite.of(NotFound.GUN, "burst", 7, 1.7f).growing(1.3f), at);
        GunFx.show(level, GunSprite.of(NotFound.GUN, "square", 12, 0.14f), at, 9, 0.3, 0.16);
        GunFx.sound(level, at, NotFound.HIT, 0.8f, 0.9f + level.random.nextFloat() * 0.3f);
        hit(owner, target, damage, at.subtract(position()).multiply(1, 0, 1).normalize().scale(LOST_PUSH), 3);
    }

    /** The one it found is gone for a moment, with a hole in the world where they stood that takes a bite out of everybody near. */
    private void delete(ServerLevel level, ServerPlayer owner, LivingEntity target) {
        Vec3 at = middle(target);
        GunFx.sound(level, at, NotFound.DELETED, 1.4f, 1);
        GunFx.sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.7f, 1.6f);
        GunFx.shake(owner, NotFound.GUN.tier(), 0.8f);
        GunFx.show(level, GunSprite.of(NotFound.GUN, "square", 22, 0.22f), at, 26, 0.5, 0.42);
        GunFx.show(level, GunSprite.kit("ring", 8, 1.2f).growing(LOST_DELETE_SHOWN).tint(NotFound.PINK).onFloor(), at.add(0, 0.15 - target.getBbHeight() / 2, 0));
        for (LivingEntity near : around(owner, at, LOST_DELETE_RADIUS)) if (near != target) splash(owner, near, damage * LOST_DELETE_NEAR, Vec3.ZERO);
        splash(owner, target, damage * LOST_DELETE, Vec3.ZERO);
    }

    private void vanish(ServerLevel level, ServerPlayer owner) {
        Vec3 at = position();
        GunFx.show(level, PORTAL_IN, at);
        GunFx.show(level, GunSprite.of(NotFound.GUN, "square", 8, 0.1f), at, 5, 0.2, 0.06);
        GunFx.sound(level, at, NotFound.GONE, 0.6f, 1.5f);
        target = nearest(owner);
        if (target == null) {
            notFound(owner);
            return;
        }
        // Only a bullet that found somebody counts.
        deletes = Charge.add(owner, NotFound.GUN);
        entityData.set(STATE, (byte) State.GONE.ordinal());
        next = tickCount + LOST_GONE;
    }

    private void notFound(ServerPlayer owner) {
        if (ArtificeBridge.giveBack(owner, gun, 1)) GunFx.sound(owner, NotFound.NOBODY, 0.6f, 1);
        discard();
    }

    /** Creatures only: a keg or a switch is no enemy. */
    private @Nullable LivingEntity nearest(ServerPlayer owner) {
        Vec3 here = position();
        return level().getEntitiesOfClass(Mob.class, new AABB(here, here).inflate(LOST_RANGE), e -> KitTargeting.isValidTarget(owner, e) && middle(e).distanceTo(here) <= LOST_RANGE).stream()
                .min(Comparator.comparingDouble(e -> middle(e).distanceToSqr(here))).orElse(null);
    }

    private static boolean there(ServerPlayer owner, @Nullable LivingEntity target) {
        return target != null && KitTargeting.isValidTarget(owner, target);
    }

    private static Vec3 middle(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    /** Behind their back, which is where their body doesn't look, and over their head, so that whoever shot sees it come. */
    private static Vec3 behind(LivingEntity e) {
        return middle(e).subtract(Vec3.directionFromRotation(0, e.yBodyRot).scale(e.getBbWidth() / 2 + LOST_BEHIND)).add(0, e.getBbHeight() / 2 + LOST_ABOVE, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, (byte) 0);
    }
}
