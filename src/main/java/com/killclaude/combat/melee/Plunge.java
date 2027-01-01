package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.RareFx;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.enemy.KcEnemy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Legacy Code: every blow opens a wound. RMB leaps ahead and the slab comes down first; it lands when you do, however deep that is, and
 * the old code under the floor breaks out in two rings of carved stone (docs/m1b/melee/rework_legacy_code.md).
 */
final class Plunge implements Special {
    /** Before this the client may not have left the floor yet. */
    private static final int LEFT_THE_FLOOR = 6;
    private static final Palette CODE = Palette.VENOM;
    private static final String KEY = "legacy_code_rise";
    private static final String[] LETTERS = {"legacy_code:brace", "legacy_code:zero", "legacy_code:one"};

    @Override
    public int recharge() {
        return PLUNGE_RECHARGE;
    }

    /** A wound for each hit. Letters come off whom it cuts; the smash raises a stone at each side of where it fell. */
    @Override
    public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
        for (LivingEntity target : targets) {
            if (target.isAlive()) Statuses.bleed(player, target, weapon.id(), WOUND, WOUND_SECONDS, 1);
            letters(level, target.position().add(0, target.getBbHeight() * 0.7, 0), 4, 0.8);
        }
        Vec3 end = Kit.ground(player, player.position().add(ahead.scale(hit.reach * 0.65)));
        if (hit.way != Hit.Way.DOWN) {
            RareFx.rubble(level, end.add(0, 0.2, 0), right.scale(hit.way == Hit.Way.FROM_RIGHT ? -1 : 1), 3.5, 100, 9, Fx.floor(level, end), 20);
            letters(level, end.add(0, 0.4, 0), 3, 1.4);
            return;
        }
        RareFx.rubble(level, end.add(0, 0.2, 0), ahead, 4.5, 360, 20, Fx.floor(level, end), 28);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = Kit.ground(player, player.position().add(ahead.scale(3.4)).add(right.scale(side * 2.1)));
            tablet(level, at, ahead.scale(-1), 2.2, side, 18);
            RareFx.crack(level, CODE, end, at, 22);
        }
        letters(level, end.add(0, 0.4, 0), 8, 2);
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        ServerLevel level = player.serverLevel();
        if (use.age == 0) {
            MeleeItem.show(player, Move.LEAP, 1, use.way.scale(LEAP_AHEAD).add(0, LEAP_UP, 0), 0);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
            KitFx.sound(player, SoundEvents.BEACON_ACTIVATE, 0.9f, 0.6f);
            RareFx.ring(level, CODE, player.position(), 2, 8);
        }
        // Letters circle low about the feet on the way, out of the eyes' way.
        if (use.age % 4 == 0) RareFx.orbit(player, CODE, LETTERS[(use.age / 4) % LETTERS.length], 1.5, 0.2, 5, 5);
        player.resetFallDistance();
        if (use.age == PLUNGE_FROM && !player.onGround()) MeleeItem.show(player, Move.PLUNGE, 1, new Vec3(0, -PLUNGE_DOWN, 0), 0);
        if (use.age < LEFT_THE_FLOOR || !player.onGround()) return use.age < PLUNGE_GIVE_UP;

        if (use.age < PLUNGE_FROM) MeleeItem.show(player, Move.PLUNGE, 1, Vec3.ZERO, 0);
        MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
        use.done = true;
        land(player, weapon, use.way);
        return false;
    }

    private static void land(ServerPlayer player, MeleeItem weapon, Vec3 way) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = Kit.ground(player, player.position());
        LooseHits.swing(player, PLUNGE_RADIUS, 180, LooseHits.PLUNGE);
        Set<LivingEntity> struck = new HashSet<>();
        for (LivingEntity target : KitTargeting.cylinder(player, PLUNGE_RADIUS, KitTuning.BLADE_REACH_DOWN, KitTuning.BLADE_REACH_UP)) {
            boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
            weapon.strike(player, target, DamageEvent.Kind.AREA, PLUNGE_DAMAGE, light ? 0.15 : 0.5, light ? PLUNGE_LAUNCH : 0.2, 7);
            if (target.isAlive()) Statuses.bleed(player, target, weapon.id(), WOUND, WOUND_SECONDS, 1);
            struck.add(target);
        }
        RareFx.ring(level, CODE, middle, PLUNGE_RADIUS, 10);
        RareFx.rubble(level, middle.add(0, 0.3, 0), way, PLUNGE_RADIUS + 1, 360, 36, Fx.floor(level, middle), 30);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            RareFx.crack(level, CODE, middle.add(out.scale(0.6)), middle.add(out.scale(CODE_REACH * (i % 2 == 0 ? 0.9 : 0.65))), 34);
        }
        KitFx.sound(level, middle, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, 0.6f);
        KitFx.sound(level, middle, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 0.6f);

        double turned = Math.atan2(way.z, way.x);
        Lingering.start(player, KEY, CODE_AT + CODE_NEXT + 1, age -> {
            if (!player.getMainHandItem().is(weapon)) return false;
            if (age == CODE_AT) rise(player, weapon, middle, turned, struck, CODE_FIRST - 1.5, 8, 2.1, CODE_FIRST);
            if (age == CODE_AT + CODE_NEXT) rise(player, weapon, middle, turned, struck, CODE_REACH - 1, 12, 3.4, CODE_REACH);
            return true;
        });
    }

    /** One ring of stones, none of them straight ahead, and a blow for whoever it reaches that nothing has yet. */
    private static void rise(ServerPlayer player, MeleeItem weapon, Vec3 middle, double turned, Set<LivingEntity> struck,
            double radius, int count, double height, double reach) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < count; i++) {
            double a = turned + (i + 0.5) * Math.PI * 2 / count;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 at = Kit.ground(player, middle.add(out.scale(radius)).add(0, 1.2, 0));
            tablet(level, at, out.scale(-1), height * (i % 2 == 0 ? 1 : 0.75), i, 22);
            RareFx.rubble(level, at.add(0, 0.2, 0), out, 1.5, 120, 3, Fx.floor(level, at), 18);
            if (i % 2 == 0) letters(level, at.add(0, height * 0.7, 0), 2, 0.6);
        }
        for (LivingEntity target : Kit.around(player, middle, reach)) {
            if (!struck.add(target)) continue;
            Kit.hurt(player, weapon, target, CODE_DAMAGE, 0.3, 0.45, 5);
            if (target.isAlive()) Statuses.bleed(player, target, weapon.id(), WOUND, WOUND_SECONDS, CODE_WOUNDS);
            RareFx.burst(level, CODE, target.getBoundingBox().getCenter(), 12, 1.4, 12);
        }
        KitFx.sound(level, middle, SoundEvents.DEEPSLATE_BRICKS_BREAK, 2, 0.5f);
        KitFx.sound(level, middle, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.9f, height > 3 ? 0.6f : 0.8f);
    }

    private static void tablet(ServerLevel level, Vec3 foot, Vec3 facing, double height, int which, int ticks) {
        RareFx.plane(level, CODE, (which & 1) == 0 ? "legacy_code:tablet_a" : "legacy_code:tablet_b", foot, facing, height, Fx.Motion.RISE, ticks);
    }

    /** Brackets and bits that drift up out of what has been broken. */
    private static void letters(ServerLevel level, Vec3 at, int count, double spread) {
        for (int i = 0; i < count; i++) {
            double a = i * 2.4 + at.x + at.z, r = spread * (0.35 + 0.65 * ((i * 7) % 5) / 4.0);
            RareFx.sprite(level, CODE, LETTERS[i % LETTERS.length], at.add(Math.cos(a) * r, (i % 3) * 0.25, Math.sin(a) * r), 0.2, 0.8 + 0.3 * (i % 3), 14 + (i % 4) * 2);
        }
    }
}
