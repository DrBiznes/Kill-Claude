package com.killclaude.combat.spell;

import com.killclaude.KcIds;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The three kinds of spell item (COMBAT §2.4): wands, spellbooks and scrolls. */
public final class SpellItems {
    private SpellItems() {}

    /** Every spell item has one tooltip line: {@code item.killclaude.<id>.desc}. */
    private static void desc(ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable(stack.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }

    // --- Wands ----------------------------------------------------------------------------------

    public enum Wand { SPARK, EMBER, FROST, ECHO, STATIC }

    /** Unlimited casts on a short cooldown. LMB casts; the Static Wand channels while LMB is held. */
    public static class WandItem extends ActionItem {
        private static final ResourceLocation CHANNEL_SLOW = KcIds.id("static_channel");
        private final Wand wand;

        public WandItem(Properties properties, Wand wand) {
            super(properties);
            this.wand = wand;
        }

        @Override
        public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
            if (secondary || wand == Wand.STATIC || !ready(player)) return;
            switch (wand) {
                case SPARK -> { Spells.spark(player); attackCooldown(player, SpellTuning.SPARK_COOLDOWN); }
                case EMBER -> { Spells.ember(player); attackCooldown(player, SpellTuning.EMBER_COOLDOWN); }
                case FROST -> { Spells.frost(player); attackCooldown(player, SpellTuning.FROST_COOLDOWN); }
                case ECHO -> { Spells.echo(player); attackCooldown(player, SpellTuning.ECHO_COOLDOWN); }
                default -> { return; }
            }
            player.swing(InteractionHand.MAIN_HAND, true);
            Spells.cast(player);
        }

        @Override
        public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
            if (wand == Wand.SPARK && primaryTicks > 1) {
                // The spark wand is a spell "gun": holding LMB keeps casting.
                if (ready(player)) press(player, stack, false);
                return;
            }
            if (wand != Wand.STATIC) return;
            if (primaryTicks == 0) {
                stopChannel(player);
                return;
            }
            startChannel(player);
            if ((primaryTicks - 1) % SpellTuning.STATIC_INTERVAL == 0) {
                Spells.staticArc(player);
                if (primaryTicks == 1) Spells.cast(player);
            }
        }

        @Override
        public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
            if (wand == Wand.STATIC) stopChannel(player);
        }

        @Override
        public void deselected(ServerPlayer player) {
            if (wand == Wand.STATIC) stopChannel(player);
        }

        private static void startChannel(ServerPlayer player) {
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(CHANNEL_SLOW)) {
                // Transient: never saved, so a crash can't leave a player slowed.
                speed.addTransientModifier(new AttributeModifier(CHANNEL_SLOW, SpellTuning.STATIC_MOVE - 1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }

        static void stopChannel(ServerPlayer player) {
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(CHANNEL_SLOW);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            desc(stack, lines);
        }
    }

    // --- Spellbooks -----------------------------------------------------------------------------

    public enum Book { COLD_STORAGE, FORK_BOMB, FIREWALL }

    /** 1–3 charges, shown as the item bar, refilled on room clear. Big spells for a bad room. */
    public static class SpellbookItem extends ActionItem {
        private final Book book;
        private final int maxCharges;

        public SpellbookItem(Properties properties, Book book, int maxCharges) {
            super(properties.component(SpellModule.CHARGES.get(), maxCharges));
            this.book = book;
            this.maxCharges = maxCharges;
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
            player.getCooldowns().addCooldown(this, SpellTuning.BOOK_COOLDOWN);
            player.swing(InteractionHand.MAIN_HAND, true);
            Spells.cast(player);
            switch (book) {
                case COLD_STORAGE -> Spells.coldStorage(player);
                case FORK_BOMB -> windUp(player, SpellTuning.FORK_BOMB_WINDUP, () -> Spells.forkBombLaunch(player));
                case FIREWALL -> windUp(player, SpellTuning.FIREWALL_WINDUP, () -> Spells.firewall(player));
            }
        }

        /** A short player-side telegraph before the spell goes off. */
        private static void windUp(ServerPlayer player, int ticks, Runnable then) {
            KitFx.sound(player, SoundEvents.EVOKER_PREPARE_ATTACK, 0.6f, 1.6f);
            DelayedHits.repeat(2, ticks / 2, i -> {
                if (!player.isAlive()) return false;
                KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.position().add(0, 1.2, 0), 4, 0.4, 0.02);
                if (i == ticks / 2 - 1) then.run();
                return true;
            });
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
            desc(stack, lines);
            lines.add(Component.translatable("killclaude.spell.charges", charges(stack), maxCharges).withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    // --- Scrolls --------------------------------------------------------------------------------

    public enum Scroll { INTERRUPT, PULSE, BLINK, SNAPSHOT }

    /** Single use, stacks to 16. */
    public static class ScrollItem extends ActionItem {
        private final Scroll scroll;

        public ScrollItem(Properties properties, Scroll scroll) {
            super(properties);
            this.scroll = scroll;
        }

        @Override
        public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
            if (secondary || !ready(player) || stack.isEmpty()) return;
            switch (scroll) {
                case INTERRUPT -> Spells.interrupt(player);
                case PULSE -> Spells.pulse(player);
                case BLINK -> {
                    if (!Spells.blink(player)) {
                        KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
                        return; // no room: the scroll isn't used up
                    }
                }
                case SNAPSHOT -> Spells.snapshot(player);
            }
            player.getCooldowns().addCooldown(this, SpellTuning.SCROLL_COOLDOWN);
            player.swing(InteractionHand.MAIN_HAND, true);
            KitFx.sound(player, SoundEvents.BOOK_PAGE_TURN, 1.0f, 1.2f);
            Spells.cast(player);
            consume(player, stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            desc(stack, lines);
        }
    }
}
