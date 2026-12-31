package com.killclaude.combat.gun.own.notfound;

import static com.killclaude.combat.gun.own.notfound.NotFoundTuning.*;

import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * If there is nobody to find, the round goes back into the magazine.
 */
public class LostShot extends OwnShot {
    /** Seen by the client, which draws nothing while it is gone. */
    public enum State { OUT, GONE, BACK }

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(LostShot.class, EntityDataSerializers.BYTE);

    private int next = LOST_AFTER;
    private @Nullable LivingEntity target;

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
                entityData.set(STATE, (byte) State.BACK.ordinal());
                next = tickCount + LOST_SHOWS;
                glitch(level, back);
                KitFx.sound(level, back, NotFound.FOUND.get(), 0.9f, 1.3f);
            }
            case BACK -> {
                if (!there(owner, target)) {
                    discard();
                    return;
                }
                if (tickCount < next) return;
                Vec3 at = middle(target);
                hit(owner, target, damage, at.subtract(position()).multiply(1, 0, 1).normalize().scale(LOST_PUSH), 3);
                KitFx.particles(level, KitFx.TEAL_BIG, at, 12, 0.25, 0.1);
                KitFx.particles(level, ParticleTypes.CRIT, at, 10, 0.2, 0.3);
                discard();
            }
        }
    }

    private void vanish(ServerLevel level, ServerPlayer owner) {
        glitch(level, position());
        KitFx.sound(level, position(), NotFound.GONE.get(), 0.6f, 1.5f);
        target = nearest(owner);
        if (target == null) {
            notFound(owner);
            return;
        }
        entityData.set(STATE, (byte) State.GONE.ordinal());
        next = tickCount + LOST_GONE;
    }

    private void notFound(ServerPlayer owner) {
        if (ArtificeBridge.giveBack(owner, gun, 1)) KitFx.sound(owner, NotFound.NOBODY.get(), 0.6f, 1);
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

    private static void glitch(ServerLevel level, Vec3 at) {
        KitFx.particles(level, KitFx.TEAL, at, 10, 0.18, 0);
        KitFx.particles(level, ParticleTypes.REVERSE_PORTAL, at, 12, 0.1, 0.05);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, (byte) 0);
    }
}
