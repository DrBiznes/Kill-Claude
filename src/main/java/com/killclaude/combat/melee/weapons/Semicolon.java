package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.KitWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Common dagger: quick stabs, and a hop to somebody's back. No magic. */
@KitWeapon
public final class Semicolon extends MeleeWeapon {
    public static final double REACH = 2.8, WIDTH = 1.0, STAB = 12, DEEP = 16, BACKSTAB = 40, HOP = 8;
    public static final int STAB_TICKS = 6, DEEP_TICKS = 8, RECHARGE = 120;

    @Override
    public String id() {
        return "semicolon";
    }

    @Override
    public Tier tier() {
        return Tier.COMMON;
    }

    @Override
    public Family family() {
        return Family.DAGGERS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.THRUST, 1.9,
                Hit.thrust(REACH, WIDTH, STAB, STAB_TICKS, Move.THRUST).push(0.15, 0.02),
                Hit.thrust(REACH, WIDTH, STAB, STAB_TICKS, Move.THRUST).push(0.15, 0.02),
                Hit.thrust(REACH + 0.3, WIDTH, DEEP, DEEP_TICKS, Move.LONG_THRUST).push(0.4, 0.1).step(0.2).hitStop(3));
    }

    @Override
    public Special special() {
        return new Backstab();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "a short knife, very quick stabs, can hop behind the enemy it faces within eight blocks and stab its back";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, STAB, DEEP}, "more", new double[] {HOP, BACKSTAB, RECHARGE / 20.0});
    }

    private static final class Backstab implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** With nobody there to hop to, it is ready again almost at once. */
        @Override
        public int recharge(Use use) {
            return use.done ? RECHARGE : 10;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            LivingEntity target = KitTargeting.cone(player, HOP, 70).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            if (target == null) return false;
            use.done = true;
            Vec3 from = player.position(), away = KitTargeting.away(player, target);
            Vec3 behind = target.position().add(away.scale(target.getBbWidth() / 2 + 0.9));
            // Where there is no room behind, the stab is made from where one stands.
            Vec3 middle = target.getBoundingBox().getCenter();
            boolean wall = player.level().clip(new ClipContext(middle, new Vec3(behind.x, middle.y, behind.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getType() != HitResult.Type.MISS;
            if (!wall && player.serverLevel().noCollision(player, player.getBoundingBox().move(behind.subtract(from)))) {
                float yaw = (float) Math.toDegrees(Math.atan2(away.x, -away.z));
                player.teleportTo(player.serverLevel(), behind.x, behind.y, behind.z, yaw, player.getXRot());
                Fx.thrust(player.serverLevel(), com.killclaude.combat.melee.kit.Palette.STEEL, from.add(0, 1, 0), behind.add(0, 1, 0), 6);
            }
            MeleeItem.show(player, Move.LONG_THRUST, 1, Vec3.ZERO, 0);
            Kit.hurt(player, weapon, target, BACKSTAB, 0.3, 0.1, 4);
            Fx.burst(player.serverLevel(), com.killclaude.combat.melee.kit.Palette.STEEL, target.getBoundingBox().getCenter(), 10, 1.0, 9);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f, 1.4f);
            return false;
        }
    }
}
