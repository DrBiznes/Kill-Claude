package com.killclaude.combat.spell.staff;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.StaffSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import java.util.HashSet;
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

/** Cutting Edge: crescents of light; Bleeding Edge. */
public final class CuttingEdge extends StaffSpell {
    // Cutting Edge (Legendary): a wide crescent of light that goes through everyone
    public static final int CRESCENT_COOLDOWN = 14;
    public static final double CRESCENT_DAMAGE = 24;
    /** The chain's third cast: a crescent nearly twice as wide. */
    public static final int REAP_COOLDOWN = 24;
    public static final double REAP_DAMAGE = 46;
    public static final double REAP_HALF_WIDTH = 2.3;
    public static final double CRESCENT_SPEED = 1.6;
    public static final int CRESCENT_LIFE = 16;
    public static final double CRESCENT_HALF_WIDTH = 1.3;
    // Its big spell, Bleeding Edge: a sword of light as long as a room, swung from right to left
    public static final int SWORD_RECHARGE = 200;
    public static final int SWORD_WINDUP = 8;
    public static final int SWORD_SWING = 6;
    public static final double SWORD_LENGTH = 10;
    /** Degrees, half to either side of where you look. */
    public static final double SWORD_ARC = 160;
    /** Whoever is no further above or below you than this is in its way. */
    public static final double SWORD_TALL = 3;
    public static final double SWORD_DAMAGE = 80;

    private static final ResourceLocation KEY = KcIds.id("cutting_edge");

    CuttingEdge() {
        super("cutting_edge", Tier.LEGENDARY);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String about() {
        return "wide crescents of light that go through everyone, and a sword of light ten blocks long swung across the room";
    }

    @Override
    public int cooldown() {
        return CRESCENT_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        crescent(p, CRESCENT_BOLT);
    }

    @Override
    public int chain() {
        return 3;
    }

    @Override
    public void step(ServerPlayer p, ItemStack stack, int step) {
        crescent(p, step == 2 ? REAP_BOLT : CRESCENT_BOLT);
    }

    @Override
    public int stepCooldown(int step) {
        return step == 2 ? REAP_COOLDOWN : CRESCENT_COOLDOWN;
    }

    @Override
    public String move() {
        return "sweep";
    }

    @Override
    public int recharge() {
        return SWORD_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        greatsword(p);
    }

    @Override
    public double perSecond() {
        return perSecond(2 * CRESCENT_DAMAGE + REAP_DAMAGE, 2 * CRESCENT_COOLDOWN + REAP_COOLDOWN, SWORD_DAMAGE, SWORD_RECHARGE);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {CRESCENT_DAMAGE, REAP_DAMAGE});
    }

    @Override
    public Demo demo() {
        return new Demo(36, 24, 42);
    }

