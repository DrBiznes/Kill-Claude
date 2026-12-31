package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.physics.Push;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A whole shipping container, after every fourth rocket. It stands where it will land from the start, and only its picture falls: a target on the floor says where.
 * It crushes whoever is under it and everybody near, stands there for half a second, and is gone.
 */
public class ContainerShot extends OwnShot {
    /** Ticks it stands there. */
    public static final int STANDS = 14;

    public ContainerShot(EntityType<? extends ContainerShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return 0;
    }

    @Override
    protected boolean joins(ServerPlayer owner) {
        GunFx.sound(owner.serverLevel(), position(), ShipIt.COMING, 1.6f, 1);
        return true;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (tickCount == SHIP_CONTAINER_FALL) land(level, owner);
        if (tickCount >= SHIP_CONTAINER_FALL + STANDS) {
            GunFx.show(level, GunSprite.of(ShipIt.GUN, "boom", 10, 3.4f), position().add(0, 1.2, 0));
            GunFx.show(level, GunSprite.kit("puff", 14, 1.1f).growing(1.6f).tint(0x8A7468), position().add(0, 1, 0), 5, 0.9, 0.1);
            GunFx.show(level, GunSprite.of(ShipIt.GUN, "peanut", 40, 0.18f), position().add(0, 1.4, 0), 40, 0.8, 0.4);
            GunFx.tell(owner, ShipIt.GUN, ShipIt.PLANKS, position().add(0, 1.2, 0), position(), 1.6f, null);
            GunFx.sound(level, position(), ShipIt.POP, 1.4f, 0.6f);
            discard();
        }
    }

    private void land(ServerLevel level, ServerPlayer owner) {
        Vec3 foot = position();
        for (LivingEntity near : around(owner, foot.add(0, 0.8, 0), SHIP_CONTAINER_RADIUS)) {
            Vec3 way = near.position().subtract(foot).multiply(1, 0, 1);
            splash(owner, near, damage, way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(0.5).add(0, 0.35, 0));
        }
        Push.blast(level, foot, SHIP_CONTAINER_RADIUS, LooseHits.GRENADE, owner);
        GunFx.sound(level, foot, ShipIt.LANDED, 1.8f, 1);
        GunFx.sound(level, foot, SoundEvents.GENERIC_EXPLODE, 1.6f, 0.55f);
        GunFx.shake(owner, ShipIt.GUN.tier(), 1);
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI / 7;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            GunFx.fly(level, GunSprite.kit("puff", 14, 0.9f).growing(1.8f).tint(i % 2 == 0 ? 0xC9B8A4 : 0x9A8878), foot.add(way.scale(1.8)).add(0, 0.4, 0), way.scale(0.34).add(0, 0.03, 0));
            BigFx.crumbs(level, foot.add(way.scale(2.4)), 8);
        }
        GunFx.show(level, GunSprite.kit("ring", 9, 2.5f).growing((float) (SHIP_CONTAINER_RADIUS * 2 / 2.5)).tint(ShipIt.GUN.colour()).onFloor(), foot.add(0, 0.12, 0));
    }
}
