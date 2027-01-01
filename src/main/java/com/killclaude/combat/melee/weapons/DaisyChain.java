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
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Rare blade on a chain of daisies, live with current: its cuts shock. Its skill throws the chain through a crowd, from one enemy to the
 * next, and leaves them strung together under great blooms. A hit on one runs down the chain to the rest. Then it snaps taut and yanks
 * them into a heap.
 */
@KitWeapon
public final class DaisyChain extends MeleeWeapon {
    public static final double REACH = 6.5, ARC = 70, LAST_ARC = 100, CUT = 36, LAST = 52;
    public static final int CUT_TICKS = 13, LAST_TICKS = 20, SHOCK_TICKS = 100;
    public static final double THROW = 12, WIDTH = 1.2, JUMP = 6, LINK = 40, YANK = 30, SHARE = 0.3, YANK_SPEED = 0.75;
    /** How far from the look, in degrees to each side, the chain still finds someone to start on. */
    public static final double AIM = 35;
    public static final int MOST = 6, HELD = 40, PULL_TICKS = 8, RECHARGE = 200, MISSED = 30;
    private static final String KEY = "daisy_chain";

    @Override
    public String id() {
        return "daisy_chain";
    }

    @Override
    public Tier tier() {
        return Tier.RARE;
    }

    @Override
    public Family family() {
        return Family.WHIPS;
    }

