package com.killclaude.client.hud;

import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.net.ProcPayload;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Items that just did something light up as small tiles in the upper left, under the party (HUD_AND_UI §2f). Late in a run a
 * dozen of them go off all the time, so nothing moves: each keeps its place until it has been quiet for a while, and going off
 * again only makes it blink. The first time ever it also says its name.
 */
final class ProcHud {
    private ProcHud() {}

    /** As wide as the party's frames above. */
    private static final int LEFT = 6, STEP = 11, COLUMNS = 8, ROWS = 3;
    /** One that goes off with every bullet blinks every so often instead of staying lit. */
    private static final long STAY_MS = 2200, LEAVE_MS = 150, BLINK_MS = 140, BLINK_EVERY_MS = 400, NAME_MS = 3500;
    private static final float BLINK_SIZE = 0.3f;

    private static final class Tile {
        final Passive passive;
        final ItemStack icon;
        final int edge;
        final long first;
        long last, blink;

        Tile(Passive passive, long now) {
            this.passive = passive;
            this.icon = new ItemStack(ItemModule.item(passive));
            this.edge = Ui.rarity(icon);
            this.first = now;
        }
    }

    private static final @Nullable Tile[] TILES = new Tile[COLUMNS * ROWS];
    /** Named once since the game started. */
    private static final Set<Passive> MET = EnumSet.noneOf(Passive.class);
    /** The last one that was new: only one name shows at a time. */
    private static @Nullable Tile introduced;

    static void accept(ProcPayload payload) {
        if (payload.passive() < 0 || payload.passive() >= Passive.values().length) return;
        Passive passive = Passive.values()[payload.passive()];
        long now = Util.getMillis();
        Tile tile = tile(passive, now);
        tile.last = Math.max(tile.last, now);
        if (now - tile.blink >= BLINK_EVERY_MS) tile.blink = now;
        if (!MET.add(passive)) return;
        introduced = tile;
        // It doesn't leave before its name.
        tile.last = now + NAME_MS - STAY_MS;
    }

    /** Its tile, or a new one in the first free place. With none free the one that has been quiet the longest goes. */
    private static Tile tile(Passive passive, long now) {
        int place = 0;
        for (Tile tile : TILES) if (tile != null && tile.passive == passive && !gone(tile, now)) return tile;
        for (int i = 0; i < TILES.length; i++) {
            if (TILES[i] == null || gone(TILES[i], now)) {
                place = i;
                break;
            }
            if (TILES[i].last < TILES[place].last) place = i;
        }
        return TILES[place] = new Tile(passive, now);
    }

    private static boolean gone(Tile tile, long now) {
        return now - tile.last > STAY_MS + LEAVE_MS;
    }

    static void reset() {
        Arrays.fill(TILES, null);
        introduced = null;
    }

    /** Under the voice, or in a place of their own once they are moved and while the layout screen is open. */
    static int top(int underFrames, int underVoice) {
        if (HudLayout.Part.ITEMS.changed() || Minecraft.getInstance().screen instanceof HudLayoutScreen) return HudLayout.ITEMS_TOP;
        // The voice may have been moved away, and then they close the gap.
        return HudLayout.Part.VOICE.changed() ? underFrames : underVoice;
    }

    static boolean empty() {
        return Arrays.stream(TILES).allMatch(tile -> tile == null || gone(tile, Util.getMillis()));
    }

    /** A few tiles for the layout screen, to have something to move. */
    static void sample(GuiGraphics g, int top) {
        Passive[] all = Passive.values();
        for (int i = 0; i < Math.min(11, all.length); i++) {
            ItemStack icon = new ItemStack(ItemModule.item(all[i]));
            g.pose().pushPose();
            g.pose().translate(LEFT + 5 + i % COLUMNS * STEP, top + 5 + i / COLUMNS * STEP, 0);
            Ui.place(g, icon, Ui.rarity(icon));
            g.pose().popPose();
        }
    }

    /** @param top where the tiles start */
    static void render(GuiGraphics g, Minecraft mc, int top) {
        long now = Util.getMillis();
        int rows = 0;
        for (int i = 0; i < TILES.length; i++) {
            Tile tile = TILES[i];
            if (tile == null) continue;
            if (gone(tile, now)) {
                TILES[i] = null;
                continue;
            }
            rows = i / COLUMNS + 1;
            float lit = Math.max(0, 1 - (now - tile.blink) / (float) BLINK_MS);
            float leaving = Math.max(0, (now - tile.last - STAY_MS) / (float) LEAVE_MS);
            float size = (1 + BLINK_SIZE * lit) * (1 - Math.min(1, leaving));
            g.pose().pushPose();
            // One that blinks lies over its neighbours.
            g.pose().translate(LEFT + 5 + i % COLUMNS * STEP, top + 5 + i / COLUMNS * STEP, lit > 0 ? 200 : 0);
            g.pose().scale(size, size, 1);
            Ui.place(g, tile.icon, tile.edge);
            g.pose().popPose();
        }
        if (introduced == null) return;
        if (now - introduced.first > NAME_MS) introduced = null;
        else g.drawString(mc.font, introduced.icon.getHoverName(), LEFT, top + Math.max(1, rows) * STEP + 2, introduced.edge, true);
    }
}
