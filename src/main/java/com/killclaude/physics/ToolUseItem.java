package com.killclaude.physics;

import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.items.ItemKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Tool Use, the physics tool (COMBAT §2.7a). Hold RMB to grab the loose body you look at; LMB
 * while holding throws it at what you look at; LMB with nothing held is a short shove. All of it happens on the
 * server in {@link GrabController}; the item only maps buttons.
 */
public final class ToolUseItem extends ActionItem {
    public ToolUseItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.TOOL;
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary) {
            if (GrabController.grab(player)) {
                taken(player);
            } else {
                sound(player, SoundEvents.DISPENSER_FAIL, 0.5f, 1.4f);
            }
            return;
        }
        if (!ready(player)) return;
        if (GrabController.launch(player)) {
            rechargeCooldown(player, PhysicsTuning.LAUNCH_COOLDOWN_TICKS);
            sound(player, SoundEvents.PISTON_EXTEND, 0.8f, 1.5f);
        } else {
            GrabController.shove(player);
            ToolFx.shoved(player.serverLevel(), player.getEyePosition(), player.getLookAngle());
            rechargeCooldown(player, PhysicsTuning.SHOVE_COOLDOWN_TICKS);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 0.8f);
        }
    }

    private static void taken(ServerPlayer player) {
        sound(player, SoundEvents.BEACON_ACTIVATE, 0.5f, 1.8f);
        SableBridge.Body body = SableBridge.info(player.serverLevel(), GrabController.held(player));
        if (body != null) ToolFx.taken(player.serverLevel(), body.position());
    }

    @Override
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
        if (secondary && GrabController.release(player)) sound(player, SoundEvents.BEACON_DEACTIVATE, 0.4f, 1.8f);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (secondaryTicks > 0 && GrabController.catchNow(player)) taken(player);
        GrabController.tell(player);
    }

    @Override
    public void deselected(ServerPlayer player) {
        GrabController.putAway(player);
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent event, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }
}
