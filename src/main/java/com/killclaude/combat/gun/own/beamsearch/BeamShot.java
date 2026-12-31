package com.killclaude.combat.gun.own.beamsearch;

import static com.killclaude.combat.gun.own.beamsearch.BeamSearchTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Beam Search: light, not a thing that flies. Each round is a pulse along the line of sight that arrives at once, and from whom it hits it forks to
 * the nearest others. One of these stays with its shooter as long as the pulses come, so that the client has something to draw the beam from:
 * it draws it along its shooter's own eyes, which is smoother than anything the server could send.
 */
public class BeamShot extends OwnShot {
    private static final Map<UUID, BeamShot> LIVE = new HashMap<>();

    private int fed;

    public BeamShot(EntityType<? extends BeamShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return 1;
    }

    @Override
    protected boolean joins(ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement().normalize();
        BeamShot live = LIVE.get(owner.getUUID());
        boolean first = live == null || live.isRemoved() || live.level() != owner.level();
        if (first) {
            live = this;
            LIVE.put(owner.getUUID(), this);
            setPos(owner.getEyePosition());
            setDeltaMovement(Vec3.ZERO);
        }
        live.pulse((ServerLevel) owner.level(), owner, gun, damage, from, way);
        return first;
    }

    private void pulse(ServerLevel level, ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way) {
        this.gun = gun;
        this.damage = damage;
        fed = tickCount;
        Vec3 to = from.add(way.scale(BEAM_RANGE));
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, BEAM_WIDE);
        if (target == null) {
            if (wall != null) {
                LooseHits.shot(level, wall, way, LooseHits.BEAM, owner);
                KitFx.particles(level, KitFx.TEAL, end, 2, 0.08, 0.02);
            }
            return;
        }
        Vec3 middle = target.getBoundingBox().getCenter();
        Vec3 at = target.getBoundingBox().inflate(BEAM_WIDE).clip(from, end).orElse(middle);
        hit(owner, target, damage, Vec3.ZERO, 0);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 3, 0.1, 0.02);
        around(owner, middle, BEAM_FORK_RANGE).stream().filter(e -> e != target).sorted(Comparator.comparingDouble(e -> e.distanceToSqr(middle))).limit(BEAM_FORKS).forEach(near -> {
            Vec3 there = near.getBoundingBox().getCenter();
            splash(owner, near, damage * BEAM_FORK, Vec3.ZERO);
            BigFx.line(level, middle, there, KitFx.TEAL, 0.45);
            KitFx.particles(level, KitFx.TEAL_BIG, there, 2, 0.1, 0.02);
        });
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        setPos(owner.getEyePosition());
        if (tickCount - fed > BEAM_LINGER) discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        LIVE.values().remove(this);
    }
}
