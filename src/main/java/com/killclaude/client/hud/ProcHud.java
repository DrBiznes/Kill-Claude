package com.killclaude.client.hud;

import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.net.ProcPayload;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Items that just did something hop up at the lower right (HUD_AND_UI §2f). One that keeps going off counts up in
 * place; the first time ever it also says its name.
 */
final class ProcHud {
    private ProcHud() {}

    private static final int SIZE = 22, STEP = 24, MAX = 5, FROM_BOTTOM = 52;
    private static final long STAY_MS = 2200, HOP_MS = 260, LEAVE_MS = 200, NAME_MS = 3500;

    private static final class Entry {
        final Passive passive;
        final ItemStack icon;
        final boolean named;
        int count;
        long last;

        Entry(Passive passive, boolean named) {
            this.passive = passive;
            this.icon = new ItemStack(ItemModule.item(passive));
            this.named = named;
        }

        long stay() {
            return named ? NAME_MS : STAY_MS;
        }
    }

    /** The last one that was new. Only one name shows at a time, or they would cover each other. */
    private static Entry introduced;
    private static final List<Entry> ENTRIES = new ArrayList<>();
    /** Named once since the game started. */
    private static final Set<Passive> MET = EnumSet.noneOf(Passive.class);

    static void accept(ProcPayload payload) {
        if (payload.passive() < 0 || payload.passive() >= Passive.values().length) return;
        Passive passive = Passive.values()[payload.passive()];
        Entry entry = ENTRIES.stream().filter(e -> e.passive == passive).findFirst().orElse(null);
        if (entry == null) {
            entry = new Entry(passive, MET.add(passive));
            if (entry.named) introduced = entry;
            // The newest stands at the left end, so the others don't move.
            ENTRIES.add(entry);
            if (ENTRIES.size() > MAX) ENTRIES.remove(0);
        }
        entry.count++;
        entry.last = Util.getMillis();
    }

    static void reset() {
        ENTRIES.clear();
    }

    static void render(GuiGraphics g, Minecraft mc) {
        long now = Util.getMillis();
        ENTRIES.removeIf(e -> now - e.last > e.stay() + LEAVE_MS);
        int x = g.guiWidth() - 6 - SIZE;
        for (Entry entry : ENTRIES) {
            long age = now - entry.last;
            float hop = age < HOP_MS ? Mth.sin(age / (float) HOP_MS * Mth.PI) * 7 : 0;
            float leave = Math.max(0, (age - entry.stay()) / (float) LEAVE_MS);
            g.pose().pushPose();
            g.pose().translate(x, g.guiHeight() - FROM_BOTTOM - SIZE - Math.round(hop) + Math.round(leave * 14), 0);
            Ui.panel(g, 0, 0, SIZE, SIZE, Ui.rarity(entry.icon));
            g.renderItem(entry.icon, 3, 3);
            g.pose().translate(0, 0, 200);
            if (entry.count > 1) {
                String count = Integer.toString(entry.count);
                g.drawString(mc.font, count, SIZE + 1 - mc.font.width(count), -3, Ui.IVORY, true);
            }
            if (entry == introduced) {
                String name = entry.icon.getHoverName().getString();
                int w = mc.font.width(name) + 9;
                // Above its box, kept on the screen.
                int left = Math.min(0, SIZE - w);
                Ui.panel(g, left, -17, w, 14, Ui.rarity(entry.icon));
                g.drawString(mc.font, name, left + 5, -14, Ui.IVORY, false);
            }
            g.pose().popPose();
            x -= STEP;
        }
    }
}
