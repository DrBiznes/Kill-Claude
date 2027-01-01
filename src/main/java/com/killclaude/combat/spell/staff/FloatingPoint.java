package com.killclaude.combat.spell.staff;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.StaffSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Floating Point: balls of weight; Rounding Error. */
public final class FloatingPoint extends StaffSpell {
    // Floating Point (Legendary): a ball of weight that throws whom it hits into the air
    public static final int FLOAT_COOLDOWN = 13;
    public static final double FLOAT_DAMAGE = 23;
    /** The chain's third cast: a great ball that bursts and throws everyone by into the air. */
    public static final int GREAT_COOLDOWN = 20;
    public static final double GREAT_DAMAGE = 42;
    public static final double GREAT_RADIUS = 3;
    public static final double GREAT_SPLASH = 16;
    public static final double FLOAT_SPEED = 1.5;
    /** Blocks per tick upward for whoever it hits, unless they are heavy. */
    public static final double FLOAT_TOSS = 0.45;
    // Its big spell, Rounding Error: everyone in a circle floats up, and is thrown at the floor
    public static final int ROUND_RECHARGE = 200;
    public static final int ROUND_HOLD = 24;
    public static final double ROUND_RADIUS = 6;
    /** How high they are held over the floor. */
    public static final double ROUND_HEIGHT = 3;
    public static final double ROUND_DAMAGE = 70;

    private static final ResourceLocation KEY = KcIds.id("floating_point");

    FloatingPoint() {
        super("floating_point", Tier.LEGENDARY);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String about() {
        return "heavy balls that throw enemies into the air, and a circle where everyone floats up and is thrown at the floor";
    }

    @Override
    public int cooldown() {
        return FLOAT_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        weight(p, FLOAT_BOLT);
    }

    @Override
    public int chain() {
        return 3;
    }

    @Override
    public void step(ServerPlayer p, ItemStack stack, int step) {
        weight(p, step == 2 ? GREAT_FLOAT_BOLT : FLOAT_BOLT);
    }

    @Override
    public int stepCooldown(int step) {
        return step == 2 ? GREAT_COOLDOWN : FLOAT_COOLDOWN;
    }

    @Override
    public int recharge() {
        return ROUND_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        roundingError(p);
    }

    @Override
    public double perSecond() {
        return perSecond(2 * FLOAT_DAMAGE + GREAT_DAMAGE, 2 * FLOAT_COOLDOWN + GREAT_COOLDOWN, ROUND_DAMAGE, ROUND_RECHARGE);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {FLOAT_DAMAGE, GREAT_DAMAGE});
    }

    @Override
    public Demo demo() {
        return new Demo(34, 24, 56);
    }

    /** Floating Point: a small, heavy ball. Whom it hits loses their footing. */
    static void weight(ServerPlayer p, BoltType type) {
        boolean great = type == GREAT_FLOAT_BOLT;
        SpellBoltEntity.fire(p, type, p.getLookAngle(), great ? FLOAT_SPEED * 0.75 : FLOAT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.VOID, p, HAND, p.getLookAngle(), great ? 0.8 : 0.3, 0);
        KitFx.magic(p, SoundEvents.SHULKER_SHOOT, great ? 0.9f : 0.5f, great ? 0.4f : 0.6f);
    }

