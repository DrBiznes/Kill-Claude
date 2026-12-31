package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Guard;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.KitWeapon;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Common greatsword: broad sweeps, and a guard whose counter doubles with every blow it catches. No magic. */
@KitWeapon
public final class BitShift extends MeleeWeapon {
    public static final double REACH = 3.8, ARC = 120, CHOP_REACH = 4.0, CHOP_ARC = 80, CUT = 26, CHOP = 38;
    public static final int CUT_TICKS = 13, CHOP_TICKS = 19;
    public static final double COUNTER = 26, BLOCK = 0.8, COUNTER_REACH = 4.2, SHIFT_REACH = 0.9, COUNTER_ARC = 130;
    /** Blows that double the counter, at most. */
    public static final int SHIFTS = 2, GUARD_TICKS = 60, RECHARGE = 160;

    @Override
    public String id() {
        return "bit_shift";
    }

    @Override
    public Tier tier() {
        return Tier.COMMON;
    }

    @Override
    public Family family() {
        return Family.SWORDS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.SLAB, 0.85,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(4).push(0.6, 0.15).step(0.2).hitStop(3),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(4).push(0.6, 0.15).step(0.2).hitStop(3),
                Hit.sweep(CHOP_REACH, CHOP_ARC, CHOP, CHOP_TICKS, Move.SLAB_DOWN).way(Hit.Way.DOWN).lands(5).push(0.8, 0.3).step(0.25).hitStop(5));
    }

    /** The chop lands low, as cracks and chips: a slash from overhead would stand in the middle of the view. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        if (hit.way != Hit.Way.DOWN) return false;
        var level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        Fx.slash(level, Palette.STEEL, -1, player.position().add(0, 0.5, 0), ahead, CHOP_REACH, CHOP_ARC + 20, Fx.Way.FROM_RIGHT, true, 11);
        Fx.slash(level, Palette.STEEL, -1, player.position().add(0, 0.25, 0), ahead, CHOP_REACH * 0.7, CHOP_ARC + 20, Fx.Way.FROM_LEFT, true, 11);
        for (int i = -1; i <= 1; i++) {
            Vec3 to = ahead.yRot(i * 0.45f);
            Fx.crack(level, Palette.STEEL, player.position().add(to), player.position().add(to.scale(CHOP_REACH - 0.5 * Math.abs(i))), 16);
        }
        Vec3 at = player.position().add(ahead.scale(CHOP_REACH - 0.8));
        Fx.burst(level, Palette.STEEL, at.add(0, 0.3, 0), 14, 1.4, 10);
        BigFx.crumbs(level, at, 14);
        Fx.rubble(level, at, ahead, 2.2, 140, 12, Fx.floor(level, at), 22);
        KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 0.7f, 1.1f);
        return true;
    }

    @Override
    public Special special() {
        return new Parry(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.TANKY);
    }

    @Override
    public String fact() {
        return "a broad greatsword with slow heavy sweeps that can be held up to guard against blows from the front, then counters, much harder for each blow it caught";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, CUT, CHOP},
                "more", new double[] {BLOCK * 100, COUNTER, COUNTER * (1 << SHIFTS), RECHARGE / 20.0});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("chevrons", outlined("bb..bb..", ".bb..bb.", "..bb..bb", ".bb..bb.", "bb..bb.."),
                "guard_left", outlined("..bb..bb", ".bb..bb.", "bb..bb..", ".bb..bb.", "..bb..bb"),
                "x2", outlined("...........", "bb.bb.bbbbb", ".bbb.....bb", "..b...bbbbb", ".bbb..bb...", "bb.bb.bbbbb"),
                "x4", outlined("...........", "bb.bb.bb.bb", ".bbb..bb.bb", "..b...bbbbb", ".bbb.....bb", "bb.bb....bb"));
    }

    /** Solid strokes with a dark pixel all round, so that they read against sky and floor alike. */
    private static PixelArt outlined(String... strokes) {
        int w = 0;
        for (String row : strokes) w = Math.max(w, row.length());
        String[] out = new String[strokes.length + 2];
        for (int y = -1; y <= strokes.length; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = -1; x <= w; x++) {
                if (stroke(strokes, x, y)) {
                    row.append('c');
                    continue;
                }
                boolean beside = false;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) beside |= stroke(strokes, x + dx, y + dy);
                row.append(beside ? 'k' : '.');
            }
            out[y + 1] = row.toString();
        }
        return new PixelArt(out);
    }

    private static boolean stroke(String[] rows, int x, int y) {
        return y >= 0 && y < rows.length && x >= 0 && x < rows[y].length() && rows[y].charAt(x) != '.';
    }

    private static final class Parry implements Special {
        private final MeleeWeapon me;
        /** How many blows each guard has caught. */
        private final Map<UUID, int[]> caught = new HashMap<>();

        Parry(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                int[] count = {0};
                caught.put(player.getUUID(), count);
                MeleeItem.show(player, Move.SHEATHE, 1, Vec3.ZERO, 0);
                Kit.walk(player, -0.55);
                KitFx.sound(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 1, 0.8f);
                Guard.raise(player, (who, hit) -> caught(who, count));
            }
            int[] count = caught.get(player.getUUID());
            // Little steel chevrons go round while the guard is up, more of them the further it has shifted.
            if (use.age % 5 == 0) Fx.orbit(player, Palette.STEEL, Fx.art(me, "chevrons"), 1.35, 1.15, 2 + count[0] * 2, 6);
            // Two great brackets of steel stand ahead to either side, greater with each blow caught: seen from behind and from within.
            if (use.age % 2 == 0) {
                Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
                for (int side = -1; side <= 1; side += 2) {
                    Fx.hover(player.serverLevel(), Palette.STEEL, Fx.art(me, side < 0 ? "guard_left" : "chevrons"),
                            player.position().add(ahead.scale(2.3)).add(right.scale(side * 1.55)).add(0, 0.95, 0), 0.22 + 0.05 * count[0], 3, player.getId());
                }
            }
            if (held && use.age < GUARD_TICKS) return true;
            use.done = true;
            counter(player, weapon, count[0]);
            return false;
        }

        private double caught(ServerPlayer player, int[] count) {
            if (count[0] < SHIFTS) count[0]++;
            var level = player.serverLevel();
            Vec3 ahead = KitTargeting.horizontalLook(player), at = player.position().add(ahead.scale(1.2)).add(0, 1.0, 0);
            Fx.burst(level, Palette.STEEL, at, 16, 1.4, 10);
            // What it now holds, out ahead and above the eyes so that it hides nothing.
            Fx.sprite(level, Palette.STEEL, Fx.art(me, count[0] > 1 ? "x4" : "x2"), player.position().add(ahead.scale(4)).add(0, 2.3, 0), 0.5, 0.3, 16);
            KitFx.sound(player, SoundEvents.SHIELD_BLOCK, 1, 0.9f + count[0] * 0.25f);
            KitFx.sound(player, SoundEvents.ANVIL_LAND, 0.35f, 1.6f + count[0] * 0.2f);
            return 1 - BLOCK;
        }

        private void counter(ServerPlayer player, MeleeItem weapon, int shifts) {
            var level = player.serverLevel();
            double reach = COUNTER_REACH + SHIFT_REACH * shifts, damage = COUNTER * (1 << shifts);
            Vec3 ahead = KitTargeting.horizontalLook(player);
            MeleeItem.show(player, Move.SLAB_RIGHT, 1.6, ahead.scale(0.35), 0);
            Fx.slash(player, Palette.STEEL, COUNTER_REACH, COUNTER_ARC, Fx.Way.FROM_RIGHT, true);
            LooseHits.swing(player, reach, COUNTER_ARC, LooseHits.SLAB);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.6f);
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 0.7f, 1.4f - shifts * 0.25f);
            for (int i = -1; i <= 1; i++) {
                Vec3 to = ahead.yRot(i * 0.6f);
                Fx.crack(level, Palette.STEEL, player.position().add(to.scale(1.2)), player.position().add(to.scale(reach)), 16);
            }
            BigFx.crumbs(level, player.position().add(ahead.scale(2)), 8 + shifts * 8);
            // Shifted: the same cut again, further out each time.
            if (shifts > 0) {
                double height = player.getBbHeight() * 0.55;
                Vec3 middle = player.position().add(0, height, 0);
                Lingering.start(player, "bit_shift_echo", shifts * 3 + 1, age -> {
                    if (!player.getMainHandItem().is(weapon)) return false;
                    if (age > 0 && age % 3 == 0) {
                        int n = age / 3;
                        Fx.slash(level, Palette.STEEL, -1, middle.add(0, 0.12 * n, 0), ahead, COUNTER_REACH + SHIFT_REACH * n, COUNTER_ARC - 15 * n, Fx.Way.FROM_RIGHT, true, 9);
                        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.8f + n * 0.3f);
                    }
                    return true;
                });
                Fx.ring(level, Palette.STEEL, player.position(), reach, 10);
            }
            List<LivingEntity> targets = KitTargeting.cone(player, reach, COUNTER_ARC);
            for (LivingEntity target : targets) {
                Kit.hurt(player, weapon, target, damage, 1.0 + 0.4 * shifts, 0.25, 4 + shifts * 2);
                Fx.burst(level, Palette.STEEL, target.getBoundingBox().getCenter(), 6 + shifts * 8, 1.0 + shifts * 0.5, 10);
                if (shifts > 0) {
                    Fx.sprite(level, Palette.STEEL, Fx.art(me, shifts > 1 ? "x4" : "x2"), target.position().add(0, target.getBbHeight() + 0.7, 0), 0.36, 0.5, 18);
                }
            }
        }

        @Override
        public void end(ServerPlayer player) {
            Guard.lower(player);
            Kit.walkAsUsual(player);
            caught.remove(player.getUUID());
        }

        @Override
        public void forget(ServerPlayer player) {
            end(player);
        }

        @Override
        public void clear() {
            caught.clear();
        }
    }
}
