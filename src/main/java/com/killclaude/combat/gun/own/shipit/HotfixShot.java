package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What comes out of Ship It's blast: a parcel with a rocket on it that goes up and out, then turns to the enemy it was given and gets there. With nobody to go to it pops in the air. */
public class HotfixShot extends OwnShot {
    private static final GunSprite TRAIL = GunSprite.kit("puff", 9, 0.22f).growing(1.8f).tint(0xF2B27A);

    private @Nullable LivingEntity target;
    private int after = 5;

    public HotfixShot(EntityType<? extends HotfixShot> type, Level level) {
        super(type, level);
    }

    /** @param after ticks it flies its own way first */
    void seek(@Nullable LivingEntity target, int after) {
        this.target = target;
        this.after = after;
    }

    @Override
    protected double speed() {
        return HOTFIX_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement();
        boolean out = tickCount <= after;
        if (out) {
            way = way.scale(0.9);
            // It was born inside the blast: nothing stops it yet but a wall, which sends it back.
            if (wall(from, from.add(way)) != null) way = way.reverse();
        } else if (target != null && KitTargeting.isValidTarget(owner, target)) {
            Vec3 wants = target.getBoundingBox().getCenter().subtract(from).normalize().scale(HOTFIX_SPEED * (1 + (tickCount - after) * 0.06));
            way = way.lerp(wants, Math.min(1, 0.15 + (tickCount - after) * 0.06));
        }
        Vec3 to = from.add(way);
        if (!out) {
            var wall = wall(from, to);
            Vec3 end = wall == null ? to : world(wall);
            LivingEntity met = struck(owner, from, end, 0.35);
            if (met != null || wall != null || tickCount > HOTFIX_LIFE || target == null && tickCount > after + 6) {
                pop(level, owner, met == null ? end : met.getBoundingBox().getCenter(), met);
                return;
            }
        }
        setPos(to);
        setDeltaMovement(way);
        GunFx.show(level, TRAIL, from);
    }

    private void pop(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity met) {
        if (met != null) splash(owner, met, damage, getDeltaMovement().multiply(1, 0, 1).normalize().scale(0.2));
        GunFx.sound(level, at, ShipIt.POP, 0.7f, 0.9f + level.random.nextFloat() * 0.4f);
        GunFx.show(level, GunSprite.of(ShipIt.GUN, "boom", 8, 1.3f), at);
        GunFx.show(level, GunSprite.of(ShipIt.GUN, "peanut", 18, 0.12f), at, 6, 0.15, 0.25);
        discard();
    }
}
