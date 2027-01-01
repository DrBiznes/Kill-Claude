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
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.BigFx;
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

/** Uncommon heavy: a maul with a big red button. The overhead blow clicks it, and driven into the floor it stops everything close. */
@KitWeapon
public final class KillSwitch extends MeleeWeapon {
    public static final double REACH = 3.5, ARC = 120, DOWN_ARC = 80;
    public static final double SWING = 39, DOWN = 60;
    public static final int SWING_TICKS = 17, SWING_LANDS = 6, DOWN_TICKS = 26, DOWN_LANDS = 8;
    public static final double CLICK_RADIUS = 2.2, PRESS_RADIUS = 4.5, PRESS_DAMAGE = 50;
    public static final int CLICK_STUN = 10, PRESS_STUN = 30, PRESS_LANDS = 5, RECHARGE = 180;

    @Override
    public String id() {
        return "kill_switch";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.HEAVY;
    }

    @Override
    public Palette palette() {
        return Palette.BLOOD;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 0.7,
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(SWING_LANDS).push(0.9, 0.2).hitStop(4),
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(SWING_LANDS).push(0.9, 0.2).hitStop(4),
                Hit.sweep(REACH, DOWN_ARC, DOWN, DOWN_TICKS, Move.SLAB_DOWN).way(Hit.Way.DOWN).lands(DOWN_LANDS).push(0.4, 0.3).hitStop(6));
    }

    @Override
    public Special special() {
        return new Stop(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a maul with a red stop button: its overhead blow holds enemies near the impact still, and driven into the floor it stops all within reach";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWING, DOWN, CLICK_STUN / 20.0}, "more",
                new double[] {PRESS_DAMAGE, PRESS_RADIUS, PRESS_STUN / 20.0, RECHARGE / 20.0});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of(
                // Off: the sign on every power button.
                "off", new PixelArt(
                        ".....kwwk.....",
                        "..kk.kwwk.kk..",
                        ".kwwkkwwkkwwk.",
                        "kwwk.kwwk.kwwk",
                        "kwk..kwwk..kwk",
                        "kwk..kwwk..kwk",
                        "kwk...kk...kwk",
                        "kwwk......kwwk",
                        ".kwwkk..kkwwk.",
                        "..kwwwwwwwwk..",
                        "...kkwwwwkk...",
                        ".....kkkk....."));
    }

    private void stop(ServerPlayer player, LivingEntity target, int ticks) {
        Kit.stun(player, target, ticks);
        UncommonFx.sprite(player.serverLevel(), Palette.BLOOD, Fx.art(this, "off"), target.position().add(0, target.getBbHeight() + 0.5, 0), 0.26, 0.1, ticks + 4);
    }

    private static final class Stop implements Special {
        private final KillSwitch me;

        Stop(KillSwitch me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The overhead blow presses the button by itself, a little. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (hit.way != Hit.Way.DOWN) return;
            Vec3 at = Kit.ground(player, player.position().add(KitTargeting.horizontalLook(player).scale(2.2)));
            UncommonFx.burst(player.serverLevel(), Palette.BLOOD, at.add(0, 0.5, 0), 14, 1.6, 9);
            UncommonFx.ring(player.serverLevel(), Palette.BLOOD, at, CLICK_RADIUS, 8);
            KitFx.sound(player, SoundEvents.STONE_BUTTON_CLICK_ON, 1.6f, 0.6f);
            for (LivingEntity target : Kit.around(player, at, CLICK_RADIUS)) me.stop(player, target, CLICK_STUN);
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                MeleeItem.show(player, Move.PLANT, 1, Vec3.ZERO, 0);
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
                return true;
            }
            if (use.age < PRESS_LANDS) return true;
            use.done = true;
            MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
            Vec3 ahead = KitTargeting.horizontalLook(player);
            Vec3 at = Kit.ground(player, player.position().add(ahead.scale(1.6)));
            UncommonFx.ring(player.serverLevel(), Palette.BLOOD, player.position(), PRESS_RADIUS, 11);
            UncommonFx.ring(player.serverLevel(), Palette.BLOOD, player.position(), PRESS_RADIUS * 0.6, 7);
            UncommonFx.burst(player.serverLevel(), Palette.BLOOD, at.add(0, 0.5, 0), 26, 3, 14);
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8 + 0.4;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                UncommonFx.crack(player.serverLevel(), Palette.BLOOD, at, player.position().add(out.scale(PRESS_RADIUS * 0.7)), 26);
                UncommonFx.spikes(player.serverLevel(), Palette.BLOOD, player.position().add(out.scale(2.2)), player.position().add(out.scale(PRESS_RADIUS)), 0.55, 3, 20);
            }
            BigFx.crumbs(player.serverLevel(), at, 24);
            LooseHits.swing(player, PRESS_RADIUS, 180, LooseHits.PLUNGE);
            for (LivingEntity target : Kit.around(player, player.position(), PRESS_RADIUS)) {
                Kit.hurt(player, weapon, target, PRESS_DAMAGE, 0.1, 0, 5);
                if (target.isAlive()) me.stop(player, target, PRESS_STUN);
            }
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.9f);
            KitFx.sound(player, SoundEvents.BEACON_DEACTIVATE, 1.4f, 0.8f);
            return false;
        }
    }
}
