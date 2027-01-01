package com.killclaude.combat.spell.staff;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.StaffSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Heavy Load: rocks out of the floor, and a piece of the ground. */
public final class HeavyLoad extends StaffSpell {
    // Heavy Load: rocks out of the floor
    public static final int ROCK_COOLDOWN = 17;
    public static final double ROCK_DAMAGE = 22;
    /** The chain's third cast: a boulder that bursts. */
    public static final int BOULDER_COOLDOWN = 25;
    public static final double BOULDER_DAMAGE = 36;
    public static final double BOULDER_RADIUS = 2.5;
    public static final double BOULDER_SPLASH = 14;
    /** How long one rises before it flies, and how fast. */
    public static final int ROCK_RISES = 6;
    public static final double ROCK_RISE = 0.24;
    public static final double ROCK_SPEED = 1.9;
    // Its big spell: a piece of the ground
    public static final int LOAD_RECHARGE = 180;
    public static final int LOAD_LIFT = 14;
    public static final int LOAD_FLY = 9;
    public static final double LOAD_HEIGHT = 3.8;
    public static final double LOAD_RADIUS = 4.5;
    public static final double LOAD_DAMAGE = 44;

    private static final ResourceLocation KEY = KcIds.id("heavy_load");

    HeavyLoad() {
        super("heavy_load", Tier.UNCOMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String about() {
        return "throws rocks out of the floor and now and then a whole piece of the ground";
    }

    @Override
    public int cooldown() {
        return ROCK_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        rock(p, ROCK_BOLT);
    }

    @Override
    public int chain() {
        return 3;
    }

    @Override
    public void step(ServerPlayer p, ItemStack stack, int step) {
        rock(p, step == 2 ? BOULDER_BOLT : ROCK_BOLT);
    }

    @Override
    public int stepCooldown(int step) {
        return step == 2 ? BOULDER_COOLDOWN : ROCK_COOLDOWN;
    }

    @Override
    public String move() {
        return "lift";
    }

    @Override
    public int recharge() {
        return LOAD_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        heavyLoad(p);
    }

    @Override
    public double perSecond() {
        return perSecond(2 * ROCK_DAMAGE + BOULDER_DAMAGE, 2 * ROCK_COOLDOWN + BOULDER_COOLDOWN, LOAD_DAMAGE, LOAD_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(44, 30, 56);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {ROCK_DAMAGE, BOULDER_DAMAGE}, "big", new double[] {LOAD_DAMAGE, LOAD_RECHARGE / 20.0});
    }

    /** Heavy Load: a rock breaks out of the floor beside you, and flies to where you look. */
    static void rock(ServerPlayer p, BoltType type) {
        ServerLevel level = p.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(p), side = new Vec3(-ahead.z, 0, ahead.x).scale(p.getRandom().nextBoolean() ? 1 : -1);
        Vec3 floor = floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), side.scale(1.2 + 0.5 * p.getRandom().nextDouble()).add(ahead.scale(1.1))));
        boolean great = type == BOULDER_BOLT;
        SpellBoltEntity.wait(p, type, floor.add(0, great ? 0.5 : 0.2, 0), ROCK_RISES, great ? ROCK_SPEED * 0.8 : ROCK_SPEED, SpellTuning.WAND_BOLT_LIFE);
        dig(level, floor, great ? 30 : 14);
        KitFx.magic(p, SoundEvents.DEEPSLATE_BREAK, 0.9f, 0.8f);
    }

    private static void rockBreaks(ServerLevel level, Vec3 at, Vec3 way) {
        fx(level, Shape.HIT, School.EARTH, null, at, way.normalize(), 0.8, 0);
        KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), at, 12, 0.2, 0.15);
        KitFx.magic(level, at, SoundEvents.STONE_BREAK, 0.9f, 0.7f);
    }

    /** Heavy Load's big one: a piece of the ground in front of you rises, and is thrown where you look by then. */
    static void heavyLoad(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 from = floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), KitTargeting.horizontalLook(p).scale(3)));
        Vec3 top = above(level, p, from, new Vec3(0, LOAD_HEIGHT, 0));
        fx(level, Shape.CAST, School.EARTH, p, p.position(), Vec3.ZERO, 1.2, LOAD_LIFT);
        fx(level, Shape.LIFT, School.EARTH, p, from, top, 1, LOAD_LIFT);
        dig(level, from, 50);
        KitFx.magic(level, from, SoundEvents.DEEPSLATE_BREAK, 1.5f, 0.5f);
        KitFx.magic(level, from, SoundEvents.WARDEN_DIG, 0.8f, 1.4f);
        DelayedHits.later(LOAD_LIFT, () -> {
            if (gone(p, level)) return;
            Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
            fx(level, Shape.HURL, School.EARTH, p, top, floor, 1, LOAD_FLY);
            fx(level, Shape.MARK, School.EARTH, p, floor, Vec3.ZERO, LOAD_RADIUS, LOAD_FLY);
            KitFx.magic(level, top, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1, 0.6f);
            DelayedHits.later(LOAD_FLY, () -> {
                if (gone(p, level)) return;
                lands(p, floor, KEY, School.EARTH, LOAD_RADIUS, LOAD_DAMAGE);
                dig(level, floor, 60);
                KitFx.magic(level, floor, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 0.6f);
                KitFx.magic(level, floor, SoundEvents.DEEPSLATE_BREAK, 2, 0.5f);
            });
        });
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(ROCK_BOLT, BOULDER_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType ROCK_BOLT = new BoltType("rock") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return ROCK_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, ROCK_DAMAGE, bolt, push.scale(3), true, 3);
            rockBreaks(level, at, bolt.getDeltaMovement());
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            rockBreaks(owner.serverLevel(), at, bolt.getDeltaMovement());
        }

        @Override
        public double rise() {
            return ROCK_RISE;
        }
    };

    /** The finisher's: it bursts where it lands and hurts who stands by. */
    public static final BoltType BOULDER_BOLT = new BoltType("boulder") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return BOULDER_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, BOULDER_DAMAGE, bolt, push.scale(5), true, 5);
            boulderBursts(owner, bolt, at, target);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            boulderBursts(owner, bolt, at, null);
        }

        @Override
        public double rise() {
            return ROCK_RISE;
        }
    };

    private static void boulderBursts(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at, LivingEntity except) {
        ServerLevel level = owner.serverLevel();
        rockBreaks(level, at, bolt.getDeltaMovement());
        fx(level, Shape.BLAST, School.EARTH, owner, at, Vec3.ZERO, BOULDER_RADIUS, 0);
        KitFx.magic(level, at, SoundEvents.MACE_SMASH_GROUND, 1.0f, 0.8f);
        for (LivingEntity e : enemiesNear(owner, at, BOULDER_RADIUS)) {
            if (e != except) areaHit(owner, e, KEY, BOULDER_SPLASH, Vec3.ZERO, 0, 0.5);
        }
    }
}
