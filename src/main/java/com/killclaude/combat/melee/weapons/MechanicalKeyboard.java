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
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.BigFx;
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

/** Common heavy: a keyboard swung as a club. Keycaps come off it at every blow, and slammed down it loses a fanful of them. No magic. */
@KitWeapon
public final class MechanicalKeyboard extends MeleeWeapon {
    public static final double REACH = 3.3, ARC = 120, SLAP_ARC = 90;
    public static final double SWING = 30, SLAM = 48;
    public static final int SWING_TICKS = 15, SWING_LANDS = 5, SLAM_TICKS = 24, SLAM_LANDS = 3;
    public static final int KEYS = 11, FLIGHT = 9, LANDS = 5, RECHARGE = 160;
    public static final double FAN = 90, FAR = 9, KEY_DAMAGE = 48, KEY_WIDTH = 0.8;

    private static final String[] LETTERS = {"q", "esc", "w"};

    @Override
    public String id() {
        return "mechanical_keyboard";
    }

    @Override
    public Tier tier() {
        return Tier.COMMON;
    }

    @Override
    public Family family() {
        return Family.HEAVY;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 1.0,
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(SWING_LANDS).push(0.7, 0.15).hitStop(3),
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(SWING_LANDS).push(0.7, 0.15).hitStop(3),
                Hit.sweep(REACH, SLAP_ARC, SLAM, SLAM_TICKS, Move.SLAB_DOWN).way(Hit.Way.DOWN).lands(SLAM_LANDS).push(0.5, 0.4).hitStop(5));
    }

    @Override
    public Special special() {
        return new KeySmash(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a keyboard swung as a club, quicker than most heavy weapons, that can be slammed so that its keycaps fly in a wide fan nine blocks ahead";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWING, SLAM}, "more", new double[] {FAR, KEY_DAMAGE, RECHARGE / 20.0});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of(
                "q", new PixelArt(
                        ".eeeeee.",
                        "ewwwwwce",
                        "ewkkkwce",
                        "ewkwkwce",
                        "ewkkkwce",
                        "ewwwkkce",
                        "kccccccc",
                        ".kkkkkk."),
                "w", new PixelArt(
                        ".eeeeee.",
                        "ewwwwwce",
                        "ekwwwkce",
                        "ekwkwkce",
                        "ekkwkkce",
                        "ewwwwwce",
                        "kccccccc",
                        ".kkkkkk."),
                "esc", new PixelArt(
                        ".kkkkkk.",
                        "kbbbbbek",
                        "kbwwwbek",
                        "kbwbbbek",
                        "kbwwbbek",
                        "kbwwwbek",
                        "keeeeeek",
                        ".kkkkkk."));
    }

    /** A blow knocks a few keys off: straight out from where it struck, to lie where they fall. */
    private void shed(ServerPlayer player, Vec3 from, Vec3 toward, int count, String key) {
        for (int i = 0; i < count; i++) {
            double turn = (i - (count - 1) / 2.0) * 0.9 + (player.getRandom().nextDouble() - 0.5) * 0.5;
            Vec3 out = toward.yRot((float) turn).scale(1.2 + player.getRandom().nextDouble());
            Vec3 floor = Kit.ground(player, from.add(out));
            Fx.toss(player.serverLevel(), Palette.STEEL, from, floor.add(0, 0.2, 0), 0.18, 7, Fx.art(this, LETTERS[(player.tickCount + i) % LETTERS.length]));
            Lingering.start(player, key + i, 8, age -> {
                if (age == 6) Fx.floorArt(player.serverLevel(), Palette.STEEL, Fx.art(this, LETTERS[(player.tickCount + 1) % LETTERS.length]), floor, 0.2, 0, 30);
                return true;
            });
        }
    }

    private static final class KeySmash implements Special {
        private final MechanicalKeyboard me;

        KeySmash(MechanicalKeyboard me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            Vec3 ahead = KitTargeting.horizontalLook(player);
            Vec3 at = targets.isEmpty() ? player.position().add(ahead.scale(2.2)).add(0, 1, 0) : targets.getFirst().getBoundingBox().getCenter();
            me.shed(player, at, ahead, hit.way == Hit.Way.DOWN ? 4 : 2, "keys_" + hit.way + "_");
            KitFx.sound(player, SoundEvents.STONE_BUTTON_CLICK_ON, 1.2f, 1.5f);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                MeleeItem.show(player, Move.SLAB_DOWN, 1, Vec3.ZERO, 0);
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6f);
                return true;
            }
            if (use.age < LANDS) return true;
            use.done = true;
            MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
            Vec3 ahead = KitTargeting.horizontalLook(player);
            Vec3 from = player.position().add(ahead.scale(1.4)).add(0, 0.5, 0);
            Fx.burst(player.serverLevel(), Palette.STEEL, from.add(0, -0.5, 0), 8, 1.6, 8);
            Vec3 floor = player.position().add(ahead.scale(1.2));
            for (int i = -1; i <= 1; i++) Fx.crack(player.serverLevel(), Palette.STEEL, floor, floor.add(ahead.yRot(i * 0.7f).scale(2)), 18);
            BigFx.crumbs(player.serverLevel(), player.position().add(ahead.scale(1.8)), 16);
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 1, 1.1f);
            KitFx.sound(player, SoundEvents.ITEM_BREAK, 1, 1.2f);
            fly(player, weapon, from, ahead);
            return false;
        }

        /** The keys: all leave at once, and each enemy is hurt by the first that reaches it only. */
        private void fly(ServerPlayer player, MeleeItem weapon, Vec3 from, Vec3 ahead) {
            Vec3[] ways = new Vec3[KEYS];
            double[] far = new double[KEYS];
            for (int i = 0; i < KEYS; i++) {
                ways[i] = ahead.yRot((float) Math.toRadians(-FAN / 2 + FAN * i / (KEYS - 1)));
                Vec3 end = from.add(ways[i].scale(FAR - 1.4));
                var wall = player.level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                far[i] = wall.getType() == HitResult.Type.MISS ? FAR - 1.4 : Math.max(0, wall.getLocation().distanceTo(from) - 0.2);
                Vec3 lands = from.add(ways[i].scale(far[i]));
                // Only the look: each leaves from its own place along the keyboard, and the middle ones stay low, under the crosshair.
                double aside = i - (KEYS - 1) / 2.0;
                Vec3 leaves = from.add(new Vec3(-ahead.z, 0, ahead.x).scale(aside * 0.24));
                Fx.toss(player.serverLevel(), Palette.STEEL, leaves, new Vec3(lands.x, player.getY() + 0.15 + Math.abs(aside) * 0.2, lands.z), 0.2, FLIGHT, Fx.art(me, LETTERS[i % LETTERS.length]));
            }
            Set<Integer> struck = new HashSet<>();
            Lingering.start(player, "key_smash", FLIGHT + 1, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age >= FLIGHT) {
                    for (int i = 0; i < KEYS; i++) {
                        Vec3 floor = Kit.ground(player, from.add(ways[i].scale(far[i])));
                        Fx.floorArt(player.serverLevel(), Palette.STEEL, Fx.art(me, LETTERS[i % LETTERS.length]), floor, 0.28, 0, 36);
                    }
                    return false;
                }
                for (int i = 0; i < KEYS; i++) {
                    Vec3 a = from.add(ways[i].scale(far[i] * age / FLIGHT)), b = from.add(ways[i].scale(far[i] * (age + 1) / FLIGHT));
                    // The first step also reaches back to the player's feet, for whoever stands right there.
                    if (age == 0) a = a.subtract(ways[i].scale(1.4));
                    for (LivingEntity target : Kit.line(player, a, b, KEY_WIDTH)) {
                        if (!struck.add(target.getId())) continue;
                        Kit.hurt(player, weapon, target, KEY_DAMAGE, 0.5, 0.15, 3);
                        Fx.burst(player.serverLevel(), Palette.STEEL, target.getBoundingBox().getCenter(), 10, 1.0, 8);
                        KitFx.sound(player, SoundEvents.STONE_BUTTON_CLICK_OFF, 1.4f, 1.3f);
                    }
                }
                return true;
            });
        }
    }
}
