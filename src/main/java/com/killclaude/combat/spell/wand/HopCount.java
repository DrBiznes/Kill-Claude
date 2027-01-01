package com.killclaude.combat.spell.wand;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.WandSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.sound.KcSounds;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Hop Count: bouncing marbles of light; Flood. */
public final class HopCount extends WandSpell {
    // Hop Count (Common): a marble of light that bounces off floors and walls, and hits harder for every bounce
    public static final int HOP_COOLDOWN = 9;
    public static final double HOP_DAMAGE = 10;
    public static final double HOP_SPEED = 1.3;
    /** Blocks per tick it falls faster every tick, and the little lift it is thrown with. */
    public static final double HOP_GRAVITY = 0.04, HOP_LIFT = 0.08;
    public static final int HOP_LIFE = 50;
    /** Bounces it has; the next thing it touches after these ends it. */
    public static final int HOP_MOST = 3;
    /** More damage for each bounce behind it. */
    public static final double HOP_BONUS = 0.25;
    /** How much speed a bounce keeps, and the least it comes up off a floor with. */
    public static final double HOP_KEEPS = 0.85, HOP_RISE = 0.28;
    // Its big spell, Flood: a handful of marbles, one right after the other
    public static final int FLOOD_RECHARGE = 120;
    public static final int FLOOD_EVERY = 2;
    /** Degrees off the look for each marble of the handful, in the order they go. */
    public static final double[] FLOOD_FAN = {0, -8, 8, -4, 4, 0};

    private static final ResourceLocation KEY = KcIds.id("hop_count");

    HopCount() {
        super("hop_count", Tier.COMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID);
    }

    @Override
    public String about() {
        return "marbles of light that bounce off floors and walls and hit harder for it, and a handful of them at once";
    }

    @Override
    public int cooldown() {
        return HOP_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        hop(p);
    }

    @Override
    public int recharge() {
        return FLOOD_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        flood(p);
    }

    /** Hop Count: a straight hit without a bounce, and half of the handful on one enemy. */
    @Override
    public double perSecond() {
        return perSecond(HOP_DAMAGE, HOP_COOLDOWN, FLOOD_FAN.length / 2 * HOP_DAMAGE, FLOOD_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(20, 16, 30);
    }

    /** Hop Count: one marble, thrown a little upwards. */
    static void hop(ServerPlayer p) {
        marble(p, p.getLookAngle());
        fx(p.serverLevel(), Shape.HIT, School.HOP, p, HAND, p.getLookAngle(), 0.2, 0);
        KitFx.sound(p, KcSounds.HOP_CAST.get(), 0.45f, 0.9f + 0.2f * p.getRandom().nextFloat());
    }

    private static void marble(ServerPlayer p, Vec3 way) {
        SpellBoltEntity bolt = SpellBoltEntity.fire(p, HOP_BOLT, way, HOP_SPEED, HOP_LIFE);
        bolt.setDeltaMovement(bolt.getDeltaMovement().add(0, HOP_LIFT, 0));
    }

    /** Flood: a handful of marbles, one right after the other, each where you look just then. */
    static void flood(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.CAST, School.HOP, p, p.position(), Vec3.ZERO, 1.0, FLOOD_EVERY * FLOOD_FAN.length);
        KitFx.sound(p, KcSounds.HOP_FLOOD.get(), 0.8f, 1.0f);
        DelayedHits.repeat(FLOOD_EVERY, FLOOD_FAN.length, i -> {
            if (gone(p, level)) return false;
            marble(p, p.getLookAngle().yRot((float) Math.toRadians(FLOOD_FAN[i])));
            KitFx.sound(p, KcSounds.HOP_CAST.get(), 0.4f, 0.8f + 0.1f * i);
            return true;
        });
    }

    /** A marble came off a floor or a wall. Its click goes up a step with every bounce. */
    static void hopped(ServerPlayer p, Vec3 at, Direction face, int hops) {
        fx(p.serverLevel(), Shape.HIT, School.HOP, p, at, Vec3.atLowerCornerOf(face.getNormal()).scale(-1), 0.3 + 0.1 * hops, 0);
        KitFx.sound(p.serverLevel(), at, KcSounds.HOP_BOUNCE.get(), 0.6f, 0.8f + 0.2f * hops);
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(HOP_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType HOP_BOLT = new BoltType("hop") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return HOP_DAMAGE * (1 + HOP_BONUS * bolt.hops());
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, bolt.damageNow(), bolt, push, true, 1);
            fx(level, Shape.HIT, School.HOP, owner, at, bolt.getDeltaMovement().normalize(), 0.6 + 0.15 * bolt.hops(), 0);
            KitFx.sound(level, at, KcSounds.HOP_HIT.get(), 0.6f, 0.9f + 0.15f * bolt.hops());
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.HOP, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
        }

        @Override
        public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
            return velocity.add(0, -HOP_GRAVITY, 0);
        }

        /** Off the face it met: the speed into it comes back out, and off a floor never too little to hop again. */
        @Override
        public boolean bounce(ServerPlayer owner, SpellBoltEntity bolt, BlockHitResult block, Vec3 end, Vec3 velocity) {
            // A moving body's faces are turned its own way, so a marble only bounces off the world itself.
            if (bolt.hops() >= HOP_MOST || end.distanceToSqr(block.getLocation()) >= 1e-6) return false;
            bolt.bounced();
            Direction face = block.getDirection();
            Vec3 out = switch (face.getAxis()) {
                case X -> new Vec3(-velocity.x, velocity.y, velocity.z);
                case Y -> new Vec3(velocity.x, -velocity.y, velocity.z);
                case Z -> new Vec3(velocity.x, velocity.y, -velocity.z);
            };
            out = out.scale(HOP_KEEPS);
            if (face == Direction.UP) out = new Vec3(out.x, Math.max(out.y, HOP_RISE), out.z);
            Vec3 at = block.getLocation().add(face.getStepX() * 0.15, face.getStepY() * 0.15, face.getStepZ() * 0.15);
            bolt.setPos(at);
            bolt.setDeltaMovement(out);
            bolt.hasImpulse = true;
            hopped(owner, at, face, bolt.hops());
            return true;
        }
    };
}
