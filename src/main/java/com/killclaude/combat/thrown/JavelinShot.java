package com.killclaude.combat.thrown;

import static com.killclaude.combat.thrown.ThrownTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Throw Exception's javelin. One that was aimed to the end goes through everybody in its way. In a wall it stands for a moment, and then it is gone. */
public class JavelinShot extends OwnShot {
    private final Set<Integer> hit = new HashSet<>();
    private int gone = 200;
    private boolean stuck;

    public JavelinShot(EntityType<? extends JavelinShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return JAVELIN_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (tickCount >= gone) {
            KitFx.particles(level, KitFx.TEAL_SMALL, position(), 10, 0.3, 0.02);
            discard();
            return;
        }
        if (stuck) return;
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        boolean full = damage >= JAVELIN_FULL_DAMAGE - 0.01;
        List<LivingEntity> met = crossed(owner, from, end, JAVELIN_WIDE).stream().filter(e -> !hit.contains(e.getId())).sorted(Comparator.comparingDouble(e -> e.distanceToSqr(from))).toList();
        for (LivingEntity target : met) {
            hit.add(target.getId());
            hit(owner, target, damage, way.multiply(1, 0, 1).normalize().scale(full ? 0.7 : 0.3).add(0, 0.1, 0), full ? 5 : 2);
            Vec3 at = target.getBoundingBox().getCenter();
            KitFx.sound(level, at, SoundEvents.TRIDENT_HIT, full ? 1 : 0.7f, full ? 0.8f : 1.2f);
            KitFx.particles(level, ParticleTypes.CRIT, at, full ? 14 : 6, 0.2, 0.4);
            if (!full) {
                discard();
                return;
            }
        }
        if (full) for (double d = 0; d < 1; d += 0.2) KitFx.particles(level, KitFx.TEAL_SMALL, from.lerp(end, d), 1, 0.02, 0);
        if (wall == null) {
            setPos(to);
            setDeltaMovement(way.add(0, -JAVELIN_GRAVITY, 0));
            return;
        }
        setPos(end.subtract(way.normalize().scale(0.6)));
        boolean loose = LooseHits.shot(level, wall, way, full ? LooseHits.JAVELIN : LooseHits.byDamage(damage), owner);
        KitFx.sound(level, end, SoundEvents.TRIDENT_HIT_GROUND, 0.8f, 1.1f);
        stuck = true;
        gone = tickCount + (loose || SableBridge.bodyAt(level, wall.getBlockPos()) != null ? 1 : JAVELIN_STAYS);
    }
}
