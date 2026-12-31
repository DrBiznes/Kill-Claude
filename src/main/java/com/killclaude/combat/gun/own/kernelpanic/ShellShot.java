package com.killclaude.combat.gun.own.kernelpanic;

import static com.killclaude.combat.gun.own.kernelpanic.KernelPanicTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.physics.Push;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Kernel Panic: a shell in an arc that goes off where it lands, throws everybody up, stays there, and goes off again, harder and wider. */
public class ShellShot extends OwnShot {
    /** Seen by the client: it lies where it landed and waits for its second blast. */
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(ShellShot.class, EntityDataSerializers.BOOLEAN);

    private int again;

    public ShellShot(EntityType<? extends ShellShot> type, Level level) {
        super(type, level);
    }

    public boolean down() {
        return entityData.get(DOWN);
    }

    @Override
    protected double speed() {
        return PANIC_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (down()) {
            int left = again - tickCount;
            // It counts down, higher each time.
            if (left > 0 && left % 3 == 0) GunFx.sound(level, position(), KernelPanic.COUNT, 0.8f, 1.9f - 1.2f * left / PANIC_GAP);
            if (left <= 0) second(level, owner);
            return;
        }
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, 0.2);
        if (target != null) {
            first(level, owner, target.getBoundingBox().inflate(0.2).clip(from, end).orElse(from), target);
        } else if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            first(level, owner, end.add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.2)), null);
        } else if (tickCount > PANIC_LIFE) {
            first(level, owner, from, null);
        } else {
            setPos(to);
            setDeltaMovement(way.add(0, -PANIC_GRAVITY, 0));
        }
    }

    private void first(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity met) {
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(DOWN, true);
        again = tickCount + PANIC_GAP;
        Vec3 up = new Vec3(0, PANIC_LIFT, 0);
        if (met != null) hit(owner, met, damage, up, 2);
        for (LivingEntity near : around(owner, at, PANIC_RADIUS)) if (near != met) splash(owner, near, damage, up);
        Push.blast(level, at, PANIC_RADIUS, LooseHits.DUCK, owner);
        // The crash: blocks of blue come off, and a ring on the floor closes in on the shell until it goes again, so one sees when and how far.
        GunFx.sound(level, at, KernelPanic.CRASH, 1, 1);
        GunFx.show(level, GunSprite.kit("star", 7, (float) PANIC_RADIUS * 0.8f).tint(0x4C8CFF).growing(1.5f).glowing(), at.add(0, 0.2, 0));
        GunFx.show(level, GunSprite.kit("puff", 9, 1.2f).tint(0x1E2A52).growing(1.7f), at, 4, 0.5, 0.03);
        GunFx.show(level, GunSprite.of(KernelPanic.GUN, "glitch", 9, 0.4f), at, 14, 0.5, 0.16);
        Vec3 floor = BigFx.floor(level, at, 3, this).add(0, 0.08, 0);
        GunFx.show(level, GunSprite.kit("ring", PANIC_GAP, (float) PANIC_AGAIN_RADIUS * 2).growing(0.12f).tint(0x3A78FF).onFloor(), floor);
        GunFx.shake(owner, KernelPanic.GUN.tier(), 0.35f);
    }

    private void second(ServerLevel level, ServerPlayer owner) {
        Vec3 at = position();
        for (LivingEntity near : around(owner, at, PANIC_AGAIN_RADIUS)) {
            Vec3 away = near.getBoundingBox().getCenter().subtract(at).multiply(1, 0, 1);
            splash(owner, near, damage * PANIC_AGAIN, away.lengthSqr() < 1e-4 ? Vec3.ZERO : away.normalize().scale(PANIC_PUSH));
        }
        Push.blast(level, at, PANIC_AGAIN_RADIUS, LooseHits.GRENADE, owner);
        GunFx.sound(level, at, KernelPanic.REBOOT, 1.4f, 1);
        GunFx.sound(level, at, KernelPanic.CRASH, 1.2f, 0.6f);
        // The big one: the whole blue screen stands up for a moment and falls apart, with a wave over the floor.
        float wide = (float) PANIC_AGAIN_RADIUS;
        Vec3 floor = BigFx.floor(level, at, 3, this).add(0, 0.1, 0);
        GunFx.show(level, GunSprite.kit("ring", 9, 1).growing(wide * 2).tint(0x3A78FF).onFloor(), floor);
        GunFx.show(level, GunSprite.kit("ring", 11, 0.6f).growing(wide * 3).tint(0xBFD8FF).onFloor().glowing(), floor.add(0, 0.05, 0));
        GunFx.show(level, GunSprite.kit("flash", 5, wide * 0.8f).growing(1.6f).tint(0x78A8FF).glowing(), at.add(0, 0.4, 0));
        GunFx.show(level, GunSprite.of(KernelPanic.GUN, "bsod", 11, 1.15f).growing(1.2f), at.add(0, 1.8, 0));
        GunFx.show(level, GunSprite.of(KernelPanic.GUN, "glitch", 13, 0.35f), at.add(0, 0.5, 0), 26, 1.1, 0.18);
        GunFx.show(level, GunSprite.kit("puff", 11, 1.1f).tint(0x161E3C).growing(1.6f), at, 5, 1.1, 0.03);
        GunFx.shake(owner, KernelPanic.GUN.tier(), 1);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOWN, false);
    }
}
