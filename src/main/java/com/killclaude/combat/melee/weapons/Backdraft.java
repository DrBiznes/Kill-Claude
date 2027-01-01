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
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.RareFx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Rare sword of fire. Its third cut sets alight; its skill sends a wall of blocky flame down the arena, low in the middle so that the
 * way ahead stays clear and tall at its ends. The id is not {@code backdraft}: an item has that one.
 */
@KitWeapon
public final class Backdraft extends MeleeWeapon {
    public static final double REACH = 3.6, ARC = 110, LAST_ARC = 130, CUT = 17, LAST = 25;
    public static final int CUT_TICKS = 7, LAST_TICKS = 10;
    public static final double BURN = 5, WALL_BURN = 8;
    public static final int BURN_SECONDS = 3, WALL_BURN_SECONDS = 4;
    public static final double WALL_REACH = 16, WALL_WIDTH = 9, WALL_DAMAGE = 32, SPEED = 0.55, START = 2;
    public static final int RECHARGE = 260, COLUMNS = 7;

    @Override
    public String id() {
        return "backdraft";
    }

    @Override
    public Tier tier() {
        return Tier.RARE;
    }

    @Override
    public Family family() {
        return Family.SWORDS;
    }

    @Override
    public Palette palette() {
        return Palette.EMBER;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.CUT, 1.1,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SWORD_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.25, 0.05).step(0.2).hitStop(3),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SWORD_LEFT).way(Hit.Way.FROM_LEFT).push(0.25, 0.05).step(0.2).hitStop(3),
                Hit.sweep(REACH + 0.3, LAST_ARC, LAST, LAST_TICKS, Move.SWORD_DOWN).way(Hit.Way.BOTH).push(0.6, 0.15).step(0.3).hitStop(4));
    }

    @Override
    public Special special() {
        return new Wall(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.EFFECT, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a fire sword whose third cut sets enemies burning, and which can send a wide wall of flame travelling far ahead that hurts and burns everyone in its way";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, CUT, LAST, BURN_SECONDS},
                "more", new double[] {WALL_REACH, WALL_DAMAGE, WALL_BURN_SECONDS, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.EMBER, 3.6f, Motes.RISE, 12, new float[] {8, 9, 8}, new float[] {8, 19, 8}, new float[] {8, 30, 8});
    }

    /** Embers come off every cut, and a second, lower tongue of fire follows the blade. The usual crescent is drawn too. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        var level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        RareFx.slash(level, Palette.EMBER, -1, player.position().add(0, 0.35, 0), ahead, hit.reach * 0.6, hit.width,
                hit.way == Hit.Way.FROM_LEFT ? Fx.Way.FROM_LEFT : Fx.Way.FROM_RIGHT, false, 11);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 at = player.position().add(ahead.yRot(i * 0.8f).scale(hit.reach * 0.85)).add(0, 1.0, 0);
            RareFx.burst(level, Palette.EMBER, at, 8, 0.9, 12);
            RareFx.plane(level, Palette.EMBER, Fx.art(this, i > 0 ? "flame_a" : "flame_b"), at.add(0, -0.7, 0), ahead, 0.8, Fx.Motion.STAND, 8);
        }
        return false;
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("flame_a", new PixelArt(
                        "......e......",
                        ".....ebe.....",
                        ".....ebe...e.",
                        "..e..ebbe.ebe",
                        ".ebe.ebbe.ebe",
                        ".ebeebbbbeebe",
                        "ebbebbcbbbbbe",
                        "ebbbbccbbbbbe",
                        "ebbbcccbbcbbe",
                        "ebbcccccbccbe",
                        "ebbccwccbccbe",
                        "ebccwwwccccbe",
                        "ebccwwwwcccbe",
                        ".ebccwwwccbe.",
                        "..eebbbbbee.."),
                "flame_b", new PixelArt(
                        "...e.........",
                        "..ebe....e...",
                        "..ebe...ebe..",
                        "..ebbe..ebe..",
                        "e.ebbbe.ebbe.",
                        "ebebbbeebbbe.",
                        "ebbbbbbbbbbbe",
                        "ebbbcbbbbcbbe",
                        "ebbccbbbccbbe",
                        "ebbcccbcccbbe",
                        "ebcccwccccbbe",
                        "ebccwwwcccbbe",
                        "ebcwwwwwccbbe",
                        ".ebccwwwccbe.",
                        "..eebbbbbee.."));
    }

    private static final class Wall implements Special {
        private final MeleeWeapon me;

        Wall(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The third cut sets alight, and throws a tongue of flame up on each side of where it fell. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (hit.move != Move.SWORD_DOWN) return;
            var level = player.serverLevel();
            Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 at = Kit.ground(player, player.position().add(ahead.scale(3.2)).add(right.scale(side * 2.0)));
                RareFx.plane(level, Palette.EMBER, Fx.art(me, side > 0 ? "flame_a" : "flame_b"), at, ahead, 1.4, Fx.Motion.RISE, 14);
                RareFx.burst(level, Palette.EMBER, at.add(0, 0.6, 0), 10, 1.0, 14);
            }
            if (targets.isEmpty()) return;
            for (LivingEntity target : targets) {
                if (!target.isAlive()) continue;
                Statuses.burn(player, target, weapon.id(), BURN, BURN_SECONDS);
                RareFx.plane(level, Palette.EMBER, Fx.art(me, "flame_a"), target.position().add(0, target.getBbHeight() * 0.8, 0), ahead, 0.9, Fx.Motion.STAND, 10);
            }
            KitFx.sound(player, SoundEvents.BLAZE_SHOOT, 0.5f, 1.3f);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            var level = player.serverLevel();
            Vec3 origin = player.position(), ahead = use.way, right = new Vec3(-ahead.z, 0, ahead.x);
            MeleeItem.show(player, Move.SWORD_DOWN, 1, Vec3.ZERO, 0);
            // Low at the feet: nothing stands in the middle of the view.
            RareFx.slash(level, Palette.EMBER, -1, origin.add(0, 0.35, 0), ahead, 2.6, 150, Fx.Way.FROM_RIGHT, true, 9);
            RareFx.crack(level, Palette.EMBER, origin.add(ahead.scale(0.8)), origin.add(ahead.scale(START + 1)), 24);
            KitFx.sound(player, SoundEvents.BLAZE_SHOOT, 1.1f, 0.6f);
            KitFx.sound(player, SoundEvents.FIRECHARGE_USE, 1, 0.7f);

            boolean[] out = new boolean[COLUMNS];
            Vec3[] feet = new Vec3[COLUMNS];
            for (int i = 0; i < COLUMNS; i++) feet[i] = origin.add(right.scale(off(i)));
            Set<LivingEntity> struck = new HashSet<>();
            int ticks = (int) Math.ceil((WALL_REACH - START) / SPEED) + 1;
            Lingering.start(player, "backdraft_wall", ticks, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                double d = Math.min(WALL_REACH, START + age * SPEED);
                for (int i = 0; i < COLUMNS; i++) {
                    if (out[i]) continue;
                    Vec3 next = origin.add(right.scale(off(i))).add(ahead.scale(d));
                    Vec3 a = feet[i].add(0, 0.7, 0), b = new Vec3(next.x, a.y, next.z);
                    // A wall stops the column that runs into it.
                    if (level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
                        out[i] = true;
                        RareFx.burst(level, Palette.EMBER, a, 10, 1.2, 10);
                        continue;
                    }
                    feet[i] = Kit.ground(player, new Vec3(next.x, feet[i].y + 0.6, next.z));
                    if (age % 2 == 0) {
                        String art = (age / 2 + i) % 2 == 0 ? "flame_a" : "flame_b";
                        RareFx.plane(level, Palette.EMBER, Fx.art(me, art), feet[i], ahead, height(i, d), Fx.Motion.STAND, 5);
                        // A second across it, so that the wall is thick from any side.
                        RareFx.plane(level, Palette.EMBER, Fx.art(me, art), feet[i], right, height(i, d) * 0.8, Fx.Motion.STAND, 5);
                    }
                    if ((age + i) % 4 == 0) RareFx.burst(level, Palette.EMBER, feet[i].add(0, 0.2, 0), 4, 0.8, 12);
                }
                for (LivingEntity target : Kit.around(player, origin.add(ahead.scale(d)), WALL_WIDTH / 2 + 1)) {
                    Vec3 to = target.position().subtract(origin);
                    double forward = to.dot(ahead), side = to.dot(right);
                    if (Math.abs(side) > WALL_WIDTH / 2 + target.getBbWidth() / 2 || forward < d - 1.2 || forward > d + 0.4 || struck.contains(target)) continue;
                    int column = Math.clamp(Math.round((side + WALL_WIDTH / 2) / (WALL_WIDTH / (COLUMNS - 1))), 0, COLUMNS - 1);
                    if (out[column]) continue;
                    struck.add(target);
                    Kit.hurt(player, weapon, target, WALL_DAMAGE, 0.35, 0.2, 3);
                    if (target.isAlive()) Statuses.burn(player, target, weapon.id(), WALL_BURN, WALL_BURN_SECONDS);
                    RareFx.burst(level, Palette.EMBER, target.getBoundingBox().getCenter(), 9, 1.2, 10);
                }
                if (age % 5 == 0) KitFx.sound(level, origin.add(ahead.scale(d)), SoundEvents.FIRE_AMBIENT, 1.6f, 0.9f);
                // What is left of it goes up in a column at each end.
                if (age == ticks - 1) {
                    for (int i = 0; i < COLUMNS; i += COLUMNS - 1) if (!out[i]) RareFx.pillar(level, Palette.EMBER, feet[i], 0.45, 5, 16);
                    KitFx.sound(level, origin.add(ahead.scale(d)), SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.5f);
                }
                return true;
            });
            return false;
        }

        private static double off(int column) {
            return -WALL_WIDTH / 2 + column * WALL_WIDTH / (COLUMNS - 1);
        }

        /** Low in the middle and near by, tall at the ends and far off. */
        private static double height(int column, double d) {
            double out = Math.abs(column - COLUMNS / 2);
            return Math.min(3.8, (0.55 + 0.12 * d) * (1 + 0.28 * out));
        }
    }
}