    /** Cutting Edge: a crescent of light as wide as a doorway, through everyone in its way ({@link SpellBoltEntity}). */
    static void crescent(ServerPlayer p, BoltType type) {
        boolean great = type == REAP_BOLT;
        SpellBoltEntity.fire(p, type, p.getLookAngle(), CRESCENT_SPEED, CRESCENT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), great ? 0.9 : 0.35, 0);
        KitFx.magic(p, SoundEvents.PLAYER_ATTACK_SWEEP, great ? 1.3f : 0.8f, great ? 0.7f : 1.3f);
        KitFx.magic(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.6f);
    }

    /**
     * Bleeding Edge: a sword of light, far too big, gathers over your shoulder and is swung from right to left at the
     * height of your chest. It cuts everyone it passes, once, and the shots it passes are gone.
     */
    static void greatsword(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        ResourceLocation source = KEY;
        fx(level, Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.6, SWORD_WINDUP + SWORD_SWING);
        fx(level, Shape.SWEEP, School.LIGHT, p, p.position(), KitTargeting.horizontalLook(p), SWORD_LENGTH, SWORD_WINDUP + SWORD_SWING);
        KitFx.magic(p, SoundEvents.BEACON_POWER_SELECT, 1.0f, 0.7f);
        KitFx.magic(p, SoundEvents.WARDEN_SONIC_CHARGE, 0.8f, 1.6f);
        DelayedHits.later(SWORD_WINDUP, () -> {
            if (gone(p, level)) return;
            Vec3 dir = KitTargeting.horizontalLook(p), left = new Vec3(dir.z, 0, -dir.x);
            KitFx.magic(p, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.2f, 0.6f);
            KitFx.magic(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
            Set<LivingEntity> cut = new HashSet<>();
            DelayedHits.repeat(1, SWORD_SWING, i -> {
                if (gone(p, level)) return false;
                Vec3 c = p.position().add(0, 1.0, 0);
                // It started on the right. Whoever stands this far round by now, it has passed.
                double half = SWORD_ARC / 2, passed = half - SWORD_ARC * (i + 1) / SWORD_SWING;
                for (Entity shot : enemyProjectiles(level, c, SWORD_LENGTH)) {
                    if (Math.abs(shot.getY() - c.y) > SWORD_TALL || !swept(dir, shot.position().subtract(c), half, passed)) continue;
                    fx(level, Shape.HIT, School.LIGHT, p, shot.position(), left, 0.5, 0);
                    shot.discard();
                }
                for (LivingEntity e : enemiesNear(p, c, SWORD_LENGTH)) {
                    Vec3 to = center(e).subtract(c);
                    if (Math.abs(to.y) > SWORD_TALL + e.getBbHeight() / 2 || !swept(dir, to, half, passed)) continue;
                    if (!clear(level, p, c, center(e)) || !cut.add(e)) continue;
                    fx(level, Shape.HIT, School.LIGHT, p, center(e), left, 1.4, 0);
                    KitFx.magic(level, center(e), SoundEvents.TRIDENT_HIT, 1.0f, 0.6f);
                    areaHit(p, e, source, SWORD_DAMAGE, left.scale(0.7).add(0, 0.3, 0), 5, 0.6);
                }
                if (i == SWORD_SWING / 2) Push.blast(level, c.add(dir.scale(SWORD_LENGTH / 2)), SWORD_LENGTH / 2, LooseHits.METEOR, p);
                return true;
            });
        });
    }

    /** Whether the sword has passed something by now: {@code to} is where it is from the caster, positive angles are to the right. */
    private static boolean swept(Vec3 dir, Vec3 to, double half, double passed) {
        Vec3 flat = to.multiply(1, 0, 1);
        if (flat.lengthSqr() < 1.5 * 1.5) return true; // right beside you
        double angle = Math.toDegrees(Math.atan2(dir.x * flat.z - dir.z * flat.x, dir.dot(flat)));
        return angle <= half + 6 && angle >= passed - 6;
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(CRESCENT_BOLT, REAP_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType CRESCENT_BOLT = crescentBolt("crescent", CRESCENT_DAMAGE, CRESCENT_HALF_WIDTH);
    public static final BoltType REAP_BOLT = crescentBolt("reap", REAP_DAMAGE, REAP_HALF_WIDTH);

    private static BoltType crescentBolt(String id, double damage, double halfWidth) {
        return new BoltType(id) {
            @Override
            public double damage(SpellBoltEntity bolt) {
                return damage;
            }

            @Override
            public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
                ServerLevel level = owner.serverLevel();
                Vec3 push = push(bolt), at = bolt.position();
                Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, damage, bolt, push.scale(1.5), true, 2);
                fx(level, Shape.HIT, School.LIGHT, owner, center(target), bolt.getDeltaMovement().normalize(), 0.9, 0);
                KitFx.magic(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.5f);
            }

            @Override
            public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
                fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 1.1, 0);
                KitFx.magic(owner.serverLevel(), at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7f, 1.3f);
            }

            @Override
            public double through() {
                return halfWidth;
            }
        };
    }
}
