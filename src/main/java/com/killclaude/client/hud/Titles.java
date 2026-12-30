package com.killclaude.client.hud;

import com.killclaude.mixin.client.GuiAccess;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

/**
 * Every big announcement, in one look (HUD_AND_UI §2q): a dark box at a fifth of the screen's height with a heading and one line under it.
 * Minecraft's own title layer is never drawn. Whatever the server sends as a title (the name of a layer or a branch, a wool, the countdown
 * at a door, a boss) is read from Minecraft and drawn here, so nothing on the server had to change; what the HUD announces by itself
 * (Claude got worse) comes through {@link #show}. A branch or a layer passed is no title: {@link Passed}. Drawn after every other layer and over open screens. Client thread only.
 */
public final class Titles {
    private Titles() {}

    private static final int WIDEST = 440, SLIDE = 10;

    private static @Nullable Component head, sub;
    private static int colour;
    private static long since, lasts;
    private static long heldAt;

    /**
     * True while something covers the whole screen and a title must wait: it is not drawn, and the time of one of ours does not run.
     * Minecraft's own title keeps its clock in {@code Gui}; whoever holds restarts that one.
     */
    public static java.util.function.BooleanSupplier hold = () -> false;

    /** Our own announcement. It goes before whatever the server's title says, for as long as it lasts. */
    public static void show(Component heading, @Nullable Component under, int edge, long ms) {
        head = heading;
        sub = under;
        colour = edge;
        since = Util.getMillis();
        lasts = ms;
    }

    static void reset() {
        head = null;
    }

    /** Minecraft's title is ours to draw. */
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.TITLE)) event.setCanceled(true);
    }

    /** The last layer of the HUD. With a screen open, {@link #overScreen} draws it instead, or it would lie under the screen. */
    static void layer(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null) return;
        render(g, mc, delta.getGameTimeDeltaPartialTick(false));
    }

    static void overScreen(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) render(event.getGuiGraphics(), mc, event.getPartialTick());
    }

    private static void render(GuiGraphics g, Minecraft mc, float partialTick) {
        long now = Util.getMillis();
        if (hold.getAsBoolean()) {
            if (head != null) since += now - (heldAt == 0 ? now : heldAt);
            heldAt = now;
            return;
        }
        heldAt = 0;
        if (head != null && now - since >= lasts) head = null;
        if (head != null) {
            long age = now - since;
            draw(g, mc.font, head, sub, colour, Math.min(Mth.clamp(age / 150f, 0, 1), Mth.clamp((lasts - age) / 250f, 0, 1)), age < 800 && age / 120 % 2 == 0);
            return;
        }
        GuiAccess gui = (GuiAccess) mc.gui;
        Component title = gui.killclaude$title();
        int time = gui.killclaude$titleTime();
        if (title == null || time <= 0) return;
        float left = time - partialTick, in = gui.killclaude$titleFadeIn(), stay = gui.killclaude$titleStay(), out = gui.killclaude$titleFadeOut();
        float shown = left > out + stay ? (in + stay + out - left) / Math.max(1, in) : left < out ? left / Math.max(1, out) : 1;
        Component under = gui.killclaude$subtitle();
        // The server's colour for the heading, when it chose one, is the box's edge too.
        net.minecraft.network.chat.TextColor chosen = title.getStyle().getColor();
        draw(g, mc.font, title, under == null || under.getString().isEmpty() ? null : under, chosen == null ? Ui.EDGE : 0xFF000000 | chosen.getValue(), Mth.clamp(shown, 0, 1), false);
    }

    /** @param shown 0 to 1: it slides in from above and leaves the same way */
    private static void draw(GuiGraphics g, Font font, Component heading, @Nullable Component under, int edge, float shown, boolean flash) {
        if (shown <= 0.05f) return;
        int room = Ui.room(g, WIDEST, 8) - 24;
        // The font is bold already.
        Component big = Fonts.display(heading.copy().withStyle(style -> style.withBold(false)));
        int w = Math.min(room, Math.max(font.width(big) * 2, under == null ? 0 : font.width(under))) + 24, h = under == null ? 26 : 38;
        int x = (g.guiWidth() - w) / 2, y = g.guiHeight() / 5;
        g.pose().pushPose();
        // Over item icons and anything a screen draws.
        g.pose().translate(0, -Math.round((1 - shown) * SLIDE), 600);
        Ui.panel(g, x, y, w, h, flash ? Ui.IVORY : edge);
        Ui.fitted(g, font, big, g.guiWidth() / 2, y + 4, w - 24, 2, heading.getStyle().getColor() == null ? edge == Ui.EDGE ? Ui.IVORY : edge : 0xFF000000 | heading.getStyle().getColor().getValue(), true);
        if (under != null) Ui.fitted(g, font, under, g.guiWidth() / 2, y + 25, w - 16, 1, Ui.IVORY, true);
        g.pose().popPose();
    }
}
