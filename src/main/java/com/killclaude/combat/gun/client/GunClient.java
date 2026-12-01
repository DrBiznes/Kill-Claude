package com.killclaude.combat.gun.client;

import com.killclaude.combat.gun.GunKit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client side of the gun integration: just the starter tooltip. Iron's Arms draws ammo HUD and crosshair. */
public final class GunClient {
    private GunClient() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GunClient::onTooltip);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (GunKit.isStarter(event.getItemStack())) {
            // Right under the name, so it reads before Iron's Arms' stat block.
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("item.killclaude.starter_gun").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
