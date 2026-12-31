package com.killclaude.combat.spell;

import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemText;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A magic weapon: wand, staff or tome ({@link WandItem}, {@link StaffItem}, {@link TomeItem}). LMB is its basic attack and costs
 * nothing; holding it goes on. RMB is its big spell, which recharges by itself, also while you hold something else; the item bar
 * fills while it does and is hidden when it is ready. What it casts is its {@link Spell}.
 */
public abstract class SpellItem extends ActionItem {
    /** The client's level time, for the recharge bar; set by the client. The item bar hooks get no level. */
    public static volatile LongSupplier clientTime = () -> 0L;

    /** A big spell coming back: the game time it is ready at, and how long the whole wait was. */
    public record Recharge(long readyAt, int total) {
        public static final Codec<Recharge> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("ready_at").forGetter(Recharge::readyAt), Codec.INT.fieldOf("total").forGetter(Recharge::total)).apply(i, Recharge::new));
        public static final StreamCodec<ByteBuf, Recharge> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Recharge::readyAt, ByteBufCodecs.VAR_INT, Recharge::total, Recharge::new);
    }

    /** What the body does with a cast. */
    public enum Pose { BASIC, FINISHER, CHARGE, BIG, CHANNEL }

    private final Spell spell;

    protected SpellItem(Properties properties, Spell spell) {
        super(properties);
        this.spell = spell;
    }

    public Spell spell() {
        return spell;
    }

    /** Ticks until the big spell is ready; 0 when it is. */
    public static long left(ItemStack stack, long gameTime) {
        Recharge r = stack.get(SpellModule.RECHARGE.get());
        // Never more than the whole wait, in case the clock went back (another world, an old save).
        return r == null ? 0 : Mth.clamp(r.readyAt() - gameTime, 0, r.total());
    }

    /** Takes ticks off a recharge. */
    public static void speedUp(ItemStack stack, int ticks) {
        Recharge r = stack.get(SpellModule.RECHARGE.get());
        if (r != null) stack.set(SpellModule.RECHARGE.get(), new Recharge(r.readyAt() - ticks, r.total()));
    }

    @Override
    public boolean hasSecondary() {
        return spell.recharge() > 0;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary) pressBig(player, stack);
        else if (spell.hasAttack()) primary(player, stack);
    }

    /** LMB went down, or is held and the cooldown is over. */
    protected abstract void primary(ServerPlayer player, ItemStack stack);

    /** One basic attack, with its cooldown. */
    protected final void basic(ServerPlayer player, ItemStack stack) {
        spell.attack(player, stack);
        attackCooldown(player, spell.cooldown());
        if (!spell.counts(player)) return;
        pose(player, Pose.BASIC);
        Magic.cast(player);
    }

    /**
     * Every cast passes here with what it looks like. For now it is the arm's swing; each style overrides it, and that is where
     * the body and first-person animations go.
     */
    protected void pose(ServerPlayer player, Pose pose) {
        if (pose != Pose.CHARGE && pose != Pose.CHANNEL) player.swing(InteractionHand.MAIN_HAND, true);
    }

    private void pressBig(ServerPlayer player, ItemStack stack) {
        if (spell.recharge() <= 0) return;
        if (left(stack, player.level().getGameTime()) > 0) {
            KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.4f, 1.6f);
            return;
        }
        spell.big(player, stack);
        double rate = Math.max(0.1, Combat.api().stats(player).get(Stat.COOLDOWN_RATE));
        int total = Math.max(1, (int) Math.round(spell.recharge() / rate));
        stack.set(SpellModule.RECHARGE.get(), new Recharge(player.level().getGameTime() + total, total));
        if (spell.bigHolds() > 0) player.getCooldowns().addCooldown(this, spell.bigHolds());
        pose(player, Pose.BIG);
        Magic.cast(player);
    }

    /** Clears the finished recharge, with a chime if it is in hand. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide || !stack.has(SpellModule.RECHARGE.get()) || left(stack, level.getGameTime()) > 0) return;
        stack.remove(SpellModule.RECHARGE.get());
        if (selected && holder instanceof ServerPlayer player) {
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.5f);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return left(stack, clientTime.getAsLong()) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        Recharge r = stack.get(SpellModule.RECHARGE.get());
        return r == null ? 13 : Math.round(13f * (1 - Mth.clamp(left(stack, clientTime.getAsLong()) / (float) r.total(), 0, 1)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x1AF2D9; // player teal
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !before.is(after.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemText.describe(stack, lines);
        if (hasSecondary()) ItemText.add(lines, stack.getDescriptionId() + ".big");
    }
}
