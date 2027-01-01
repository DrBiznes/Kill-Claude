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
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.SableBridge;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Spin Lock: blades of wind; Cyclone. */
public final class SpinLock extends StaffSpell {
    // Spin Lock (Rare): blades of wind at short range that shove
    public static final int GUST_COOLDOWN = 10;
    public static final double GUST_DAMAGE = 17;
    /** The chain's third cast: a blade nearly twice as wide that shoves much harder. */
    public static final int GALE_COOLDOWN = 18;
    public static final double GALE_DAMAGE = 28;
    public static final double GALE_PUSH = 1.0;
    public static final double GALE_HALF_WIDTH = 2.4;
    public static final double GUST_SPEED = 1.5;
    public static final int GUST_LIFE = 5;
    public static final double GUST_PUSH = 0.45;
    // Its big spell, Cyclone: a whirlwind that walks ahead of you and takes light enemies round with it
    public static final int CYCLONE_RECHARGE = 200;
    public static final int CYCLONE_TICKS = 60;
    public static final double CYCLONE_SPEED = 0.3;
    public static final double CYCLONE_RADIUS = 4.5;
    public static final double CYCLONE_TALL = 7;
    public static final int CYCLONE_EVERY = 6;
    public static final double CYCLONE_DAMAGE = 5;

    private static final ResourceLocation KEY = KcIds.id("spin_lock");

    SpinLock() {
        super("spin_lock", Tier.RARE);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String about() {
        return "blades of wind at short range that shove enemies back, and a whirlwind that takes light enemies round with it";
    }

    @Override
    public int cooldown() {
        return GUST_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        gust(p);
    }

    @Override
    public int chain() {
        return 3;
    }

    @Override
    public void step(ServerPlayer p, ItemStack stack, int step) {
        if (step == 2) gale(p);
        else gust(p);
    }

    @Override
    public int stepCooldown(int step) {
        return step == 2 ? GALE_COOLDOWN : GUST_COOLDOWN;
    }

    @Override
    public String move() {
        return "spin";
    }

    @Override
    public int recharge() {
        return CYCLONE_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        cyclone(p);
    }

    @Override
    public double perSecond() {
        return perSecond(2 * GUST_DAMAGE + GALE_DAMAGE, 2 * GUST_COOLDOWN + GALE_COOLDOWN, CYCLONE_DAMAGE * (CYCLONE_TICKS / CYCLONE_EVERY), CYCLONE_RECHARGE);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {GUST_DAMAGE, GALE_DAMAGE});
    }

    @Override
    public Demo demo() {
        return new Demo(28, 14, 82);
    }

    /** Spin Lock: a blade of wind, wide and short-lived, that shoves ({@link SpellBoltEntity}). */
    static void gust(ServerPlayer p) {
        SpellBoltEntity.fire(p, GUST_BOLT, p.getLookAngle(), GUST_SPEED, GUST_LIFE);
        KitFx.sound(p, SoundEvents.BREEZE_SHOOT, 0.6f, 1.3f + p.getRandom().nextFloat() * 0.3f);
    }

    /** The finisher: one blade as wide as a corridor, that throws back whoever it meets. */
    static void gale(ServerPlayer p) {
        SpellBoltEntity.fire(p, GALE_BOLT, p.getLookAngle(), GUST_SPEED, GUST_LIFE + 1);
        fx(p.serverLevel(), Shape.RING, School.FROST, p, p.position().add(0, 0.2, 0), Vec3.ZERO, 3, 0);
        KitFx.sound(p, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.9f, 1.1f);
    }

