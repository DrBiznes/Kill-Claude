package com.killclaude.combat.spell.wand;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.WandSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Callback: a ring that flies out and comes back; Promise. */
public final class Callback extends WandSpell {
    // Callback (Common): a ring of light that flies out and comes back, through everyone, both ways
    public static final int DISC_COOLDOWN = 14;
    public static final double DISC_DAMAGE = 8;
    public static final double DISC_SPEED = 1.3;
    /** Ticks before it turns round; a wall turns it sooner. */
    public static final int DISC_OUT = 12;
    public static final double DISC_HALF_WIDTH = 0.6;
    // Its big spell, Promise: three big rings in a fan, and each comes back
    public static final int PROMISE_RECHARGE = 120;
    public static final double PROMISE_DAMAGE = 14;
    public static final double PROMISE_FAN = 14;
    public static final double PROMISE_HALF_WIDTH = 1.1;

    private static final ResourceLocation KEY = KcIds.id("callback");

    Callback() {
        super("callback", Tier.COMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String about() {
        return "rings of light that fly out and come back through everyone, and three big ones at once";
    }

    @Override
    public int cooldown() {
        return DISC_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        disc(p);
    }

    @Override
    public int recharge() {
        return PROMISE_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        promise(p);
    }

    @Override
    public double perSecond() {
        return perSecond(2 * DISC_DAMAGE, DISC_COOLDOWN, 2 * PROMISE_DAMAGE, PROMISE_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(30, 20, 34);
    }

    /** Callback: a ring of light that turns round after a while, or at a wall, and comes back to your hand ({@link SpellBoltEntity}). */
    static void disc(ServerPlayer p) {
        SpellBoltEntity.fire(p, DISC_BOLT, p.getLookAngle(), DISC_SPEED, DISC_OUT * 4 + 20);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), 0.25, 0);
        KitFx.magic(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.8f);
    }

    /** Promise: three big rings in a fan. Each comes back. */
    static void promise(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (int i = -1; i <= 1; i++) {
            SpellBoltEntity.fire(p, BIG_DISC_BOLT, look.yRot((float) Math.toRadians(i * PROMISE_FAN)), DISC_SPEED, DISC_OUT * 4 + 20);
        }
        fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.2, 10);
        KitFx.magic(p, SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.7f);
        KitFx.magic(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 1.2f);
    }

    /** A ring of light: out, then home to its caster, through everyone both ways. */
    private static BoltType ring(String id, double half, double damage) {
        return new BoltType(id) {
            @Override
            public double damage(SpellBoltEntity bolt) {
                return damage;
            }

            @Override
            public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
                ServerLevel level = owner.serverLevel();
                Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, damage, bolt, push(bolt), true, 1);
                fx(level, Shape.HIT, School.LIGHT, owner, center(target), bolt.getDeltaMovement().normalize(), 0.6, 0);
                KitFx.magic(level, bolt.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.6f);
            }

            @Override
            public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
                fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.5, 0);
            }

            @Override
            public double through() {
                return half;
            }

            @Override
            public boolean ring() {
                return true;
            }

            @Override
            public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
                if (!bolt.returning() && bolt.age() >= DISC_OUT) bolt.turnBack();
                if (!bolt.returning()) return velocity;
                Vec3 home = owner.getEyePosition().subtract(0, 0.4, 0).subtract(bolt.position());
                if (home.length() < 1.6) {
                    bolt.discard();
                    return velocity;
                }
                return home.normalize().scale(DISC_SPEED);
            }
        };
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(DISC_BOLT, BIG_DISC_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType DISC_BOLT = ring("disc", DISC_HALF_WIDTH, DISC_DAMAGE);
    public static final BoltType BIG_DISC_BOLT = ring("big_disc", PROMISE_HALF_WIDTH, PROMISE_DAMAGE);
}
