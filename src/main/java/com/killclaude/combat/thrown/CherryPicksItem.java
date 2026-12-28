package com.killclaude.combat.thrown;

import static com.killclaude.combat.thrown.ThrownTuning.*;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.weapon.KitFx;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Cherry Picks: LMB throws one after the other, and they stay where they hit. RMB calls them all back, through whoever is in between. */
public class CherryPicksItem extends ActionItem {
    public CherryPicksItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (!ready(player)) return;
        if (secondary) call(player);
        else toss(player, stack);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (primaryTicks > 1 && secondaryTicks == 0 && ready(player)) toss(player, stack);
    }

    private void toss(ServerPlayer player, ItemStack stack) {
        List<PickShot> out = PickShot.out(player);
        if (out.size() >= PICKS) out.stream().max(Comparator.comparingInt(p -> p.tickCount)).ifPresent(PickShot::discard);
        Vec3 look = player.getLookAngle();
        ShotModule.Kind.PICK.shoot(player, stack, PICK_DAMAGE, player.getEyePosition().add(look.scale(0.4)), look);
        attackCooldown(player, PICK_COOLDOWN);
        moved(player, Move.PICK, Vec3.ZERO);
        KitFx.sound(player, SoundEvents.SNOWBALL_THROW, 0.7f, 1.5f);
    }

    private void call(ServerPlayer player) {
        List<PickShot> out = PickShot.out(player);
        if (out.isEmpty()) return;
        out.forEach(PickShot::call);
        attackCooldown(player, PICK_BACK_COOLDOWN);
        moved(player, Move.PICK_BACK, Vec3.ZERO);
        KitFx.sound(player, SoundEvents.TRIDENT_RETURN, 1, 1.5f);
    }

    /** @param push where it carries the player */
    static void moved(ServerPlayer player, Move move, Vec3 push) {
        player.swing(InteractionHand.MAIN_HAND, true);
        MeleeItem.show(player, move, 1, push, 0);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
    }
}
