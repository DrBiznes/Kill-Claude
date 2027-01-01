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
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Common polearm: a great shovel. Heavy sweeps, a chop into the floor, and a load of the floor itself flung at them. No magic. */
@KitWeapon
public final class HeapDump extends MeleeWeapon {
    public static final double REACH = 4.2, ARC = 140, DOWN_ARC = 60, BLOW = 26, CHOP = 42;
    public static final int BLOW_TICKS = 13, CHOP_TICKS = 21, CHOP_LANDS = 6;
    public static final double LOAD_REACH = 9, LOAD_ARC = 60, LOAD = 34;
    /** When the shovel comes up and the load leaves it, and when the use is over. */
    public static final int FLING = 7, DONE = 11, RECHARGE = 160;

    @Override
    public String id() {
        return "heap_dump";
    }

    @Override
    public Tier tier() {
        return Tier.COMMON;
    }

    @Override
    public Family family() {
        return Family.POLEARMS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.POLE, 0.8,
                Hit.sweep(REACH, ARC, BLOW, BLOW_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.5, 0.1).hitStop(3),
                Hit.sweep(REACH, ARC, BLOW, BLOW_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.5, 0.1).hitStop(3),
                Hit.sweep(REACH, DOWN_ARC, CHOP, CHOP_TICKS, Move.PLANT).way(Hit.Way.DOWN).lands(CHOP_LANDS).push(0.4, 0.35).step(0.2).hitStop(5));
    }

    @Override
    public Special special() {
        return new Dump();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a great shovel with wide slow blows, that can scoop up the floor and fling the rubble in a cone ahead, knocking everyone back";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, BLOW, CHOP}, "more", new double[] {LOAD_REACH, LOAD, RECHARGE / 20.0});
    }

    private static void crumbs(ServerLevel level, BlockState of, Vec3 at, int count, double spread) {
        KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, of), at.add(0, 0.2, 0), count, spread, 0.2);
    }

    private static final class Dump implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The chop throws up a little of what it bites into. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (hit.way != Hit.Way.DOWN) return;
            ServerLevel level = player.serverLevel();
            Vec3 ahead = KitTargeting.horizontalLook(player), at = Kit.ground(player, player.position().add(ahead.scale(3)));
            Fx.rubble(level, at, ahead, 2.6, 160, 9, Fx.floor(level, at), 26);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            ServerLevel level = player.serverLevel();
            if (use.age == 0) {
                // The scoop comes up from the left and stays low, out of the way of the eyes.
                MeleeItem.show(player, Move.POLE_LEFT, 0.8, Vec3.ZERO, 0);
                Vec3 bite = player.position().add(use.way.scale(1.8));
                crumbs(level, Fx.floor(level, bite), bite, 24, 0.5);
                Fx.crack(level, Palette.STEEL, player.position().add(use.way), player.position().add(use.way.scale(3)), 16);
                KitFx.sound(player, SoundEvents.SHOVEL_FLATTEN, 1.4f, 0.6f);
            }
            if (use.age == FLING) fling(player, weapon, use.way);
            return use.age < DONE;
        }

        private void fling(ServerPlayer player, MeleeItem weapon, Vec3 way) {
            ServerLevel level = player.serverLevel();
            Vec3 from = player.position().add(way.scale(1.8)), side = new Vec3(-way.z, 0, way.x);
            BlockState floor = Fx.floor(level, from);
            // A heap: the whole load, and a second, shorter and wider spill under it.
            Fx.rubble(level, from, way, LOAD_REACH, LOAD_ARC, 36, floor, 34);
            Fx.rubble(level, from, way, LOAD_REACH * 0.5, LOAD_ARC * 1.4, 16, floor, 30);
            for (int i = -1; i <= 1; i++) {
                double a = Math.toRadians(i * LOAD_ARC / 2);
                Vec3 out = way.yRot((float) a);
                Fx.crack(level, Palette.STEEL, from, from.add(out.scale(LOAD_REACH * 0.8)), 22);
                crumbs(level, floor, from.add(out.scale(4)), 14, 0.8);
            }
            Fx.burst(level, Palette.STEEL, from.add(side.scale(0.8)).add(0, 0.4, 0), 12, 1.6, 10);
            for (LivingEntity target : Kit.around(player, player.position(), LOAD_REACH)) {
                Vec3 to = target.position().subtract(player.position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 1e-4 && to.normalize().dot(way) < Math.cos(Math.toRadians(LOAD_ARC / 2 + 5))) continue;
                Kit.hurt(player, weapon, target, LOAD, 1.0, 0.3, 4);
                crumbs(level, floor, target.getBoundingBox().getCenter(), 12, 0.3);
            }
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 1, 0.8f);
            KitFx.sound(player, SoundEvents.GRAVEL_BREAK, 1.6f, 0.6f);
        }
    }
}
