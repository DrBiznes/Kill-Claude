package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.melee.kit.LegendaryFx;
import com.killclaude.combat.DamageEvent;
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
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.Deed;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Legendary dagger: the fighter's two halves. A shadow repeats the finishing cut; the skill splits the floor, sends shadows at everybody in the
 * arena and ends with both halves standing up as giants.
 */
@KitWeapon
public final class SplitBrain extends MeleeWeapon {
    public static final double REACH = 3.4, ARC = 110, LAST_ARC = 140, WIDTH = 1.1;
    public static final double CUT = 16, LAST = 22, ECHO = 8;
    public static final int CUT_TICKS = 5, LAST_TICKS = 9, ECHO_AFTER = 5;
    public static final double RADIUS = 22, STRIKE = 10, GIANTS = 70;
    public static final int STRIKES_EACH = 5, FIRST = 8, EVERY = 3, SHADOWS_END = 68, RISE = 70, CROSSING = 84, DURATION = 100, RECHARGE = 360;

    /** The two halves: the dark one and the players' own. */
    private static final Palette ROSE = Palette.VOID, TEAL = Palette.TEAL;

    @Override
    public String id() {
        return "split_brain";
    }

    @Override
    public Tier tier() {
        return Tier.LEGENDARY;
    }

    @Override
    public Family family() {
        return Family.DAGGERS;
    }

