package com.killclaude.combat.spell.wand;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.WandSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Stack Overflow: sparks that add up; Overflow. */
public final class StackOverflow extends WandSpell {
    // Stack Overflow: every cast in a row sends one spark more
    public static final int STACK_COOLDOWN = 10;
    public static final double STACK_DAMAGE = 3;
    public static final int STACK_MOST = 5;
    /** The row ends when nothing was cast for this long. */
    public static final int STACK_GAP = 30;
    /** Degrees between two sparks of one cast. */
    public static final double STACK_FAN = 7;
    /** So many hits a second would set every item off at once: each spark counts for this much of a hit. */
    public static final double STACK_PROC = 0.6;
    // Its big spell, Overflow: lightning on everyone near
    public static final int OVERFLOW_RECHARGE = 240;
    public static final int OVERFLOW_DELAY = 7;
    public static final double OVERFLOW_RADIUS = 16;
    public static final int OVERFLOW_MOST = 8;
    public static final double OVERFLOW_DAMAGE = 30;
    /** With nobody near it comes down where you aim, on whoever stands this close. */
    public static final double OVERFLOW_LONE_RADIUS = 3.5;

    private static final ResourceLocation KEY = KcIds.id("stack_overflow");

    StackOverflow() {
        super("stack_overflow", Tier.RARE);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.CHANCE);
    }

    @Override
    public String about() {
        return "each cast in a row sends one more seeking spark up to five, and lightning on everyone near";
    }

    @Override
    public int cooldown() {
        return STACK_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        stack(p);
    }

    @Override
    public int recharge() {
        return OVERFLOW_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        overflow(p);
    }

    @Override
    public double perSecond() {
        return perSecond(STACK_MOST * STACK_DAMAGE, STACK_COOLDOWN, OVERFLOW_DAMAGE, OVERFLOW_RECHARGE);
    }

    @Override
    public double share() {
        return TierPower.SEEKING;
    }

    @Override
    public Demo demo() {
        return new Demo(40, 20, 30);
    }

    /** When each caster last cast, and how many sparks that was. */
    private static final Map<ServerPlayer, long[]> STACKS = new java.util.WeakHashMap<>();

    /** Stack Overflow: one spark, and one more for every cast that follows soon enough, up to five. */
    static void stack(ServerPlayer p) {
        long now = p.level().getGameTime();
        long[] row = STACKS.computeIfAbsent(p, who -> new long[2]);
        int n = now - row[0] > STACK_GAP ? 1 : (int) Math.min(STACK_MOST, row[1] + 1);
        row[0] = now;
        row[1] = n;
        Vec3 look = p.getLookAngle();
        for (int i = 0; i < n; i++) {
            double yaw = Math.toRadians(STACK_FAN * (i - (n - 1) / 2.0));
            SpellBoltEntity.fire(p, STACK_BOLT, look.yRot((float) yaw), SpellTuning.WAND_BOLT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        }
        fx(p.serverLevel(), Shape.HIT, School.SHOCK, p, HAND, look, 0.2 + 0.06 * n, 0);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.8f, 1.2f + 0.18f * n);
        if (n == STACK_MOST) KitFx.sound(p, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, 0.35f, 1.9f);
    }

    /** Overflow: lightning on everyone near you that you could see, or where you aim if nobody is. */
    static void overflow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        List<LivingEntity> near = enemiesNear(p, eye, OVERFLOW_RADIUS).stream().filter(e -> clear(level, p, eye, center(e)))
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(OVERFLOW_MOST).toList();
        Vec3 lone = near.isEmpty() ? floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE)) : null;
        fx(level, Shape.CAST, School.SHOCK, p, p.position(), Vec3.ZERO, 1.6, OVERFLOW_DELAY + 5);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.8f, 1.6f);
        if (lone != null) fx(level, Shape.MARK, School.SHOCK, p, lone, Vec3.ZERO, OVERFLOW_LONE_RADIUS, OVERFLOW_DELAY);
        for (LivingEntity e : near) fx(level, Shape.MARK, School.SHOCK, p, floorUnder(level, p, e.position()), Vec3.ZERO, 1.2, OVERFLOW_DELAY);
        DelayedHits.later(OVERFLOW_DELAY, () -> {
            if (gone(p, level)) return;
            ResourceLocation source = KEY;
            if (lone != null) {
                overflowBolt(p, level, lone);
                for (LivingEntity e : enemiesNear(p, lone.add(0, 1, 0), OVERFLOW_LONE_RADIUS)) areaHit(p, e, source, OVERFLOW_DAMAGE, away(lone, e, 0.35, 0.35), 4, 0.6);
                return;
            }
            for (LivingEntity e : near) {
                if (!e.isAlive()) continue;
                overflowBolt(p, level, e.position());
                areaHit(p, e, source, OVERFLOW_DAMAGE, new Vec3(0, 0.3, 0), 4, 0.6);
            }
        });
    }

    private static void overflowBolt(ServerPlayer p, ServerLevel level, Vec3 floor) {
        fx(level, Shape.STRIKE, School.SHOCK, p, above(level, p, floor, new Vec3(0, 28, 0)), floor, 1.6, 12);
        KitFx.sound(level, floor, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1.4f);
        Push.blast(level, floor.add(0, 1, 0), 2, LooseHits.STRIKE, p);
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(STACK_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType STACK_BOLT = new BoltType("stack") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return STACK_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            fx(level, Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.5, 0);
            KitFx.sound(level, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.35f, 2.0f);
            if (target.isAlive()) Combat.api().damage(DamageEvent.of(owner, target, KEY, DamageEvent.Kind.RANGED, STACK_DAMAGE)
                    .direct(bolt).knockback(push.scale(0.5)).hitStop(0).proc(STACK_PROC, 0));
        }

        @Override
        public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
            return bolt.seek(owner, velocity, SparkWand.SPARK_TURN);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.35, 0);
        }
    };
}
