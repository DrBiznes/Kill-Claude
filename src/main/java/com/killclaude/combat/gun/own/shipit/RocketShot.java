package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Ship It: a rocket that gets faster as it goes and takes a whole corner of the room with it. Out of the blast come the hotfixes ({@link HotfixShot}), and after every fourth
 * a whole container ({@link ContainerShot}). */
public class RocketShot extends OwnShot {
    private static final GunSprite SMOKE = GunSprite.kit("puff", 10, 0.4f).growing(1.6f).tint(0xD8CABA), TRAIL = GunSprite.kit("puff", 13, 0.35f).growing(2).tint(0xB8A698),
            FIRE = GunSprite.of(ShipIt.GUN, "flash", 5, 0.7f);
    private static final EntityDataAccessor<Boolean> BIG = SynchedEntityData.defineId(RocketShot.class, EntityDataSerializers.BOOLEAN);

    public RocketShot(EntityType<? extends RocketShot> type, Level level) {
        super(type, level);
    }

    /** Whether the container comes after it; both sides. */
    public boolean big() {
        return entityData.get(BIG);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BIG, false);
    }

    @Override
    protected boolean joins(ServerPlayer owner) {
        entityData.set(BIG, Charge.add(owner, ShipIt.GUN));
        ServerLevel level = owner.serverLevel();
        Vec3 muzzle = GunFx.muzzle(owner), way = getDeltaMovement().normalize(), side = way.cross(new Vec3(0, 1, 0));
        GunFx.shake(owner, ShipIt.GUN.tier(), big() ? 1 : 0.65f);
        GunFx.sound(level, muzzle, ShipIt.LAUNCH, 1.2f, big() ? 0.8f : 1);
        GunFx.sound(level, muzzle, ShipIt.BUTTON, 1, 1);
        // Dust off the floor all round the shooter, more to the back. Never at the muzzle: there it would stand in front of the eyes.
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            Vec3 out = side.scale(Math.cos(a)).add(way.multiply(1, 0, 1).normalize().scale(Math.sin(a))).scale(0.17).subtract(way.multiply(1, 0, 1).scale(0.07));
            GunFx.fly(level, SMOKE, owner.position().add(out.scale(3)).add(0, 0.15, 0), out);
        }
        return true;
    }

    @Override
    protected double speed() {
        return SHIP_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement();
        way = way.normalize().scale(Math.min(SHIP_TOP_SPEED, way.length() * SHIP_FASTER));
        Vec3 to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, 0.3);
        if (target != null) {
            blast(level, owner, target.getBoundingBox().inflate(0.3).clip(from, end).orElse(from), target);
            return;
        }
        if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            blast(level, owner, end.add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.3)), null);
            return;
        }
        setPos(to);
        setDeltaMovement(way);
        Vec3 tail = from.subtract(way.normalize().scale(0.5));
        // It starts at the eye: its fire only once it is away from there.
        if (tickCount > 3) {
            GunFx.show(level, FIRE, tail);
            GunFx.show(level, TRAIL, tail, 2, 0.08, 0.02);
        }
        if (tickCount > SHIP_LIFE) blast(level, owner, to, null);
    }

    private void blast(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity met) {
        if (met != null) hit(owner, met, damage, away(at, met), 3);
        for (LivingEntity near : around(owner, at, SHIP_RADIUS)) {
            if (near != met) splash(owner, near, damage * share(Math.sqrt(near.getBoundingBox().distanceToSqr(at))), away(at, near));
        }
        Push.blast(level, at, SHIP_RADIUS, LooseHits.GRENADE, owner);
        boom(level, owner, at);

        Vec3 floor = BigFx.floor(level, at, 6, this);
        if (big()) ShipIt.CONTAINER.shoot(owner, gun, damage * SHIP_CONTAINER, floor, new Vec3(1, 0, 0));

        List<Mob> wanted = level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(SHIP_HOTFIX_RANGE),
                e -> KitTargeting.isValidTarget(owner, e) && e.getBoundingBox().getCenter().distanceTo(at) <= SHIP_HOTFIX_RANGE);
        wanted.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        for (int i = 0; i < SHIP_HOTFIXES; i++) {
            // Up and out first, each its own way, so that they are seen before they arrive.
            double a = i * Math.PI * 2 / SHIP_HOTFIXES + tickCount;
            Vec3 out = new Vec3(Math.cos(a) * 0.7, 1, Math.sin(a) * 0.7);
            if (ShipIt.HOTFIX.shoot(owner, gun, damage * SHIP_HOTFIX, at.add(0, 0.5, 0), out) instanceof HotfixShot hotfix) {
                hotfix.seek(wanted.isEmpty() ? null : wanted.get(i % wanted.size()), 5 + i * 2);
            }
        }
        discard();
    }

    private void boom(ServerLevel level, ServerPlayer owner, Vec3 at) {
        GunFx.sound(level, at, ShipIt.BLAST, 1.8f, 0.8f);
        GunFx.shake(owner, ShipIt.GUN.tier(), 0.5f);
        GunFx.show(level, GunSprite.of(ShipIt.GUN, "boom", 10, 3.6f).growing(1.3f), at.add(0, 0.4, 0));
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 0.4 + tickCount;
            GunFx.show(level, GunSprite.of(ShipIt.GUN, "boom", 7 + i, 1.5f), at.add(Math.cos(a) * 1.9, 0.5 + i % 3 * 0.5, Math.sin(a) * 1.9));
        }
        GunFx.show(level, GunSprite.kit("puff", 14, 1).growing(1.6f).tint(0x6E5E58), at.add(0, 1, 0), 4, 0.8, 0.1);
        GunFx.show(level, GunSprite.of(ShipIt.GUN, "peanut", 34, 0.16f), at, 30, 0.5, 0.45);
        GunFx.show(level, GunSprite.kit("ring", 8, 1.5f).growing((float) (SHIP_RADIUS * 2 / 1.5)).tint(ShipIt.GUN.colour()).onFloor(), BigFx.floor(level, at, 4, this).add(0, 0.12, 0));
        GunFx.tell(owner, ShipIt.GUN, ShipIt.PLANKS, at, at, 1, null);
    }

    /** How much of the blast arrives so far from it. */
    public static double share(double distance) {
        return Mth.clampedMap(distance, SHIP_FULL, SHIP_RADIUS, 1, SHIP_EDGE);
    }

    private static Vec3 away(Vec3 from, LivingEntity target) {
        Vec3 way = target.getBoundingBox().getCenter().subtract(from).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(SHIP_PUSH).add(0, 0.25, 0);
    }
}
