package com.killclaude.combat.thrown;

import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** A stack of grenades: LMB throws, RMB lobs a short arc. One is used per throw (arsenal §4). */
public class GrenadeItem extends ActionItem {
    public GrenadeItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (!ready(player) || stack.isEmpty()) return;
        GrenadeEntity g = new GrenadeEntity(player.level(), player, this);
        double speed = secondary ? ThrownTuning.GRENADE_LOB_SPEED : ThrownTuning.GRENADE_THROW_SPEED;
        // A lob aims a little higher so it arcs over cover.
        float pitch = secondary ? player.getXRot() - 15f : player.getXRot();
        g.shootFromRotation(player, pitch, player.getYRot(), 0f, (float) speed, 0.5f);
        player.level().addFreshEntity(g);
        player.swing(InteractionHand.MAIN_HAND, true);
        KitFx.sound(player, SoundEvents.SNOWBALL_THROW, 0.8f, 0.7f);
        player.getCooldowns().addCooldown(this, ThrownTuning.GRENADE_COOLDOWN);
        consume(player, stack);
    }
}
