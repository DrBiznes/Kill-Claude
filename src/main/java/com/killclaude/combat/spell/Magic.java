package com.killclaude.combat.spell;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.SpellFxPayload;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What every spell uses: hits, aim, who is near, the floor, and drawing an effect. All hits go through the pipeline.
 * Statuses don't exist yet: Frost is vanilla Slowness, burns and Echo use {@link DelayedHits}. Server thread only.
 * Take it in with {@code import static com.killclaude.combat.spell.Magic.*}.
 */
public final class Magic {
    private Magic() {}

    public static void cast(ServerPlayer player) {
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_CAST, player, null, null, 1.0, 0));
    }

    public static void hit(ServerPlayer owner, LivingEntity target, ResourceLocation source, DamageEvent.Kind kind, double amount,
                    Entity direct, Vec3 push, boolean canCrit, int hitStop) {
        if (!target.isAlive()) return;
        DamageEvent e = DamageEvent.of(owner, target, source, kind, amount).direct(direct).knockback(push).hitStop(hitStop);
        if (!canCrit) e.noCrit();
        Combat.api().damage(e);
    }

    /** One of many hits from the same spell: items that trigger on hits get a smaller share of each. */
    public static void areaHit(ServerPlayer owner, LivingEntity target, ResourceLocation source, double amount, Vec3 push, int hitStop, double proc) {
        if (!target.isAlive()) return;
        Combat.api().damage(DamageEvent.of(owner, target, source, DamageEvent.Kind.AREA, amount).direct(owner).knockback(push)
                .hitStop(hitStop).proc(proc, 0));
    }

    /** Sends one effect to every player who could see it. */
    public static void fx(ServerLevel level, Shape shape, School school, Entity caster, Vec3 a, Vec3 b, double size, int ticks) {
        send(level, new SpellFxPayload(shape, school, caster == null ? -1 : caster.getId(), a, b, (float) size, ticks));
    }

    /** A spell's own effect, drawn by what its style's looks registered under this name. */
    public static void look(ServerLevel level, String look, School school, Entity caster, Vec3 a, Vec3 b, double size, int ticks) {
        send(level, new SpellFxPayload(Shape.CUSTOM, school, caster == null ? -1 : caster.getId(), a, b, (float) size, ticks, look));
    }

    private static void send(ServerLevel level, SpellFxPayload payload) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(payload.a()) < FX_RANGE * FX_RANGE) KcNetwork.sendToPlayer(viewer, payload);
        }
    }

    private static final double FX_RANGE = 112;

    /** With this as the position, a HIT is drawn at the caster's hand: the flash of a cast. */
    public static final Vec3 HAND = Vec3.ZERO;

    public static boolean gone(ServerPlayer p, ServerLevel level) {
        return !p.isAlive() || p.isRemoved() || p.level() != level;
    }

    public static boolean heavy(LivingEntity e) {
        return e.getMaxHealth() >= SpellTuning.HEAVY_HP;
    }

    public static boolean clear(ServerLevel level, Entity by, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getType() == HitResult.Type.MISS;
    }

    /** Where the player is aiming: the enemy under (or right beside) the crosshair, else the block, else the end of the range. */
    public static Vec3 aim(ServerPlayer p, double range) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        BlockHitResult block = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = block.getType() == HitResult.Type.MISS ? eye.add(look.scale(range)) : SableBridge.toWorld(level, block.getLocation()).subtract(look.scale(0.05));
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> KitTargeting.isValidTarget(p, e)).stream()
                .filter(e -> e.getBoundingBox().inflate(0.6).clip(eye, end).isPresent())
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).map(e -> KitTargeting.aimPoint(p, e)).orElse(end);
    }

    /** The floor under a point, or the point itself when it hangs over a drop. */
    public static Vec3 floorUnder(ServerLevel level, Entity by, Vec3 at) {
        BlockHitResult down = level.clip(new ClipContext(at.add(0, 0.1, 0), at.subtract(0, 12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        return down.getType() == HitResult.Type.MISS ? at : SableBridge.toWorld(level, down.getLocation());
    }

    /** As far above a floor as a spell can fall from: {@code height}, or just under the ceiling. */
    public static Vec3 above(ServerLevel level, Entity by, Vec3 floor, Vec3 offset) {
        Vec3 from = floor.add(0, 0.5, 0);
        BlockHitResult up = level.clip(new ClipContext(from, floor.add(offset), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        return up.getType() == HitResult.Type.MISS ? floor.add(offset) : SableBridge.toWorld(level, up.getLocation());
    }

    public static Vec3 center(Entity e) {
        return e.position().add(0, e.getBbHeight() / 2, 0);
    }

    public static List<LivingEntity> enemiesNear(ServerPlayer owner, Vec3 c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> KitTargeting.isValidTarget(owner, e))) {
            if (center(e).distanceTo(c) <= r + e.getBbWidth() / 2) out.add(e);
        }
        return out;
    }

    /** Everyone who stands over a circle on the floor, however high. */
    public static List<LivingEntity> over(ServerPlayer p, Vec3 floor, double radius, double tall) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(floor, floor).inflate(radius + 1, 0, radius + 1).expandTowards(0, tall, 0).expandTowards(0, -1.5, 0),
                e -> KitTargeting.isValidTarget(p, e))) {
            if (e.position().subtract(floor).horizontalDistance() <= radius + e.getBbWidth() / 2) out.add(e);
        }
        return out;
    }

    public static List<Entity> enemyProjectiles(ServerLevel level, Vec3 c, double r) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : level.getEntities((Entity) null, new AABB(c, c).inflate(r), e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            if (e.position().distanceTo(c) <= r) out.add(e);
        }
        return out;
    }

    /** That far off, or as far as there is room. */
    public static Vec3 beside(ServerPlayer p, Vec3 from, Vec3 off) {
        BlockHitResult wall = p.serverLevel().clip(new ClipContext(from, from.add(off), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return wall.getType() == HitResult.Type.MISS ? from.add(off) : from.add(off.scale(0.7 * SableBridge.toWorld(p.level(), wall.getLocation()).distanceTo(from) / off.length()));
    }

    public static Vec3 away(Vec3 from, Entity e, double out, double up) {
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        return (d.lengthSqr() < 1e-4 ? Vec3.ZERO : d.normalize().scale(out)).add(0, up, 0);
    }

    public static void slow(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, true));
    }

    /** Crumbs of whatever the floor is there. */
    public static void dig(ServerLevel level, Vec3 floor, int count) {
        BlockState state = level.getBlockState(BlockPos.containing(floor.x, floor.y - 0.3, floor.z));
        if (!state.isAir()) KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, state), floor.add(0, 0.15, 0), count, 0.35, 0.15);
    }

    /** Ignite stand-in: a few small ticks of pipeline damage, and vanilla flames for the look. */
    public static void burn(ServerPlayer owner, LivingEntity target, ResourceLocation source) {
        target.igniteForTicks(SpellTuning.EMBER_BURN_TICKS * 20);
        DelayedHits.repeat(20, SpellTuning.EMBER_BURN_TICKS, i -> {
            if (!target.isAlive() || !owner.isAlive() || target.level() != owner.level()) return false;
            hit(owner, target, source, DamageEvent.Kind.STATUS, SpellTuning.EMBER_BURN_DAMAGE, owner, Vec3.ZERO, false, 0);
            return true;
        });
    }

    /** Something heavy comes down: full damage in the middle and half at the edge. @return whom it hit */
    public static List<LivingEntity> lands(ServerPlayer p, Vec3 floor, ResourceLocation source, School school, double radius, double damage) {
        ServerLevel level = p.serverLevel();
        Vec3 middle = floor.add(0, 1, 0);
        fx(level, Shape.BLAST, school, p, floor.add(0, 0.6, 0), Vec3.ZERO, radius, 0);
        Push.blast(level, middle, radius, LooseHits.METEOR, p);
        List<LivingEntity> struck = new ArrayList<>();
        for (LivingEntity e : enemiesNear(p, middle, radius)) {
            if (!clear(level, p, middle, center(e))) continue;
            double share = 1 - 0.5 * Math.min(1, center(e).distanceTo(middle) / radius);
            areaHit(p, e, source, damage * share, away(floor, e, 0.6, 0.45), 4, 0.6);
            struck.add(e);
        }
        return struck;
    }

    public static void meteor(ServerPlayer p, Vec3 floor, ResourceLocation source, double radius, double damage, float loud) {
        ServerLevel level = p.serverLevel();
        Vec3 back = KitTargeting.horizontalLook(p).scale(-SpellTuning.METEOR_HEIGHT * 0.45);
        Vec3 start = above(level, p, floor, back.add(0, SpellTuning.METEOR_HEIGHT, 0));
        fx(level, Shape.MARK, School.FIRE, p, floor, Vec3.ZERO, radius, SpellTuning.METEOR_FALL);
        fx(level, Shape.METEOR, School.FIRE, p, start, floor, radius * 0.32, SpellTuning.METEOR_FALL);
        KitFx.magic(level, floor, SoundEvents.GHAST_SHOOT, 1.5f * loud, 0.5f);
        DelayedHits.later(SpellTuning.METEOR_FALL, () -> {
            if (gone(p, level)) return;
            KitFx.magic(level, floor, SoundEvents.FIRECHARGE_USE, 1.5f * loud, 0.5f);
            KitFx.magic(level, floor, SoundEvents.GENERIC_EXPLODE.value(), 2.0f * loud, 0.7f);
            for (LivingEntity e : lands(p, floor, source, School.FIRE, radius, damage)) burn(p, e, source);
        });
    }

    private static final ResourceLocation CHANNEL_SLOW = KcIds.id("static_channel");

    /** Slows a player for as long as they hold a spell going. */
    public static void slowCaster(ServerPlayer player, double speedMultiplier) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(CHANNEL_SLOW)) {
            // Transient: never saved, so a crash can't leave a player slowed.
            speed.addTransientModifier(new AttributeModifier(CHANNEL_SLOW, speedMultiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static void freeCaster(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(CHANNEL_SLOW);
    }

    /** A short player-side telegraph before a spell goes off. */
    public static void windUp(ServerPlayer player, int ticks, Runnable then) {
        KitFx.magic(player, SoundEvents.EVOKER_PREPARE_ATTACK, 0.6f, 1.6f);
        DelayedHits.repeat(2, ticks / 2, i -> {
            if (!player.isAlive()) return false;
            if (i == ticks / 2 - 1) then.run();
            return true;
        });
    }

    /** Ticks between two pulses of something held, shortened by the ATTACK_SPEED stat. */
    public static int interval(ServerPlayer player, int ticks) {
        double speed = Math.max(0.1, Combat.api().stats(player).get(Stat.ATTACK_SPEED));
        return Math.max(1, (int) Math.round(ticks / speed));
    }
}
