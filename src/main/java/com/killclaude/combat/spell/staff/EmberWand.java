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

/** Ember Wand: fireballs; Meteor. */
public final class EmberWand extends StaffSpell {
    public static final int EMBER_COOLDOWN = 16;
    public static final double EMBER_DAMAGE = 20;
    public static final double EMBER_SPLASH = 8;
    public static final double EMBER_SPLASH_RADIUS = 2.5;
    // Meteor (Ember Wand)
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
        ember(p);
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
        return perSecond(EMBER_DAMAGE, EMBER_COOLDOWN, METEOR_DAMAGE, METEOR_RECHARGE) + SpellTuning.EMBER_BURN_DAMAGE;
    }

    @Override
    public double share() {
        return TierPower.AREA;
    }

    @Override
    public Demo demo() {
        return new Demo(20, 20, 44);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {EMBER_DAMAGE}, "big", new double[] {METEOR_DAMAGE, METEOR_RECHARGE / 20.0});
    }

    static void ember(ServerPlayer p) {
        SpellBoltEntity.fire(p, EMBER_BOLT, p.getLookAngle(), SpellTuning.WAND_BOLT_SPEED * 0.85, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.FIRE, p, HAND, p.getLookAngle(), 0.35, 0);
        KitFx.sound(p, SoundEvents.BLAZE_SHOOT, 0.6f, 1.4f);
    }

    /** Meteor: a burning rock out of the sky, or from just under the ceiling indoors. */
    static void meteor(ServerPlayer p) {
        fx(p.serverLevel(), Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.2, SpellTuning.METEOR_FALL);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.2f);
        Magic.meteor(p, floorUnder(p.serverLevel(), p, aim(p, SpellTuning.AIM_RANGE)), KEY, METEOR_RADIUS, METEOR_DAMAGE, 1);
    }

    private static void emberSplash(ServerPlayer owner, Entity bolt, Vec3 at, LivingEntity except) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.BLAST, School.FIRE, owner, at, Vec3.ZERO, EMBER_SPLASH_RADIUS, 0);
        KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.8f, 0.9f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.35f, 1.7f);
        Push.blast(level, at, EMBER_SPLASH_RADIUS, LooseHits.EMBER, owner);
        for (LivingEntity e : enemiesNear(owner, at, EMBER_SPLASH_RADIUS)) {
            if (e == except) continue;
            hit(owner, e, KEY, DamageEvent.Kind.AREA, EMBER_SPLASH, bolt, Vec3.ZERO, false, 0);
        }
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(EMBER_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType EMBER_BOLT = new BoltType("ember") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return EMBER_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, EMBER_DAMAGE, bolt, push, true, 2);
            emberSplash(owner, bolt, center(target), target);
            burn(owner, target, KEY);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            emberSplash(owner, bolt, at, null);
        }
    };
}
