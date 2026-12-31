package com.killclaude.combat.gun.own.popupblocker;

import static com.killclaude.combat.gun.own.popupblocker.PopupBlockerTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.Push;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Pop-Up Blocker: a window that sticks to the enemy it hits. The fifth on one enemy closes them all with a bang. Whose they are doesn't
 * matter, so two players with this gun fill an enemy together.
 */
public class WindowShot extends OwnShot {
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(WindowShot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> SLOT = SynchedEntityData.defineId(WindowShot.class, EntityDataSerializers.BYTE);

    private int until;

    public WindowShot(EntityType<? extends WindowShot> type, Level level) {
        super(type, level);
    }

    /** Entity id of whom it sticks to, or -1; both sides. */
    public int target() {
        return entityData.get(TARGET);
    }

    /** Which of the places on them it has, from 0; both sides. */
    public int slot() {
        return entityData.get(SLOT);
    }

    /** The windows that stick to somebody. */
    public static List<WindowShot> on(LivingEntity target) {
        return target.level().getEntitiesOfClass(WindowShot.class, target.getBoundingBox().inflate(4), w -> w.isAlive() && w.target() == target.getId());
    }

    @Override
    protected double speed() {
        return WINDOW_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (target() >= 0) {
            Entity on = level.getEntity(target());
            if (on == null || !on.isAlive() || tickCount > until) {
                GunFx.show(level, GunSprite.kit("puff", 6, 0.35f).tint(0xC8D8F0), position());
                discard();
            } else {
                setPos(on.getBoundingBox().getCenter());
            }
            return;
        }
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, WINDOW_HALF);
        if (target != null) {
            land(level, owner, target, way.normalize());
        } else if (wall != null || tickCount > WINDOW_LIFE) {
            if (wall != null) LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            GunFx.show(level, GunSprite.of(PopupBlocker.GUN, "shard", 6, 0.25f), end.subtract(way.normalize().scale(0.15)), 3, 0.1, 0.08);
            KitFx.sound(level, end, SoundEvents.UI_BUTTON_CLICK.value(), 0.2f, 1.6f);
            discard();
        } else {
            setPos(to);
        }
    }

    private void land(ServerLevel level, ServerPlayer owner, LivingEntity target, Vec3 way) {
        hit(owner, target, damage, way.multiply(1, 0, 1).scale(WINDOW_PUSH), 1);
        List<WindowShot> open = on(target);
        if (!target.isAlive()) {
            discard();
        } else if (open.size() + 1 >= WINDOWS) {
            open.forEach(Entity::discard);
            discard();
            closeAll(level, owner, target);
        } else {
            entityData.set(SLOT, free(open));
            entityData.set(TARGET, target.getId());
            setDeltaMovement(Vec3.ZERO);
            setPos(target.getBoundingBox().getCenter());
            until = tickCount + WINDOW_STAYS;
            open.forEach(w -> w.until = w.tickCount + WINDOW_STAYS);
            KitFx.sound(level, position(), PopupBlocker.OPEN.get(), 0.7f, 0.8f + 0.15f * open.size());
            // It opens: a frame that swells out from where it stuck.
            GunFx.show(level, GunSprite.kit("ring", 5, 0.35f).growing(2.2f).tint(0x6AB4FF), position().subtract(way.scale(target.getBbWidth() / 2 + 0.2)));
        }
    }

    private static byte free(List<WindowShot> open) {
        for (byte slot = 0; slot < WINDOWS; slot++) {
            byte s = slot;
            if (open.stream().noneMatch(w -> w.slot() == s)) return slot;
        }
        return 0;
    }

    /** The bang. It hits the one they were on too. */
    private void closeAll(ServerLevel level, ServerPlayer owner, LivingEntity target) {
        Vec3 at = target.getBoundingBox().getCenter();
        for (LivingEntity near : around(owner, at, WINDOW_RADIUS)) splash(owner, near, damage * WINDOW_BANG, Vec3.ZERO);
        Push.blast(level, at, WINDOW_RADIUS, LooseHits.WINDOWS, owner);
        KitFx.sound(level, at, PopupBlocker.CLOSE.get(), 1, 1);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.4f);
        // Blocked: the red cross stamps over them, and the windows fly apart.
        Vec3 before = at.subtract(owner.getLookAngle().scale(target.getBbWidth() / 2 + 0.45));
        GunFx.show(level, GunSprite.of(PopupBlocker.GUN, "blocked", 12, 0.75f).growing(1.5f), before);
        GunFx.show(level, GunSprite.kit("ring", 8, 0.8f).growing((float) (WINDOW_RADIUS * 2 / 0.8)).tint(PopupBlocker.GUN.colour()).glowing(), at);
        GunFx.show(level, GunSprite.of(PopupBlocker.GUN, "shard", 14, 0.45f), at, 18, 0.45, 0.2);
        GunFx.show(level, GunSprite.kit("puff", 9, 0.9f).tint(0xD8E6F8).growing(1.6f), at, 3, 0.4, 0.02);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TARGET, -1);
        builder.define(SLOT, (byte) 0);
    }
}
