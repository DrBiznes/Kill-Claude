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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Rare scythe that keeps time. Its cuts leave wounds. Its skill books a job on the spot: a great clock hangs over it, and each time the
 * hand comes round, ghost scythes reap all the way round it. The last run brings four great scythes down out of the sky.
 */
@KitWeapon
public final class CronJob extends MeleeWeapon {
    public static final double REACH = 4.6, ARC = 170, CUT = 31, ROUND = 40, BLEED = 1;
    public static final int CUT_TICKS = 12, ROUND_TICKS = 17, BLEED_SECONDS = 3;
    public static final double RADIUS = 5, RUN = 35, LAST_RUN = 60;
    /** After the first, so many more, one every so many ticks. */
    public static final int RUNS = 4, EVERY = 30, RECHARGE = 280;
    private static final String KEY = "cron_job";
    private static final int CLOCK_STEPS = 8, WHIRL = 10;

    @Override
    public String id() {
        return "cron_job";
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
        return Palette.GOLD;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.POLE, 0.9,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.35, 0.1).hitStop(3),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.35, 0.1).hitStop(3),
                Hit.sweep(REACH, 360, ROUND, ROUND_TICKS, Move.POLE_ROUND).push(0.7, 0.2).hitStop(4));
    }

    @Override
    public Special special() {
        return new Schedule(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.EFFECT, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a scythe of wide sweeps that leave bleeding wounds, and can book a job on a spot: ghost scythes reap all round it again and again, harder the last time";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, CUT, ROUND, BLEED, BLEED_SECONDS},
                "more", new double[] {RUN, RUNS, EVERY / 20.0, LAST_RUN, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.GOLD, 3.6f, Motes.DRIP, 10, new float[] {8, 30, 3}, new float[] {8, 30, -5}, new float[] {8, 27.5f, -11},
                new float[] {8, 24, -15});
    }

    /** The great scythe, and a clock for each eighth of a turn of its hand. */
    @Override
    public Map<String, PixelArt> art() {
        Map<String, PixelArt> art = new HashMap<>();
        art.put("scythe", new PixelArt(
                ".....eeeeeeeee......",
                "...eecccccccccee....",
                "..ecccccccccccccee..",
                ".eccccbbbbbbbccccce.",
                ".eccbbeeeeeeebbccce.",
                "eccbee.......eebbcce",
                "ecbe...........ebbke",
                "ecbe............ebke",
                "ece.............ebbe",
                "eb..............ebbe",
                "e...............ebbe",
                "................ebbe",
                "................ebbe",
                "...............ebbe.",
                "...............ebbe.",
                "..............ebbe..",
                "..............ebbe..",
                ".............ebbe...",
                ".............ebbe...",
                "............ebbe....",
                "............ebbe....",
                "...........eccce....",
                "...........eeee....."));
        for (int k = 0; k < CLOCK_STEPS; k++) art.put("clock" + k, clock(k));
        return art;
    }

    /** A dark face in a gold rim with twelve marks, and one hand {@code step} eighths round. */
    private static PixelArt clock(int step) {
        int n = 25, m = 12;
        char[][] rows = new char[n][n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double d = Math.hypot(x - m, y - m);
                rows[y][x] = d > 12.4 ? '.' : d > 11.2 ? 'e' : d > 9.4 ? 'b' : d > 8.6 ? 'e' : 'k';
            }
        }
        for (int h = 0; h < 12; h++) {
            double a = h * Math.PI / 6;
            int x = m + (int) Math.round(Math.sin(a) * 7.4), y = m - (int) Math.round(Math.cos(a) * 7.4);
            rows[y][x] = 'c';
            if (h % 3 == 0) rows[m - (int) Math.round(Math.cos(a) * 6.4)][m + (int) Math.round(Math.sin(a) * 6.4)] = 'c';
        }
        double a = step * Math.PI * 2 / CLOCK_STEPS;
        for (double d = 0; d <= 7; d += 0.5) {
            int x = m + (int) Math.round(Math.sin(a) * d), y = m - (int) Math.round(Math.cos(a) * d);
            rows[y][x] = 'w';
            if (x + 1 < n) rows[y][x + 1] = d < 5 ? 'w' : rows[y][x + 1];
        }
        rows[m][m] = 'b';
        String[] out = new String[n];
        for (int y = 0; y < n; y++) out[y] = new String(rows[y]);
        return new PixelArt(out);
    }

    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        Fx.Way way = hit.width >= 360 ? Fx.Way.ROUND : Fx.way(hit.way);
        double height = player.getBbHeight() * 0.55 - Math.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        // The blade, and under it the ghost of the same cut a moment longer.
        RareFx.slash(player, Palette.GOLD, hit.reach, hit.width, way, true);
        RareFx.slash(level, Palette.GOLD, player.getId(), player.position().add(0, height - 0.45, 0), ahead, hit.reach * 0.72, hit.width, way, false, 13);
        double[] turns = way == Fx.Way.ROUND ? new double[] {0, 90, 180, 270} : new double[] {way == Fx.Way.FROM_RIGHT ? -65 : 65};
        for (double turn : turns) {
            Vec3 end = player.position().add(ahead.yRot((float) Math.toRadians(turn)).scale(hit.reach * 0.9)).add(0, 0.9, 0);
            RareFx.burst(level, Palette.GOLD, end, 8, 1.1, 12);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.9f);
        KitFx.sound(player, SoundEvents.BELL_BLOCK, 0.15f, way == Fx.Way.ROUND ? 1.5f : 2);
        return true;
    }

    private static final class Schedule implements Special {
        private final MeleeWeapon me;

        Schedule(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            for (LivingEntity target : targets) Statuses.bleed(player, target, weapon.id(), BLEED, BLEED_SECONDS, 1);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            ServerLevel level = player.serverLevel();
            Vec3 at = player.position(), ahead = use.way;
            MeleeItem.show(player, Move.POLE_ROUND, 1, Vec3.ZERO, 0);
            KitFx.sound(level, at, SoundEvents.BELL_RESONATE, 1, 1.4f);
            Lingering.start(player, KEY, EVERY * RUNS + WHIRL + 2, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                int run = age / EVERY, since = age % EVERY;
                // The clock at the far side of the job, where its owner sees it from the middle: its hand comes round as the next run falls due.
                if (run < RUNS && since % 3 == 0) {
                    int step = since * CLOCK_STEPS / EVERY;
                    RareFx.hover(level, Palette.GOLD, Fx.art(me, "clock" + step), at.add(ahead.scale(RADIUS + 1)).add(0, 3.6, 0), 1.3, 5, -1);
                }
                if (run <= RUNS) {
                    boolean last = run == RUNS;
                    if (since == 0) reap(player, weapon, at, ahead, run, last);
                    // Two ghost scythes, three on the last run, that whirl round the spot over the heads, so that the view stays open.
                    if (since < WHIRL) {
                        int blades = last ? 3 : 2;
                        for (int i = 0; i < blades; i++) {
                            double a = Math.PI * 2 * i / blades + since * Math.PI / 5 + run, b = a + Math.PI / 5;
                            RareFx.spin(level, Palette.GOLD, Fx.art(me, "scythe"), at.add(Math.cos(a) * 3.9, 2.8, Math.sin(a) * 3.9),
                                    at.add(Math.cos(b) * 3.9, 2.8, Math.sin(b) * 3.9), last ? 1.5 : 1.15, 2);
                        }
                    }
                }
                return true;
            });
            return false;
        }

        private void reap(ServerPlayer player, MeleeItem weapon, Vec3 at, Vec3 ahead, int run, boolean last) {
            ServerLevel level = player.serverLevel();
            Vec3 way = ahead.yRot((float) (run * Math.PI / 2));
            RareFx.slash(level, Palette.GOLD, -1, at.add(0, 0.55, 0), way, RADIUS, 360, Fx.Way.ROUND, true, 11);
            RareFx.slash(level, Palette.GOLD, -1, at.add(0, 1.3, 0), way.scale(-1), RADIUS * 0.7, 360, Fx.Way.ROUND, false, 9);
            RareFx.burst(level, Palette.GOLD, at.add(0, 0.4, 0), last ? 40 : 16, last ? 5 : 3, 16);
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + run * 0.6;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                RareFx.crack(level, Palette.GOLD, at.add(out.scale(1.2)), at.add(out.scale(RADIUS)), 16);
            }
            KitFx.sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.7f);
            KitFx.sound(level, at, SoundEvents.BELL_BLOCK, last ? 1.2f : 0.5f, last ? 0.7f : 1.6f);
            if (last) {
                // Four great scythes out of the sky, on the slants, so that the way ahead stays open.
                for (int i = 0; i < 4; i++) {
                    Vec3 out = ahead.yRot((float) (Math.PI / 4 + i * Math.PI / 2));
                    RareFx.plane(level, Palette.GOLD, Fx.art(me, "scythe"), Kit.ground(player, at.add(out.scale(RADIUS))), out.scale(-1), 5.5, Fx.Motion.FALL, 26);
                }
                RareFx.ring(level, Palette.GOLD, at, RADIUS + 1, 14);
                KitFx.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.7f);
            }
            for (LivingEntity target : Kit.around(player, at, RADIUS)) {
                Kit.pull(target, at, 0.45);
                Kit.hurt(player, weapon, target, last ? LAST_RUN : RUN, 0, 0.1, last ? 5 : 3);
                if (target.isAlive()) Statuses.bleed(player, target, weapon.id(), BLEED, BLEED_SECONDS, 1);
                RareFx.burst(level, Palette.GOLD, target.getBoundingBox().getCenter(), 8, 1.0, 10);
            }
        }
    }
}
