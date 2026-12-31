package com.killclaude.combat.gun.own.garbagecollector;

import static com.killclaude.combat.gun.own.garbagecollector.GarbageCollectorTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.Push;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Garbage Collector's cube of pressed rubbish. It hits like a boulder, stays where it hit, pulls everybody near and all that lies about into it, and is pressed smaller with a crunch. */
public class CubeShot extends OwnShot {
    /** Seen by the client: it has landed and pulls. */
    private static final EntityDataAccessor<Boolean> PULLS = SynchedEntityData.defineId(CubeShot.class, EntityDataSerializers.BOOLEAN);

    private int since;
    private @Nullable LivingEntity first;

    public CubeShot(EntityType<? extends CubeShot> type, Level level) {
        super(type, level);
    }

    public boolean bale() {
        return getType() == GarbageCollector.BALE.get();
    }

    public boolean pulls() {
        return entityData.get(PULLS);
    }

    public float pulling(float partial) {
        return tickCount - since + partial;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PULLS.equals(key)) since = tickCount;
    }

    private double reach(double cube) {
        return bale() ? cube * BALE_REACH : cube;
    }

    @Override
    protected double speed() {
        return CUBE_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (pulls()) {
            pull(level, owner);
            return;
        }
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, bale() ? 0.5 : 0.3);
        if (tickCount > 1) {
            GunFx.show(level, GunSprite.kit("puff", 9, bale() ? 0.8f : 0.5f).tint(0x8E7AA0).growing(1.5f), from);
            GunFx.show(level, GarbageCollector.rubbish(level.random, 11, 0.22f), from, 1, 0.15, 0.08);
        }
        if (target != null) {
            hit(owner, target, damage, Vec3.ZERO, 3);
            first = target;
            land(level, target.getBoundingBox().getCenter());
        } else if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            land(level, end.add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.35)));
        } else if (tickCount > CUBE_LIFE) {
            land(level, from);
        } else {
            setPos(to);
            setDeltaMovement(way.add(0, -CUBE_GRAVITY, 0));
        }
    }

    private void land(ServerLevel level, Vec3 at) {
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(PULLS, true);
        KitFx.sound(level, at, SoundEvents.ANVIL_PLACE, 0.5f, 0.6f);
        GunFx.sound(level, at, GarbageCollector.INHALE, bale() ? 1.4f : 1, bale() ? 0.6f : 0.9f);
        GunFx.show(level, GunSprite.kit("impact", 6, bale() ? 1.8f : 1.2f).tint(GarbageCollector.GUN.colour()).glowing(), at);
    }

    private void pull(ServerLevel level, ServerPlayer owner) {
        int left = PULL_TICKS - (tickCount - since);
        Vec3 at = position();
        double reach = reach(PULL_RADIUS);
        if (left <= 0) {
            crunch(level, owner, at);
            return;
        }
        for (LivingEntity near : around(owner, at, reach)) GarbageCollector.drag(near, at, PULL_SPEED);
        LooseHits.pull(level, at, reach, LooseHits.BLACK_HOLE, owner);
        if (left < 5) return;
        for (int i = 0; i < (bale() ? 4 : 3); i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, far = reach * (0.45 + 0.45 * level.random.nextDouble());
            Vec3 from = at.add(Math.cos(angle) * far, (level.random.nextDouble() - 0.3) * 1.6, Math.sin(angle) * far);
            GarbageCollector.suck(level, i == 0 ? GunSprite.of(GarbageCollector.GUN, "wind", 6, 1.5f).tint(0xD9C2F2).growing(0.3f) : GarbageCollector.rubbish(level.random, 6, 0.32f), from, at, 6);
        }
        if (left % 5 == 0) GunFx.show(level, GunSprite.kit("ring", 6, (float) reach * 1.5f).tint(GarbageCollector.GUN.colour()).growing(0.15f).onFloor(), BigFx.floor(level, at, 3, this).add(0, 0.1, 0));
    }

    private void crunch(ServerLevel level, ServerPlayer owner, Vec3 at) {
        for (LivingEntity near : around(owner, at, reach(CRUNCH_RADIUS))) if (near != first) splash(owner, near, damage * CRUNCH, Vec3.ZERO);
        Push.blast(level, at, reach(CRUNCH_RADIUS), LooseHits.DUCK, owner);
        GunFx.sound(level, at, GarbageCollector.CRUNCH, bale() ? 1.3f : 0.9f, bale() ? 0.7f : 1.1f);
        GunFx.show(level, GunSprite.of(GarbageCollector.GUN, "crunch", 9, bale() ? 4.2f : 2.6f), at);
        for (int i = 0; i < (bale() ? 14 : 8); i++) GunFx.show(level, GarbageCollector.rubbish(level.random, 16, 0.3f), at, 1, 0.3, 0.3);
        if (bale()) GunFx.shake(owner, GarbageCollector.GUN.tier(), 0.8f);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PULLS, false);
    }
}
