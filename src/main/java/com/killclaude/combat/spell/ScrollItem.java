package com.killclaude.combat.spell;

import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemText;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** One spell each, used up by reading it (COMBAT §2.6). A stack is how many charges you have. */
public class ScrollItem extends ActionItem {
    public enum Scroll { INTERRUPT, UNDO, FIREWALL, METEOR_SHOWER }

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
                Scrolls.interrupt(player);
                yield true;
            }
            case UNDO -> Rewind.undo(player);
            case FIREWALL -> {
                Scrolls.firewall(player, SpellModule.SCROLL_OF_FIREWALL.getId(), SpellTuning.WALL_WIDTH, SpellTuning.WALL_TICKS, SpellTuning.WALL_DAMAGE);
                yield true;
            }
            case METEOR_SHOWER -> {
                Scrolls.meteorShower(player);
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
        Magic.cast(player);
        consume(player, stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemText.describe(stack, lines);
    }
}
