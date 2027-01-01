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
import java.util.ArrayList;
import java.util.LinkedHashSet;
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
 * Rare spear: ice. Its long thrust chills; its skill is held and let go, and drives the spear into the floor: lines of ice break out ahead,
 * bigger the further they get, freeze what they hit and then burst.
 */
@KitWeapon
public final class AbsoluteZero extends MeleeWeapon {
    public static final double REACH = 4.3, WIDTH = 1.0, STAB = 17, DEEP = 30;
    public static final int STAB_TICKS = 7, DEEP_TICKS = 10;
    public static final double LINE = 9, LINE_HELD = 16, SPIKE = 24, SPIKE_HELD = 36, SHATTER = 30, ICE_WIDTH = 1.5, FAN = 32;
    /** Ticks of holding for all of it, and after which it goes by itself. */
    public static final int CHARGE = 20, AT_LAST = 30, BURSTS = 30, RECHARGE = 240;
    /** How far the ice gets each tick. */
    private static final double SPEED = 1.5;

    @Override
    public String id() {
        return "absolute_zero";
    }

    @Override
    public Tier tier() {
        return Tier.RARE;
    }

    @Override
    public Family family() {
        return Family.SPEARS;
    }

    @Override
    public Palette palette() {
        return Palette.FROST;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.THRUST, 1.25,
                Hit.thrust(REACH, WIDTH, STAB, STAB_TICKS, Move.THRUST).push(0.2, 0.03),
                Hit.thrust(REACH, WIDTH, STAB, STAB_TICKS, Move.THRUST).push(0.2, 0.03),
                Hit.thrust(REACH + 0.4, WIDTH + 0.3, DEEP, DEEP_TICKS, Move.LONG_THRUST).push(0.7, 0.1).step(0.2).hitStop(4));
    }

    /** A thrust also shows well beside the body, where one behind the player can see it. The usual one is drawn too. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        var level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 tip = player.position().add(ahead.scale(hit.reach)).add(0, 0.9, 0);
        for (int side : new int[] {-1, 1}) {
            // Long and wide of the body, or from behind it hides them and they are a few small pixels.
            Vec3 from = player.position().add(ahead.scale(0.3)).add(right.scale(side * 1.7)).add(0, 1.0, 0);
            RareFx.thrust(level, Palette.FROST, from, tip.add(ahead.scale(0.6)).add(right.scale(side * 1.4)), 8);
        }
        RareFx.burst(level, Palette.FROST, tip, 9, 1.1, 10);
        // Ice breaks out of the floor either side of the point: low, and clear of the way ahead.
        for (int side = -1; side <= 1; side += 2) {
            Vec3 foot = player.position().add(ahead.scale(hit.reach - 1.0)).add(right.scale(side * 1.5));
            RareFx.spikes(level, Palette.FROST, foot, foot.add(ahead.scale(1.4)), 1.15, 3, 12);
        }
        return false;
    }

    @Override
    public Special special() {
        return new Winter(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.EFFECT, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "an ice spear whose long thrust chills, and which can be driven into the floor to send lines of ice spikes ahead that chill, freeze and then shatter";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, STAB, DEEP}, "more", new double[] {3, LINE_HELD, SPIKE_HELD, SHATTER, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.FROST, 4f, Motes.GATHER, 12, new float[] {8, 15, 8}, new float[] {8, 24, 8}, new float[] {8, 32, 8});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("crystal", CRYSTAL, "flake", FLAKE);
    }

    /** Ice grown out of the floor: three blades of it, rimmed dark so that it shows against anything. */
    private static final PixelArt CRYSTAL = new PixelArt(
            "......k......",
            ".....kwk.....",
            ".....kwek....",
            "....kcwbk....",
            "....kcwbek...",
            "....kcwbek...",
            ".k..kcwbek...",
            "kwk.kcwbek...",
            "kcek.kcwbek.k",
            "kcbekkcwbekkw",
            "kcbekkcwbekcb",
            ".kcbekcwbecbe",
            ".kcbekcwbecbk",
            "..kcbecwbcbek",
            "..kcbecwbcbek",
            "...kcecwbbek.",
            "..kbbeeeebbek",
            ".keeeeeeeeeek");

    /** A six armed snow crystal, open, so that it is nothing like a warning on the floor. */
    private static final PixelArt FLAKE = new PixelArt(
            "......bwb......",
            "..b...ewe...b..",
            "...b..bwb..b...",
            ".e..b..w..b..e.",
            "..e..b.w.b..e..",
            "...e..bwb..e...",
            "bebbbb.w.bbbbeb",
            "wwwwwwwcwwwwwww",
            "bebbbb.w.bbbbeb",
            "...e..bwb..e...",
            "..e..b.w.b..e..",
            ".e..b..w..b..e.",
            "...b..bwb..b...",
            "..b...ewe...b..",
            "......bwb......");

    private static final class Winter implements Special {
        private final MeleeWeapon me;

        Winter(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The long thrust leaves ice on whoever it goes into. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            Vec3 ahead = KitTargeting.horizontalLook(player);
            if (hit.move != Move.LONG_THRUST) {
                if (!targets.isEmpty()) RareFx.burst(player.serverLevel(), me.palette(), targets.getFirst().getBoundingBox().getCenter(), 6, 0.8, 8);
                return;
            }
            Vec3 foot = player.position();
            RareFx.spikes(player.serverLevel(), me.palette(), foot.add(ahead.scale(2.2)), foot.add(ahead.scale(hit.reach + 0.4)), 0.8, 5, 14);
            for (LivingEntity target : targets) {
                if (!target.isAlive()) continue;
                Statuses.chill(player, target, 1);
                RareFx.burst(player.serverLevel(), me.palette(), target.getBoundingBox().getCenter(), 14, 1.4, 12);
                crystals(player, target, 1.1, 14);
            }
        }

        /** A clump at each side of somebody, never between them and the eye. */
        private void crystals(ServerPlayer player, LivingEntity target, double height, int ticks) {
            Vec3 to = target.position().subtract(player.position());
            Vec3 look = to.horizontalDistanceSqr() < 1e-4 ? KitTargeting.horizontalLook(player) : new Vec3(to.x, 0, to.z).normalize();
            Vec3 side = new Vec3(-look.z, 0, look.x);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 foot = target.position().add(side.scale(s * (target.getBbWidth() / 2 + 0.35))).add(look.scale(0.25));
                RareFx.plane(player.serverLevel(), me.palette(), Fx.art(me, "crystal"), foot, look, height * (s < 0 ? 1 : 0.8), Fx.Motion.RISE, ticks);
            }
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (held && use.age < AT_LAST) {
                if (use.age == 0) {
                    Kit.walk(player, -0.35);
                    KitFx.sound(player, SoundEvents.POWDER_SNOW_PLACE, 1.2f, 0.6f);
                }
                if (use.age % 3 == 0) RareFx.orbit(player, me.palette(), 1.3 - 0.4 * Math.min(1, use.age / (double) CHARGE), 0.15 + 0.04 * use.age, 4 + use.age / 4, 4);
                if (use.age == CHARGE) {
                    RareFx.ring(player.serverLevel(), me.palette(), player.position(), 2.5, 8);
                    KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.6f);
                }
                return true;
            }
            use.done = true;
            release(player, weapon, Math.min(1, use.age / (double) CHARGE));
            return false;
        }

        @Override
        public void end(ServerPlayer player) {
            Kit.walkAsUsual(player);
        }

        private void release(ServerPlayer player, MeleeItem weapon, double charge) {
            boolean full = charge >= 1;
            double length = LINE + (LINE_HELD - LINE) * charge, damage = SPIKE + (SPIKE_HELD - SPIKE) * charge;
            Vec3 from = player.position(), ahead = KitTargeting.horizontalLook(player);
            MeleeItem.show(player, Move.LONG_THRUST, 0.7, Vec3.ZERO, 0);
            // Three lines when it was held: one where one looks and one to each side.
            List<Vec3> ways = new ArrayList<>(List.of(ahead));
            if (full) {
                ways.add(ahead.yRot((float) Math.toRadians(FAN)));
                ways.add(ahead.yRot((float) Math.toRadians(-FAN)));
                RareFx.storm(player.serverLevel(), me.palette(), from.add(ahead.scale(length * 0.55)), length * 0.6, 40);
                RareFx.gloom(player.serverLevel(), me.palette(), from, 8, 20);
            }
            double[] ends = new double[ways.size()];
            for (int i = 0; i < ends.length; i++) ends[i] = open(player, from, ways.get(i), length);
            RareFx.floorArt(player.serverLevel(), me.palette(), Fx.art(me, "flake"), from, full ? 3.2 : 2, 0, 26);
            RareFx.burst(player.serverLevel(), me.palette(), from.add(ahead.scale(1.8)).add(0, 0.2, 0), 14, 1.6, 14);
            KitFx.sound(player, SoundEvents.PLAYER_HURT_FREEZE, 1.2f, 0.6f);
            KitFx.sound(player, SoundEvents.GLASS_BREAK, 1.2f, 0.6f);
            Set<LivingEntity> struck = new LinkedHashSet<>();
            double[] reached = {2.0};
            int steps = (int) Math.ceil(length / SPEED);
            Lingering.start(player, "absolute_zero", steps + BURSTS + 4, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (reached[0] < length) {
                    double a = reached[0], b = Math.min(length, a + SPEED);
                    reached[0] = b;
                    for (int i = 0; i < ways.size(); i++) {
                        if (a >= ends[i]) continue;
                        double to = Math.min(b, ends[i]);
                        Vec3 way = ways.get(i), near = from.add(way.scale(a)), far = from.add(way.scale(to));
                        erupt(player, way, near, far, a, i == 0, full);
                        for (LivingEntity target : Kit.line(player, near.add(0, 1, 0), far.add(0, 1, 0), ICE_WIDTH)) {
                            if (!struck.add(target)) continue;
                            Kit.hurt(player, weapon, target, damage, 0.15, 0.3, 4);
                            Statuses.chill(player, target, full ? Statuses.CHILLS_TO_FREEZE : 3);
                            RareFx.burst(player.serverLevel(), me.palette(), target.getBoundingBox().getCenter(), 16, 1.5, 12);
                            crystals(player, target, 1.2, BURSTS);
                        }
                        // The last and greatest of it, far off and to the sides: as tall as it is far, and none where one looks.
                        boolean aside = !full || i > 0;
                        if (aside && to >= ends[i] - 0.01 && ends[i] > 6) RareFx.plane(player.serverLevel(), me.palette(), Fx.art(me, "crystal"), Kit.ground(player, far), way,
                                Math.min(3.8, ends[i] * 0.24), Fx.Motion.RISE, BURSTS + 6);
                    }
                }
                if (full && age == steps + BURSTS - 4) shatter(player, weapon, struck, from, ways, ends);
                return true;
            });
        }

        /** How far the floor goes that way before a wall. */
        private double open(ServerPlayer player, Vec3 from, Vec3 way, double length) {
            Vec3 start = from.add(0, 0.8, 0);
            var hit = player.level().clip(new ClipContext(start, start.add(way.scale(length)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return hit.getType() == HitResult.Type.MISS ? length : Math.max(0, start.distanceTo(hit.getLocation()) - 0.4);
        }

        /** Small at one's feet and great far off, so that the way ahead stays to be seen. */
        private void erupt(ServerPlayer player, Vec3 way, Vec3 near, Vec3 far, double at, boolean middle, boolean full) {
            Vec3 side = new Vec3(-way.z, 0, way.x);
            double grow = Math.min(1, at / 12.0);
            double height = middle ? 0.6 + grow * 0.7 : 0.8 + grow * (full ? 1.8 : 1.0);
            // One great tooth a stretch, a smaller one beside it, left and right in turn. In the lines to the side every other
            // one is a clump of crystal.
            boolean crystal = !middle && (int) (at / SPEED) % 2 == 1;
            if (crystal) RareFx.plane(player.serverLevel(), me.palette(), Fx.art(me, "crystal"), Kit.ground(player, far), way, height * 1.3, Fx.Motion.RISE, BURSTS);
            else RareFx.spikes(player.serverLevel(), me.palette(), far, far, height, 1, BURSTS);
            double out = (int) (at / SPEED) % 2 == 0 ? 0.55 : -0.55;
            Vec3 half = near.add(far).scale(0.5).add(side.scale(out));
            RareFx.spikes(player.serverLevel(), me.palette(), half, half, height * 0.5, 1, BURSTS - 4);
            RareFx.crack(player.serverLevel(), me.palette(), near, far, BURSTS + 8);
        }

        /** All that ice bursts at once, and whatever is frozen in it breaks out hurt. */
        private void shatter(ServerPlayer player, MeleeItem weapon, Set<LivingEntity> struck, Vec3 from, List<Vec3> ways, double[] ends) {
            for (LivingEntity target : struck) {
                if (!KitTargeting.isValidTarget(player, target)) continue;
                Statuses.shatter(target);
                Kit.hurt(player, weapon, target, SHATTER, 0.4, 0.2, 5);
                Vec3 at = target.getBoundingBox().getCenter();
                RareFx.burst(player.serverLevel(), me.palette(), at, 22, 1.7, 16);
                RareFx.ring(player.serverLevel(), me.palette(), target.position(), 2.2, 9);
            }
            for (int i = 0; i < ways.size(); i++) {
                for (double d = 7; d <= ends[i]; d += 4) RareFx.burst(player.serverLevel(), me.palette(), from.add(ways.get(i).scale(d)).add(0, 0.8, 0), 9, 1.3, 14);
            }
            KitFx.sound(player, SoundEvents.GLASS_BREAK, 1.6f, 0.5f);
            KitFx.sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 0.5f);
        }
    }
}
