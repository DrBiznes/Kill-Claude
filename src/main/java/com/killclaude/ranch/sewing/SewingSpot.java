package com.killclaude.ranch.sewing;

import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchSewing;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The four things in the sewing room, which stand in the same place at every level, and the page of the screen each opens. In the order of the tabs. */
public enum SewingSpot {
    /** The outfits, sewn and raised. */
    MACHINE(RanchSewing.MACHINE),
    /** The hats and scarves of no outfit. */
    LOOM(RanchSewing.LOOM),
    /** Dyes and paints. */
    POT(RanchSewing.POT),
    /** All that is there to put on. */
    MIRROR(RanchSewing.MIRROR);

    private final BlockPos at;

    SewingSpot(BlockPos at) {
        this.at = at;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The block one clicks, in level coordinates. The one on top of it counts too. */
    public BlockPos at() {
        return at;
    }

    public Component title() {
        return Component.translatable("killclaude.sewing.tab." + id());
    }

    /** On both sides: which of them this block is, or null. */
    public static @Nullable SewingSpot of(Level level, BlockPos pos) {
        if (HubLayout.of(level) != HubLayout.LAND) return null;
        for (SewingSpot spot : values()) {
            BlockPos at = HubLayout.LAND.world(spot.at);
            if (pos.equals(at) || pos.equals(at.above())) return spot;
        }
        return null;
    }
}
