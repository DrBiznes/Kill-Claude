package com.killclaude.combat;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One hit travelling through the pipeline. Mutable on purpose: the phases that change a hit ({@code MODIFY_HIT},
 * {@code ON_WEAKNESS}, {@code ON_DAMAGE_TAKEN}) edit it in order; what reacts to it ({@code ON_HIT}, {@code ON_CRIT},
 * {@code ON_KILL}) only reads it. Create with {@link #of} and submit via {@code Combat.api().damage(event)} on the
 * server thread only.
 */
public final class DamageEvent {
    public static final int DEFAULT_HIT_STOP_TICKS = 2;
    /** Proc chains stop at this depth so loops cannot run away. */
    public static final int MAX_PROC_DEPTH = 3;

    /** {@code PHYSICS}: a moving Sable body hit the target (COMBAT §2.7a). Capped per hit by {@code physics/PhysicsDamage}. */
    public enum Kind { MELEE, RANGED, AREA, STATUS, PHYSICS }

    public final @Nullable LivingEntity attacker;
    public final LivingEntity target;
    public final ResourceLocation sourceId;
    public final Kind kind;

    /** Starts as the base amount (before attacker DAMAGE stat); the pipeline rewrites it. Once it has landed: what the target lost. */
    public double amount;
    /**
     * What it was as it reached the target: crit, bonuses and the target's weaknesses in it, the target's defence not yet.
     * Set by the pipeline. A share of a hit, and a hit that has to be this big, go by this.
     */
    public double struck;
    /** {@link #amount} is what strikes already: the pipeline adds no weapon version and no DAMAGE stat. For a share of another hit. */
    public boolean exact;
    /** What it is besides its kind. */
    public final Set<HitTag> tags = EnumSet.noneOf(HitTag.class);
    /** Everything that was set off on the way to this hit, itself last. Empty for a hit nothing set off. */
    public List<ResourceLocation> chain = List.of();
    /** Projectile or other entity that physically delivered the hit, if any. */
    public @Nullable Entity direct;
    /** The weapon it came from, when whoever made the hit knows it. Otherwise {@code combat/loot/WeaponVersions} finds it by {@link #sourceId}. */
    public @Nullable ItemStack weapon;
    public boolean canCrit = true;
    public boolean crit;
    public double procCoefficient = 1.0;
    public int procDepth = 0;
    /** Velocity impulse added to the target (already directional). Scaled by attacker KNOCKBACK. */
    public Vec3 knockback = Vec3.ZERO;
    public int hitStopTicks = DEFAULT_HIT_STOP_TICKS;
    public boolean cancelled;

    private DamageEvent(@Nullable LivingEntity attacker, LivingEntity target, ResourceLocation sourceId, Kind kind, double amount) {
        this.attacker = attacker;
        this.target = target;
        this.sourceId = sourceId;
        this.kind = kind;
        this.amount = amount;
    }

    public static DamageEvent of(@Nullable LivingEntity attacker, LivingEntity target, ResourceLocation sourceId, Kind kind, double baseAmount) {
        return new DamageEvent(attacker, target, sourceId, kind, baseAmount);
    }

    public DamageEvent direct(@Nullable Entity direct) { this.direct = direct; return this; }
    public DamageEvent weapon(@Nullable ItemStack weapon) { this.weapon = weapon; return this; }
    public DamageEvent knockback(Vec3 impulse) { this.knockback = impulse; return this; }
    public DamageEvent hitStop(int ticks) { this.hitStopTicks = ticks; return this; }
    public DamageEvent noCrit() { this.canCrit = false; return this; }
    public DamageEvent proc(double coefficient, int depth) { this.procCoefficient = coefficient; this.procDepth = depth; return this; }
    public DamageEvent exact() { this.exact = true; return this; }
    public DamageEvent tag(HitTag... more) { tags.addAll(List.of(more)); return this; }

    public boolean is(HitTag tag) {
        return tags.contains(tag);
    }

    /**
     * This hit was set off by {@code cause}: one step deeper, and it remembers everything that led to it. Nothing in
     * {@link #chain} is set off again further down, so two items can't hand a hit back and forth.
     */
    public DamageEvent after(DamageEvent cause, double coefficient) {
        List<ResourceLocation> all = new ArrayList<>(cause.chain);
        all.add(sourceId);
        this.chain = List.copyOf(all);
        return proc(coefficient, cause.procDepth + 1);
    }

    /** Whether {@code source} made this hit or had a part in what led to it. */
    public boolean cameFrom(ResourceLocation source) {
        return sourceId.equals(source) || chain.contains(source);
    }
}
