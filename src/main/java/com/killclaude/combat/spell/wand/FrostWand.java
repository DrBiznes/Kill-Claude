package com.killclaude.combat.spell.wand;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.WandSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Frost Wand: a fan of ice; Ice Wave. */
public final class FrostWand extends WandSpell {
    public static final int FROST_COOLDOWN = 18;
    public static final int FROST_SHARDS = 5;
    public static final double FROST_SPREAD_DEGREES = 28;
    public static final double FROST_DAMAGE = 5;
    public static final int FROST_SLOW_TICKS = 40;
    public static final int FROST_LIFE = 14;
    // Ice Wave (Frost Wand)
    public static final int WAVE_RECHARGE = 150;
    public static final int WAVE_LENGTH = 16;
    public static final double WAVE_HALF_WIDTH = 1.9;
    public static final double WAVE_DAMAGE = 15;
    public static final int WAVE_FREEZE = 35;

    private static final ResourceLocation KEY = KcIds.id("frost_wand");

    FrostWand() {
        super("frost_wand", Tier.UNCOMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String about() {
        return "a fan of ice that slows, and crystals along the floor that freeze what they hit";
    }

    @Override
    public int cooldown() {
        return FROST_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        frost(p);
    }

    @Override
    public int recharge() {
        return WAVE_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        iceWave(p);
    }

    @Override
    public double perSecond() {
        return perSecond(FROST_SHARDS * FROST_DAMAGE, FROST_COOLDOWN, WAVE_DAMAGE, WAVE_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(20, 16, 48);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {FROST_SHARDS, FROST_DAMAGE}, "big", new double[] {WAVE_DAMAGE, WAVE_RECHARGE / 20.0});
    }

    static void frost(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        int n = FROST_SHARDS;
        for (int i = 0; i < n; i++) {
            double yaw = Math.toRadians(-FROST_SPREAD_DEGREES / 2 + FROST_SPREAD_DEGREES * i / (n - 1));
            Vec3 dir = look.yRot((float) yaw);
            SpellBoltEntity.fire(p, FROST_BOLT, dir, SpellTuning.WAND_BOLT_SPEED, FROST_LIFE);
        }
        fx(p.serverLevel(), Shape.HIT, School.FROST, p, HAND, look, 0.35, 0);
        KitFx.sound(p, SoundEvents.GLASS_BREAK, 0.6f, 1.8f);
    }

    /** Ice Wave: crystals break out of the floor in a line away from you, and hold what they hit. */
    static void iceWave(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = KitTargeting.horizontalLook(p);
        fx(level, Shape.CAST, School.FROST, p, p.position(), Vec3.ZERO, 1.1, 10);
        KitFx.sound(p, SoundEvents.PLAYER_HURT_FREEZE, 0.9f, 0.7f);
        Set<LivingEntity> hit = new HashSet<>();
        // From the floor, so a jump cast still works. at[0] is where the last crystal stood.
        Vec3[] at = {floorUnder(level, p, p.position().add(0, 0.5, 0)).add(dir.scale(0.8))};
        DelayedHits.repeat(1, WAVE_LENGTH, i -> {
            if (gone(p, level)) return false;
            Vec3 from = at[0].add(0, 1.2, 0);
            Vec3 to = from.add(dir);
            // Before the wall check: a crate in the way is thrown, and then stops the wave.
            Push.blast(level, at[0], WAVE_HALF_WIDTH, LooseHits.ICE_WAVE, p);
            if (!clear(level, p, from, to)) return false; // a wall two blocks high stops it; a step does not
            BlockHitResult ground = level.clip(new ClipContext(to, to.subtract(0, 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (ground.getType() == HitResult.Type.MISS) return false;
            at[0] = SableBridge.toWorld(level, ground.getLocation());
            double grow = 0.55 + 0.45 * i / (WAVE_LENGTH - 1.0);
            fx(level, Shape.SPIKES, School.FROST, p, at[0], dir, 2.4 * grow, WAVE_FREEZE);
            if (i % 2 == 0) KitFx.sound(level, at[0], SoundEvents.GLASS_BREAK, 0.8f, 0.7f + 0.04f * i);
            Vec3 middle = at[0].add(0, 1, 0);
            for (LivingEntity e : enemiesNear(p, middle, WAVE_HALF_WIDTH)) {
                if (!hit.add(e)) continue;
                areaHit(p, e, KEY, WAVE_DAMAGE, new Vec3(0, 0.15, 0), 3, 0.6);
                slow(e, WAVE_FREEZE * 2);
                if (e.isAlive() && !heavy(e)) Combat.api().hitStop(e, WAVE_FREEZE);
                fx(level, Shape.HIT, School.FROST, p, center(e), dir, 1.0, 0);
            }
            return true;
        });
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(FROST_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType FROST_BOLT = new BoltType("frost") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return FROST_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, FROST_DAMAGE, bolt, push, true, 1);
            slow(target, FROST_SLOW_TICKS);
            fx(level, Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
        }
    };
}
