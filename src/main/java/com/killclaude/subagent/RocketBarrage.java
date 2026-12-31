package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.ranch.Sheet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Rocket's ability: it plants itself in mid air, and a pod far too big for it empties twelve homing rockets, the first at what its owner's
 * crosshair is on and the others each at another enemy. The recoil flings it back. What a rocket does is in {@link RocketEntity}.
 */
final class RocketBarrage implements Ability {
    static final int WAIT = 900, COUNT = 12, GAP = 2, LIFE = 80;
    /** The lid flips up, and after the last one it tumbles. */
    private static final int WINDUP = 8, TUMBLE = 12;
    static final double RANGE = 24, DAMAGE = 8, SPLASH = 3, BLAST = 2, PROC = 0.35, SPLASH_PROC = 0.1;
    /** Blocks a tick, and how hard it turns each tick (0..1): little at first, so that they spread, and then more. */
    static final double SPEED = 0.6, TURN = 0.12, TURN_MORE = 0.02, TURN_MOST = 0.5;
    private static final double RECOIL = 2.5;

    private final List<LivingEntity> targets = new ArrayList<>();
    private int ticks, sent;
    private Vec3 hold = Vec3.ZERO;
    private Sheet has = Sheet.NONE;

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        LivingEntity first = Targets.aimedOrNear(owner, RANGE);
        if (first == null) return false;
        this.has = has;
        targets.clear();
        targets.add(first);
        Targets.near(owner, first.position(), RANGE).stream().filter(e -> e != first)
                .sorted(Comparator.comparingDouble(first::distanceToSqr)).limit(COUNT - 1).forEach(targets::add);
        ticks = sent = 0;
        hold = pet.position();
        pet.play("rocket");
        pet.chirp(1.2f);
        KitFx.sound(pet, SoundEvents.IRON_TRAPDOOR_OPEN, 0.8f, 1.5f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ticks++;
        LivingEntity target = targets.get(sent % targets.size());
        // Whoever is gone by now leaves their rocket to the first, and it finds its own way if that one is gone too.
        if (!target.isAlive()) target = targets.getFirst();
        pet.face(target.position());
        if (ticks < WINDUP) {
            // If it cannot see its enemy from here, it comes in to its owner's side first.
            if (!pet.sees(target)) {
                pet.tight(true);
                pet.errand(null);
                hold = pet.position();
            } else {
                if (hold.distanceToSqr(pet.position()) > 4) hold = pet.position();
                pet.errand(middle(pet, hold));
            }
            return true;
        }
        if (ticks == WINDUP) {
            hold = recoil(pet, target);
            pet.errand(middle(pet, hold));
        }
        if (sent < COUNT) {
            if ((ticks - WINDUP) % GAP != 0) return true;
            launch(pet, owner, target);
            sent++;
            return true;
        }
        if (ticks < WINDUP + COUNT * GAP + TUMBLE) return true;
        pet.errand(null);
        pet.tight(false);
        return false;
    }

    /** {@link SubagentEntity#errand} asks for where its middle is to be. */
    private static Vec3 middle(SubagentEntity pet, Vec3 feet) {
        return feet.add(0, pet.getBbHeight() / 2, 0);
    }

    /** Back and a little up, away from what it shoots at, and not into a wall. */
    private static Vec3 recoil(SubagentEntity pet, LivingEntity target) {
        Vec3 from = pet.position(), away = from.subtract(target.position()).multiply(1, 0, 1).normalize();
        Vec3 to = from.add(away.scale(RECOIL)).add(0, 0.5, 0);
        BlockHitResult wall = pet.level().clip(new ClipContext(from.add(0, 0.35, 0), to.add(0, 0.35, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pet));
        return wall.getType() == HitResult.Type.MISS ? to : from.lerp(to, Math.max(0, wall.getLocation().distanceTo(from) - 0.5) / RECOIL);
    }

    private void launch(SubagentEntity pet, ServerPlayer owner, LivingEntity target) {
        Vec3 way = pet.wayTo(target.getBoundingBox().getCenter());
        Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize().scale((sent % 2 == 0 ? 1 : -1) * (0.3 + 0.1 * (sent % 4)));
        // Up and out first, so that they clear the grass and whoever stands between, and fan out.
        Vec3 first = way.add(side).add(0, 0.4 + 0.1 * (sent % 3), 0).normalize();
        Vec3 muzzle = pet.muzzle(first);
        RocketEntity.launch(owner, target, muzzle, first, Shape.lookOf(pet), has);
        KitFx.particles(owner.serverLevel(), ParticleTypes.SMOKE, muzzle, 4, 0.1, 0.03);
        KitFx.sound(pet, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f, 0.9f + sent * 0.05f);
    }

    @Override
    public void drop() {
        targets.clear();
    }
}
