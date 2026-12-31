package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Book of Garbage Collection: motes that drift in; the black hole. */
public final class BookOfGarbageCollection extends TomeSpell {
    public static final int HOLE_WINDUP = 8;
    public static final int HOLE_TICKS = 60;
    public static final double HOLE_RANGE = 24;
    public static final double HOLE_RADIUS = 8;
    /** Blocks per tick at the rim; stronger closer in. */
    public static final double HOLE_PULL = 0.32;
    /** Enemy shots this close are swallowed. */
    public static final double HOLE_EATS = 3.5;
    public static final int HOLE_DAMAGE_EVERY = 10;
    public static final double HOLE_DAMAGE = 2;
    public static final double HOLE_BURST_RADIUS = 5;
    public static final double HOLE_BURST_DAMAGE = 20;

    private static final ResourceLocation KEY = KcIds.id("book_of_garbage_collection");
    public static final int MOTE_COOLDOWN = 10;
    public static final int MOTES = 3;
    public static final double MOTE_DAMAGE = 5;
    /** Ticks a mote circles its caster before it drifts in. */
    public static final int MOTE_ORBIT = 14;
    public static final double MOTE_SPEED = 0.55;
    public static final int MOTE_LIFE = 70;
    public static final double MOTE_SEEK = 18;
    /** Six hits a second: each counts for this much of a hit for items. */
    public static final double MOTE_PROC = 0.5;
    public static final int HOLE_RECHARGE = 280;
    /** What one black hole does to one enemy that stays in it: its pulls, then its burst. */
    public static final double HOLE_TOTAL = HOLE_BURST_DAMAGE + HOLE_DAMAGE * (HOLE_TICKS / HOLE_DAMAGE_EVERY);

    BookOfGarbageCollection() {
        super("book_of_garbage_collection", Tier.RARE);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA, BuildTag.RAPID);
    }

    @Override
    public String about() {
        return "motes that circle out and drift in on enemies, and a black hole that drags them together and bursts";
    }

    @Override
    public int cooldown() {
        return MOTE_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        motes(p);
    }

    @Override
    public int recharge() {
        return HOLE_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        fx(p.serverLevel(), Shape.CAST, School.VOID, p, p.position(), Vec3.ZERO, 1.3, HOLE_WINDUP + 4);
        windUp(p, HOLE_WINDUP, () -> blackHole(p));
    }

    @Override
    public double perSecond() {
        return perSecond(MOTES * MOTE_DAMAGE, MOTE_COOLDOWN, HOLE_TOTAL, HOLE_RECHARGE);
    }

    @Override
    public double share() {
        return TierPower.SEEKING;
    }

    @Override
    public Demo demo() {
        return new Demo(30, 40, 96);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {MOTES, MOTE_DAMAGE}, "big", new double[] {HOLE_BURST_DAMAGE, HOLE_RECHARGE / 20.0}, "more", new double[] {HOLE_TICKS / 20.0, HOLE_RADIUS});
    }

    /** Small motes of void round the caster: they circle outward, then drift in on the nearest enemy. */
    private static void motes(ServerPlayer p) {
        double turn = p.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < MOTES; i++) {
            SpellBoltEntity mote = SpellBoltEntity.fire(p, MOTE_BOLT, p.getLookAngle(), MOTE_SPEED, MOTE_LIFE);
            // Where on the circle it starts.
            mote.power(turn + i * Math.PI * 2 / MOTES);
        }
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.7f, 0.6f);
    }

    /** Garbage Collection: a black hole that drags in enemies and swallows their shots, then bursts. */
    static void blackHole(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 aimed = aim(p, HOLE_RANGE);
        Vec3 floor = floorUnder(level, p, aimed);
        Vec3 at = aimed.y - floor.y < 1.8 ? floor.add(0, 1.8, 0) : aimed;
        ResourceLocation source = KEY;
        fx(level, Shape.HOLE, School.VOID, p, at, floor, HOLE_RADIUS, HOLE_TICKS);
        KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.7f);
        DelayedHits.repeat(1, HOLE_TICKS, i -> {
            if (gone(p, level)) return false;
            for (Entity shot : enemyProjectiles(level, at, HOLE_EATS)) {
                fx(level, Shape.HIT, School.VOID, p, shot.position(), at.subtract(shot.position()).normalize(), 0.4, 0);
                shot.discard();
            }
            LooseHits.pull(level, at, HOLE_RADIUS, LooseHits.BLACK_HOLE, p);
            for (LivingEntity e : enemiesNear(p, at, HOLE_RADIUS)) {
                if (!clear(level, p, at, center(e))) continue;
                Vec3 in = at.subtract(center(e));
                double d = in.length();
                if (!heavy(e) && d > 0.4) {
                    double pull = Math.min(d, HOLE_PULL * (1.6 - 0.6 * d / HOLE_RADIUS));
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.4).add(in.scale(pull / d)));
                    e.hurtMarked = true;
                }
                if (i % HOLE_DAMAGE_EVERY == 0) areaHit(p, e, source, HOLE_DAMAGE, Vec3.ZERO, 0, 0.3);
            }
            if (i % 12 == 0) KitFx.sound(level, at, SoundEvents.PORTAL_AMBIENT, 0.8f, 0.5f);
            if (i < HOLE_TICKS - 1) return true;
            fx(level, Shape.BLAST, School.VOID, p, at, Vec3.ZERO, HOLE_BURST_RADIUS, 0);
            KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.9f);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.6f);
            Push.blast(level, at, HOLE_BURST_RADIUS, LooseHits.BLACK_HOLE_BURST, p);
            for (LivingEntity e : enemiesNear(p, at, HOLE_BURST_RADIUS)) {
                if (clear(level, p, at, center(e))) areaHit(p, e, source, HOLE_BURST_DAMAGE, away(at, e, 0.8, 0.5), 4, 0.6);
            }
            return false;
        });
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(MOTE_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType MOTE_BOLT = new BoltType("mote") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return MOTE_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            if (target.isAlive()) Combat.api().damage(DamageEvent.of(owner, target, KEY, DamageEvent.Kind.RANGED, MOTE_DAMAGE)
                    .direct(bolt).knockback(push.scale(0.4)).hitStop(0).proc(MOTE_PROC, 0));
            fx(level, Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.4, 0);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.3, 0);
        }

        @Override
        public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
            if (bolt.age() <= MOTE_ORBIT) {
                double turn = bolt.power() + bolt.age() * 0.42, out = 0.7 + bolt.age() * 0.13;
                Vec3 to = owner.position().add(Math.cos(turn) * out, 1.1, Math.sin(turn) * out).subtract(bolt.position());
                return to.length() > 1 ? to.normalize() : to;
            }
            Vec3 here = bolt.position();
            LivingEntity nearest = enemiesNear(owner, here, MOTE_SEEK).stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(here))).orElse(null);
            if (nearest == null) return velocity;
            Vec3 want = KitTargeting.aimPoint(owner, nearest).subtract(here).normalize();
            // It drifts in: slow at first, and surer the longer it has been on its way.
            double sure = Math.min(1, 0.12 + 0.02 * (bolt.age() - MOTE_ORBIT));
            Vec3 way = velocity.normalize().scale(1 - sure).add(want.scale(sure)).normalize();
            return way.scale(MOTE_SPEED * Math.min(1.6, 0.7 + 0.05 * (bolt.age() - MOTE_ORBIT)));
        }
    };
}
