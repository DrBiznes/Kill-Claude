package com.killclaude.combat.thrown;

import static com.killclaude.combat.thrown.ThrownTuning.*;

import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.motion.Motions;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Throw Exception: hold LMB to aim a javelin and let go. RMB leaps up and back, and three of them fly out from up there. */
public class ThrowExceptionItem extends ActionItem {
    /** A press this long before it is ready still counts. */
    private static final int EARLY = 8;

    private static final class Aim {
        /** Ticks since the arm went up, or -1. */
        int age = -1;
        int wanted;
    }

    private static final Map<UUID, Aim> AIMS = new HashMap<>();

    public ThrowExceptionItem(Properties properties) {
        super(properties);
    }

    static void forget(UUID player) {
        AIMS.remove(player);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary) vault(player, stack);
        else AIMS.computeIfAbsent(player.getUUID(), id -> new Aim()).wanted = EARLY;
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        Aim aim = AIMS.get(player.getUUID());
        if (aim == null) return;
        if (aim.age < 0) {
            if (primaryTicks == 0 && aim.wanted-- <= 0 || !ready(player)) return;
            aim.age = aim.wanted = 0;
            if (primaryTicks > 0) MeleeItem.show(player, Move.AIM, 1, Vec3.ZERO, 0);
        }
        if (primaryTicks > 0) {
            if (++aim.age == JAVELIN_AIM) {
                KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.6f);
                KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.getEyePosition().add(player.getLookAngle().scale(2.2)), 6, 0.12, 0);
            }
            return;
        }
        double part = Math.min(1, aim.age / (double) JAVELIN_AIM);
        aim.age = -1;
        toss(player, stack, player.getLookAngle(), JAVELIN_DAMAGE + (JAVELIN_FULL_DAMAGE - JAVELIN_DAMAGE) * part, 1 + (JAVELIN_FULL_FASTER - 1) * part);
        attackCooldown(player, JAVELIN_COOLDOWN);
        CherryPicksItem.moved(player, Move.JAVELIN, Vec3.ZERO);
        KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 0.9f, 1.3f - 0.35f * (float) part);
    }

    private static void toss(ServerPlayer player, ItemStack stack, Vec3 way, double damage, double faster) {
        ShotModule.Kind.JAVELIN.shoot(player, stack, damage, player.getEyePosition().add(way.scale(0.5)), way, faster);
    }

    private void vault(ServerPlayer player, ItemStack stack) {
        if (!ready(player)) return;
        Aim aim = AIMS.get(player.getUUID());
        if (aim != null) aim.age = -1;
        rechargeCooldown(player, VAULT_RECHARGE);
        Vec3 back = KitTargeting.horizontalLook(player).scale(-VAULT_BACK).add(0, VAULT_UP - Math.min(0, player.getDeltaMovement().y), 0);
        CherryPicksItem.moved(player, Move.VAULT, back);
        player.resetFallDistance();
        KitFx.sound(player, SoundEvents.BREEZE_JUMP, 0.9f, 1.2f);
        ItemStack thrown = stack.copy();
        DelayedHits.later(VAULT_THROWS, () -> {
            if (!player.isAlive()) return;
            player.resetFallDistance();
            Vec3 look = player.getLookAngle();
            for (int i = -1; i <= 1; i++) toss(player, thrown, look.yRot((float) Math.toRadians(i * VAULT_FAN)), JAVELIN_DAMAGE, 1.3);
            KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 1, 1);
        });
    }

    @Override
    public void deselected(ServerPlayer player) {
        Aim aim = AIMS.remove(player.getUUID());
        if (aim != null && aim.age >= 0) Motions.stop(player);
    }
}
