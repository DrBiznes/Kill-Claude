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
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Common heavy: a rubber stamp as big as a sledgehammer. Two swings and a stamp, and a jump that stamps a whole patch of floor. */
@KitWeapon
public final class Lgtm extends MeleeWeapon {
    public static final double REACH = 3.5, ARC = 130, STAMP_REACH = 3.6, STAMP_ARC = 80;
    public static final double SWING = 34, STAMP = 52;
    public static final int SWING_TICKS = 17, SWING_LANDS = 6, STAMP_TICKS = 26, STAMP_LANDS = 5;
    public static final double JUMP_DAMAGE = 70, JUMP_AHEAD = 1.8, JUMP_RADIUS = 3;
    public static final int PIN = 16, RECHARGE = 160, LIFT_OFF = 0, COME_DOWN = 6, CAN_LAND = 9, GIVE_UP = 30;

    @Override
    public String id() {
        return "lgtm";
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
        return Chain.of(LooseHits.HAMMER, 0.7,
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(SWING_LANDS).push(0.9, 0.2).hitStop(4),
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(SWING_LANDS).push(0.9, 0.2).hitStop(4),
                Hit.sweep(STAMP_REACH, STAMP_ARC, STAMP, STAMP_TICKS, Move.PLANT).way(Hit.Way.DOWN).lands(STAMP_LANDS).push(0.3, 0.05).hitStop(6));
    }

    @Override
    public Special special() {
        return new Approve(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a huge rubber stamp: heavy swings, and a jump that stamps a patch of floor, hurting and pinning everyone under it for a moment";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWING, STAMP}, "more", new double[] {JUMP_DAMAGE, JUMP_RADIUS, PIN / 20.0, RECHARGE / 20.0});
    }

    /** The third hit leaves its print on the floor instead of a crescent. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        if (hit.move != Move.PLANT) return false;
        Vec3 ahead = KitTargeting.horizontalLook(player);
        Vec3 at = player.position().add(ahead.scale(2.4));
        Fx.slash(player, Palette.STEEL, STAMP_REACH, 0, Fx.Way.DOWN, true);
        print(player, at, 1.25, 34);
        Fx.burst(player.serverLevel(), Palette.STEEL, at.add(0, 0.3, 0), 12, 1.4, 10);
        BigFx.crumbs(player.serverLevel(), at, 14);
        KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 0.9f, 0.9f);
        KitFx.sound(player, SoundEvents.WOOD_PLACE, 1.4f, 0.5f);
        return true;
    }

    /** The mark, its letters upright for whoever stamped it. */
    private void print(ServerPlayer player, Vec3 at, double half, int ticks) {
        Vec3 ahead = KitTargeting.horizontalLook(player);
        int way = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-ahead.x, ahead.z)) / 90.0), 4);
        Fx.floorArt(player.serverLevel(), Palette.VENOM, Fx.art(this, "stamp" + way), at, half, 0, ticks);
    }

    /** L G T M as an approval stamp leaves it, in green ink: corner marks only, never a closed box, which would read as a warning. */
    private static final String[] MARK = {
            "eeee.............eeee",
            "e...................e",
            "..e....eee.eee.e...e.",
            "..e...e.....e..ee.ee.",
            "..e...e.ee..e..e.e.e.",
            "..e...e..e..e..e...e.",
            "..eee..eee..e..e...e.",
            "e...................e",
            "eeee.............eeee"};

    @Override
    public Map<String, PixelArt> art() {
        Map<String, PixelArt> out = new HashMap<>();
        // By the way one looks: south, west, north, east. A drawing on the floor lies with its rows towards +z.
        String[] turned = MARK;
        for (int way : new int[] {2, 3, 0, 1}) {
            out.put("stamp" + way, new PixelArt(turned));
            turned = turn(turned);
        }
        out.put("words", new PixelArt(
                "kkk....kkkkk.kkkkkkk.kkkkkkk",
                "kbk....kbbbk.kbbbbbk.kbbbbbk",
                "kbk....kbkkk.kkkbkkk.kbkbkbk",
                "kbk....kbk.....kbk...kbkbkbk",
                "kbk....kbkkkk..kbk...kbk.kbk",
                "kbk....kbkbbk..kbk...kbk.kbk",
                "kbk....kbkkbk..kbk...kbk.kbk",
                "kbkkkk.kbkkbk..kbk...kbk.kbk",
                "kbbbbk.kbbbbk..kbk...kbk.kbk",
                "kkkkkk.kkkkkk..kkk...kkk.kkk"));
        out.put("tick", new PixelArt(
                ".......ee",
                "......eee",
                ".....eee.",
                "ee..eee..",
                "eeeeee...",
                ".eeee....",
                "..ee....."));
        return out;
    }

    /** A quarter turn clockwise. */
    private static String[] turn(String[] rows) {
        int high = rows.length, wide = rows[0].length();
        String[] out = new String[wide];
        for (int y = 0; y < wide; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < high; x++) row.append(rows[high - 1 - x].charAt(y));
            out[y] = row.toString();
        }
        return out;
    }

    /** Up, and down with the whole weight. */
    private static final class Approve implements Special {
        private final Lgtm me;

        Approve(Lgtm me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            player.resetFallDistance();
            if (use.age == LIFT_OFF) {
                player.setDeltaMovement(use.way.x * 0.42, 0.55, use.way.z * 0.42);
                player.hurtMarked = true;
                Fx.ring(player.serverLevel(), Palette.STEEL, player.position(), 1.6, 8);
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
                return true;
            }
            if (use.age == COME_DOWN) {
                player.setDeltaMovement(player.getDeltaMovement().x * 0.5, -0.9, player.getDeltaMovement().z * 0.5);
                player.hurtMarked = true;
                MeleeItem.show(player, Move.PLANT, 1, Vec3.ZERO, 0);
            }
            if (use.age < CAN_LAND || !player.onGround() && use.age < GIVE_UP) return true;

            MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
            Vec3 at = Kit.ground(player, player.position().add(KitTargeting.horizontalLook(player).scale(JUMP_AHEAD)));
            me.print(player, at, JUMP_RADIUS, 46);
            // And the words over it, small and high, so that they can be read from anywhere without standing in the way.
            Fx.sprite(player.serverLevel(), Palette.VENOM, Fx.art(me, "words"), at.add(0, 3.1, 0), 1.1, 0.4, 20);
            Fx.ring(player.serverLevel(), Palette.STEEL, at, JUMP_RADIUS + 0.4, 9);
            Fx.burst(player.serverLevel(), Palette.STEEL, at.add(0, 0.4, 0), 26, 2.6, 14);
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 4 + i * Math.PI / 2;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Fx.crack(player.serverLevel(), Palette.STEEL, at.add(out.scale(1.8)), at.add(out.scale(JUMP_RADIUS + 1)), 26);
            }
            BigFx.crumbs(player.serverLevel(), at, 30);
            LooseHits.swing(player, JUMP_RADIUS, 180, LooseHits.PLUNGE);
            for (LivingEntity target : Kit.around(player, at, JUMP_RADIUS)) {
                use.done = true;
                Kit.hurt(player, weapon, target, JUMP_DAMAGE, 0.1, 0, 6);
                if (!target.isAlive()) continue;
                Kit.stun(player, target, PIN);
                Fx.sprite(player.serverLevel(), Palette.VENOM, Fx.art(me, "tick"), target.position().add(0, target.getBbHeight() + 0.45, 0), 0.22, 0.25, 22);
            }
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.1f, 0.8f);
            KitFx.sound(player, SoundEvents.WOOD_PLACE, 1.6f, 0.5f);
            return false;
        }
    }
}
