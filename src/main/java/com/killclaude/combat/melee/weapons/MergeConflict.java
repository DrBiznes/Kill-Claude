package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.UncommonFx;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Uncommon sword: two halves of a diff in one blade. A lunge leaves a green and a red cut crossed on the floor, which go off a moment later. */
@KitWeapon
public final class MergeConflict extends MeleeWeapon {
    public static final double REACH = 3.4, ARC = 110, CROSS_ARC = 130, CUT = 16, CROSSED = 22;
    public static final int CUT_TICKS = 7, CROSSED_TICKS = 10;
    public static final double LUNGE = 7, STOP = 1.8, DASH_CUT = 10, X_RADIUS = 3.5, BLOW = 34;
    public static final int FUSE = 16, GLIDE = 4, RECHARGE = 140;

    /** Ours and theirs. */
    private static final Palette OURS = Palette.VENOM, THEIRS = Palette.BLOOD;

    @Override
    public String id() {
        return "merge_conflict";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.SWORDS;
    }

    @Override
    public Palette palette() {
        return OURS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.CUT, 1.35,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SWORD_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.25, 0.05).step(0.2),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SWORD_LEFT).way(Hit.Way.FROM_LEFT).push(0.25, 0.05).step(0.2),
                Hit.sweep(REACH + 0.3, CROSS_ARC, CROSSED, CROSSED_TICKS, Move.SWORD_DOWN).way(Hit.Way.BOTH).push(0.6, 0.15).step(0.3).hitStop(3));
    }

    /** One side is green and the other red; the last cut is both at once. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        if (hit.way == Hit.Way.BOTH) {
            UncommonFx.slash(player, OURS, hit.reach, hit.width, Fx.Way.FROM_RIGHT, true);
            UncommonFx.slash(player, THEIRS, hit.reach * 0.86, hit.width, Fx.Way.FROM_LEFT, true);
        } else {
            boolean right = hit.way == Hit.Way.FROM_RIGHT;
            UncommonFx.slash(player, right ? OURS : THEIRS, hit.reach, hit.width, right ? Fx.Way.FROM_RIGHT : Fx.Way.FROM_LEFT, false);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.35f);
        return true;
    }

    @Override
    public Special special() {
        return new Lunge(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.SPEED, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a two-coloured sword that lunges at the enemy ahead and leaves a crossed cut on the floor, which goes off a moment later and hurts all standing on it";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, CUT, CROSSED}, "more", new double[] {LUNGE, DASH_CUT, BLOW, RECHARGE / 20.0});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("down", stroke(true), "up", stroke(false), "mark", new PixelArt(
                "ee.....ee", "ece...ece", ".ece.ece.", "..ecece..", "...ewe...", "..ebebe..", ".ebe.ebe.", "ebe...ebe", "ee.....ee"));
    }

    /** One stroke of an X, corner to corner, broad in the middle and pointed at the ends. */
    private static PixelArt stroke(boolean down) {
        int n = 25;
        String[] rows = new String[n];
        for (int y = 0; y < n; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < n; x++) {
                int along = down ? x : n - 1 - x;
                int off = Math.abs(along - y);
                double taper = 1 - Math.abs(y - (n - 1) / 2.0) / ((n - 1) / 2.0);
                int wide = (int) Math.round(taper * 2.4);
                row.append(off > wide + 1 ? '.' : off > wide ? 'e' : off == 0 && taper > 0.35 ? 'c' : 'b');
            }
            rows[y] = row.toString();
        }
        return new PixelArt(rows);
    }

    private static final class Lunge implements Special {
        private final MeleeWeapon me;

        Lunge(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            var level = player.serverLevel();
            Vec3 from = player.position(), way = use.way;
            double free = room(player, way, LUNGE + 3);
            LivingEntity first = null;
            double nearest = LUNGE + 1;
            for (LivingEntity target : Kit.line(player, from.add(0, 1, 0), from.add(0, 1, 0).add(way.scale(Math.min(LUNGE + 1, free))), 1.6)) {
                double d = target.position().subtract(from).dot(way);
                if (d > 0 && d < nearest) {
                    nearest = d;
                    first = target;
                }
            }
            double far = Math.max(0, Math.min(first != null ? nearest - STOP : LUNGE, Math.min(LUNGE, free)));
            // On whom it stopped for, or a few steps beyond where it ends.
            Vec3 centre = first != null ? first.position() : Kit.ground(player, from.add(way.scale(Math.min(far + 2.5, free))));
            List<LivingEntity> crossed = Kit.line(player, from.add(0, 1, 0), centre.add(way.scale(1.2)).add(0, 1, 0), 1.6);

            MeleeItem.show(player, Move.SWORD_DOWN, 1.3, way.scale(far / GLIDE), GLIDE);
            KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 1.7f);
            UncommonFx.thrust(level, OURS, from.add(0, 0.9, 0), from.add(way.scale(Math.max(1, far))).add(0, 0.9, 0), 6);

            Lingering.start(player, "merge_conflict", FUSE + 2, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age == 1) {
                    // The two cuts, crossing on the spot.
                    UncommonFx.slash(level, OURS, -1, centre.add(0, 0.45, 0).subtract(way.scale(1.8)), way, 2.4, 140, Fx.Way.FROM_RIGHT, false, 9);
                    UncommonFx.floorArt(level, OURS, Fx.art(me, "down"), centre, X_RADIUS * 0.75, 0, FUSE + 10);
                    for (LivingEntity target : crossed) Kit.hurt(player, weapon, target, DASH_CUT, 0.05, 0, 2);
                    KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.5f);
                }
                if (age == 4) {
                    UncommonFx.slash(level, THEIRS, -1, centre.add(0, 0.55, 0).subtract(way.scale(1.8)), way, 2.4, 140, Fx.Way.FROM_LEFT, false, 9);
                    UncommonFx.floorArt(level, THEIRS, Fx.art(me, "up"), centre.add(0, 0.02, 0), X_RADIUS * 0.75, 0, FUSE + 7);
                    KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.1f);
                }
                // The ends come up before it goes.
                if (age == FUSE - 6) {
                    for (int i = 0; i < 4; i++) {
                        Vec3 end = centre.add((i % 2 == 0 ? 1 : -1) * X_RADIUS * 0.7, 0, (i < 2 ? 1 : -1) * X_RADIUS * 0.7);
                        UncommonFx.spikes(level, i == 0 || i == 3 ? OURS : THEIRS, end, end, 0.7, 1, 14);
                    }
                    KitFx.sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 1.6f);
                }
                if (age == FUSE) blow(player, weapon, centre);
                return true;
            });
            return false;
        }

        private void blow(ServerPlayer player, MeleeItem weapon, Vec3 centre) {
            var level = player.serverLevel();
            double r = X_RADIUS * 0.75;
            UncommonFx.spikes(level, OURS, centre.add(-r, 0, -r), centre.add(r, 0, r), 1.5, 9, 14);
            UncommonFx.spikes(level, THEIRS, centre.add(-r, 0, r), centre.add(r, 0, -r), 1.5, 9, 14);
            UncommonFx.burst(level, OURS, centre.add(0, 0.8, 0), 18, 2.6, 14);
            UncommonFx.burst(level, THEIRS, centre.add(0, 0.8, 0), 18, 2.6, 14);
            for (LivingEntity target : Kit.around(player, centre, X_RADIUS)) {
                Vec3 over = target.position().add(0, target.getBbHeight() + 0.5, 0);
                UncommonFx.sprite(level, THEIRS, Fx.art(me, "mark"), over, 0.55, 0.5, 16);
                UncommonFx.pillar(level, OURS, target.position(), 0.16, 2.6, 10);
                Kit.hurt(player, weapon, target, BLOW, 0.5, 0.35, 4);
            }
            KitFx.sound(player.serverLevel(), centre, SoundEvents.MACE_SMASH_AIR, 1, 1.3f);
            KitFx.sound(player.serverLevel(), centre, SoundEvents.GLASS_BREAK, 0.9f, 0.7f);
        }

        /** How far one gets before a wall, at the knees and at the head. */
        private static double room(ServerPlayer player, Vec3 way, double far) {
            for (double height : new double[] {0.7, 1.6}) {
                Vec3 from = player.position().add(0, height, 0);
                HitResult hit = player.level().clip(new ClipContext(from, from.add(way.scale(far + 0.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (hit.getType() != HitResult.Type.MISS) far = Math.min(far, hit.getLocation().distanceTo(from) - 0.4);
            }
            return Math.max(0, far);
        }
    }
}
