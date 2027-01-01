package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Overclock: a stream of fire; Thermal Runaway. */
public final class Overclock extends TomeSpell {
    // Overclock (Legendary): a stream of fire for as long as you hold it
    public static final int BREATH_COOLDOWN = 4;
    public static final double BREATH_DAMAGE = 6;
    public static final double BREATH_RANGE = 7.5;
    /** Half the stream's width at your hand, and how much wider it gets with every block. */
    public static final double BREATH_NARROW = 0.6, BREATH_WIDENS = 0.3;
    /** Five hits a second: each counts for this much of a hit for items. */
    public static final double BREATH_PROC = 0.5;
    // Its big spell, Thermal Runaway: rings of fire pillars round you, each further out than the last
    public static final int RUNAWAY_RECHARGE = 200;
    public static final int RUNAWAY_WINDUP = 6;
    public static final int RUNAWAY_RINGS = 3;
    /** Blocks from one ring to the next, and ticks. */
    public static final double RUNAWAY_STEP = 2.6;
    public static final int RUNAWAY_EVERY = 5;
    public static final double RUNAWAY_HEIGHT = 5;
    public static final double RUNAWAY_DAMAGE = 56;

    private static final ResourceLocation KEY = KcIds.id("overclock");

    Overclock() {
        super("overclock", Tier.LEGENDARY);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String about() {
        return "a stream of fire at close range, and rings of fire pillars that break out round its owner";
    }

    @Override
    public int cooldown() {
        return BREATH_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        breath(p);
    }

    /** A stream, not casts: the arm stays up, and it counts as a cast three times a second. */
    @Override
    public boolean counts(ServerPlayer p) {
        return p.level().getGameTime() % 12 < BREATH_COOLDOWN;
    }

    @Override
    public int recharge() {
        return RUNAWAY_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        runaway(p);
    }

    @Override
    public double perSecond() {
        return perSecond(BREATH_DAMAGE, BREATH_COOLDOWN, RUNAWAY_DAMAGE, RUNAWAY_RECHARGE);
    }

    @Override
    public double share() {
        return TierPower.AREA;
    }

    @Override
    public Demo demo() {
        return new Demo(30, 10, 40);
    }

    /** Overclock: one puff of a stream of fire. Everyone in it is hurt, however many. */
    static void breath(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        fx(level, Shape.BREATH, School.FIRE, p, eye, look, BREATH_RANGE, BREATH_COOLDOWN + 1);
        long now = level.getGameTime();
        if (now % 8 < BREATH_COOLDOWN) KitFx.magic(p, SoundEvents.BLAZE_SHOOT, 0.35f, 0.6f + p.getRandom().nextFloat() * 0.2f);
        if (now % 16 < BREATH_COOLDOWN) KitFx.magic(p, SoundEvents.FIRE_AMBIENT, 1.2f, 0.8f);
        double half = BREATH_RANGE / 2;
        for (LivingEntity e : enemiesNear(p, eye.add(look.scale(half)), half + 2)) {
            Vec3 to = center(e).subtract(eye);
            double along = to.dot(look), beside = to.subtract(look.scale(along)).length(), body = e.getBbWidth() / 2;
            if (along < -0.5 || along > BREATH_RANGE + body) continue;
            if (beside > BREATH_NARROW + Math.max(0, along) * BREATH_WIDENS + body) continue;
            if (!clear(level, p, eye, center(e))) continue;
            if (!e.isAlive()) continue;
            Combat.api().damage(DamageEvent.of(p, e, KEY, DamageEvent.Kind.RANGED, BREATH_DAMAGE)
                    .direct(p).knockback(look.scale(0.04)).hitStop(0).proc(BREATH_PROC, 0));
            e.igniteForTicks(30);
        }
    }

    /** Where the pillars of one ring of Thermal Runaway stand. The client works out the same places. */
    public static int runawayPillars(int ring) {
        return 6 + 4 * ring;
    }

    /**
     * Thermal Runaway: fire breaks out of the floor in rings round you, each further out than the last. You stand in
     * the eye of it. Everyone is hit once, by the ring that reaches them.
     */
    static void runaway(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = floorUnder(level, p, p.position().add(0, 0.5, 0));
        double reach = RUNAWAY_STEP * (RUNAWAY_RINGS + 0.5);
        ResourceLocation source = KEY;
        fx(level, Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.5, RUNAWAY_WINDUP + RUNAWAY_RINGS * RUNAWAY_EVERY);
        fx(level, Shape.MARK, School.FIRE, p, c, Vec3.ZERO, reach, RUNAWAY_WINDUP + RUNAWAY_EVERY);
        KitFx.magic(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.8f, 0.9f);
        KitFx.magic(p, SoundEvents.BLAZE_AMBIENT, 0.8f, 0.6f);
        Set<LivingEntity> burnt = new HashSet<>();
        DelayedHits.later(Math.max(1, RUNAWAY_WINDUP - RUNAWAY_EVERY), () -> DelayedHits.repeat(RUNAWAY_EVERY, RUNAWAY_RINGS, i -> {
            if (gone(p, level)) return false;
            double r = RUNAWAY_STEP * (i + 1), halfStep = RUNAWAY_STEP / 2;
            fx(level, Shape.PILLARS, School.FIRE, p, c, new Vec3(runawayPillars(i), i * 0.5, RUNAWAY_HEIGHT), r, 16);
            KitFx.magic(level, c, SoundEvents.FIRECHARGE_USE, 1.5f, 0.5f + 0.1f * i);
            KitFx.magic(level, c, SoundEvents.GENERIC_EXPLODE.value(), 1.0f + 0.3f * i, 1.1f - 0.15f * i);
            Vec3 middle = c.add(0, 1.2, 0);
            Push.blast(level, middle, r + halfStep, LooseHits.STRIKE, p);
            for (LivingEntity e : over(p, c, r + halfStep, RUNAWAY_HEIGHT)) {
                // The first ring also burns whoever stands right beside you.
                if (i > 0 && e.position().subtract(c).horizontalDistance() < r - halfStep - e.getBbWidth() / 2) continue;
                if (!clear(level, p, middle, center(e)) || !burnt.add(e)) continue;
                areaHit(p, e, source, RUNAWAY_DAMAGE, away(c, e, 0.3, 0.55), 3, 0.6);
                burn(p, e, source);
            }
            return true;
        }));
    }
}
