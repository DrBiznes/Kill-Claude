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
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Tier;
import java.util.ArrayList;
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

/** Rare whip: a lantern with an eye on a chain. What it hits is marked; its skill opens a great eye over the field. */
@KitWeapon
public final class Observer extends MeleeWeapon {
    public static final double REACH = 5.5, LAST_REACH = 6, ARC = 90, LAST_ARC = 60, SWEEP = 28, LAST = 45;
    public static final double FIELD = 14, GAZE = 30, SHARE = 0.5;
    public static final int SWEEP_TICKS = 11, LAST_TICKS = 18, MARK_TICKS = 80, OPEN = 160, RECHARGE = 360, CALL = 9;
    private static final int MOST = 16;
    private static final String KEY = "observer";

    /** For the names of its drawings. */
    private static final Observer WEAPON = new Observer();

    @Override
    public String id() {
        return "observer";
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
        return Palette.GOLD;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 1.1,
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.FLAIL_RIGHT).way(Hit.Way.FROM_RIGHT).lands(3).push(0.3, 0.1).hitStop(3),
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.FLAIL_LEFT).way(Hit.Way.FROM_LEFT).lands(3).push(0.3, 0.1).hitStop(3),
                Hit.sweep(LAST_REACH, LAST_ARC, LAST, LAST_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(4).push(0.7, 0.35).hitStop(5).landing(Move.SLAB_DOWN));
    }

    @Override
    public Special special() {
        return new Eye();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String fact() {
        return "a lantern flail that marks what it hits, so all hurt it more; it opens a great eye over the field that marks every enemy near and shares your swings among them";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWEEP, LAST},
                "more", new double[] {ItemTuning.STACK_TRACE_BONUS * 100, MARK_TICKS / 20.0, OPEN / 20.0, FIELD, GAZE, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.GOLD, 3.4f, Motes.RISE, 9, new float[] {8, 15, 8}, new float[] {8, 19, 8}, new float[] {8, 25, 8});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("shut", eye(0), "half", eye(0.45), "open", eye(1), "watched", sigil());
    }

    /** An almond of an eye, {@code open} from 0 (a closed lid) to 1, with lashes like rays. */
    private static PixelArt eye(double open) {
        int w = 41, h = 25, cx = 20, cy = 12;
        char[][] rows = new char[h][w];
        for (char[] row : rows) java.util.Arrays.fill(row, '.');
        int[] tall = new int[w];
        for (int x = 0; x < w; x++) {
            double f = (x - cx) / 20.0;
            tall[x] = (int) Math.round(8 * open * (1 - f * f));
        }
        for (int x = 1; x < w - 1; x++) {
            int t = tall[x];
            for (int y = -t; y <= t; y++) rows[cy + y][x] = 'c';
            // The lids: a gold rim over a dark line.
            rows[cy - t - 1][x] = 'b';
            rows[cy - t - 2][x] = 'e';
            rows[cy + t + 1][x] = 'b';
            rows[cy + t + 2][x] = 'e';
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                if (rows[y][x] != 'c') continue;
                double dx = x - cx, dy = y - cy, d = Math.hypot(dx, dy);
                if (d <= 7.2) rows[y][x] = d > 5.6 ? 'k' : d > 3.6 ? 'e' : 'b';
                if (Math.abs(dx) <= (Math.abs(dy) < 3 ? 1 : 0) && Math.abs(dy) <= 5) rows[y][x] = 'k';
                if ((dx == -3 || dx == -2) && (dy == -3 || dy == -2)) rows[y][x] = 'w';
            }
        }
        // Rays above and below, longer in the middle.
        for (int k = -3; k <= 3; k++) {
            int x = cx + k * 5, length = open > 0.5 ? 4 - Math.abs(k) / 2 : 2;
            for (int i = 0; i < length; i++) {
                int top = cy - tall[x] - 4 - i, low = cy + tall[x] + 4 + i;
                int slant = x + Integer.signum(k) * (i / 2);
                if (top >= 0) rows[top][slant] = i < 2 ? 'b' : 'e';
                if (low < h && open > 0.5) rows[low][slant] = i < 2 ? 'b' : 'e';
            }
        }
        String[] out = new String[h];
        for (int y = 0; y < h; y++) out[y] = new String(rows[y]);
        return new PixelArt(out);
    }

    private static PixelArt sigil() {
        return new PixelArt(
                ".....b.....",
                "...........",
                "...bbbbb...",
                ".bbcckccbb.",
                "bcccwkkcccb",
                ".bbcckccbb.",
                "...bbbbb...",
                "...........",
                "..e..e..e..");
    }

    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        // The lash of Whips.draw, in this tier's drawing.
        Fx.Stroke stroke = hit.way == Hit.Way.DOWN ? Fx.Stroke.OVERHEAD : hit.way == Hit.Way.FROM_LEFT ? Fx.Stroke.FROM_LEFT : Fx.Stroke.FROM_RIGHT;
        boolean big = hit.way == Hit.Way.DOWN;
        RareFx.lash(player, Palette.GOLD, Fx.Lash.LANTERN, stroke, KitTargeting.horizontalLook(player), hit.reach, stroke == Fx.Stroke.OVERHEAD ? 0 : hit.width + 20, big, 12);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, big ? 1.1f : 1.6f);
        Whips.crack(player, big ? 1.5f : 1.9f);
        if (hit.way == Hit.Way.DOWN) {
            Vec3 ahead = KitTargeting.horizontalLook(player);
            Vec3 at = Kit.ground(player, player.position().add(ahead.scale(LAST_REACH - 0.8)));
            RareFx.burst(player.serverLevel(), Palette.GOLD, at.add(0, 0.4, 0), 26, 2.2, 14);
            RareFx.spikes(player.serverLevel(), Palette.GOLD, at.add(ahead.scale(-0.4)), at.add(ahead.scale(1.4)), 0.9, 4, 14);
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 0.8f, 1.2f);
        }
        return true;
    }

    private static final class Eye implements Special {
        /** Whom each owner's eye is watching, while it is open. */
        private final Map<UUID, List<LivingEntity>> watched = new HashMap<>();

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                MeleeItem.show(player, Move.PLANT, 1.3, Vec3.ZERO, 0);
                KitFx.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8f, 0.6f);
                RareFx.orbit(player, Palette.GOLD, 1.1, 1.0, 6, CALL + 4);
            }
            if (use.age < CALL) return true;
            open(player, weapon);
            return false;
        }

        private void open(ServerPlayer player, MeleeItem weapon) {
            ServerLevel level = player.serverLevel();
            Vec3 ahead = KitTargeting.horizontalLook(player);
            Vec3 middle = player.position();
            Vec3 eye = middle.add(ahead.scale(11)).add(0, 6.2, 0);
            List<LivingEntity> seen = new ArrayList<>();
            KitFx.sound(player, SoundEvents.ENDER_EYE_DEATH, 1, 0.6f);
            KitFx.sound(player, SoundEvents.BEACON_ACTIVATE, 1, 0.5f);
            Lingering.start(player, KEY, OPEN, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age % 4 == 0) {
                    String stage = age < 4 || age >= OPEN - 4 ? "shut" : age < 8 || age >= OPEN - 10 ? "half" : "open";
                    RareFx.hover(level, Palette.GOLD, Fx.art(WEAPON, stage), eye, 4.2, 6, -1);
                }
                if (age % 10 == 0 || age == 8) {
                    look(player, middle, seen);
                    for (LivingEntity target : seen) Statuses.hold(player, target, Status.MARK, 25, 1);
                }
                if (age % 4 == 0 && age >= 8) {
                    for (LivingEntity target : seen) {
                        if (target.isAlive()) RareFx.hover(level, Palette.GOLD, Fx.art(WEAPON, "watched"), target.position().add(0, target.getBbHeight() + 0.55, 0), 0.42, 6, target.getId());
                    }
                }
                if (age == 8) gaze(player, weapon, eye, seen);
                if (age == OPEN - 10) {
                    KitFx.sound(player, SoundEvents.ENDER_EYE_DEATH, 1, 0.5f);
                    gaze(player, weapon, eye, seen);
                }
                return true;
            }, () -> watched.remove(player.getUUID()));
            // After the start: it ends an eye that is still open, and that end forgets whom it watched.
            watched.put(player.getUUID(), seen);
        }

        private static void look(ServerPlayer player, Vec3 middle, List<LivingEntity> seen) {
            seen.clear();
            for (LivingEntity target : Kit.around(player, middle, FIELD)) {
                if (seen.size() >= MOST) break;
                seen.add(target);
            }
        }

        /** A line of light from the eye to each it watches, and a blow where it ends. */
        private static void gaze(ServerPlayer player, MeleeItem weapon, Vec3 eye, List<LivingEntity> seen) {
            for (LivingEntity target : List.copyOf(seen)) {
                if (!target.isAlive()) continue;
                Vec3 at = target.getBoundingBox().getCenter();
                RareFx.beam(player.serverLevel(), Palette.GOLD, eye, at, 0.09, 9);
                RareFx.burst(player.serverLevel(), Palette.GOLD, at, 14, 1.4, 12);
                RareFx.pillar(player.serverLevel(), Palette.GOLD, target.position(), 0.3, 2.6, 9);
                Kit.hurt(player, weapon, target, GAZE, 0.2, 0.1, 4);
            }
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : targets) {
                Statuses.hold(player, target, Status.MARK, MARK_TICKS, 1);
                RareFx.hover(level, Palette.GOLD, Fx.art(WEAPON, "watched"), target.position().add(0, target.getBbHeight() + 0.55, 0), 0.42, 8, target.getId());
            }
            List<LivingEntity> seen = watched.get(player.getUUID());
            if (seen == null) return;
            // Once a swing, however many of the watched it caught: what the first took, the rest of the watched take half of.
            LivingEntity first = targets.stream().filter(seen::contains).findFirst().orElse(null);
            if (first == null) return;
            for (LivingEntity other : List.copyOf(seen)) {
                if (!other.isAlive() || targets.contains(other)) continue;
                Vec3 at = other.getBoundingBox().getCenter();
                RareFx.bolt(level, Palette.GOLD, first.getBoundingBox().getCenter(), at, 0.12, 6);
                RareFx.burst(level, Palette.GOLD, at, 8, 1.0, 9);
                Kit.hurt(player, weapon, other, hit.damage * SHARE, 0, 0, 2);
            }
        }

        @Override
        public void forget(ServerPlayer player) {
            Lingering.stop(player, KEY);
        }

        @Override
        public void clear() {
            watched.clear();
        }
    }
}
