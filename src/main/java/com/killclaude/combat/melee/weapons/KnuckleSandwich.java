package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.melee.kit.Swipe;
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
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Common fists: two quick jabs and a straight, and an uppercut that throws the light ones up. No magic. */
@KitWeapon
public final class KnuckleSandwich extends MeleeWeapon {
    public static final double REACH = 2.7, WIDTH = 1.5, JAB = 12, STRAIGHT = 16, UPPERCUT = 48, UPPERCUT_REACH = 3.4, ARC = 100;
    public static final int JAB_TICKS = 6, STRAIGHT_TICKS = 8, RECHARGE = 100;

    @Override
    public String id() {
        return "knuckle_sandwich";
    }

    @Override
    public Tier tier() {
        return Tier.COMMON;
    }

    @Override
    public Family family() {
        return Family.FISTS;
    }

    @Override
    public boolean pair() {
        return true;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 1.6,
                Hit.thrust(REACH, WIDTH, JAB, JAB_TICKS, Move.JAB_RIGHT).push(0.15, 0.02).step(0.1),
                Hit.thrust(REACH, WIDTH, JAB, JAB_TICKS, Move.JAB_LEFT).push(0.15, 0.02).step(0.1),
                Hit.thrust(REACH + 0.3, WIDTH, STRAIGHT, STRAIGHT_TICKS, Move.JAB_RIGHT).push(0.6, 0.15).step(0.25).hitStop(3));
    }

    @Override
    public Special special() {
        return new Uppercut();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "cloth-wrapped fists: very short reach, quick jabs, and an uppercut that throws light enemies into the air and holds them a moment";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, JAB, STRAIGHT}, "more", new double[] {UPPERCUT, RECHARGE / 20.0});
    }

    /** Fist low, a step in, and straight up. */
    private static final class Uppercut implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                MeleeItem.show(player, Move.CAST, 1.6, use.way.scale(0.45), 0);
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 0.7f);
                return true;
            }
            if (use.age < 3) return true;
            Fx.swipe(player, Swipe.FIST, UPPERCUT_REACH, Fx.Way.RISE, true);
            for (LivingEntity target : KitTargeting.cone(player, UPPERCUT_REACH, ARC)) {
                Kit.hurt(player, weapon, target, UPPERCUT, 0.15, 0, 5);
                Kit.launch(target, 0.85);
                Kit.stun(player, target, 16);
                Vec3 at = target.position();
                Fx.thrust(player.serverLevel(), Palette.STEEL, at.add(0, 0.2, 0), at.add(0, 3.2, 0), 8);
                Fx.burst(player.serverLevel(), Palette.STEEL, target.getBoundingBox().getCenter(), 12, 1.2, 10);
                Fx.ring(player.serverLevel(), Palette.STEEL, at, 1.2, 8);
            }
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.8f);
            return false;
        }
    }
}
