package com.killclaude.combat.gun.own;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.weapon.KitTargeting;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.Value;
import io.redspace.irons_artifice.data.ValueModifier;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import java.util.List;
import java.util.Objects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What tricks on Iron's Arms' bullet are made of. */
public final class ShotMath {
    private ShotMath() {}

    /** Bounces or enemies behind a bullet so far, and its damage before any of them. */
    private static final ComponentType<Value> STEPS = new ComponentType<>(KcIds.id("signature_steps"), () -> Value.of(0));
    private static final ComponentType<Value> STEP_BASE = new ComponentType<>(KcIds.id("signature_base"), () -> Value.of(0));

    public static int percent(double fraction) {
        return (int) Math.round(fraction * 100);
    }

    public static void multiply(ShotComponentMap shot, ComponentType<Value> type, double factor) {
        shot.modifyValue(type, new ValueModifier(factor - 1, ValueModifier.Operation.MULTIPLY_TOTAL));
    }

    public static void add(ShotComponentMap shot, ComponentType<Value> type, double amount) {
        shot.modifyValue(type, new ValueModifier(amount, ValueModifier.Operation.ADD));
    }

    /** For {@code ON_SHOT}: this shot does so many times its damage, every pellet of it. */
    public static void scaleDamage(ShotProfile shot, double factor) {
        shot.modifyValue(ShotComponents.DAMAGE, new ValueModifier(factor - 1, ValueModifier.Operation.MULTIPLY_TOTAL));
    }

    /** What a gun hurts besides its bullet: no crit, items answer half as often. {@code id} names it in the stats. */
    public static void secondary(LivingEntity attacker, LivingEntity target, String id, DamageEvent.Kind kind, double amount) {
        Combat.api().damage(DamageEvent.of(attacker, target, KcIds.id(id), kind, amount)
                .weapon(heldGun(attacker)).noCrit().hitStop(0).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0));
    }

    public static List<LivingEntity> enemiesNear(Entity attacker, Vec3 at, double radius) {
        return attacker.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
                e -> e.isAlive() && KitTargeting.isValidTarget(attacker, e) && e.getBoundingBox().getCenter().distanceToSqr(at) <= radius * radius);
    }

    private static @Nullable ItemStack heldGun(LivingEntity shooter) {
        return GunKit.isGun(shooter.getMainHandItem()) ? shooter.getMainHandItem() : null;
    }

    /** The gun this bullet came from, if it is still in hand and not reloading: swapping guns before the bullet lands forfeits a refund. */
    public static @Nullable ItemStack stillHeld(LivingEntity shooter, Bullet bullet) {
        ItemStack held = shooter.getMainHandItem(), fired = bullet.getProfile().itemStack();
        boolean same = held.getItem() instanceof GunItem && held.is(fired.getItem())
                && Objects.equals(GunBuilds.buildId(held), GunBuilds.buildId(fired)) && !GunItem.isReloading(held);
        return same ? held : null;
    }

    // --- A bullet that grows on its way ---------------------------------------------------------------

    /** How often {@link #grow} has been called on this bullet. */
    public static int steps(ShotProfile shot) {
        return (int) shot.value(STEPS);
    }

    /** Makes a flying bullet do {@code factor} times what it did when it left. Its component map is its own; the values in it are shared between pellets, so they are replaced, never edited. */
    public static void grow(ShotProfile shot, int steps, double factor) {
        ShotComponentMap components = shot.components();
        if (!components.has(STEP_BASE)) components.set(STEP_BASE, Value.of(shot.value(ShotComponents.DAMAGE)));
        components.set(STEPS, Value.of(steps));
        components.set(ShotComponents.DAMAGE, Value.of(shot.value(STEP_BASE) * factor));
    }
}
