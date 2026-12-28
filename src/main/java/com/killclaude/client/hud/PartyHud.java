package com.killclaude.client.hud;

import com.killclaude.items.ItemModule;
import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Your friends: small health frames top left, and who carries what while the player list key is held (HUD_AND_UI §2d). */
final class PartyHud {
    private PartyHud() {}

    private static final int FRAME_WIDTH = 86, FRAME_HEIGHT = 16;
    private static final int LIST_WIDTH = 330, ICON = 17, GEAR = 5;

    private static ItemStack token = ItemStack.EMPTY;

    /** @return where the next thing under them can start */
    static int frames(GuiGraphics g, Minecraft mc) {
        int y = 6;
        for (HudPayload.Member member : HudState.hud().party()) {
            if (member.id().equals(mc.player.getUUID())) continue;
            float share = member.health() / Math.max(1, member.maxHealth());
            boolean low = share < 0.3f;
            Ui.panel(g, 6, y, FRAME_WIDTH, FRAME_HEIGHT, member.downed() ? Ui.RED : Ui.EDGE);
            Ui.face(g, member.id(), 10, y + 4, 8);
            int room = FRAME_WIDTH - 22;
            if (member.downed()) {
                Component down = Component.translatable("killclaude.hud.down");
                g.drawString(mc.font, Ui.fit(mc.font, member.name(), room - mc.font.width(down) - 11), 22, y + 3, 0xFF8A877E, false);
                g.drawString(mc.font, down, 6 + FRAME_WIDTH - 5 - mc.font.width(down), y + 3, Ui.RED, false);
                Ui.thinking(g, 6 + FRAME_WIDTH - 14 - mc.font.width(down), y + 3, Ui.RED);
            } else {
                g.drawString(mc.font, Ui.fit(mc.font, member.name(), room), 22, y + 3, Ui.IVORY, false);
            }
            Ui.line(g, 22, y + 12, room, 2, share, low ? Ui.RED : Ui.HEALTH, Ui.SLATE_3);
            y += FRAME_HEIGHT + 3;
        }
        return y;
    }

    static void list(GuiGraphics g, Minecraft mc) {
        List<HudPayload.Member> party = HudState.hud().party();
        if (party.isEmpty()) return;
        if (token.isEmpty()) token = new ItemStack(ItemModule.TOKEN_COIN.get());
        Font font = mc.font;
        int w = Math.min(LIST_WIDTH, g.guiWidth() - 16), x = (g.guiWidth() - w) / 2;
        int itemsAt = 112, columns = Math.max(4, (w - itemsAt - 6) / ICON);
        int h = 22;
        for (HudPayload.Member member : party) h += height(member, columns);
        int y = Math.max(8, (g.guiHeight() - h) / 3);
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        Ui.page(g, x, y, w, h);
        Ui.star(g, x + 7, y + 7, 3, Ui.CLAY);
        g.drawString(font, Component.translatable("killclaude.hud.party"), x + 18, y + 7, Ui.SLATE, false);
        y += 19;
        for (HudPayload.Member member : party) {
            g.fill(x + 7, y, x + w - 7, y + 1, Ui.OAT_DARK);
            float share = member.health() / Math.max(1, member.maxHealth());
            Ui.face(g, member.id(), x + 7, y + 6, 16);
            g.drawString(font, Ui.fit(font, member.name(), 45), x + 28, y + 6, member.downed() ? Ui.RED : Ui.SLATE, false);
            Ui.line(g, x + 28, y + 18, 46, 2, share, share < 0.3f ? Ui.RED : Ui.HEALTH_ON_IVORY, Ui.OAT);
            BuildsPayload.Build build = HudState.build(member.id());
            if (build != null) {
                g.renderItem(token, x + 76, y + 5);
                g.drawString(font, Integer.toString(build.tokens()), x + 93, y + 9, Ui.SLATE, false);
                int n = 0;
                for (ItemStack stack : build.gear()) if (n < GEAR) item(g, font, stack, x + itemsAt + ICON * n++, y + 5);
                n = 0;
                int row = y + 5 + (build.gear().isEmpty() ? 0 : ICON);
                for (ItemStack stack : build.passives()) {
                    item(g, font, stack, x + itemsAt + ICON * (n % columns), row + ICON * (n / columns));
                    n++;
                }
            }
            y += height(member, columns);
        }
        g.pose().popPose();
    }

    private static int height(HudPayload.Member member, int columns) {
        BuildsPayload.Build build = HudState.build(member.id());
        int rows = build == null ? 1 : (build.gear().isEmpty() ? 0 : 1) + (build.passives().size() + columns - 1) / columns;
        return 10 + ICON * Math.max(1, rows);
    }

    private static void item(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y);
    }
}
