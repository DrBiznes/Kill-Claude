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
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Rare dagger: its finishing cut bleeds, and a ring of red paper blades that circle, slash, and fly apart. */
@KitWeapon
public final class PaperCut extends MeleeWeapon {
    public static final double REACH = 3.1, ARC = 100, LAST_ARC = 140;
    public static final double CUT = 13, LAST = 20;
    public static final int CUT_TICKS = 5, LAST_TICKS = 9;
    public static final double BLEED = 2.5, RING_BLEED = 3;
    public static final int BLEED_SECONDS = 3;
    public static final int BLADES = 6, RING_TICKS = 120, PULSE = 10, RECHARGE = 280;
    public static final double CIRCLE = 3.3, RING_REACH = 4, RING_DAMAGE = 10, APART = 30, APART_REACH = 7;

    @Override
    public String id() {
        return "paper_cut";
    }

    @Override
    public Tier tier() {
        return Tier.RARE;
    }

    @Override
    public Family family() {
        return Family.DAGGERS;
    }

    @Override
    public Palette palette() {
        return Palette.BLOOD;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.CUT, 1.75,
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLASH_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.15, 0.02).step(0.15),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLASH_LEFT).way(Hit.Way.FROM_LEFT).push(0.15, 0.02).step(0.15),
                Hit.sweep(REACH, ARC, CUT, CUT_TICKS, Move.SLASH_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.15, 0.02).step(0.15),
                Hit.sweep(REACH + 0.3, LAST_ARC, LAST, LAST_TICKS, Move.SLASH_DOWN).way(Hit.Way.BOTH).push(0.5, 0.1).step(0.25).hitStop(3));
    }

    @Override
    public Special special() {
        return new Ring(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.EFFECT, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a paper razor whose fourth cut makes enemies bleed, and can set red blades circling its holder that cut and bleed everyone near, then fly apart";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {3, CUT, LAST}, "more", new double[] {BLADES, RING_TICKS / 20.0, RING_DAMAGE, APART, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.BLOOD, 3.6f, Motes.DRIP, 8, new float[] {8, 9, 6}, new float[] {8, 18, 7}, new float[] {8, 29, 4});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of(
                "blade", new PixelArt(
                        "e......", "ebw....", "ebww...", "ebwwc..", ".ebwwc.", ".ebwwc.", ".ebwwc.", ".ebbwwc", "..ebwwc",
                        "..ebbwc", "..ebbwc", "..ebbbc", "...ebbc", "...eeec", "..kkkkk", "....ek.", "....ek.", "....kk.", "....bb.", "....b..", "......."),
                "splat", new PixelArt(
                        "....b........", ".e......bb...", "...bb..bbb...", "..bbbbbbb..e.", ".bbbcbbbbb...", "..bbccbbbbbb.", "bbbbbcbbbb...",
                        "...bbbbbbb...", "..bb.bbb.bb..", ".e....bb...b.", ".......e....."));
    }

    private static final class Ring implements Special {
        private final MeleeWeapon me;

        Ring(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (hit.move != Move.SLASH_DOWN) return;
            for (LivingEntity target : targets) {
                if (!target.isAlive()) continue;
                Statuses.bleed(player, target, weapon.id(), BLEED, BLEED_SECONDS, 1);
                splat(player, target);
            }
        }

        private void splat(ServerPlayer player, LivingEntity target) {
            RareFx.burst(player.serverLevel(), me.palette(), target.getBoundingBox().getCenter(), 9, 0.9, 10);
            RareFx.floorArt(player.serverLevel(), me.palette(), Fx.art(me, "splat"), target.position(), 0.8, 0, 24);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            MeleeItem.show(player, Move.CAST, 1, Vec3.ZERO, 0);
            RareFx.burst(player.serverLevel(), me.palette(), player.position().add(KitTargeting.horizontalLook(player).scale(1.6)).add(0, 0.4, 0), 12, 1.5, 12);
            KitFx.sound(player, SoundEvents.BOOK_PAGE_TURN, 1.5f, 0.7f);
            KitFx.sound(player, SoundEvents.TRIDENT_RETURN, 0.8f, 1.4f);
            Lingering.start(player, "paper_cut_ring", RING_TICKS, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age % 4 == 0 && age < RING_TICKS - 2) RareFx.circle(player, me.palette(), Fx.art(me, "blade"), CIRCLE, 0.85, 1.3, BLADES, Math.min(5, RING_TICKS - age));
                if (age % PULSE == 5 && age < RING_TICKS - PULSE) pulse(player, weapon, age / PULSE);
                if (age == RING_TICKS - 1) apart(player, weapon);
                return true;
            });
            return false;
        }

        /** Every other one opens a wound. */
        private void pulse(ServerPlayer player, MeleeItem weapon, int beat) {
            for (LivingEntity target : Kit.around(player, player.position(), RING_REACH)) {
                Vec3 at = target.getBoundingBox().getCenter();
                Vec3 in = new Vec3(at.x - player.getX(), 0, at.z - player.getZ());
                Vec3 ahead = in.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : in.normalize();
                RareFx.slash(player.serverLevel(), me.palette(), -1, at.subtract(ahead.scale(1.1)), ahead, 1.3, 150,
                        beat % 2 == 0 ? Fx.Way.FROM_RIGHT : Fx.Way.FROM_LEFT, false, 8);
                Kit.hurt(player, weapon, target, RING_DAMAGE, 0.08, 0.02, 0);
                if (beat % 2 == 0 && target.isAlive()) {
                    Statuses.bleed(player, target, weapon.id(), RING_BLEED, BLEED_SECONDS, 1);
                    splat(player, target);
                }
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.35f, 2f);
            }
        }

        /** The blades leave the ring, all ways at once. */
        private void apart(ServerPlayer player, MeleeItem weapon) {
            Vec3 middle = player.position().add(0, 1, 0);
            for (int i = 0; i < BLADES * 2; i++) {
                double a = Math.PI * 2 * i / (BLADES * 2);
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                RareFx.spin(player.serverLevel(), me.palette(), Fx.art(me, "blade"), middle.add(out.scale(CIRCLE)), middle.add(out.scale(APART_REACH)), 0.65, 7);
                RareFx.crack(player.serverLevel(), me.palette(), player.position().add(out.scale(1.5)), player.position().add(out.scale(APART_REACH)), 18);
            }
            RareFx.ring(player.serverLevel(), me.palette(), player.position(), APART_REACH, 10);
            for (LivingEntity target : Kit.around(player, player.position(), APART_REACH)) {
                Kit.hurt(player, weapon, target, APART, 0.6, 0.15, 3);
                if (!target.isAlive()) continue;
                Statuses.bleed(player, target, weapon.id(), RING_BLEED, BLEED_SECONDS, 1);
                splat(player, target);
            }
            KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.8f, 1.5f);
        }
    }
}