    @Override
    public Palette palette() {
        return Palette.DAISY;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.POLE, 1.25,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.FLAIL_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.3, 0.1).hitStop(3),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.FLAIL_LEFT).way(Hit.Way.FROM_LEFT).push(0.3, 0.1).hitStop(3),
                Hit.sweep(REACH, LAST_ARC, LAST, LAST_TICKS, Move.FLAIL_ROUND).way(Hit.Way.BOTH).push(0.6, 0.2).hitStop(4));
    }

    @Override
    public Special special() {
        return new Lash(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.EFFECT, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a blade on a long chain that shocks, and can string a whole group together: a hit on one reaches all of them, and then they are yanked into a heap";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, CUT, LAST},
                "more", new double[] {MOST, THROW, LINK, YANK, SHARE * 100, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.DAISY, 3.6f, Motes.RISE, 10, new float[] {8, 0, 6}, new float[] {8, 16, 6}, new float[] {8, 31, 5.5f});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("daisy", daisy(9), "bloom", daisy(19));
    }

    /** A daisy seen from the front: eight white petals with a green rim, so that they show on white, and a yellow middle. */
    private static PixelArt daisy(int n) {
        double m = (n - 1) / 2.0;
        boolean[][] petal = new boolean[n][n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double d = Math.hypot(x - m, y - m) / (m + 0.3), a = Math.atan2(y - m, x - m);
                petal[y][x] = d <= 0.55 + 0.45 * Math.pow(Math.abs(Math.cos(a * 4)), 0.45);
            }
        }
        String[] rows = new String[n];
        for (int y = 0; y < n; y++) {
            char[] row = new char[n];
            for (int x = 0; x < n; x++) {
                double d = Math.hypot(x - m, y - m) / (m + 0.3);
                boolean rim = petal[y][x] && (x == 0 || y == 0 || x == n - 1 || y == n - 1 || !petal[y][x - 1] || !petal[y][x + 1] || !petal[y - 1][x] || !petal[y + 1][x]);
                row[x] = !petal[y][x] ? '.' : d < 0.34 ? 'b' : d < 0.44 ? 'e' : rim ? 'e' : 'w';
            }
            rows[y] = new String(row);
        }
        return new PixelArt(rows);
    }

    /** The chain itself lashes out, strung with daisies; the last cut lashes from both sides. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        boolean last = hit.way == Hit.Way.BOTH;
        if (hit.way != Hit.Way.FROM_LEFT) RareFx.lash(player, Palette.DAISY, Fx.Lash.DAISY, Fx.Stroke.FROM_RIGHT, ahead, hit.reach, hit.width + 40, last, 12);
        if (hit.way != Hit.Way.FROM_RIGHT) RareFx.lash(player, Palette.DAISY, Fx.Lash.DAISY, Fx.Stroke.FROM_LEFT, ahead, hit.reach, hit.width + 40, last, 12);
        // The blade's own path, broad and bright: the chain alone ends off to the side, and from behind is a few small pixels.
        // Broad, with a green one under it: white and yellow alone are lost on a white floor.
        RareFx.slash(player, Palette.DAISY, hit.reach * 0.85, hit.width + 30, Fx.way(hit.way), true);
        Vec3 under = player.position().add(0, player.getBbHeight() * 0.55 - Math.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8 - 0.35, 0);
        RareFx.slash(level, Palette.LEAF, player.getId(), under, ahead, hit.reach * 0.68, hit.width + 30, Fx.way(hit.way), true, 10);
        for (int side = -1; side <= 1; side += last ? 1 : 2) {
            Vec3 end = player.position().add(ahead.yRot((float) Math.toRadians(side * hit.width / 2)).scale(hit.reach * 0.92)).add(0, 1.0, 0);
            RareFx.burst(level, Palette.DAISY, end, last ? 12 : 6, last ? 1.5 : 1.0, 12);
        }
        KitFx.sound(player, SoundEvents.CHAIN_PLACE, 1, 0.8f);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, last ? 1.0f : 1.4f);
        return true;
    }

    private static final class Lash implements Special {
        private final MeleeWeapon me;
        /** Whom each owner has strung up, while the chain holds. */
        private final Map<UUID, List<LivingEntity>> strung = new HashMap<>();

        Lash(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public int recharge(Use use) {
            return use.done ? RECHARGE : MISSED;
        }

        @Override
        public void forget(ServerPlayer player) {
            strung.remove(player.getUUID());
        }

        @Override
        public void clear() {
            strung.clear();
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : targets) {
                Statuses.hold(player, target, Status.SHOCK, SHOCK_TICKS, 1);
                Vec3 at = target.getBoundingBox().getCenter();
                RareFx.bolt(level, Palette.DAISY, at.add(0, 1.6, 0), at, 0.1, 5);
            }
            List<LivingEntity> chain = strung.get(player.getUUID());
            if (chain == null) return;
            // Once a swing, however many of them it caught.
            LivingEntity first = targets.stream().filter(chain::contains).findFirst().orElse(null);
            if (first == null) return;
            for (LivingEntity other : List.copyOf(chain)) {
                if (!other.isAlive() || targets.contains(other)) continue;
                Vec3 at = other.getBoundingBox().getCenter();
                RareFx.bolt(level, Palette.DAISY, first.getBoundingBox().getCenter(), at, 0.14, 7);
                RareFx.burst(level, Palette.DAISY, at, 8, 1.0, 9);
                Kit.hurt(player, weapon, other, hit.damage * SHARE, 0, 0, 2);
            }
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            MeleeItem.show(player, Move.HOOK, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.CHAIN_PLACE, 1.2f, 1.2f);
            ServerLevel level = player.serverLevel();
            LivingEntity first = aimed(player);
            if (first == null) {
                Vec3 from = hand(player);
                RareFx.links(level, Palette.DAISY, from, player.getEyePosition().add(player.getLookAngle().scale(THROW)), 6);
                return false;
            }
            use.done = true;
            // Who is strung is settled at once, the nearest to the last each time, so that the whole chain is up in a moment.
            List<LivingEntity> chain = new ArrayList<>(List.of(first));
            while (chain.size() < MOST) {
                LivingEntity last = chain.getLast();
                LivingEntity next = Kit.around(player, last.position(), JUMP).stream().filter(e -> !chain.contains(e) && e.distanceToSqr(last) <= JUMP * JUMP)
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(last))).orElse(null);
                if (next == null) break;
                chain.add(next);
            }
            Lingering.start(player, KEY, HELD + PULL_TICKS, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                // Each link of it lands a tick after the one before.
                if (age / 2 < chain.size() && age % 2 == 0) catchOne(player, weapon, chain.get(age / 2));
                if (age % 3 == 0) draw(player, chain, Math.min(chain.size(), age / 2 + 1), age < HELD);
                if (age == HELD) yank(player, weapon, chain);
                if (age >= HELD) {
                    Vec3 heap = middle(chain);
                    if (heap != null) for (LivingEntity target : chain) if (target.isAlive()) Kit.pull(target, heap, YANK_SPEED);
                }
                return true;
            }, () -> strung.remove(player.getUUID()));
            // After the start: it ends a chain that still holds, and that end forgets who was on it.
            strung.put(player.getUUID(), chain);
            return false;
        }

        /** Whoever one looks straight at; else the one nearest to the look, so that the middle of a crowd is as good a place to throw as any. */
        private static LivingEntity aimed(ServerPlayer player) {
            LivingEntity straight = KitTargeting.lane(player, THROW, WIDTH).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            if (straight != null) return straight;
            Vec3 ahead = KitTargeting.horizontalLook(player);
            double least = Math.cos(Math.toRadians(AIM));
            return Kit.around(player, player.position(), THROW).stream().filter(e -> towards(player, e, ahead) >= least)
                    .max(Comparator.comparingDouble(e -> towards(player, e, ahead))).orElse(null);
        }

        private static double towards(ServerPlayer player, LivingEntity target, Vec3 ahead) {
            return target.position().subtract(player.position()).multiply(1, 0, 1).normalize().dot(ahead);
        }

        private void catchOne(ServerPlayer player, MeleeItem weapon, LivingEntity target) {
            if (!target.isAlive()) return;
            ServerLevel level = player.serverLevel();
            Kit.hurt(player, weapon, target, LINK, 0.1, 0.1, 2);
            Statuses.hold(player, target, Status.SHOCK, SHOCK_TICKS, 1);
            Vec3 at = target.getBoundingBox().getCenter();
            RareFx.bolt(level, Palette.DAISY, at.add(0, 3, 0), at, 0.16, 7);
            RareFx.burst(level, Palette.DAISY, at, 12, 1.2, 11);
            KitFx.sound(target, SoundEvents.CHAIN_BREAK, 0.9f, 1.3f);
        }

        /** The chain from the hand through all of them, with daisies strung along it, and a great bloom over each. */
        private void draw(ServerPlayer player, List<LivingEntity> chain, int caught, boolean blooms) {
            ServerLevel level = player.serverLevel();
            Vec3 last = hand(player);
            for (int i = 0; i < caught; i++) {
                LivingEntity target = chain.get(i);
                if (!target.isAlive()) continue;
                Vec3 next = target.position().add(0, target.getBbHeight() * 0.65, 0);
                Vec3 way = next.subtract(last);
                double length = way.length();
                RareFx.links(level, Palette.DAISY, last, next, 4);
                RareFx.links(level, Palette.DAISY, last.add(0, 0.16, 0), next.add(0, 0.16, 0), 4);
                for (double d = 0.9; d < length - 0.5; d += 1.1) {
                    Vec3 at = last.add(way.scale(d / length));
                    // None right in front of one's own eyes.
                    if (at.distanceToSqr(player.getEyePosition()) > 9) RareFx.hover(level, Palette.DAISY, Fx.art(me, "daisy"), at.add(0, 0.1, 0), 0.27, 4, -1);
                }
                if (blooms) RareFx.hover(level, Palette.DAISY, Fx.art(me, "bloom"), target.position().add(0, target.getBbHeight() + 1.35, 0), 0.5, 4, target.getId());
                last = next;
            }
        }

        private void yank(ServerPlayer player, MeleeItem weapon, List<LivingEntity> chain) {
            ServerLevel level = player.serverLevel();
            strung.remove(player.getUUID());
            MeleeItem.show(player, Move.HOOK, 1.4, Vec3.ZERO, 0);
            Vec3 heap = middle(chain);
            if (heap == null) return;
            for (LivingEntity target : chain) {
                if (!target.isAlive()) continue;
                Vec3 at = target.getBoundingBox().getCenter();
                RareFx.bolt(level, Palette.DAISY, at, heap.add(0, 1, 0), 0.18, 9);
                RareFx.sprite(level, Palette.DAISY, Fx.art(me, "bloom"), target.position().add(0, target.getBbHeight() + 1.7, 0), 0.7, 1.2, 14);
                RareFx.burst(level, Palette.DAISY, at, 20, 2.0, 15);
                Kit.hurt(player, weapon, target, YANK, 0, 0.15, 4);
            }
            RareFx.spikes(level, Palette.DAISY, heap.add(-1.2, 0, 0), heap.add(1.2, 0, 0), 1.3, 4, 14);
            RareFx.ring(level, Palette.DAISY, heap, 3, 12);
            RareFx.burst(level, Palette.DAISY, heap.add(0, 1, 0), 30, 3, 18);
            KitFx.sound(level, heap, SoundEvents.CHAIN_BREAK, 1.4f, 0.6f);
            KitFx.sound(level, heap, SoundEvents.TRIDENT_THUNDER.value(), 0.4f, 1.7f);
        }

        private static Vec3 middle(List<LivingEntity> chain) {
            Vec3 sum = Vec3.ZERO;
            int n = 0;
            for (LivingEntity target : chain) {
                if (!target.isAlive()) continue;
                sum = sum.add(target.position());
                n++;
            }
            return n == 0 ? null : sum.scale(1.0 / n);
        }

        private static Vec3 hand(ServerPlayer player) {
            Vec3 ahead = KitTargeting.horizontalLook(player);
            // Well out in front: nearer, its links are great faded squares in one's own eyes.
            return player.position().add(ahead.scale(1.5)).add(new Vec3(-ahead.z, 0, ahead.x).scale(0.55)).add(0, player.getBbHeight() * 0.45, 0);
        }
    }
}
