package com.killclaude.items.client;

import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Writes the tier under an item's name, for anyone who can't tell the colours apart (docs/TIERS.md §2). */
public final class TierTooltip {
    private TierTooltip() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            Tier tier = ItemTiers.of(event.getItemStack());
            if (tier != null && !event.getToolTip().isEmpty()) event.getToolTip().add(1, tier.label());
        });
    }
}