    @Override
    public Palette palette() {
        return ROSE;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.CUT, 1.65,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLASH_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.15, 0.02).step(0.15),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLASH_LEFT).way(Hit.Way.FROM_LEFT).push(0.15, 0.02).step(0.15),
                Hit.thrust(REACH + 0.4, WIDTH, CUT, CUT_TICKS, Move.STAB).push(0.2, 0.02).step(0.2),
                Hit.sweep(REACH + 0.2, LAST_ARC, LAST, LAST_TICKS, Move.SLASH_DOWN).way(Hit.Way.BOTH).push(0.5, 0.15).step(0.25).hitStop(3));
    }

    @Override
    public Special special() {
        return new Split(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a forked dagger whose shadow copy repeats its fourth cut, and can send shadows to strike everyone across a whole arena, ending in a huge crossing blow";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {3, CUT, LAST, ECHO}, "more", new double[] {RADIUS, STRIKE, STRIKES_EACH},
                "big", new double[] {GIANTS, RADIUS, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(ROSE, 4.6f, Motes.GATHER, 14, new float[] {8, 9, 8.5f}, new float[] {8, 20, 8.5f}, new float[] {8, 30, 7});
    }

    @Override
    public Earn earn() {
        return new Earn(Deed.CRITS, 200);
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("lunge_right", LUNGE, "lunge_left", mirrored(LUNGE), "giant_right", GIANT, "giant_left", mirrored(GIANT),
                "lobe_right", LOBE, "lobe_left", mirrored(LOBE), "cross", CROSS);
    }

    private static PixelArt mirrored(PixelArt art) {
        int w = art.width();
        String[] rows = new String[art.height()];
        for (int i = 0; i < rows.length; i++) {
            String row = art.rows()[i];
            rows[i] = new StringBuilder(row + ".".repeat(w - row.length())).reverse().toString();
        }
        return new PixelArt(rows);
    }

    /** The shadow of a fighter in mid lunge, a knife in each hand: black, rimmed in the half's colour, its eyes lit. */
    private static final PixelArt LUNGE = new PixelArt(
            "..........eeee..........",
            ".........ekkkke.........",
            ".........ekkckce........",
            ".........ekkkke.........",
            "..........eeke..........",
            ".......eeekkkkee........",
            "......ekkkkkkkkke.....ec",
            ".....ekkekkkkkekkeeeeecw",
            "....ekke.ekkkke.ekkkkcb.",
            "ce..eke..ekkkke..eeee...",
            "wceeke...ekkkke.........",
            ".bccke..ekkkkke.........",
            "..bee...ekkekkke........",
            ".......ekkee.ekke.......",
            "......ekke....ekke......",
            ".....ekke......eke......",
            "....ekke.......ekke.....",
            "..eekke.........ekke....",
            ".ekkke..........ekkee...",
            ".eee.............eeee...");

    /** A half as a giant: broad, hooded, a blade as long as itself held high across. */
    private static final PixelArt GIANT = new PixelArt(
            "..........................ew",
            ".........................ecw",
            "........................ecwe",
            ".......................ecwe.",
            "......................ecwe..",
            ".....................ecwe...",
            "........eeee........ecwe....",
            ".......ekkkke......ecwe.....",
            "......ekkkkkke....ecwe......",
            "......ekcckcce...ecwe.......",
            "......ekkkkkke..ecwe........",
            ".......ekkkke..eewee........",
            "....eeeekkkkeeeekbke........",
            "...ekkkkkkkkkkkkkke.........",
            "..ekkkkkkkkkkkkkeee.........",
            "..ekkekkkkkkkkee............",
            ".ekke.ekkbbkkke.............",
            ".ekke.ekkbbkkke.............",
            ".ekke.ekkkkkkke.............",
            ".eke..ekkkkkkke.............",
            ".ece.ekkkkkkkkke............",
            ".....ekkkkekkkkke...........",
            "....ekkkke..ekkkke..........",
            "....ekkke....ekkke..........",
            "...ekkke......ekkke.........",
            "...ekke........ekke.........",
            "..ekkke........ekkke........",
            "..eeee..........eeee........");

    /** Half of a brain seen from above, its flat side to the left: only its rim and folds, so the floor shows through. */
    private static final PixelArt LOBE = new PixelArt(
            "eeeeee.......",
            "e.....ee.....",
            "e.ccc...ee...",
            "e....c....e..",
            "eeee..c.ee.e.",
            "e..e...e....e",
            "e.ccce.e.cc.e",
            "e...ce...c..e",
            "eee..ceeec.ee",
            "e.e.........e",
            "e.ccccce.cc.e",
            "e.....ce..c.e",
            "eeeee..cee.ce",
            "e.c.........e.",
            "e.cce.ccce.e.",
            "e...e...c.e..",
            "e......e.e...",
            "eeeeeeeee....");

    /** Two cuts that cross. */
    private static final PixelArt CROSS = new PixelArt(
            "cc...........bb", "ewc.........bwe", ".ewc.......bwe.", "..ewc.....bwe..", "...ewc...bwe...", "....ewc.bwe....", ".....ewcwe.....",
            "......www......", ".....ewbwe.....", "....ewb.cwe....", "...ewb...cwe...", "..ewb.....cwe..", ".ewb.......cwe.", "ewb.........cwe", "ee...........ee");

    private static final class Split implements Special {
        private final MeleeWeapon me;

        Split(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** Every cut has the other half's mirrored in it; after the last, the shadow steps out and makes it again. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            Vec3 ahead = KitTargeting.horizontalLook(player);
            if (hit.shape == Hit.Shape.SWEEP) {
                LegendaryFx.slash(player.serverLevel(), TEAL, player.getId(), player.position().add(0, 0.55, 0), ahead, hit.reach * 0.8, hit.width,
                        hit.way == Hit.Way.FROM_LEFT ? Fx.Way.FROM_RIGHT : Fx.Way.FROM_LEFT, false, 8);
            }
            if (hit.move != Move.SLASH_DOWN || targets.isEmpty()) return;
            List<LivingEntity> echoed = List.copyOf(targets);
            LivingEntity first = echoed.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElseThrow();
            // Outward of them and beyond, so that it never stands in the middle of the view.
            Vec3 foot = first.position().add(outward(player, first.position(), ahead).scale(1.4)).add(ahead.scale(1.3));
            shadow(player, ROSE, foot, first.position(), 1.6, ECHO_AFTER + 6);
            Lingering.start(player, "split_brain_echo", ECHO_AFTER + 1, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age < ECHO_AFTER) return true;
                for (LivingEntity target : echoed) {
                    if (!target.isAlive()) continue;
                    weapon.strike(player, target, DamageEvent.Kind.MELEE, ECHO, 0, 0, 1);
                    cut(player, TEAL, foot, target, 1.6);
                }
                KitFx.sound(player, SoundEvents.PHANTOM_BITE, 0.6f, 1.4f);
                return false;
            });
        }

        /** Across the player's view, away from its middle, on the side that {@code at} is on. */
        private Vec3 outward(ServerPlayer player, Vec3 at, Vec3 ahead) {
            Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
            return at.subtract(player.position()).dot(right) >= 0 ? right : right.scale(-1);
        }

        /** A shadow at {@code foot} lunging at {@code at}, its flat side to the player. */
        private void shadow(ServerPlayer player, Palette c, Vec3 foot, Vec3 at, double height, int ticks) {
            Vec3 look = new Vec3(foot.x - player.getX(), 0, foot.z - player.getZ());
            look = look.lengthSqr() < 1e-4 ? KitTargeting.horizontalLook(player) : look.normalize();
            // A drawing's left is on the viewer's left with this facing: lunge the way the target is.
            Vec3 left = new Vec3(look.z, 0, -look.x);
            boolean toLeft = at.subtract(foot).dot(left) > 0;
            LegendaryFx.plane(player.serverLevel(), c, Fx.art(me, toLeft ? "lunge_left" : "lunge_right"), foot, look, height, Fx.Motion.STAND, ticks);
            LegendaryFx.burst(player.serverLevel(), c, foot.add(0, 0.3, 0), 7, 0.8, 8);
        }

        private void cut(ServerPlayer player, Palette c, Vec3 from, LivingEntity target, double reach) {
            Vec3 at = target.getBoundingBox().getCenter(), way = new Vec3(at.x - from.x, 0, at.z - from.z);
            way = way.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : way.normalize();
            LegendaryFx.slash(player.serverLevel(), c, -1, at.subtract(way.scale(reach * 0.85)), way, reach, 150,
                    c == TEAL ? Fx.Way.FROM_LEFT : Fx.Way.FROM_RIGHT, false, 9);
            LegendaryFx.burst(player.serverLevel(), c, at, 8, 1.1, 9);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            Vec3 middle = player.position(), ahead = KitTargeting.horizontalLook(player), left = new Vec3(ahead.z, 0, -ahead.x);
            MeleeItem.show(player, Move.CAST, 1, Vec3.ZERO, 0);
            split(player, middle, ahead, left);
            Map<LivingEntity, Integer> struck = new HashMap<>();
            Vec3[] last = {middle};
            int[] next = {0};
            Lingering.start(player, "split_brain", DURATION, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age % 8 == 0 && age < DURATION - 16) LegendaryFx.gloom(player.serverLevel(), Palette.NIGHT, middle, RADIUS, 22);
                if (age >= FIRST && age < SHADOWS_END && (age - FIRST) % EVERY == 0) {
                    int n = next[0]++;
                    Palette c = n % 2 == 0 ? ROSE : TEAL;
                    List<LivingEntity> open = new ArrayList<>(Kit.around(player, middle, RADIUS));
                    open.removeIf(e -> struck.getOrDefault(e, 0) >= STRIKES_EACH);
                    // Whoever has had the fewest, the nearest of them first.
                    open.sort(Comparator.<LivingEntity>comparingInt(e -> struck.getOrDefault(e, 0)).thenComparingDouble(e -> e.distanceToSqr(middle)));
                    LivingEntity target = open.isEmpty() ? null : open.getFirst();
                    Vec3 foot, at;
                    if (target == null) {
                        double a = n * 2.4, r = 5 + n * 7 % 13;
                        at = foot = Kit.ground(player, middle.add(Math.cos(a) * r, 0, Math.sin(a) * r));
                        at = at.add(left.scale(n % 2 == 0 ? 2 : -2));
                    } else {
                        at = target.position();
                        Vec3 from = new Vec3(at.x - player.getX(), 0, at.z - player.getZ());
                        from = from.lengthSqr() < 1e-4 ? ahead : from.normalize();
                        // Beside them and a little beyond; further beyond when they are close, so that it does not loom.
                        double beyond = target.distanceToSqr(player) < 25 ? 1.6 : 0.5;
                        // And close to, always on the outer side.
                        Vec3 to = beyond > 1 ? outward(player, at, KitTargeting.horizontalLook(player)) : new Vec3(-from.z, 0, from.x).scale(n % 3 == 0 ? 1 : -1);
                        foot = at.add(to.scale(1.5)).add(from.scale(beyond));
                    }
                    shadow(player, c, foot, at, 2.05, 11);
                    LegendaryFx.crack(player.serverLevel(), c, last[0], foot, 14);
                    LegendaryFx.bolt(player.serverLevel(), c, last[0].add(0, 1.1, 0), foot.add(0, 1.1, 0), 0.07, 5);
                    last[0] = foot;
                    if (target != null) {
                        struck.merge(target, 1, Integer::sum);
                        cut(player, c == ROSE ? TEAL : ROSE, foot, target, 2.0);
                        Kit.hurt(player, weapon, target, STRIKE, 0.05, 0, 1);
                    }
                    KitFx.sound(player.serverLevel(), foot, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.2f + n % 4 * 0.15f);
                }
                if (age == RISE) giants(player, middle, ahead, left);
                if (age == CROSSING) crossing(player, weapon, middle, ahead, left);
                return true;
            });
            return false;
        }

        /** The floor splits from the fighter's feet to the far wall, a half of a brain on each side of it. */
        private void split(ServerPlayer player, Vec3 middle, Vec3 ahead, Vec3 left) {
            var level = player.serverLevel();
            Vec3 far = middle.add(ahead.scale(RADIUS)), back = middle.subtract(ahead.scale(12));
            LegendaryFx.crack(level, ROSE, middle, far, 90);
            LegendaryFx.crack(level, TEAL, middle, back, 90);
            LegendaryFx.spikes(level, ROSE, middle.add(ahead.scale(3)).add(left.scale(0.7)), far.add(left.scale(0.7)), 1.5, 16, 36);
            LegendaryFx.spikes(level, TEAL, middle.add(ahead.scale(3)).subtract(left.scale(0.7)), far.subtract(left.scale(0.7)), 1.5, 16, 36);
            // Lying flat, a drawing goes by the world's axes: these two are either side of the fighter whichever way they look.
            LegendaryFx.floorArt(level, ROSE, Fx.art(me, "lobe_left"), middle.add(-6.5, 0, 0), 6, 0, 44);
            LegendaryFx.floorArt(level, TEAL, Fx.art(me, "lobe_right"), middle.add(6.5, 0, 0), 6, 0, 44);
            LegendaryFx.ring(level, ROSE, middle, RADIUS, 24);
            LegendaryFx.ring(level, TEAL, middle, RADIUS * 0.7, 24);
            LegendaryFx.burst(level, ROSE, middle.add(ahead.scale(4)).add(left.scale(2)).add(0, 0.5, 0), 12, 2, 14);
            LegendaryFx.burst(level, TEAL, middle.add(ahead.scale(4)).subtract(left.scale(2)).add(0, 0.5, 0), 12, 2, 14);
            KitFx.sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.9f, 1.4f);
            KitFx.sound(player, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1f, 0.6f);
        }

        private Vec3 giantFoot(ServerPlayer player, Vec3 middle, Vec3 ahead, Vec3 left, int side) {
            return Kit.ground(player, middle.add(ahead.scale(11)).add(left.scale(8.5 * side)));
        }

        /** Both halves stand up, one at each side of the view, never in it. */
        private void giants(ServerPlayer player, Vec3 middle, Vec3 ahead, Vec3 left) {
            for (int side = -1; side <= 1; side += 2) {
                Palette c = side > 0 ? ROSE : TEAL;
                Vec3 foot = giantFoot(player, middle, ahead, left, side);
                // The one on the left reaches right, and the other way round: their blades point at each other.
                LegendaryFx.plane(player.serverLevel(), c, Fx.art(me, side > 0 ? "giant_right" : "giant_left"), foot, ahead, 9, Fx.Motion.RISE, DURATION - RISE + 4);
                LegendaryFx.pillar(player.serverLevel(), c, foot, 1.1, 6, 16);
                LegendaryFx.ring(player.serverLevel(), c, foot, 5, 14);
            }
            KitFx.sound(player, SoundEvents.WARDEN_EMERGE, 1f, 1.3f);
        }

        private void crossing(ServerPlayer player, MeleeItem weapon, Vec3 middle, Vec3 ahead, Vec3 left) {
            var level = player.serverLevel();
            Vec3 high = middle.add(0, 1.5, 0);
            for (int side = -1; side <= 1; side += 2) {
                Palette c = side > 0 ? ROSE : TEAL;
                Vec3 blade = giantFoot(player, middle, ahead, left, side).add(0, 8.5, 0).subtract(left.scale(4 * side));
                LegendaryFx.slash(level, c, -1, high.add(0, side * 0.5, 0), ahead.add(left.scale(-0.35 * side)), 16, 160,
                        side > 0 ? Fx.Way.FROM_LEFT : Fx.Way.FROM_RIGHT, true, 16);
                LegendaryFx.beam(level, c, blade, giantFoot(player, middle, ahead, left, -side).add(0, 0.4, 0), 0.28, 10);
                Kit.around(player, middle, RADIUS).stream().limit(6).forEach(target -> LegendaryFx.bolt(level, c, blade, target.getBoundingBox().getCenter(), 0.07, 8));
                LegendaryFx.ring(level, c, middle, RADIUS * (side > 0 ? 1 : 0.6), 14);
            }
            for (LivingEntity target : Kit.around(player, middle, RADIUS)) {
                Vec3 look = new Vec3(target.getX() - player.getX(), 0, target.getZ() - player.getZ());
                look = look.lengthSqr() < 1e-4 ? ahead : look.normalize();
                // Small on whoever is close, so that it never stands in the middle of the view.
                double size = Math.clamp(target.position().distanceTo(player.position()) * 0.35, 1.0, 3.4);
                LegendaryFx.plane(level, ROSE, Fx.art(me, "cross"), target.position(), look, size, Fx.Motion.STAND, 14);
                LegendaryFx.burst(level, TEAL, target.getBoundingBox().getCenter(), 16, 2, 14);
                Kit.hurt(player, weapon, target, GIANTS, 0.7, 0.3, 5);
            }
            KitFx.sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.4f);
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2f, 0.6f);
        }
    }
}
