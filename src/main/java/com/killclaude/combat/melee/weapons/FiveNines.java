package com.killclaude.combat.melee.weapons;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.KitWeapon;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.RareFx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Rare polearm: a war banner on a glaive. Its turn calls a bolt down on whom it cuts. Planted, the banner holds a field where
 * lightning keeps striking, and whoever carried it there is quicker and harder to hurt for as long as they stand by it.
 */
@KitWeapon
public final class FiveNines extends MeleeWeapon {
    public static final double REACH = 4.2, ARC = 150, CUT = 28, TURN = 34, BOLT = 10;
    public static final int CUT_TICKS = 11, TURN_TICKS = 14, SHOCK_TICKS = 100;
    public static final double FIELD = 7, PLANT_REACH = 4, PLANT = 30, STRIKE = 14;
    public static final int PLANTS = 6, FIELD_TICKS = 160, BEAT = 10, STRIKES = 2, RECHARGE = 320;
    /** What standing in the field is worth: swings and walk this much faster, and this share of every hit stopped. */
    public static final double FASTER = 0.2, STOPPED = 0.2;
    private static final ResourceLocation BOLSTER = KcIds.id("five_nines_banner");
    private static final String KEY = "five_nines_banner";

    @Override
    public String id() {
        return "five_nines";
    }

    @Override
    public Tier tier() {
        return Tier.RARE;
    }

    @Override
    public Family family() {
        return Family.POLEARMS;
    }

