package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Book of Full Attention: a thin ray while held; the great beam. */
public final class BookOfFullAttention extends TomeSpell {
    public static final int BEAM_WINDUP = 14;
    public static final int BEAM_TICKS = 60;
    public static final double BEAM_RANGE = 48;
    public static final double BEAM_HALF_WIDTH = 0.8;
    public static final int BEAM_DAMAGE_EVERY = 3;
    public static final double BEAM_DAMAGE = 5;
    public static final double BEAM_MOVE = 0.5;

    private static final ResourceLocation KEY = KcIds.id("book_of_full_attention");
    /** The thin ray held on LMB. */
    public static final int RAY_EVERY = 3;
    public static final double RAY_DAMAGE = 6;
    public static final double RAY_RANGE = 32;
    public static final double RAY_HALF_WIDTH = 0.3;
    public static final double RAY_PROC = 0.35;
    public static final int BEAM_RECHARGE = 320;

    BookOfFullAttention() {
        super("book_of_full_attention", Tier.LEGENDARY);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA, BuildTag.RAPID);
    }

    @Override
    public String about() {
        return "a thin ray of light while held, and a huge beam that follows its owner's look through everyone";
    }

    @Override
    public boolean sustains() {
        return true;
    }

    @Override
    public boolean channels() {
        return true;
    }

    @Override
    public void channel(ServerPlayer p, ItemStack stack, int ticks) {
        if ((ticks - 1) % interval(p, RAY_EVERY) == 0) ray(p);
        if (ticks % 12 == 1) Magic.cast(p);
    }

    @Override
    public int recharge() {
        return BEAM_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.25, BEAM_WINDUP + BEAM_TICKS);
        windUp(p, BEAM_WINDUP, () -> beam(p));
    }

    /** The ray waits while the great beam burns. */
    @Override
    public int bigHolds() {
        return BEAM_WINDUP + BEAM_TICKS;
    }

    @Override
    public double perSecond() {
        return perSecond(RAY_DAMAGE, RAY_EVERY, BEAM_DAMAGE * BEAM_TICKS / BEAM_DAMAGE_EVERY, BEAM_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(40, 10, 90);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {RAY_DAMAGE * 20 / RAY_EVERY, RAY_RANGE}, "big", new double[] {BEAM_DAMAGE * BEAM_TICKS / BEAM_DAMAGE_EVERY, BEAM_TICKS / 20.0, BEAM_RECHARGE / 20.0});
    }

    /** One pulse of the ray: the first enemy along it, or the wall. */
    private static void ray(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), far = eye.add(look.scale(RAY_RANGE));
        BlockHitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? far : SableBridge.toWorld(level, wall.getLocation());
        AABB search = new AABB(eye, end).inflate(1);
        Vec3 to = end;
        LivingEntity first = level.getEntitiesOfClass(LivingEntity.class, search, e -> KitTargeting.isValidTarget(p, e)).stream()
                .filter(e -> e.getBoundingBox().inflate(RAY_HALF_WIDTH).clip(eye, to).isPresent() || e.getBoundingBox().inflate(RAY_HALF_WIDTH).contains(eye))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        if (first == null) {
            KitTargeting.SpotHit spot = KitTargeting.spotOnTheWay(p, level, eye, end, RAY_HALF_WIDTH);
            if (spot != null) first = spot.target();
        }
        if (first != null) {
            end = eye.add(look.scale(Math.max(1, first.getBoundingBox().getCenter().subtract(eye).dot(look))));
            if (first.isAlive()) Combat.api().damage(DamageEvent.of(p, first, KEY, DamageEvent.Kind.RANGED, RAY_DAMAGE)
                    .direct(p).knockback(look.scale(0.04)).hitStop(0).proc(RAY_PROC, 0));
        } else {
            LooseHits.shot(level, wall, look, LooseHits.byDamage(RAY_DAMAGE), p);
        }
        look(level, "ray", School.LIGHT, p, eye, end, RAY_HALF_WIDTH, RAY_EVERY + 1);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.25f, 2.0f);
    }

    /** Full Attention: a beam that follows your look for as long as you hold the book. */
    static void beam(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        ResourceLocation source = KEY;
        fx(level, Shape.BEAM, School.LIGHT, p, p.position(), Vec3.ZERO, BEAM_RANGE, BEAM_TICKS);
        KitFx.sound(p, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.5f);
        KitFx.sound(p, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.6f);
        slowCaster(p, BEAM_MOVE);
        DelayedHits.repeat(1, BEAM_TICKS, i -> {
            if (gone(p, level) || !p.getMainHandItem().is(Tomes.BOOK_OF_FULL_ATTENTION.get())) {
                freeCaster(p);
                return false;
            }
            Vec3 eye = p.getEyePosition();
            Vec3 look = p.getLookAngle();
            Vec3 far = eye.add(look.scale(BEAM_RANGE));
            BlockHitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = wall.getType() == HitResult.Type.MISS ? far : SableBridge.toWorld(level, wall.getLocation());
            AABB search = new AABB(eye, end).inflate(2);
            for (Entity shot : level.getEntities((Entity) null, search, e -> e instanceof KcEnemyProjectile && e.isAlive())) {
                if (shot.getBoundingBox().inflate(BEAM_HALF_WIDTH).clip(eye, end).isPresent()) shot.discard();
            }
            if (i % BEAM_DAMAGE_EVERY == 0) {
                LooseHits.shot(level, wall, look, LooseHits.BEAM, p);
                KitTargeting.SpotHit spot = KitTargeting.spotOnTheWay(p, level, eye, end, BEAM_HALF_WIDTH);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, search, e -> KitTargeting.isValidTarget(p, e))) {
                    AABB box = e.getBoundingBox().inflate(BEAM_HALF_WIDTH);
                    if (box.contains(eye) || box.clip(eye, end).isPresent() || spot != null && spot.target() == e) {
                        areaHit(p, e, source, BEAM_DAMAGE, look.scale(0.08), 1, 0.3);
                    }
                }
            }
            if (i % 8 == 0) KitFx.sound(p, SoundEvents.BEACON_AMBIENT, 1.5f, 2.0f);
            if (i < BEAM_TICKS - 1) return true;
            freeCaster(p);
            KitFx.sound(p, SoundEvents.BEACON_DEACTIVATE, 1.0f, 1.8f);
            return false;
        });
    }
}
