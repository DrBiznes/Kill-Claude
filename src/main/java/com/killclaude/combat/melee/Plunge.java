package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.enemy.KcEnemy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Legacy Code: a leap ahead, and the slab comes down first. It lands when you do, however deep that is. */
final class Plunge implements Special {
    /** Before this the client may not have left the floor yet. */
    private static final int LEFT_THE_FLOOR = 6;

    @Override
    public int recharge() {
        return PLUNGE_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.LEAP, 1, use.way.scale(LEAP_AHEAD).add(0, LEAP_UP, 0), 0);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
        }
        player.resetFallDistance();
        if (use.age == PLUNGE_FROM && !player.onGround()) MeleeItem.show(player, Move.PLUNGE, 1, new Vec3(0, -PLUNGE_DOWN, 0), 0);
        if (use.age < LEFT_THE_FLOOR || !player.onGround()) return use.age < PLUNGE_GIVE_UP;

        if (use.age < PLUNGE_FROM) MeleeItem.show(player, Move.PLUNGE, 1, Vec3.ZERO, 0);
        MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
        MeleeFx.broken(player, PLUNGE_RADIUS);
        LooseHits.swing(player, PLUNGE_RADIUS, 180, LooseHits.PLUNGE);
        for (LivingEntity target : KitTargeting.cylinder(player, PLUNGE_RADIUS, KitTuning.BLADE_REACH_DOWN, KitTuning.BLADE_REACH_UP)) {
            boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
            weapon.strike(player, target, DamageEvent.Kind.AREA, PLUNGE_DAMAGE, light ? 0.15 : 0.5, light ? PLUNGE_LAUNCH : 0.2, 5);
        }
        return false;
    }
}