    @Override
    public Palette palette() {
        return Palette.STORM;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.POLE, 1.0,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.35, 0.1).hitStop(3),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.35, 0.1).hitStop(3),
                Hit.sweep(REACH + 0.3, 360, TURN, TURN_TICKS, Move.POLE_ROUND).push(0.7, 0.2).hitStop(4));
    }

    @Override
    public Special special() {
        return new Banner(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.EFFECT, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a war banner glaive whose turning cut shocks, and can plant a standard: lightning strikes enemies around it while its holder, standing by it, is faster and tougher";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, CUT, TURN, BOLT},
                "more", new double[] {PLANT, FIELD_TICKS / 20.0, STRIKE, FASTER * 100, STOPPED * 100, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.STORM, 4f, Motes.GATHER, 9, new float[] {8, 20, 6}, new float[] {8, 26, 4.5f}, new float[] {8, 31, 3});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of(
                // The planted standard: finial and crossbar, and dark cloth with its five nines in white. A standing drawing shows its
                // first column on the viewer's right, so the rows here are written back to front.
                "banner", new PixelArt(
                        ".........cc........",
                        "........cwwc.......",
                        ".........cc........",
                        "ecccccccccccccccccc",
                        "bbbbbbbbbkkbbbbbbbb",
                        ".ccccccccccccccccc.",
                        ".ceeeeeeeeeeeeeeec.",
                        ".ceccceeeeeeecccec.",
                        ".cececeeeeeeececec.",
                        ".ceccceeeeeeecccec.",
                        ".ceceeeeeeeeeceeec.",
                        ".ceceeeeeeeeeceeec.",
                        ".ceeeeeeeeeeeeeeec.",
                        ".ceeeeeeccceeeeeec.",
                        ".ceeeeeececeeeeeec.",
                        ".ceeeeeeccceeeeeec.",
                        ".ceeeeeeceeeeeeeec.",
                        ".ceeeeeeceeeeeeeec.",
                        ".ceeeeeeeeeeeeeeec.",
                        ".ceccceeeeeeecccec.",
                        ".cececeeeeeeececec.",
                        ".ceccceeeeeeecccec.",
                        ".ceceeeeeeeeeceeec.",
                        ".ceceeeeeeeeeceeec.",
                        ".ceeeeeeeeeeeeeeec.",
                        ".cbbbbbbbbbbbbbbbc.",
                        ".ceeeeee.k.eeeeeec.",
                        ".ceeeee..k..eeeeec.",
                        ".ceee....k....eeec.",
                        ".ce......k......ec.",
                        ".........k.........",
                        ".........k.........",
                        "........kkk........"),
                // The small flags that mark how far it reaches.
                "pennant", new PixelArt(
                        ".c.......",
                        "cwc......",
                        ".kwwwww..",
                        ".kbbbbbww",
                        ".kbbwbbbb",
                        ".kbbbbbee",
                        ".keeeee..",
                        ".k.......",
                        ".k.......",
                        ".k.......",
                        ".k.......",
                        ".k.......",
                        "kkk......"));
    }

    private static final class Banner implements Special {
        private final MeleeWeapon me;

        Banner(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The turn calls a bolt down on everyone it cuts. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (hit.move != Move.POLE_ROUND) return;
            for (LivingEntity target : targets) if (target.isAlive()) strike(player, weapon, target, BOLT, 6);
            if (!targets.isEmpty()) KitFx.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.3f, 1.8f);
        }

        private static void strike(ServerPlayer player, MeleeItem weapon, LivingEntity target, double damage, double from) {
            ServerLevel level = player.serverLevel();
            Vec3 at = target.getBoundingBox().getCenter();
            RareFx.bolt(level, Palette.STORM, at.add((level.random.nextDouble() - 0.5) * 2, from, (level.random.nextDouble() - 0.5) * 2), at, 0.05, 6);
            RareFx.burst(level, Palette.STORM, at, 8, 0.9, 9);
            Statuses.hold(player, target, Status.SHOCK, SHOCK_TICKS, 1);
            Kit.hurt(player, weapon, target, damage, 0, 0, 2);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                MeleeItem.show(player, Move.PLANT, 1, Vec3.ZERO, 0);
                KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.6f, 1.5f);
            }
            if (use.age < PLANTS) return true;
            plant(player, weapon, spot(player, use.way), use.way);
            return false;
        }

        /** Ahead and to the right, so that it stands beside the way one looks; nearer when a wall is there. */
        private static Vec3 spot(ServerPlayer player, Vec3 way) {
            Vec3 right = new Vec3(-way.z, 0, way.x);
            Vec3 from = player.position().add(0, 1, 0), to = from.add(way.scale(4.5)).add(right.scale(3));
            var hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().subtract(to.subtract(from).normalize().scale(0.4));
            return Kit.ground(player, at);
        }

        private void plant(ServerPlayer player, MeleeItem weapon, Vec3 middle, Vec3 way) {
            ServerLevel level = player.serverLevel();
            Vec3 facing = way.scale(-1);
            String banner = Fx.art(me, "banner"), pennant = Fx.art(me, "pennant");
            // It comes down with the sky's own blow.
            RareFx.plane(level, Palette.STORM, banner, middle, facing, 5, Fx.Motion.FALL, 12);
            RareFx.bolt(level, Palette.STORM, middle.add(0, 18, 0), middle.add(0, 5, 0), 0.2, 10);
            RareFx.ring(level, Palette.STORM, middle, FIELD, 14);
            RareFx.burst(level, Palette.STORM, middle.add(0, 0.5, 0), 30, 3, 14);
            RareFx.rubble(level, middle, way, 2.5, 360, 14, Fx.floor(level, middle), 24);
            for (LivingEntity target : Kit.around(player, middle, PLANT_REACH)) strike(player, weapon, target, PLANT, 8);
            KitFx.sound(level, middle, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.3f);
            KitFx.sound(level, middle, SoundEvents.ANVIL_LAND, 0.6f, 0.7f);

            // Where the pennants stand: round the rim, on whatever floor there is, short of walls.
            List<Vec3> rim = new ArrayList<>();
            Vec3 heart = middle.add(0, 1.2, 0);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + Math.PI / 8;
                Vec3 to = heart.add(Math.cos(a) * FIELD, 0, Math.sin(a) * FIELD);
                var hit = level.clip(new ClipContext(heart, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().subtract(to.subtract(heart).normalize().scale(0.3));
                rim.add(Kit.ground(player, at));
            }
            int[] beat = {0};
            Lingering.start(player, KEY, FIELD_TICKS, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                bolster(player, player.position().distanceToSqr(middle) <= FIELD * FIELD);
                if (age % 8 == 5) {
                    RareFx.plane(level, Palette.STORM, banner, middle, facing, 5, Fx.Motion.STAND, 13);
                    for (Vec3 at : rim) RareFx.plane(level, Palette.STORM, pennant, at, middle.subtract(at), 1.7, Fx.Motion.STAND, 13);
                }
                // Lightning jumps from flag to flag, over heads: a fence of the sky, not a mark on the floor.
                if (age % 3 == 0) {
                    int i = level.random.nextInt(rim.size());
                    Vec3 a = rim.get(i).add(0, 1.55, 0), b = rim.get((i + 1) % rim.size()).add(0, 1.55, 0);
                    // Not the span one is standing under: seen that close it would cross the whole view.
                    if (a.add(b).scale(0.5).distanceTo(player.getEyePosition()) > 5.5) RareFx.bolt(level, Palette.STORM, a, b, 0.03, 4);
                }
                if (age % BEAT == BEAT - 1) strikes(player, weapon, middle, beat[0]++);
                return true;
            }, () -> {
                bolster(player, false);
                RareFx.burst(level, Palette.STORM, middle.add(0, 2.5, 0), 20, 2, 12);
            });
        }

        /** Two of those in the field, taking turns. */
        private static void strikes(ServerPlayer player, MeleeItem weapon, Vec3 middle, int beat) {
            List<LivingEntity> in = new ArrayList<>(Kit.around(player, middle, FIELD));
            if (in.isEmpty()) return;
            in.sort(Comparator.comparingDouble(e -> e.distanceToSqr(middle)));
            for (int i = 0; i < Math.min(STRIKES, in.size()); i++) strike(player, weapon, in.get((beat * STRIKES + i) % in.size()), STRIKE, 11);
            KitFx.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.3f, 1.5f);
        }

        private static void bolster(ServerPlayer player, boolean on) {
            StatSheet sheet = Combat.api().stats(player);
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (on) {
                sheet.setModifier(BOLSTER, Stat.ATTACK_SPEED, StatSheet.Op.MULTIPLY, 1 + FASTER);
                sheet.setModifier(BOLSTER, Stat.DAMAGE_REDUCTION, StatSheet.Op.ADD, STOPPED);
                // Its own walk, not the kit's: ending the banner must not take away another weapon's slowing.
                if (speed != null) {
                    speed.removeModifier(BOLSTER);
                    speed.addTransientModifier(new AttributeModifier(BOLSTER, FASTER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                if (player.tickCount % 10 == 0) RareFx.orbit(player, Palette.STORM, 0.8, 0.25, 4, 11);
            } else {
                sheet.removeModifiers(BOLSTER);
                if (speed != null) speed.removeModifier(BOLSTER);
            }
        }

        @Override
        public void forget(ServerPlayer player) {
            Lingering.stop(player, KEY);
        }
    }
}
