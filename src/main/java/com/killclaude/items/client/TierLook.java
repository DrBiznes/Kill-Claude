package com.killclaude.items.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The tier of an item wherever we see it in a menu (docs/TIERS.md §2): a frame round its slot, the edge of its tooltip, and the
 * word under its name for anyone who can't tell the colours apart.
 */
public final class TierLook {
    private TierLook() {}

    public static void init(IEventBus modBus) {
        // For every item: which ones have a tier depends on the stack, and guns are all the same few items.
        modBus.addListener((RegisterItemDecorationsEvent event) -> BuiltInRegistries.ITEM.forEach(item -> event.register(item, TierLook::frame)));
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            Tier tier = ItemTiers.of(event.getItemStack());
            if (tier == null || event.getToolTip().isEmpty()) return;
            event.getToolTip().add(1, Fonts.small(tier.label()));
            int version = WeaponVersions.of(event.getItemStack());
            if (version > 1) event.getToolTip().add(2, Fonts.small(Component.translatable("killclaude.weapon.version.damage", version, Math.round((WeaponVersions.power(version) - 1) * 100)).withStyle(ChatFormatting.GRAY)));
        });
        // After the HUD's own colours for every tooltip.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (RenderTooltipEvent.Color event) -> {
            Tier tier = ItemTiers.of(event.getItemStack());
            if (tier == null) return;
            event.setBorderStart(0xFF000000 | tier.color);
            event.setBorderEnd(0xB0000000 | tier.color);
        });
    }

    /** One pixel on the edge of the slot. White is quiet, or a pack full of Commons would drown the rest. */
    private static boolean frame(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
        Tier tier = ItemTiers.of(stack);
        if (tier == null) return false;
        g.renderOutline(x - 1, y - 1, 18, 18, (tier == Tier.COMMON ? 0x60000000 : 0xFF000000) | tier.color);
        return false;
    }
}
