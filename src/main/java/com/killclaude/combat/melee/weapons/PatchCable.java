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
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Common whip: a long cable. Its tip hurts more than its length, and that is all the trick there is. No magic. */
@KitWeapon
public final class PatchCable extends MeleeWeapon {
    public static final double REACH = 5.5, LAST_REACH = 6, ARC = 70, SWEEP = 22, LAST = 31;
    /** From this far off it is the tip that hits. */
    public static final double TIP_FROM = 4, TIP_SWEEP = 25, TIP_LAST = 35;
    public static final double CRACK_REACH = 9, CRACK_WIDTH = 1.2, CRACK = 30, CRACK_TIP = 56, CRACK_TIP_FROM = 6;
    public static final int SWEEP_TICKS = 12, LAST_TICKS = 16, RECHARGE = 100, WIND_UP = 7;

    @Override
    public String id() {
        return "patch_cable";
    }

    @Override
    public Tier tier() {
        return Tier.COMMON;
    }

    @Override
    public Family family() {
        return Family.WHIPS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.CUT, 1.7,
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.LASH_RIGHT).way(Hit.Way.FROM_RIGHT).lands(2).push(0.2, 0.05),
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.LASH_LEFT).way(Hit.Way.FROM_LEFT).lands(2).push(0.2, 0.05),
                Hit.thrust(LAST_REACH, 1.4, LAST, LAST_TICKS, Move.LASH_DOWN).way(Hit.Way.DOWN).lands(3).push(0.45, 0.1).hitStop(3));
    }

    @Override
    public Special special() {
        return new Crack();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a long cable whip that sweeps far but narrow, its tip hurts more than its length, and it can crack a straight line nine blocks long";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWEEP, LAST},
                "more", new double[] {TIP_FROM, TIP_SWEEP, TIP_LAST, CRACK_REACH, CRACK, CRACK_TIP, RECHARGE / 20.0});
    }

    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        Whips.draw(player, Palette.STEEL, Fx.Lash.CABLE, hit);
        return true;
    }

    private static final class Crack implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) MeleeItem.show(player, Move.SKEWER, 1, Vec3.ZERO, 0);
            if (use.age < WIND_UP) return true;
            Vec3 from = Whips.hand(player), look = player.getLookAngle();
            Fx.lash(player, Palette.STEEL, Fx.Lash.CABLE, Fx.Stroke.STRAIGHT, look, CRACK_REACH, 0, true, 12);
            Vec3 floor = Kit.ground(player, player.position().add(KitTargeting.horizontalLook(player).scale(CRACK_REACH)));
            Fx.crack(player.serverLevel(), Palette.STEEL, player.position().add(KitTargeting.horizontalLook(player).scale(1.5)), floor, 14);
            Fx.burst(player.serverLevel(), Palette.STEEL, from.add(look.scale(CRACK_REACH)), 16, 1.6, 10);
            Whips.crack(player, 1.2f);
            for (LivingEntity target : KitTargeting.lane(player, CRACK_REACH, CRACK_WIDTH)) {
                boolean tip = Whips.off(player, target) > CRACK_TIP_FROM;
                Kit.hurt(player, weapon, target, tip ? CRACK_TIP : CRACK, 0.5, 0.15, tip ? 6 : 2);
                Fx.burst(player.serverLevel(), Palette.STEEL, target.getBoundingBox().getCenter(), tip ? 14 : 6, tip ? 1.4 : 0.8, 9);
            }
            return false;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            tip(player, weapon, hit, targets);
        }
    }

    /** The tip: whoever it reaches far out gets the difference on top. */
    static void tip(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
        double more = hit.damage == LAST ? TIP_LAST - LAST : TIP_SWEEP - SWEEP;
        for (LivingEntity target : targets) {
            if (Whips.off(player, target) <= TIP_FROM) continue;
            Kit.hurt(player, weapon, target, more, 0, 0, 3);
            Fx.burst(player.serverLevel(), Palette.STEEL, target.getBoundingBox().getCenter(), 9, 1.0, 8);
        }
    }
}
