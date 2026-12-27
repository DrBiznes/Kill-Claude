package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Hotfix and Patch (COMBAT §2.9): hold RMB for a moment, from either hand, like vanilla food. */
public final class HealItem extends DescribedItem implements ItemKind.Kinded {
    public enum Kind { HOTFIX, PATCH }

    private final Kind kind;

    public HealItem(Properties properties, Kind kind) {
        super(properties.stacksTo(ItemTuning.HEAL_STACK));
        this.kind = kind;
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CombatZones.isCombatZone(player)) return InteractionResultHolder.pass(stack);
        if (player.getHealth() >= player.getMaxHealth()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("killclaude.item.full_health"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof ServerPlayer player) || !CombatZones.isCombatZone(player)) return stack;
        switch (kind) {
            case HOTFIX -> Combat.api().heal(player, ItemTuning.HOTFIX_HEAL);
            case PATCH -> ItemServer.startPatch(player);
        }
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.4, player.getZ(), 4, 0.4, 0.3, 0.4, 0);
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, kind == Kind.HOTFIX ? 1.4f : 1.0f);
        stack.consume(1, player);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return kind == Kind.HOTFIX ? ItemTuning.HOTFIX_USE_TICKS : ItemTuning.PATCH_USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER.value();
    }
}
