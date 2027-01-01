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
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Uncommon whip: a grapple cord. It ropes somebody and, light, whirls them round you into the others; heavy, you fly to them. */
@KitWeapon
public final class Tether extends MeleeWeapon {
    public static final double REACH = 5, ARC = 75, SWEEP = 21, LAST = 36;
    public static final double ROPE = 14, WHIRL_RADIUS = 3.2, BOWLED = 20, FLUNG = 30, KICK = 46;
    /** How close the whirled one has to pass, to hit. */
    private static final double BOWL = 1.4;
    public static final int SWEEP_TICKS = 10, LAST_TICKS = 14, RECHARGE = 140, MISSED = 10;
    /** The rope flies, then the whirl; a zip takes no longer than {@link #ZIP_MOST}. */
    public static final int THROW = 3, WHIRL = 17, ZIP_MOST = 14;
    private static final double ZIP = 1.15, DRAG = 0.55, DRAG_UP = 0.2;

    @Override
    public String id() {
        return "tether";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.WHIPS;
    }

    @Override
    public Chain chain() {
        // The third comes back with a pull: what is light is dragged a step towards you.
        return Chain.of(LooseHits.CUT, 1.55,
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.LASH_RIGHT).way(Hit.Way.FROM_RIGHT).lands(2).push(0.2, 0.05),
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.LASH_LEFT).way(Hit.Way.FROM_LEFT).lands(2).push(0.2, 0.05),
                Hit.sweep(REACH + 0.5, ARC + 25, LAST, LAST_TICKS, Move.LASH_BOTH).way(Hit.Way.FROM_RIGHT).lands(3).push(0, 0).hitStop(4));
    }

    @Override
    public Special special() {
        return new Rope();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a grapple cord that whirls a light enemy round its owner to bowl over the others, or pulls its owner to a heavy one to kick it";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWEEP, LAST}, "more", new double[] {ROPE, BOWLED, FLUNG, KICK, RECHARGE / 20.0});
    }

    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        Whips.draw(player, Palette.TEAL, Fx.Lash.CORD, hit);
        return true;
    }

    private static final class Rope implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public int recharge(Use use) {
            return use.done ? RECHARGE : MISSED;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) return throwRope(player, use);
            LivingEntity caught = use.caught;
            if (caught == null || !caught.isAlive() || caught.level() != player.level()) return false;
            if (Kit.isLight(caught)) return whirl(player, weapon, use, caught);
            return zip(player, weapon, use, caught);
        }

        private boolean throwRope(ServerPlayer player, Use use) {
            MeleeItem.show(player, Move.HOOK, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.FISHING_BOBBER_THROW, 1, 0.7f);
            LivingEntity target = KitTargeting.lane(player, ROPE, 1.6).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            if (target == null) target = KitTargeting.cone(player, ROPE, 30).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            Vec3 to = target == null ? player.getEyePosition().add(player.getLookAngle().scale(ROPE)) : target.getBoundingBox().getCenter();
            Vec3 way = to.subtract(Whips.hand(player));
            UncommonFx.lash(player, Palette.TEAL, Fx.Lash.CORD, Fx.Stroke.STRAIGHT, way, way.length(), 0, true, target == null ? 9 : THROW + 1);
            if (target == null) return false;
            use.done = true;
            use.caught = target;
            use.way = target.position().subtract(player.position());
            if (!Kit.isLight(target)) {
                double gap = Whips.off(player, target) - target.getBbWidth() / 2 - 1.4;
                Vec3 pull = KitTargeting.away(player, target).scale(ZIP);
                int glide = (int) Mth.clamp(Math.ceil(gap / ZIP), 0, ZIP_MOST);
                MeleeItem.show(player, Move.HOOK, 1, glide == 0 ? Vec3.ZERO : pull, glide);
            }
            return true;
        }

        /** Round the player: it goes from where it stood in to the circle, once round and on to where they look. */
        private boolean whirl(ServerPlayer player, MeleeItem weapon, Use use, LivingEntity caught) {
            int t = use.age - THROW;
            if (t < 0) {
                UncommonFx.links(player.serverLevel(), Palette.TEAL, Whips.hand(player), caught.getBoundingBox().getCenter(), 2);
                return true;
            }
            if (t == 0) {
                MeleeItem.show(player, Move.WHIRL, 1, Vec3.ZERO, 0);
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6f);
            }
            double k = t / (double) WHIRL;
            double start = Math.atan2(use.way.z, use.way.x);
            Vec3 look = KitTargeting.horizontalLook(player);
            double end = Math.atan2(look.z, look.x);
            double turn = Math.PI * 2 + Mth.positiveModulo(end - start, Math.PI * 2);
            double angle = start + turn * Math.min(1, k);
            double radius = Mth.lerp(Math.min(1, k * 4), Math.max(WHIRL_RADIUS, use.way.horizontalDistance()), WHIRL_RADIUS);
            move(player, caught, player.position().add(Math.cos(angle) * radius, 0.55, Math.sin(angle) * radius));
            Vec3 middle = caught.getBoundingBox().getCenter();
            UncommonFx.links(player.serverLevel(), Palette.TEAL, Whips.hand(player), middle, 2);
            UncommonFx.burst(player.serverLevel(), Palette.TEAL, middle, 4, 0.5, 7);
            // Where it has just been, stacked into a blocky wake.
            for (int back = 1; back <= 2; back++) {
                double was = angle - back * 0.28;
                UncommonFx.burst(player.serverLevel(), Palette.TEAL, player.position().add(Math.cos(was) * radius, 1.0, Math.sin(was) * radius), 2, 0.25, 9);
            }
            for (LivingEntity other : Kit.around(player, caught.position().add(0, -0.55, 0), BOWL)) {
                if (other == caught || !use.hit.add(other.getId())) continue;
                Kit.hurt(player, weapon, other, BOWLED, 0.7, 0.3, 3);
                Kit.launch(other, 0.4);
                UncommonFx.burst(player.serverLevel(), Palette.TEAL, other.getBoundingBox().getCenter(), 8, 1.0, 9);
                KitFx.sound(other, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9f, 1.1f);
            }
            if (t < WHIRL) return true;
            Kit.hurt(player, weapon, caught, FLUNG, 0, 0, 6);
            caught.setDeltaMovement(look.x * 1.2, 0.45, look.z * 1.2);
            caught.hurtMarked = true;
            UncommonFx.burst(player.serverLevel(), Palette.TEAL, middle, 18, 1.8, 12);
            UncommonFx.pillar(player.serverLevel(), Palette.TEAL, Kit.ground(player, middle), 0.35, 2.2, 8);
            Whips.crack(player, 1.1f);
            return false;
        }

        /** To somewhere it fits and can be seen from where it is; otherwise it stays where it is for this tick. */
        private static void move(ServerPlayer player, LivingEntity caught, Vec3 to) {
            for (double up : new double[] {to.y - caught.getY(), 0}) {
                Vec3 by = new Vec3(to.x - caught.getX(), up, to.z - caught.getZ());
                Vec3 middle = caught.getBoundingBox().getCenter();
                boolean wall = player.level().clip(new ClipContext(middle, middle.add(by), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caught)).getType() != HitResult.Type.MISS;
                if (wall || !player.serverLevel().noCollision(caught, caught.getBoundingBox().move(by))) continue;
                caught.teleportTo(caught.getX() + by.x, caught.getY() + by.y, caught.getZ() + by.z);
                break;
            }
            caught.setDeltaMovement(Vec3.ZERO);
            caught.hurtMarked = true;
            caught.resetFallDistance();
        }

        /** The player is on the way (their own client carries them): the kick lands when they are there. */
        private boolean zip(ServerPlayer player, MeleeItem weapon, Use use, LivingEntity caught) {
            player.resetFallDistance();
            UncommonFx.links(player.serverLevel(), Palette.TEAL, Whips.hand(player), caught.getBoundingBox().getCenter(), 2);
            double gap = Whips.off(player, caught) - caught.getBbWidth() / 2;
            if (gap > 2.2 && use.age < ZIP_MOST + 2) return true;
            // Something was in the way.
            if (gap > 3.5) return false;
            MeleeItem.show(player, Move.LONG_THRUST, 1, Vec3.ZERO, 0);
            Kit.hurt(player, weapon, caught, KICK, 0.6, 0.2, 6);
            UncommonFx.burst(player.serverLevel(), Palette.TEAL, caught.getBoundingBox().getCenter(), 18, 1.6, 12);
            UncommonFx.ring(player.serverLevel(), Palette.TEAL, caught.position(), 1.8, 9);
            Whips.crack(player, 0.9f);
            return false;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            for (LivingEntity target : targets) {
                UncommonFx.burst(player.serverLevel(), Palette.TEAL, target.getBoundingBox().getCenter(), 5, 0.8, 8);
                if (hit.damage != LAST || !Kit.isLight(target) || !target.isAlive()) continue;
                Vec3 in = KitTargeting.away(player, target).scale(-DRAG);
                target.setDeltaMovement(in.x, DRAG_UP, in.z);
                target.hurtMarked = true;
            }
        }
    }
}