    /**
     * Rounding Error: where you aim, nothing weighs anything. Enemies and loose things float up and hang there, and
     * then all of it is thrown at the floor. Bosses stay down, and are hurt all the same.
     */
    static void roundingError(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
        Vec3 held = floor.add(0, ROUND_HEIGHT, 0);
        double tall = ROUND_HEIGHT + 4;
        ResourceLocation source = KEY;
        fx(level, Shape.CAST, School.VOID, p, p.position(), Vec3.ZERO, 1.4, ROUND_HOLD);
        fx(level, Shape.FLOAT, School.VOID, p, floor, Vec3.ZERO, ROUND_RADIUS, ROUND_HOLD);
        dig(level, floor, 40);
        KitFx.magic(level, floor, SoundEvents.WARDEN_SONIC_CHARGE, 1.2f, 0.6f);
        KitFx.magic(level, floor, SoundEvents.BEACON_ACTIVATE, 1.2f, 0.5f);
        DelayedHits.repeat(1, ROUND_HOLD, i -> {
            if (gone(p, level)) return false;
            LooseHits.pull(level, held, ROUND_RADIUS, LooseHits.BLACK_HOLE, p);
            List<LivingEntity> caught = over(p, floor, ROUND_RADIUS, tall);
            if (i < ROUND_HOLD - 1) {
                for (LivingEntity e : caught) {
                    if (heavy(e)) {
                        slow(e, 10);
                        continue;
                    }
                    // Up to where they hang, and a little toward the middle, turning.
                    Vec3 in = floor.subtract(e.position()).multiply(1, 0, 1);
                    Vec3 round = new Vec3(-in.z, 0, in.x).scale(0.03).add(in.scale(0.02));
                    e.setDeltaMovement(round.x, Mth.clamp((held.y - 0.5 * e.getBbHeight() - e.getY()) * 0.3, -0.15, 0.5), round.z);
                    e.fallDistance = 0;
                    e.hurtMarked = true;
                }
                if (i % 8 == 4) KitFx.magic(level, held, SoundEvents.BEACON_AMBIENT, 1.2f, 0.5f + 0.02f * i);
                return true;
            }
            fx(level, Shape.BLAST, School.VOID, p, floor.add(0, 0.6, 0), Vec3.ZERO, ROUND_RADIUS, 0);
            fx(level, Shape.RING, School.VOID, p, floor.add(0, 0.1, 0), Vec3.ZERO, ROUND_RADIUS * 1.4, 0);
            dig(level, floor, 60);
            KitFx.magic(level, floor, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.8f, 0.5f);
            KitFx.magic(level, floor, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 0.7f);
            Push.blast(level, floor.add(0, 1, 0), ROUND_RADIUS, LooseHits.METEOR, p);
            for (LivingEntity e : caught) {
                e.fallDistance = 0;
                areaHit(p, e, source, ROUND_DAMAGE, new Vec3(0, heavy(e) ? 0 : -1.4, 0), 5, 0.6);
            }
            return false;
        });
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(FLOAT_BOLT, GREAT_FLOAT_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType FLOAT_BOLT = new BoltType("float") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return FLOAT_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            // Light ones are thrown into the air, where the next ball finds them helpless.
            Vec3 toss = heavy(target) ? push : new Vec3(push.x, FLOAT_TOSS, push.z);
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, FLOAT_DAMAGE, bolt, toss, true, 2);
            target.fallDistance = 0;
            fx(level, Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.9, 0);
            KitFx.magic(level, at, SoundEvents.SHULKER_BULLET_HIT, 0.8f, 0.7f);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
        }
    };

    public static final BoltType GREAT_FLOAT_BOLT = new BoltType("great_float") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return GREAT_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            Vec3 at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, GREAT_DAMAGE, bolt, heavy(target) ? push(bolt) : new Vec3(0, FLOAT_TOSS, 0), true, 4);
            target.fallDistance = 0;
            greatBursts(owner, at, target);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            greatBursts(owner, at, null);
        }
    };

    private static void greatBursts(ServerPlayer owner, Vec3 at, LivingEntity except) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.BLAST, School.VOID, owner, at, Vec3.ZERO, GREAT_RADIUS, 0);
        KitFx.magic(level, at, SoundEvents.SHULKER_BULLET_HIT, 1.2f, 0.4f);
        for (LivingEntity e : enemiesNear(owner, at, GREAT_RADIUS)) {
            if (e == except) continue;
            areaHit(owner, e, KEY, GREAT_SPLASH, heavy(e) ? Vec3.ZERO : new Vec3(0, FLOAT_TOSS, 0), 0, 0.5);
            e.fallDistance = 0;
        }
    }
}
