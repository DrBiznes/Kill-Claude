package com.killclaude.rooms.content.frontier;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Pea Shooter, Few-Shot's tool (README §5a): a .22 gallery rifle. One shot at a time, exactly where you aim, no spread and
 * no drop. Six in it, then 0.8 s to load. It hurts nobody and rings tin. Lent at the counter and handed back at the door.
 *
 * <p>Its own small item for now, so that a score never hangs on another weapon's numbers. The bar on it is what is loaded.
 */
public class PeaShooterItem extends Item implements com.killclaude.items.ItemKind.Kinded {
    /** A tool: It fights nothing. */
    @Override
    public com.killclaude.items.ItemKind kind() {
        return com.killclaude.items.ItemKind.TOOL;
    }

    public static final int LOADS = 6, RELOAD_TICKS = 16, BETWEEN_TICKS = 4;
    public static final double RANGE = 64;

    public PeaShooterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer shooter) {
            if (!FewShot.mayFire(shooter)) return InteractionResultHolder.fail(stack);
            Vec3 from = shooter.getEyePosition(), way = shooter.getLookAngle();
            Vec3 hit = FewShot.shot(server, shooter, from, way);
            Vec3 end = hit != null ? hit : from.add(way.scale(40));
            // A thin line of dust, so that a miss shows where it went.
            for (double d = 2; d < from.distanceTo(end); d += 1.5) server.sendParticles(ParticleTypes.CRIT, from.x + way.x * d, from.y + way.y * d, from.z + way.z * d, 1, 0, 0, 0, 0);
            server.playSound(null, shooter.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.9f, 1.9f);
            int fired = stack.getDamageValue() + 1;
            if (fired >= LOADS) {
                stack.setDamageValue(0);
                player.getCooldowns().addCooldown(this, RELOAD_TICKS);
                server.playSound(null, shooter.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.8f, 1.5f);
            } else {
                stack.setDamageValue(fired);
                player.getCooldowns().addCooldown(this, BETWEEN_TICKS);
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Never a different stack for one shot more or less: the hand must not bob. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || !from.is(to.getItem());
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }
}
