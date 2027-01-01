package com.killclaude.combat.spell.wand;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Luck;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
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
import java.util.HashSet;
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

/** Spark Wand: seeking sparks; Thunderstrike. */
public final class SparkWand extends WandSpell {
    public static final int SPARK_COOLDOWN = 7;
    public static final double SPARK_DAMAGE = 7;
    /** How hard a spark turns toward its target each tick (0..1). */
    public static final double SPARK_TURN = 0.22;
    public static final double SPARK_CHAIN_CHANCE = 0.15;
    public static final double SPARK_CHAIN_DAMAGE = 4;
    public static final double SPARK_CHAIN_RANGE = 6;
    // Thunderstrike (Spark Wand)
    public static final int STRIKE_RECHARGE = 120;
    public static final int STRIKE_DELAY = 7;
    public static final double STRIKE_RADIUS = 3.5;
    public static final double STRIKE_DAMAGE = 24;
    public static final int STRIKE_CHAINS = 5;
    public static final double STRIKE_CHAIN_RANGE = 9;
    public static final double STRIKE_CHAIN_DAMAGE = 9;

    private static final ResourceLocation KEY = KcIds.id("spark_wand");

    SparkWand() {
        super("spark_wand", Tier.COMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID);
    }

    @Override
    public String about() {
        return "seeking sparks, and lightning where its owner aims that jumps on through a crowd";
    }

    @Override
    public int cooldown() {
        return SPARK_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        spark(p);
    }

    @Override
    public int recharge() {
        return STRIKE_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        thunderstrike(p);
    }

    @Override
    public double perSecond() {
        return perSecond(SPARK_DAMAGE, SPARK_COOLDOWN, STRIKE_DAMAGE, STRIKE_RECHARGE);
    }

    @Override
    public double share() {
        return TierPower.SEEKING;
    }

    @Override
    public Demo demo() {
        return new Demo(16, 20, 28);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {SPARK_DAMAGE}, "big", new double[] {STRIKE_DAMAGE, STRIKE_CHAIN_DAMAGE, STRIKE_CHAINS, STRIKE_RECHARGE / 20.0});
    }

    static void spark(ServerPlayer p) {
        SpellBoltEntity.fire(p, SPARK_BOLT, p.getLookAngle(), SpellTuning.WAND_BOLT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.SHOCK, p, HAND, p.getLookAngle(), 0.25, 0);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.8f, 1.8f);
        KitFx.sound(p, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, 0.35f, 1.9f);
    }

    /** Thunderstrike: a mark under what you aim at, then lightning that jumps on to everything near. */
    static void thunderstrike(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
        fx(level, Shape.CAST, School.SHOCK, p, p.position(), Vec3.ZERO, 1.1, STRIKE_DELAY + 5);
        fx(level, Shape.MARK, School.SHOCK, p, floor, Vec3.ZERO, STRIKE_RADIUS, STRIKE_DELAY);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.9f);
        DelayedHits.later(STRIKE_DELAY, () -> {
            if (gone(p, level)) return;
            fx(level, Shape.STRIKE, School.SHOCK, p, above(level, p, floor, new Vec3(0, 28, 0)), floor, STRIKE_RADIUS, 12);
            KitFx.sound(level, floor, SoundEvents.TRIDENT_THUNDER.value(), 2.0f, 1.3f);
            KitFx.sound(level, floor, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 1.2f);
            Vec3 middle = floor.add(0, 1, 0);
            ResourceLocation source = KEY;
            Push.blast(level, middle, STRIKE_RADIUS, LooseHits.STRIKE, p);
            Set<LivingEntity> struck = new HashSet<>();
            for (LivingEntity e : enemiesNear(p, middle, STRIKE_RADIUS)) {
                if (!clear(level, p, middle, center(e))) continue;
                struck.add(e);
                areaHit(p, e, source, STRIKE_DAMAGE, away(floor, e, 0.35, 0.35), 4, 0.6);
            }
            // The rest of the charge jumps on, enemy to enemy.
            Vec3 from = middle;
            for (int i = 0; i < STRIKE_CHAINS && !struck.isEmpty(); i++) {
                Vec3 at = from;
                LivingEntity next = enemiesNear(p, at, STRIKE_CHAIN_RANGE).stream().filter(e -> !struck.contains(e))
                        .filter(e -> clear(level, p, at, center(e))).min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
                if (next == null) break;
                struck.add(next);
                from = center(next);
                fx(level, Shape.ARC, School.SHOCK, null, at, from, 1.0, 9);
                areaHit(p, next, source, STRIKE_CHAIN_DAMAGE, Vec3.ZERO, 3, 0.4);
            }
        });
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(SPARK_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType SPARK_BOLT = new BoltType("spark") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return SPARK_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            fx(level, Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
            KitFx.sound(level, bolt.position(), SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.5f, 1.8f);
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, SPARK_DAMAGE, bolt, push, true, 1);
            if (Luck.roll(owner, SPARK_CHAIN_CHANCE)) {
                enemiesNear(owner, center(target), SPARK_CHAIN_RANGE).stream()
                        .filter(e -> e != target)
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                        .ifPresent(next -> {
                            fx(level, Shape.ARC, School.SHOCK, null, center(target), center(next), 0.6, 6);
                            Magic.hit(owner, next, KEY, DamageEvent.Kind.AREA, SPARK_CHAIN_DAMAGE, bolt, Vec3.ZERO, false, 0);
                        });
            }
        }

        @Override
        public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
            return bolt.seek(owner, velocity, SPARK_TURN);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
        }
    };
}
