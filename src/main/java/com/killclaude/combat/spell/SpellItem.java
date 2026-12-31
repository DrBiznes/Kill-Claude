package com.killclaude.combat.spell;

import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemText;
import com.killclaude.motion.Motions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.LongSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
    public enum Pose { BASIC, FINISHER, CHARGE, RELEASE, BIG, CHANNEL }

    /** Ticks a big spell's motion takes to strike, as drawn ({@code art/motion/magic_motions.py}), and as long as it is. */
    private static final int BIG_DRAWN_STRIKE = 20, BIG_DRAWN_LENGTH = 40;

    private final Spell spell;
    /** Which of the two basic moves each caster made last. */
    private final Map<ServerPlayer, Boolean> other = new WeakHashMap<>();
    /** Who is held in a motion that lasts while a button does: a charge or a channel. */
    private final Set<ServerPlayer> held = Collections.newSetFromMap(new WeakHashMap<>());
    /** Until when a big spell's motion has the body, so that a held one does not take it back. */
    private final Map<ServerPlayer, Long> busy = new WeakHashMap<>();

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
        pose(player, Pose.BASIC);
        if (spell.counts(player)) Magic.cast(player);
    }

    /**
     * Every cast passes here with what it looks like. The motions go by the style and never by the spell
     * ({@code art/motion/magic_motions.py}); the client draws your own view from the same names ({@code client/style}).
     */
    protected void pose(ServerPlayer player, Pose pose) {
        switch (pose) {
            case BASIC -> {
                boolean second = !other.getOrDefault(player, true);
                other.put(player, second);
                motion(player, second ? "basic_2" : "basic_1", 0);
            }
            case FINISHER -> motion(player, "finisher_" + move(), 0);
            case RELEASE -> motion(player, "release", 0);
            case CHARGE -> hold(player, "charge");
            case CHANNEL -> hold(player, "channel");
            case BIG -> big(player);
        }
    }

    /** Which of a style's heavy moves this spell makes ({@link StaffSpell#move}). */
    protected String move() {
        return "";
    }

    /** The motion for a big spell, sped so that it strikes when the spell goes off. */
    protected void big(ServerPlayer player) {
        int strike = spell.windUpTicks() > 0 ? spell.windUpTicks() : BIG_DRAWN_STRIKE / 2;
        int length = strike * BIG_DRAWN_LENGTH / BIG_DRAWN_STRIKE;
        String name = move().isEmpty() ? "big" : "big_" + move();
        // A wand's is short and drawn to its own measure.
        boolean drawn = spell.style().equals("wand");
        motion(player, name, drawn ? 0 : length);
        busy.put(player, player.level().getGameTime() + (drawn ? 14 : length));
    }

    /** Plays {@code magic_<style>_<pose>} for everyone who sees the caster. @param ticks its length, or 0 as drawn */
    protected final void motion(ServerPlayer player, String pose, int ticks) {
        held.remove(player);
        Motions.play(player, "magic_" + spell.style() + "_" + pose, ticks);
    }

    /** As {@link #motion}, for one that lasts until {@link #letGo}: sent once, not every tick. */
    protected final void hold(ServerPlayer player, String pose) {
        if (held.contains(player) || player.level().getGameTime() < busy.getOrDefault(player, 0L)) return;
        motion(player, pose, 0);
        held.add(player);
    }

    /** Ends a held motion, if one is on. */
    protected final void letGo(ServerPlayer player) {
        if (held.remove(player)) Motions.stop(player);
    }

    /** A motion that has the body until then: a great spell its caster keeps up. */
    protected final void busyFor(ServerPlayer player, int ticks) {
        busy.put(player, player.level().getGameTime() + ticks);
    }

    protected final boolean busy(ServerPlayer player) {
        return player.level().getGameTime() < busy.getOrDefault(player, 0L);
    }

    @Override
    public void deselected(ServerPlayer player) {
        letGo(player);
        busy.remove(player);
    }

    private void pressBig(ServerPlayer player, ItemStack stack) {
        if (spell.recharge() <= 0) return;
        if (left(stack, player.level().getGameTime()) > 0) {
            KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.4f, 1.6f);
            return;
        }
        int windUp = spell.windUpTicks();
        if (windUp <= 0) spell.big(player, stack);
        double rate = Math.max(0.1, Combat.api().stats(player).get(Stat.COOLDOWN_RATE));
        int total = Math.max(1, (int) Math.round(spell.recharge() / rate));
        stack.set(SpellModule.RECHARGE.get(), new Recharge(player.level().getGameTime() + total, total));
        if (spell.bigHolds() + windUp > 0) player.getCooldowns().addCooldown(this, spell.bigHolds() + windUp);
        pose(player, Pose.BIG);
        if (windUp <= 0) {
            Magic.cast(player);
            return;
        }
        // Committed: it goes off where the caster looks by then, unless they are gone.
        ServerLevel level = player.serverLevel();
        KitFx.sound(player, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6f, 0.8f);
        DelayedHits.later(windUp, () -> {
            if (Magic.gone(player, level)) return;
            spell.big(player, stack);
            Magic.cast(player);
        });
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
