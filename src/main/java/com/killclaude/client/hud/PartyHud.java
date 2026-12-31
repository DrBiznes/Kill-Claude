package com.killclaude.client.hud;

import com.killclaude.items.ItemModule;
import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import com.killclaude.voice.client.Voice;
import com.killclaude.voice.client.VoiceMark;
import java.util.List;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Your friends: small health frames top left, and who carries what while the player list key is held (HUD_AND_UI §2d). */
final class PartyHud {
    private PartyHud() {}

    private static final int FRAME_WIDTH = 104, FRAME_HEIGHT = 21;
    private static final int LIST_WIDTH = 330, ICON = 17, GEAR = 5;

    private static ItemStack token = ItemStack.EMPTY;

    /**
     * A frame for each friend: face, name, what they hold, health as a bar and a number, and where they are when that is not here.
     *
     * @return where the next thing under them can start
     */
    static int frames(GuiGraphics g, Minecraft mc) {
        int y = 6;
        for (HudPayload.Member member : HudState.hud().party()) {
            if (member.id().equals(mc.player.getUUID())) continue;
            frame(g, mc, y, member, Voice.talking(member.id()), Voice.deaf(member.id()));
            y += FRAME_HEIGHT + 3;
        }
        return y;
    }

    /** Whether anybody has a frame here. */
    static boolean company(Minecraft mc) {
        return mc.player != null && HudState.hud().party().stream().anyMatch(member -> !member.id().equals(mc.player.getUUID()));
    }

    /** Three made-up friends for the layout screen: one talks, one is hurt, one is down. */
    static void sample(GuiGraphics g, Minecraft mc) {
        float[] health = {20, 5, 0};
        for (int i = 0; i < health.length; i++) {
            String name = Component.translatable("killclaude.hud.layout.friend", i + 1).getString();
            HudPayload.Member member = new HudPayload.Member(new UUID(0, i + 1), name, health[i], 20, i == 2);
            frame(g, mc, 6 + i * (FRAME_HEIGHT + 3), member, i == 0, false);
        }
    }

    private static void frame(GuiGraphics g, Minecraft mc, int y, HudPayload.Member member, boolean talks, boolean deaf) {
        Font font = mc.font;
        float share = member.health() / Math.max(1, member.maxHealth());
        boolean low = share < 0.3f;
        int x = 6, right = x + FRAME_WIDTH - 4, colour = member.downed() ? Ui.RED : low ? Ui.RED : Ui.HEALTH;
        Ui.panel(g, x, y, FRAME_WIDTH, FRAME_HEIGHT, member.downed() || low && Util.getMillis() / 300 % 2 == 0 ? Ui.RED : talks ? Ui.IVORY : Ui.EDGE);
        float shade = member.downed() ? 0.45f : 1;
        g.setColor(shade, shade, shade, 1);
        Ui.face(g, member.id(), x + 4, y + 4, 12);
        g.setColor(1, 1, 1, 1);
        // What they fight with, small, at the end of the name's row.
        BuildsPayload.Build build = HudState.build(member.id());
        if (build != null && !build.gear().isEmpty() && !member.downed()) {
            g.pose().pushPose();
            g.pose().translate(right - 8, y + 2, 0);
            g.pose().scale(0.5f, 0.5f, 1);
            g.renderItem(build.gear().getFirst(), 0, 0);
            g.pose().popPose();
            right -= 10;
        }
        // Who talks: the frame's edge turns ivory and bars move at the end of the name's row. A voice that is off is struck out.
        if (talks || deaf) {
            if (talks) VoiceMark.talking(g, right - 7, y + 3, Ui.HEALTH);
            else VoiceMark.silent(g, right - 7, y + 3, 0xFF8A877E);
            right -= 9;
        }
        Component where = away(member);
        Component name = where == null ? Component.literal(member.name()) : Component.literal(member.name()).append(Fonts.small(Component.literal("  ").append(where)).withColor(0x8A877E));
        Ui.fitted(g, font, name, x + 20, y + 3, right - x - 20, 1, member.downed() ? 0xFF8A877E : Ui.IVORY, false);
        Component state = Fonts.small(member.downed() ? Component.translatable("killclaude.hud.down") : Component.literal(Math.round(member.health()) + "/" + Math.round(member.maxHealth())));
        int wide = font.width(state), bar = FRAME_WIDTH - 28 - wide - (member.downed() ? 9 : 0);
        Ui.line(g, x + 20, y + 14, bar, 3, share, colour, Ui.SLATE_3);
        if (member.downed()) Ui.thinking(g, x + 22 + bar, y + 11, Ui.RED);
        g.drawString(font, state, x + FRAME_WIDTH - 4 - wide, y + 11, colour, false);
    }

    /** Where your own voice goes: under the frames, or in a place of its own once it is moved and while the layout screen shows it. */
    static int voiceTop(int underFrames) {
        return HudLayout.Part.VOICE.changed() || Minecraft.getInstance().screen instanceof HudLayoutScreen ? HudLayout.VOICE_TOP : underFrames;
    }

    /**
     * Your own voice, only when there is something to know: it is going out, it is muted, or voice chat is off. The layout screen
     * always shows it, to have something to move.
     *
     * @return where the next thing under it can start
     */
    static int voice(GuiGraphics g, Minecraft mc, int y) {
        // Alone in the game, nobody is there to hear it, muted or not.
        if (!(mc.screen instanceof HudLayoutScreen) && (mc.getConnection() == null || mc.getConnection().getOnlinePlayers().size() < 2)) return y;
        if (!(mc.screen instanceof HudLayoutScreen) && !Voice.connected() && !(Voice.off() && HudState.hud().party().size() > 1)) return y;
        boolean talks = Voice.talking(mc.player.getUUID()) || mc.screen instanceof HudLayoutScreen;
        Component says = mc.screen instanceof HudLayoutScreen ? null : Voice.off() ? Component.translatable("killclaude.voice.hud.off") : Voice.muted() ? Component.translatable("killclaude.voice.hud.muted") : null;
        if (!talks && says == null) return y;
        int wide = says == null ? 15 : 17 + Math.round(mc.font.width(says) * 0.75f);
        Ui.panel(g, 6, y, wide, 13, talks ? Ui.IVORY : Ui.EDGE);
        if (talks) VoiceMark.talking(g, 10, y + 3, Ui.HEALTH);
        else VoiceMark.silent(g, 10, y + 3, 0xFF8A877E);
        if (says != null) {
            g.pose().pushPose();
            g.pose().translate(20, y + 4, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(mc.font, says, 0, 0, 0xFF8A877E, false);
            g.pose().popPose();
        }
        return y + 16;
    }

    /** The part of the layer a friend is in, when it is another one than yours. The locator knows. */
    private static @org.jetbrains.annotations.Nullable Component away(HudPayload.Member member) {
        for (var entry : LocatorBar.entries()) if (entry.away() && member.id().equals(entry.profile())) return entry.label();
        return null;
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
        g.drawString(font, Fonts.display(Component.translatable("killclaude.hud.party")), x + 18, y + 6, Ui.SLATE, false);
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
                g.drawString(font, Fonts.small(Integer.toString(build.tokens())), x + 93, y + 8, Ui.SLATE, false);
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
