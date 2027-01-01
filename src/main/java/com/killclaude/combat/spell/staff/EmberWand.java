package com.killclaude.combat.spell.staff;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.loot.TierPower;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Ember Staff (its id is still ember_wand): two fireballs and a great one; Meteor. */
public final class EmberWand extends StaffSpell {
    public static final int EMBER_COOLDOWN = 18;
    public static final double EMBER_DAMAGE = 20;
    public static final double EMBER_SPLASH = 8;
    public static final double EMBER_SPLASH_RADIUS = 2.5;
    // The chain's third cast
    public static final int PYRE_COOLDOWN = 24;
    public static final double PYRE_DAMAGE = 36;
    public static final double PYRE_SPLASH = 14;
    public static final double PYRE_SPLASH_RADIUS = 3.5;
    // Meteor (Ember Staff)
    public static final int METEOR_RECHARGE = 200;
    public static final double METEOR_RADIUS = 5;
    /** At the middle; half as much at the edge. */
    public static final double METEOR_DAMAGE = 44;

    private static final ResourceLocation KEY = KcIds.id("ember_wand");

    EmberWand() {
        super("ember_wand", Tier.RARE);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA, BuildTag.HEAVY, BuildTag.EFFECT);
    }

    @Override
    public String about() {
        return "fireballs that burst and burn, and a meteor";
    }

    @Override
    public int cooldown() {
        return EMBER_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        ember(p, EMBER_BOLT);
    }

    @Override
    public int chain() {
        return 3;
    }

    @Override
    public void step(ServerPlayer p, ItemStack stack, int step) {
        ember(p, step == 2 ? PYRE_BOLT : EMBER_BOLT);
    }

    @Override
    public int stepCooldown(int step) {
        return step == 2 ? PYRE_COOLDOWN : EMBER_COOLDOWN;
    }

    @Override
    public String move() {
        return "thrust";
    }

    @Override
    public int recharge() {
        return METEOR_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        meteor(p);
    }

    @Override
    public double perSecond() {
        return perSecond(2 * EMBER_DAMAGE + PYRE_DAMAGE, 2 * EMBER_COOLDOWN + PYRE_COOLDOWN, METEOR_DAMAGE, METEOR_RECHARGE) + SpellTuning.EMBER_BURN_DAMAGE;
    }

    @Override
    public double share() {
        return TierPower.AREA;
    }

    @Override
    public Demo demo() {
        return new Demo(44, 24, 56);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {EMBER_DAMAGE, PYRE_DAMAGE}, "big", new double[] {METEOR_DAMAGE, METEOR_RECHARGE / 20.0});
    }

    static void ember(ServerPlayer p, BoltType bolt) {
        boolean great = bolt == PYRE_BOLT;
        SpellBoltEntity.fire(p, bolt, p.getLookAngle(), SpellTuning.WAND_BOLT_SPEED * (great ? 0.7 : 0.85), SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.FIRE, p, HAND, p.getLookAngle(), great ? 0.8 : 0.35, 0);
        KitFx.magic(p, SoundEvents.BLAZE_SHOOT, great ? 1.0f : 0.6f, great ? 0.8f : 1.4f);
    }

    /** Meteor: a burning rock out of the sky, or from just under the ceiling indoors. */
    static void meteor(ServerPlayer p) {
        fx(p.serverLevel(), Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.2, SpellTuning.METEOR_FALL);
        KitFx.magic(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.2f);
        Magic.meteor(p, floorUnder(p.serverLevel(), p, aim(p, SpellTuning.AIM_RANGE)), KEY, METEOR_RADIUS, METEOR_DAMAGE, 1);
    }

    private static void emberSplash(ServerPlayer owner, Entity bolt, Vec3 at, LivingEntity except, double radius, double damage) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.BLAST, School.FIRE, owner, at, Vec3.ZERO, radius, 0);
        KitFx.magic(level, at, SoundEvents.FIRECHARGE_USE, 0.8f, 0.9f);
        KitFx.magic(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.35f, 1.7f);
        Push.blast(level, at, radius, LooseHits.EMBER, owner);
        for (LivingEntity e : enemiesNear(owner, at, radius)) {
            if (e == except) continue;
            hit(owner, e, KEY, DamageEvent.Kind.AREA, damage, bolt, Vec3.ZERO, false, 0);
        }
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(EMBER_BOLT, PYRE_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType EMBER_BOLT = emberBolt("ember", EMBER_DAMAGE, EMBER_SPLASH, EMBER_SPLASH_RADIUS);
    /** The finisher's: bigger, slower, a wider burst. */
    public static final BoltType PYRE_BOLT = emberBolt("pyre", PYRE_DAMAGE, PYRE_SPLASH, PYRE_SPLASH_RADIUS);

    private static BoltType emberBolt(String id, double direct, double splash, double radius) {
        return new BoltType(id) {
            @Override
            public double damage(SpellBoltEntity bolt) {
                return direct;
            }

            @Override
            public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
                ServerLevel level = owner.serverLevel();
                Vec3 push = push(bolt);
                Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, direct, bolt, push, true, 2);
                emberSplash(owner, bolt, center(target), target, radius, splash);
                burn(owner, target, KEY);
            }

            @Override
            public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
                emberSplash(owner, bolt, at, null, radius, splash);
            }
        };
    }
}
