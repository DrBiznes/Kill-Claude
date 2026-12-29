package com.killclaude.combat.spell;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemText;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The three kinds of spell item (COMBAT §2.4): wands, spellbooks and scrolls. */
public final class SpellItems {
    private SpellItems() {}

    /** The client's level time, for the recharge bar; set by the client. The item bar hooks get no level. */
    public static volatile LongSupplier clientTime = () -> 0L;

    /** A wand's big spell coming back: the game time it is ready at, and how long the whole wait was. */
    public record Recharge(long readyAt, int total) {
        public static final Codec<Recharge> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("ready_at").forGetter(Recharge::readyAt), Codec.INT.fieldOf("total").forGetter(Recharge::total)).apply(i, Recharge::new));
        public static final StreamCodec<ByteBuf, Recharge> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Recharge::readyAt, ByteBufCodecs.VAR_INT, Recharge::total, Recharge::new);
    }

    /** Ticks until the wand's big spell is ready; 0 when it is. */
    public static long left(ItemStack stack, long gameTime) {
        Recharge r = stack.get(SpellModule.RECHARGE.get());
        // Never more than the whole wait, in case the clock went back (another world, an old save).
        return r == null ? 0 : Mth.clamp(r.readyAt() - gameTime, 0, r.total());
    }

    /** Takes ticks off a wand's recharge. */
    public static void speedUp(ItemStack stack, int ticks) {
        Recharge r = stack.get(SpellModule.RECHARGE.get());
        if (r != null) stack.set(SpellModule.RECHARGE.get(), new Recharge(r.readyAt() - ticks, r.total()));
    }

    private static final ResourceLocation CHANNEL_SLOW = KcIds.id("static_channel");

    /** Slows a player for as long as they hold a spell going. */
    static void slowCaster(ServerPlayer player, double speedMultiplier) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(CHANNEL_SLOW)) {
            // Transient: never saved, so a crash can't leave a player slowed.
            speed.addTransientModifier(new AttributeModifier(CHANNEL_SLOW, speedMultiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    static void freeCaster(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(CHANNEL_SLOW);
    }

    // --- Wands ----------------------------------------------------------------------------------

    public enum Wand { SPARK, EMBER, FROST, HEAVY_LOAD, DARK_MODE, ECHO, STATIC, PROMPT, STACK_OVERFLOW, FLOATING_POINT, OVERCLOCK, CUTTING_EDGE, CALLBACK, BUBBLE_SORT, EXTENDED_THINKING, SPIN_LOCK }

    /**
     * LMB is unlimited casts on a short cooldown, and holding it keeps casting. RMB is the wand's big
     * spell, which recharges by itself; the item bar fills while it does and is hidden when it is ready.
     * The Static Wand channels while LMB is held. Echo and Static have no big spell: they are out of the
     * pool (docs/MAGIC.md §2).
     */
    public static class WandItem extends ActionItem {
        private final Wand wand;

        public WandItem(Properties properties, Wand wand) {
            super(properties);
            this.wand = wand;
        }

        public Wand wand() {
            return wand;
        }

        @Override
        public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
            if (secondary) {
                pressBig(player, stack);
                return;
            }
            // Extended Thinking looses on letting go, not on the press.
            if (wand == Wand.STATIC || wand == Wand.EXTENDED_THINKING || !ready(player)) return;
            switch (wand) {
                case SPARK -> { Spells.spark(player); attackCooldown(player, SpellTuning.SPARK_COOLDOWN); }
                case EMBER -> { Spells.ember(player); attackCooldown(player, SpellTuning.EMBER_COOLDOWN); }
                case FROST -> { Spells.frost(player); attackCooldown(player, SpellTuning.FROST_COOLDOWN); }
                case HEAVY_LOAD -> { Spells.rock(player); attackCooldown(player, SpellTuning.ROCK_COOLDOWN); }
                case DARK_MODE -> { Spells.night(player); attackCooldown(player, SpellTuning.NIGHT_COOLDOWN); }
                case ECHO -> { Spells.echo(player); attackCooldown(player, SpellTuning.ECHO_COOLDOWN); }
                case PROMPT -> { Spells.prompt(player); attackCooldown(player, SpellTuning.PROMPT_COOLDOWN); }
                case STACK_OVERFLOW -> { Spells.stack(player); attackCooldown(player, SpellTuning.STACK_COOLDOWN); }
                case CALLBACK -> { Spells.disc(player); attackCooldown(player, SpellTuning.DISC_COOLDOWN); }
                case BUBBLE_SORT -> { Spells.bubble(player); attackCooldown(player, SpellTuning.BUBBLE_COOLDOWN); }
                case SPIN_LOCK -> { Spells.gust(player); attackCooldown(player, SpellTuning.GUST_COOLDOWN); }
                case FLOATING_POINT -> { Spells.weight(player); attackCooldown(player, SpellTuning.FLOAT_COOLDOWN); }
                case CUTTING_EDGE -> { Spells.crescent(player); attackCooldown(player, SpellTuning.CRESCENT_COOLDOWN); }
                case OVERCLOCK -> {
                    Spells.breath(player);
                    attackCooldown(player, SpellTuning.BREATH_COOLDOWN);
                    // A stream, not casts: the arm stays up, and it counts as a cast three times a second.
                    if (player.level().getGameTime() % 12 >= SpellTuning.BREATH_COOLDOWN) return;
                }
                default -> { return; }
            }
            player.swing(InteractionHand.MAIN_HAND, true);
            Spells.cast(player);
        }

        @Override
        public boolean hasSecondary() {
            return recharge() > 0;
        }

        private int recharge() {
            return switch (wand) {
                case SPARK -> SpellTuning.STRIKE_RECHARGE;
                case EMBER -> SpellTuning.METEOR_RECHARGE;
                case FROST -> SpellTuning.WAVE_RECHARGE;
                case HEAVY_LOAD -> SpellTuning.LOAD_RECHARGE;
                case DARK_MODE -> SpellTuning.MOON_RECHARGE;
                case PROMPT -> SpellTuning.LANCE_RECHARGE;
                case STACK_OVERFLOW -> SpellTuning.OVERFLOW_RECHARGE;
                case CALLBACK -> SpellTuning.PROMISE_RECHARGE;
                case BUBBLE_SORT -> SpellTuning.BIGO_RECHARGE;
                case EXTENDED_THINKING -> SpellTuning.CONCLUSION_RECHARGE;
                case SPIN_LOCK -> SpellTuning.CYCLONE_RECHARGE;
                case FLOATING_POINT -> SpellTuning.ROUND_RECHARGE;
                case OVERCLOCK -> SpellTuning.RUNAWAY_RECHARGE;
                case CUTTING_EDGE -> SpellTuning.SWORD_RECHARGE;
                default -> 0;
            };
        }

        private void pressBig(ServerPlayer player, ItemStack stack) {
            if (left(stack, player.level().getGameTime()) > 0) {
                KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.4f, 1.6f);
                return;
            }
            switch (wand) {
                case SPARK -> Spells.thunderstrike(player);
                case EMBER -> Spells.meteor(player);
                case FROST -> Spells.iceWave(player);
                case HEAVY_LOAD -> Spells.heavyLoad(player);
                case DARK_MODE -> Spells.moon(player);
                case PROMPT -> Spells.lance(player);
                case STACK_OVERFLOW -> Spells.overflow(player);
                case CALLBACK -> Spells.promise(player);
                case BUBBLE_SORT -> Spells.bigO(player);
                case EXTENDED_THINKING -> Spells.conclusion(player);
                case SPIN_LOCK -> Spells.cyclone(player);
                case FLOATING_POINT -> Spells.roundingError(player);
                case OVERCLOCK -> Spells.runaway(player);
                case CUTTING_EDGE -> Spells.greatsword(player);
                default -> { return; }
            }
            double rate = Math.max(0.1, Combat.api().stats(player).get(Stat.COOLDOWN_RATE));
            int total = Math.max(1, (int) Math.round(recharge() / rate));
            stack.set(SpellModule.RECHARGE.get(), new Recharge(player.level().getGameTime() + total, total));
            player.swing(InteractionHand.MAIN_HAND, true);
            Spells.cast(player);
        }

        /** Clears the finished recharge, with a chime if the wand is in hand. */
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
        public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
            if (wand == Wand.EXTENDED_THINKING) {
                if (primaryTicks > 0 && ready(player)) Spells.thinking(player, primaryTicks);
                return;
            }
            if (wand != Wand.STATIC && primaryTicks > 1) {
                // Wands are spell "guns": holding LMB keeps casting.
                if (ready(player)) press(player, stack, false);
                return;
            }
            if (wand != Wand.STATIC) return;
            if (primaryTicks == 0) {
                freeCaster(player);
                return;
            }
            slowCaster(player, SpellTuning.STATIC_MOVE);
            if ((primaryTicks - 1) % SpellTuning.STATIC_INTERVAL == 0) {
                Spells.staticArc(player);
                if (primaryTicks == 1) Spells.cast(player);
            }
        }

        @Override
        public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
            if (wand == Wand.STATIC) freeCaster(player);
            if (wand == Wand.EXTENDED_THINKING && !secondary && heldTicks > 0 && ready(player)) {
                Spells.loose(player, heldTicks);
                attackCooldown(player, SpellTuning.THINK_COOLDOWN);
                player.swing(InteractionHand.MAIN_HAND, true);
                Spells.cast(player);
            }
        }

        @Override
        public void deselected(ServerPlayer player) {
            if (wand == Wand.STATIC) freeCaster(player);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            ItemText.describe(stack, lines);
            if (hasSecondary()) ItemText.add(lines, stack.getDescriptionId() + ".big");
        }
    }

    // --- Spellbooks -----------------------------------------------------------------------------

    public enum Book { COLD_STORAGE, FORK_BOMB, FIREWALL, GARBAGE_COLLECTION, FULL_ATTENTION }

    /** 1–3 charges, shown as the item bar, refilled on room clear. Big spells for a bad room. */
    public static class SpellbookItem extends ActionItem {
        private final Book book;
        private final int maxCharges;

        public SpellbookItem(Properties properties, Book book, int maxCharges) {
            super(properties.component(SpellModule.CHARGES.get(), maxCharges));
            this.book = book;
            this.maxCharges = maxCharges;
        }

        @Override
        public ItemKind kind() {
            return ItemKind.UTILITY;
        }

        public int maxCharges() {
            return maxCharges;
        }

        public static int charges(ItemStack stack) {
            return stack.getOrDefault(SpellModule.CHARGES.get(), 0);
        }

        @Override
        public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
            if (secondary || !ready(player)) return;
            int charges = charges(stack);
            if (charges <= 0) {
                KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
                player.displayClientMessage(Component.translatable("killclaude.spell.no_charges"), true);
                return;
            }
            stack.set(SpellModule.CHARGES.get(), charges - 1);
            player.getCooldowns().addCooldown(this, book == Book.FULL_ATTENTION
                    ? SpellTuning.BEAM_WINDUP + SpellTuning.BEAM_TICKS : SpellTuning.BOOK_COOLDOWN);
            player.swing(InteractionHand.MAIN_HAND, true);
            Spells.cast(player);
            switch (book) {
                case COLD_STORAGE -> Spells.coldStorage(player);
                case FORK_BOMB -> windUp(player, SpellTuning.FORK_BOMB_WINDUP, () -> Spells.forkBombLaunch(player));
                case GARBAGE_COLLECTION -> {
                    Spells.fx(player.serverLevel(), Shape.CAST, School.VOID, player, player.position(), Vec3.ZERO, 1.3, SpellTuning.HOLE_WINDUP + 4);
                    windUp(player, SpellTuning.HOLE_WINDUP, () -> Spells.blackHole(player));
                }
                case FULL_ATTENTION -> {
                    Spells.fx(player.serverLevel(), Shape.CAST, School.LIGHT, player, player.position(), Vec3.ZERO, 1.25,
                            SpellTuning.BEAM_WINDUP + SpellTuning.BEAM_TICKS);
                    windUp(player, SpellTuning.BEAM_WINDUP, () -> Spells.beam(player));
                }
                case FIREWALL -> windUp(player, SpellTuning.FIREWALL_WINDUP, () -> Spells.firewall(player, SpellModule.BOOK_OF_FIREWALL.getId(), SpellTuning.FIREWALL_WIDTH, SpellTuning.FIREWALL_TICKS, SpellTuning.FIREWALL_DAMAGE));
            }
        }

        /** A short player-side telegraph before the spell goes off. */
        private static void windUp(ServerPlayer player, int ticks, Runnable then) {
            KitFx.sound(player, SoundEvents.EVOKER_PREPARE_ATTACK, 0.6f, 1.6f);
            DelayedHits.repeat(2, ticks / 2, i -> {
                if (!player.isAlive()) return false;
                if (i == ticks / 2 - 1) then.run();
                return true;
            });
        }

        /** Leaving the book ends the beam at once. */
        @Override
        public void deselected(ServerPlayer player) {
            freeCaster(player);
        }

        @Override
        public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
            return slotChanged || !before.is(after.getItem());
        }

        @Override
        public boolean isBarVisible(ItemStack stack) {
            return true;
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.round(13.0f * Mth.clamp(charges(stack), 0, maxCharges) / maxCharges);
        }

        @Override
        public int getBarColor(ItemStack stack) {
            return 0x1AF2D9; // player teal
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            ItemText.describe(stack, lines);
            lines.add(ItemText.line("killclaude.spell.charges", charges(stack), maxCharges).withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    // --- Scrolls --------------------------------------------------------------------------------

    public enum Scroll { INTERRUPT, UNDO, FIREWALL, METEOR_SHOWER }

    /** One spell each, used up by reading it (COMBAT §2.6). A stack is how many charges you have. */
    public static class ScrollItem extends ActionItem {
        private final Scroll scroll;

        public ScrollItem(Properties properties, Scroll scroll) {
            super(properties);
            this.scroll = scroll;
        }

        @Override
        public ItemKind kind() {
            return ItemKind.CONSUMABLE;
        }

        @Override
        public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
            if (secondary || !ready(player) || stack.isEmpty()) return;
            boolean done = switch (scroll) {
                case INTERRUPT -> {
                    Spells.interrupt(player);
                    yield true;
                }
                case UNDO -> Rewind.undo(player);
                case FIREWALL -> {
                    Spells.firewall(player, SpellModule.SCROLL_OF_FIREWALL.getId(), SpellTuning.WALL_WIDTH, SpellTuning.WALL_TICKS, SpellTuning.WALL_DAMAGE);
                    yield true;
                }
                case METEOR_SHOWER -> {
                    Spells.meteorShower(player);
                    yield true;
                }
            };
            if (!done) {
                KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
                return;
            }
            player.getCooldowns().addCooldown(this, SpellTuning.SCROLL_COOLDOWN);
            player.swing(InteractionHand.MAIN_HAND, true);
            KitFx.sound(player, SoundEvents.BOOK_PAGE_TURN, 1.0f, 1.2f);
            Spells.cast(player);
            consume(player, stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            ItemText.describe(stack, lines);
        }
    }
}
