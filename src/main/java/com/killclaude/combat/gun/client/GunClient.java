package com.killclaude.combat.gun.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.own.client.OwnGunClients;
import com.killclaude.combat.gun.shot.client.ShotClient;
import com.killclaude.items.ItemText;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client side of the gun integration: tooltip lines. Iron's Arms draws ammo HUD and crosshair. */
public final class GunClient {
    private GunClient() {}

    private static final String SLOTS_LINE_KEY = "irons_artifice.tooltip.modifier_count";

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(GunClient::onTooltip);
        GunGlowLayer.init();
        ShotClient.init(modBus);
        OwnGunClients.init(modBus);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        // What it does, before Iron's Arms' numbers.
        String build = GunBuilds.buildId(stack);
        if (build != null && !lines.isEmpty()) {
            List<Component> said = new ArrayList<>();
            ItemText.add(said, "killclaude.gun." + build + ".desc");
            lines.addAll(1, said);
        }
        if (GunKit.isStarter(stack)) {
            // Right under the name, so it reads before Iron's Arms' stat block.
            lines.add(Math.min(1, lines.size()),
                    Fonts.small(Component.translatable("item.killclaude.starter_gun").withStyle(ChatFormatting.DARK_AQUA)));
        }
        // Locked guns: "N Modifier Slots (Open: [G])" becomes "Built in:" above the baked modifier list.
        if (event.getEntity() != null && GunKit.isGun(stack)) {
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).getContents() instanceof TranslatableContents t && SLOTS_LINE_KEY.equals(t.getKey())) {
                    lines.set(i, Fonts.small(Component.translatable("killclaude.gun.built_in").withStyle(ChatFormatting.GOLD)));
                    break;
                }
            }
        }
    }
}
