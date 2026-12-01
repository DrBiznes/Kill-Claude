package com.killclaude.combat.gun.client;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunLock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client side of the gun integration: tooltip lines. Iron's Arms draws ammo HUD and crosshair. */
public final class GunClient {
    private GunClient() {}

    private static final String SLOTS_LINE_KEY = "irons_artifice.tooltip.modifier_count";

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GunClient::onTooltip);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        if (GunKit.isStarter(stack)) {
            // Right under the name, so it reads before Iron's Arms' stat block.
            lines.add(Math.min(1, lines.size()),
                    Component.translatable("item.killclaude.starter_gun").withStyle(ChatFormatting.DARK_AQUA));
        }
        // Locked guns: "N Modifier Slots (Open: [G])" becomes "Built in:" above the baked modifier list.
        if (event.getEntity() != null && GunKit.isGun(stack) && GunLock.isLocked(event.getEntity(), stack)) {
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).getContents() instanceof TranslatableContents t && SLOTS_LINE_KEY.equals(t.getKey())) {
                    lines.set(i, Component.translatable("killclaude.gun.built_in").withStyle(ChatFormatting.GOLD));
                    break;
                }
            }
        }
    }
}
