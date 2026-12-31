package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Dark Mode: splinters of night; the dark moon. */
public final class DarkMode extends TomeSpell {
    // Dark Mode: splinters of night
    public static final int NIGHT_COOLDOWN = 15;
    public static final int NIGHT_SPLINTERS = 3;
    public static final double NIGHT_DAMAGE = 8;
    public static final double NIGHT_SPEED = 1.8;
    public static final double NIGHT_TURN = 0.14;
    // Its big spell: a dark moon
    public static final int MOON_RECHARGE = 240;
    /** At most; it bursts where you looked when you cast it. */
    public static final int MOON_LIFE = 70;
    public static final double MOON_SPEED = 0.42;
    public static final double MOON_SIZE = 1.5;
    /** Whoever is this near its middle is hurt every so many ticks, and their shots are gone. */
    public static final double MOON_REACH = 3;
    public static final int MOON_EVERY = 8;
    public static final double MOON_DAMAGE = 7;
    public static final double MOON_BURST_RADIUS = 5;
    public static final double MOON_BURST_DAMAGE = 46;

    private static final ResourceLocation KEY = KcIds.id("dark_mode");

    DarkMode() {
        super("dark_mode", Tier.RARE);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String about() {
        return "splinters of night, and a slow dark moon that eats shots and bursts";
    }

    @Override
    public int cooldown() {
        return NIGHT_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        night(p);
    }

    @Override
    public int recharge() {
        return MOON_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        moon(p);
    }

    @Override
    public double perSecond() {
        return perSecond(NIGHT_SPLINTERS * NIGHT_DAMAGE, NIGHT_COOLDOWN, MOON_BURST_DAMAGE, MOON_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(24, 24, 84);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {NIGHT_SPLINTERS, NIGHT_DAMAGE}, "big", new double[] {MOON_BURST_DAMAGE, MOON_RECHARGE / 20.0});
    }

    /** Dark Mode: splinters gather over your shoulders and go one after the other. */
    static void night(ServerPlayer p) {
        Vec3 ahead = KitTargeting.horizontalLook(p), side = new Vec3(-ahead.z, 0, ahead.x);
        for (int i = 0; i < NIGHT_SPLINTERS; i++) {
            double across = i - (NIGHT_SPLINTERS - 1) / 2.0;
            Vec3 start = beside(p, p.getEyePosition(), side.scale(across * 1.1).add(ahead.scale(0.6)).add(0, 0.75 - Math.abs(across) * 0.35, 0));
            SpellBoltEntity.wait(p, NIGHT_BOLT, start, 3 + 2 * i, NIGHT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        }
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 0.5f);
        KitFx.sound(p, SoundEvents.PHANTOM_FLAP, 0.4f, 1.5f);
    }

    /** Dark Mode's big one: a cold, dark moon that drifts to where you look and bursts there ({@link SpellBoltEntity}). */
    static void moon(ServerPlayer p) {
        Vec3 look = p.getLookAngle(), from = beside(p, p.getEyePosition(), look.scale(2.2));
        int life = (int) Math.clamp(aim(p, SpellTuning.AIM_RANGE).distanceTo(from) / MOON_SPEED, 6, MOON_LIFE);
        fx(p.serverLevel(), Shape.CAST, School.NIGHT, p, p.position(), Vec3.ZERO, 1.3, 14);
        SpellBoltEntity moon = SpellBoltEntity.fire(p, MOON_BOLT, look, MOON_SPEED, life);
        moon.setPos(from);
        KitFx.sound(p, SoundEvents.WARDEN_SONIC_CHARGE, 1, 1.3f);
        KitFx.sound(p, SoundEvents.PLAYER_HURT_FREEZE, 0.8f, 0.5f);
    }

    /** What the moon does to those around it on its way. */
    static void moonPasses(ServerPlayer p, Vec3 at, int age) {
        ServerLevel level = p.serverLevel();
        for (Entity shot : enemyProjectiles(level, at, MOON_REACH)) {
            fx(level, Shape.HIT, School.NIGHT, p, shot.position(), at.subtract(shot.position()).normalize(), 0.4, 0);
            shot.discard();
        }
        if (age % MOON_EVERY != 0) return;
        for (LivingEntity e : enemiesNear(p, at, MOON_REACH)) {
            if (!clear(level, p, at, center(e))) continue;
            areaHit(p, e, KEY, MOON_DAMAGE, Vec3.ZERO, 1, 0.3);
            slow(e, 40);
            fx(level, Shape.HIT, School.NIGHT, p, center(e), new Vec3(0, 1, 0), 0.8, 0);
        }
        KitFx.sound(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 0.5f);
    }

    static void moonBursts(ServerPlayer p, Vec3 at) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.BLAST, School.NIGHT, p, at, Vec3.ZERO, MOON_BURST_RADIUS, 0);
        KitFx.sound(level, at, SoundEvents.GLASS_BREAK, 1.5f, 0.5f);
        KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.2f);
        Push.blast(level, at, MOON_BURST_RADIUS, LooseHits.METEOR, p);
        for (LivingEntity e : enemiesNear(p, at, MOON_BURST_RADIUS)) {
            if (!clear(level, p, at, center(e))) continue;
            areaHit(p, e, KEY, MOON_BURST_DAMAGE, away(at, e, 0.5, 0.35), 4, 0.6);
            slow(e, 60);
        }
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(NIGHT_BOLT, MOON_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType NIGHT_BOLT = new BoltType("night") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return NIGHT_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, NIGHT_DAMAGE, bolt, push, true, 1);
            fx(level, Shape.HIT, School.NIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.7, 0);
            KitFx.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 0.6f);
        }

        @Override
        public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
            return bolt.seek(owner, velocity, NIGHT_TURN);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.NIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.5, 0);
        }
    };

    public static final BoltType MOON_BOLT = new BoltType("moon") {
        @Override
        public boolean passes() {
            return true;
        }

        @Override
        public void passing(ServerPlayer owner, Vec3 at, int age) {
            moonPasses(owner, at, age);
        }

        @Override
        public void burst(ServerPlayer owner, Vec3 at) {
            moonBursts(owner, at);
        }
    };
}
