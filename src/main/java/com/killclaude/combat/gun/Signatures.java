package com.killclaude.combat.gun;

import static com.killclaude.combat.gun.own.ShotMath.enemiesNear;
import static com.killclaude.combat.gun.own.ShotMath.secondary;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.modifier.ModifierItem;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/** The one trick that sits on an Iron's Arms frame: Hot Path's fire. Every other gun with a trick of its own is a gun of ours by now ({@code combat/gun/own}). */
public final class Signatures {
    private Signatures() {}

    /** Hits burn, and what dies burning flares and lights its neighbours. */
    public static final DeferredItem<ModifierItem> WILDFIRE = OwnModifiers.register("wildfire", c -> c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Ignite()));

    static void init(IEventBus gameBus) {
        gameBus.addListener((ServerStoppedEvent event) -> BURNING.clear());
    }

    private static final class Burn {
        long until;
        boolean flared;
    }

    /** Keyed by the entity itself, so nothing outlives its target by more than one burn tick. */
    private static final Map<LivingEntity, Burn> BURNING = new HashMap<>();

    public static boolean isBurning(LivingEntity target) {
        return BURNING.containsKey(target);
    }

    private static void ignite(LivingEntity attacker, LivingEntity target) {
        long until = target.level().getGameTime() + OwnTuning.BURN_TICKS;
        Burn running = BURNING.get(target);
        if (running != null) {
            running.until = until;
            return;
        }
        Burn burn = new Burn();
        burn.until = until;
        BURNING.put(target, burn);
        DelayedHits.repeat(OwnTuning.BURN_EVERY, 1000, i -> {
            boolean gone = target.isRemoved() && !target.isDeadOrDying();
            if (gone || burn.flared || !attacker.isAlive() || attacker.level() != target.level() || target.level().getGameTime() > burn.until) {
                BURNING.remove(target, burn);
                return false;
            }
            if (target.isAlive()) {
                Vec3 middle = target.getBoundingBox().getCenter();
                KitFx.particles((ServerLevel) target.level(), ParticleTypes.SOUL_FIRE_FLAME, middle, 5, target.getBbWidth() * 0.4, 0.02);
                secondary(attacker, target, "wildfire_burn", DamageEvent.Kind.STATUS, OwnTuning.BURN_DAMAGE);
            }
            if (target.isAlive()) return true;
            flare(attacker, target, burn);
            return false;
        });
    }

    /** Once per target: teal fire bursts out of it and lights everyone near. Their own deaths flare later, so a pack goes up in a chain. */
    private static void flare(LivingEntity attacker, LivingEntity target, Burn burn) {
        if (burn.flared) return;
        burn.flared = true;
        BURNING.remove(target, burn);
        ServerLevel level = (ServerLevel) target.level();
        Vec3 at = target.getBoundingBox().getCenter();
        KitFx.particles(level, ParticleTypes.SOUL_FIRE_FLAME, at, 40, 0.3, 0.16);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 14, 0.7, 0.05);
        KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.9f, 0.8f + level.random.nextFloat() * 0.3f);
        for (LivingEntity near : enemiesNear(attacker, at, OwnTuning.FLARE_RADIUS)) {
            if (near == target) continue;
            ignite(attacker, near);
            secondary(attacker, near, "wildfire_flare", DamageEvent.Kind.AREA, OwnTuning.FLARE_DAMAGE);
        }
    }

    private record Ignite() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity target) || !KitTargeting.isValidTarget(shooter, target) && target.isAlive()) return;
            ignite(shooter, target);
            Burn burn = BURNING.get(target);
            if (target.isDeadOrDying() && burn != null) flare(shooter, target, burn);
        }
    }
}