    /** One step of a whirlwind along the floor: up and down steps, and it stays where a wall or a drop is. The client walks it the same way. */
    public static Vec3 cycloneStep(net.minecraft.world.level.Level level, Vec3 at, Vec3 step) {
        Vec3 from = at.add(0, 1.2, 0), to = from.add(step);
        net.minecraft.world.phys.shapes.CollisionContext nobody = net.minecraft.world.phys.shapes.CollisionContext.empty();
        if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nobody)).getType() != HitResult.Type.MISS) return at;
        BlockHitResult ground = level.clip(new ClipContext(to, to.subtract(0, 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nobody));
        return ground.getType() == HitResult.Type.MISS ? at : SableBridge.toWorld(level, ground.getLocation());
    }

    /**
     * Cyclone: a whirlwind starts in front of you, walks to what you aimed at and stays on it. Light enemies go round with it, off
     * the floor, and it throws them when it ends. Bosses are slowed and hurt.
     */
    static void cyclone(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = KitTargeting.horizontalLook(p), step = dir.scale(CYCLONE_SPEED);
        Vec3[] at = {floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), dir.scale(2.5)))};
        ResourceLocation source = KEY;
        fx(level, Shape.CAST, School.FROST, p, p.position(), Vec3.ZERO, 1.4, 14);
        // It walks as far as what you aimed at, and stays on it.
        int walks = (int) Math.clamp(aim(p, SpellTuning.AIM_RANGE).subtract(at[0]).horizontalDistance() / CYCLONE_SPEED, 0, CYCLONE_TICKS);
        fx(level, Shape.TORNADO, School.FROST, p, at[0], new Vec3(step.x, walks, step.z), CYCLONE_RADIUS, CYCLONE_TICKS);
        KitFx.sound(level, at[0], SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.5f, 0.5f);
        DelayedHits.repeat(1, CYCLONE_TICKS, i -> {
            if (gone(p, level)) return false;
            if (i < walks) at[0] = cycloneStep(level, at[0], step);
            Vec3 c = at[0];
            boolean last = i == CYCLONE_TICKS - 1;
            LooseHits.pull(level, c.add(0, 2, 0), CYCLONE_RADIUS, LooseHits.BLACK_HOLE, p);
            for (LivingEntity e : over(p, c, CYCLONE_RADIUS, CYCLONE_TALL)) {
                if (i % CYCLONE_EVERY == 0) areaHit(p, e, source, CYCLONE_DAMAGE, Vec3.ZERO, 0, 0.3);
                if (!e.isAlive()) continue;
                if (heavy(e)) {
                    slow(e, 10);
                    continue;
                }
                Vec3 in = c.subtract(e.position()).multiply(1, 0, 1);
                double far = in.length();
                Vec3 inward = far < 1e-3 ? Vec3.ZERO : in.scale(1 / far), round = new Vec3(-inward.z, 0, inward.x);
                e.fallDistance = 0;
                e.hurtMarked = true;
                if (last) {
                    e.setDeltaMovement(inward.scale(-0.9).add(round.scale(0.4)).add(0, 0.5, 0));
                    continue;
                }
                // Round and round, a little off the floor, held about half way out.
                double hold = (far - CYCLONE_RADIUS * 0.45) * 0.15;
                e.setDeltaMovement(round.scale(0.4).add(inward.scale(hold)).add(i < walks ? step : Vec3.ZERO).add(0, Mth.clamp((c.y + 2.2 - e.getY()) * 0.25, -0.1, 0.4), 0));
            }
            if (i % 10 == 0) KitFx.sound(level, c, SoundEvents.BREEZE_IDLE_AIR, 1.5f, 0.6f);
            if (last) KitFx.sound(level, c, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.5f, 0.8f);
            return true;
        });
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(GUST_BOLT, GALE_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType GUST_BOLT = wind("gust", GUST_DAMAGE, GUST_PUSH, CuttingEdge.CRESCENT_HALF_WIDTH);
    public static final BoltType GALE_BOLT = wind("gale", GALE_DAMAGE, GALE_PUSH, GALE_HALF_WIDTH);

    private static BoltType wind(String id, double damage, double push, double halfWidth) {
        return new BoltType(id) {
            @Override
            public double damage(SpellBoltEntity bolt) {
                return damage;
            }

            @Override
            public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
                ServerLevel level = owner.serverLevel();
                Vec3 shove = bolt.getDeltaMovement().normalize().scale(heavy(target) ? 0.1 : push).add(0, 0.15, 0);
                Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, damage, bolt, shove, true, 1);
                fx(level, Shape.HIT, School.FROST, owner, center(target), bolt.getDeltaMovement().normalize(), 0.7, 0);
            }

            @Override
            public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
                fx(owner.serverLevel(), Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
            }

            @Override
            public double through() {
                return halfWidth;
            }
        };
    }
}
