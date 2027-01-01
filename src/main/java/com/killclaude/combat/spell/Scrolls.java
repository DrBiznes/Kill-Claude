package com.killclaude.combat.spell;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the scrolls do (docs/MAGIC.md §2). Server thread only. */
public final class Scrolls {
    private Scrolls() {}

    /** Our blank (COMBAT §2.6): every enemy projectile in range is deleted, nearby enemies pushed back. */
    public static int interrupt(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Entity> shots = enemyProjectiles(level, p.position(), SpellTuning.INTERRUPT_RANGE);
        for (Entity e : shots) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY(), e.getZ(), 3, 0.05, 0.05, 0.05, 0.05);
            e.discard();
        }
        push(p, SpellTuning.INTERRUPT_PUSH_RANGE, 0.9);
        fx(level, Shape.RING, School.LIGHT, p, p.position().add(0, 0.15, 0), Vec3.ZERO, 14, 0);
        KitFx.sound(p, SoundEvents.BEACON_DEACTIVATE, 1.0f, 1.6f);
        return shots.size();
    }

    /** A wall of light across the player's view, a few blocks ahead. No enemy shot comes through, and whoever walks through is burned. */
    public static void firewall(ServerPlayer p, ResourceLocation source, int width, int ticks, double damage) {
        ServerLevel level = p.serverLevel();
        Vec3 fwd = KitTargeting.horizontalLook(p), side = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 mid = floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), fwd.scale(SpellTuning.FIREWALL_DISTANCE)));
        // Not into a wall at either end.
        Vec3 up = new Vec3(0, 0.6, 0), a = beside(p, mid.add(up), side.scale(-width / 2.0)).subtract(up), b = beside(p, mid.add(up), side.scale(width / 2.0)).subtract(up);
        double height = SpellTuning.FIREWALL_HEIGHT;
        fx(level, Shape.WALL, School.LIGHT, p, a, b, height, ticks);
        KitFx.sound(level, mid, SoundEvents.BEACON_ACTIVATE, 1.2f, 1.5f);
        KitFx.sound(level, mid, SoundEvents.BLAZE_SHOOT, 0.8f, 0.7f);
        AABB near = new AABB(a, b).inflate(4).expandTowards(0, height, 0);
        DelayedHits.repeat(1, ticks, i -> {
            if (gone(p, level)) return false;
            for (Entity shot : level.getEntities((Entity) null, near, e -> e instanceof KcEnemyProjectile && e.isAlive())) {
                if (!crosses(shot, a, b, fwd, height)) continue;
                fx(level, Shape.HIT, School.LIGHT, p, shot.position(), fwd.scale(-1), 0.5, 0);
                KitFx.sound(level, shot.position(), SoundEvents.FIRE_EXTINGUISH, 0.3f, 1.8f);
                shot.discard();
            }
            if (i % SpellTuning.FIREWALL_DAMAGE_EVERY == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, near, e -> KitTargeting.isValidTarget(p, e))) {
                    if (between(center(e), a, b, height) && Math.abs(center(e).subtract(a).dot(fwd)) < 0.5 + e.getBbWidth() / 2) areaHit(p, e, source, damage, Vec3.ZERO, 1, 0.3);
                }
            }
            if (i % 30 == 29) KitFx.sound(level, mid, SoundEvents.BEACON_AMBIENT, 0.8f, 1.8f);
            return true;
        });
        DelayedHits.later(ticks, () -> KitFx.sound(level, mid, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.6f));
    }

    /** Whether something is in the wall, or was on its other side a tick ago or will be in a tick. */
    private static boolean crosses(Entity shot, Vec3 a, Vec3 b, Vec3 across, double height) {
        Vec3 at = shot.position();
        double off = at.subtract(a).dot(across);
        double step = Math.abs(shot.getDeltaMovement().dot(across));
        return Math.abs(off) <= Math.max(0.5, step) && between(at, a, b, height);
    }

    /** Whether it is no further out than either end of the wall, and no higher. */
    private static boolean between(Vec3 at, Vec3 a, Vec3 b, double height) {
        Vec3 along = b.subtract(a);
        double part = at.subtract(a).multiply(1, 0, 1).dot(along) / along.lengthSqr(), y = at.y - Mth.lerp(Mth.clamp(part, 0, 1), a.y, b.y);
        return part >= 0 && part <= 1 && y > -0.5 && y < height + 0.3;
    }

    /** Meteor Shower: rock after rock, each near where you look by then. */
    public static void meteorShower(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.4, SpellTuning.SHOWER_ROCKS * SpellTuning.SHOWER_EVERY);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 1, 0.8f);
        DelayedHits.repeat(SpellTuning.SHOWER_EVERY, SpellTuning.SHOWER_ROCKS, i -> {
            if (gone(p, level)) return false;
            Vec3 aimed = aim(p, SpellTuning.AIM_RANGE);
            // The first is for what you look at; the others spread out evenly round it.
            double turn = i * 2.4, out = SpellTuning.SHOWER_SPREAD * Math.sqrt(i / (double) SpellTuning.SHOWER_ROCKS);
            Vec3 off = new Vec3(Math.cos(turn) * out, 0, Math.sin(turn) * out);
            Vec3 at = clear(level, p, aimed.add(0, 0.5, 0), aimed.add(off).add(0, 0.5, 0)) ? aimed.add(off) : aimed;
            meteor(p, floorUnder(level, p, at), SpellModule.SCROLL_OF_METEOR_SHOWER.getId(), SpellTuning.SHOWER_RADIUS, SpellTuning.SHOWER_DAMAGE, 0.6f);
            return true;
        });
    }

    private static void push(ServerPlayer p, double range, double strength) {
        Push.blast(p.serverLevel(), p.position().add(0, 0.9, 0), range, LooseHits.PULSE, p);
        for (LivingEntity e : enemiesNear(p, p.position(), range)) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
            Vec3 dir = away.lengthSqr() > 1e-4 ? away.normalize() : new Vec3(1, 0, 0);
            e.push(dir.x * strength, 0.35, dir.z * strength);
            e.hurtMarked = true;
        }
    }
}
