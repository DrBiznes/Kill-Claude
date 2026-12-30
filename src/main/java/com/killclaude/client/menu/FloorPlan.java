package com.killclaude.client.menu;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;
import org.joml.Vector2ic;

/**
 * Claude's drawing of a house, for the main menu and the pause menu (docs/HUD_AND_UI.md §6): white lines on blue paper, every room a button,
 * and your own head walks to the one you point at.
 */
final class FloorPlan {
    private static final int PAPER = 0xFF28508C, GRID = 0xFF2F5A99, RIM = 0xFFE9F0FF;
    static final int LINE = 0xFFDBE8FF, SOFT = 0xFF9FBBE6, FAINT = 0xFF6F90C2;
    private static final int HATCH = 0xFFE0896C;
    /** A quarter circle of this radius is a door. */
    private static final int DOOR = 11;
    /** Milliseconds of pointing at a room before its tooltip comes. */
    private static final int TIP_AFTER = 1200;
    /** A room less wide than this cannot hold its drawing, your head and its door side by side. */
    private static final int NARROW = 62;

    private final List<Room> rooms = new ArrayList<>();
    private final int startX, startY;
    private float headX, headY;
    private long moved = Util.getMillis();

    /** @param startX where the head waits until you point at a room */
    FloorPlan(int startX, int startY) {
        headX = this.startX = startX;
        headY = this.startY = startY;
    }

    Room add(Room room) {
        rooms.add(room);
        return room;
    }

    /** The room under the mouse, or the one chosen with the keys, or null. */
    @Nullable Room pointed() {
        Room chosen = null;
        for (Room room : rooms) {
            if (!room.visible || !room.active) continue;
            if (room.isHovered()) return room;
            if (room.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) chosen = room;
        }
        return chosen;
    }

    /** The sheet, under the rooms. */
    static void sheet(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 4, y + 4, x + w + 4, y + h + 4, 0x88000000);
        g.fill(x, y, x + w, y + h, RIM);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PAPER);
        for (int i = 6; i < w - 1; i += 8) g.fill(x + i, y + 1, x + i + 1, y + h - 1, GRID);
        for (int i = 6; i < h - 1; i += 8) g.fill(x + 1, y + i, x + w - 1, y + i + 1, GRID);
    }

    /** Your head, over the rooms. */
    void head(GuiGraphics g) {
        Room to = pointed();
        long now = Util.getMillis();
        float step = 1 - (float) Math.exp((moved - now) / 60.0);
        moved = now;
        float x = to == null ? startX : to.getX() + to.headAt(), y = to == null ? startY : to.getY() + to.getHeight() - 15;
        // Where you last pointed is where it stays.
        if (to != null) {
            headX = Mth.lerp(step, headX, x);
            headY = Mth.lerp(step, headY, y);
        }
        Minecraft mc = Minecraft.getInstance();
        g.pose().pushPose();
        g.pose().translate(Ui.snap(headX), Ui.snap(headY), 1);
        PlayerFaceRenderer.draw(g, mc.getSkinManager().getInsecureSkin(mc.getGameProfile()), 0, 0, 8);
        g.pose().popPose();
    }

    static ResourceLocation icon(String name) {
        return KcIds.id("menu/plan/" + name);
    }

    static void drawIcon(GuiGraphics g, ResourceLocation icon, int x, int y, int colour) {
        g.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, 1);
        g.blitSprite(icon, x, y, 15, 15);
        g.setColor(1, 1, 1, 1);
    }

    /** One room. Its walls are two pixels thick and shared with its neighbours, so it draws two pixels past its own size. */
    static final class Room extends Button {
        final String id;
        private final @Nullable ResourceLocation icon;
        private @Nullable Component under;
        private @Nullable Component tip;
        private long pointedSince;
        private boolean big, empty, iconRight;

        Room(String id, int x, int y, int w, int h, Component text, @Nullable String icon, OnPress press) {
            super(x, y, w, h, text, press, DEFAULT_NARRATION);
            this.id = id;
            this.icon = icon == null ? null : FloorPlan.icon(icon);
        }

        /** Its name in large letters, where they fit. */
        Room big() {
            big = true;
            return this;
        }

        /** A second line, smaller. */
        Room under(@Nullable Component text) {
            under = text;
            return this;
        }

        /** Not built yet: dashed walls and no door. */
        Room empty() {
            empty = true;
            return this;
        }

        /** For a low room: the drawing beside the name. */
        Room iconRight() {
            iconRight = true;
            return this;
        }

        /** Shown after a moment, so it isn't in the way of somebody who only passes. Under the room, where it covers neither Claude nor what he says. */
        Room tip(Component text) {
            tip = text;
            return this;
        }

        /** Where your head stands in this room, from its left wall: between the drawing and the door. */
        private int headAt() {
            if (empty) return width - 10;
            // A narrow or a low room has no place between the two: there your head stands where the drawing was.
            return iconRight ? width - 38 : width < NARROW ? 9 : Math.min(width / 2 + 4, width - 36);
        }

        /** The tooltip's place: under the room and no further right than it, or over it where the screen ends. */
        private Vector2ic under(int screenWidth, int screenHeight, int mouseX, int mouseY, int w, int h) {
            int at = getY() + height + 6;
            return new Vector2i(Math.max(4, Math.min(getX() + 3, getX() + width - w - 1)), at + h + 4 <= screenHeight ? at : getY() - h - 4);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput out) {
            super.updateWidgetNarration(out);
            if (tip != null) out.add(NarratedElementType.HINT, tip);
        }

        private boolean lit() {
            return active && (isHovered() || isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard());
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            boolean lit = lit();
            int x = getX(), y = getY(), wall = lit ? Ui.IVORY : LINE;
            g.pose().pushPose();
            // The lit room's walls lie over those of its neighbours.
            if (lit) {
                g.pose().translate(0, 0, 0.5f);
                g.fill(x + 1, y + 1, x + width + 1, y + height + 1, Ui.CLAY);
                g.enableScissor(x + 1, y + 1, x + width + 1, y + height + 1);
                for (int i = -height; i < width; i += 7) for (int j = 0; j < height; j++) g.fill(x + 1 + i + j, y + 1 + j, x + 2 + i + j, y + 2 + j, HATCH);
                g.disableScissor();
            }
            if (empty) {
                for (int i = 0; i < width; i += 8) {
                    int end = Math.min(i + 5, width + 2);
                    g.fill(x + i, y, x + end, y + 2, wall);
                    g.fill(x + i, y + height, x + end, y + height + 2, wall);
                }
                for (int i = 0; i < height; i += 8) {
                    int end = Math.min(i + 5, height + 2);
                    g.fill(x, y + i, x + 2, y + end, wall);
                    g.fill(x + width, y + i, x + width + 2, y + end, wall);
                }
            } else walls(g, x, y, wall);

            int ink = lit ? Ui.SLATE : !active ? FAINT : empty ? SOFT : Ui.IVORY, soft = lit ? Ui.SLATE : active ? SOFT : FAINT;
            int room = width - 8, row = y + 7;
            Component name = Fonts.display(getMessage());
            if (big && font.width(name) * 2 <= room) {
                g.pose().pushPose();
                g.pose().translate(x + 6, row, 0);
                g.pose().scale(2, 2, 1);
                g.drawString(font, name, 0, 0, ink, false);
                g.pose().popPose();
                row += 19;
            } else {
                for (FormattedCharSequence line : font.split(getMessage(), room)) {
                    if (row + 8 > y + height) break;
                    g.drawString(font, line, x + 6, row, ink, false);
                    row += 10;
                }
            }
            if (under != null) g.drawString(font, Fonts.small(font.getSplitter().plainHeadByWidth(under.getString(), room, Fonts.SMALL_STYLE)), x + 6, row - 1, soft, false);
            int iconX = iconRight ? x + width - 42 : x + 6, iconY = iconRight ? y + 5 : y + height - 20;
            // A narrow room has only its door, and a long name in another language needs the place more.
            boolean head = lit && (iconRight || width < NARROW);
            if (icon != null && !head && width >= 48 && (iconRight ? iconX > x + 8 + font.width(getMessage()) : iconY >= row - 1)) drawIcon(g, icon, iconX, iconY, soft);
            g.pose().popPose();

            Minecraft mc = Minecraft.getInstance();
            if (!lit || tip == null || mc.screen == null) pointedSince = 0;
            else if (pointedSince == 0) pointedSince = Util.getMillis();
            else if (Util.getMillis() - pointedSince > TIP_AFTER) mc.screen.setTooltipForNextRenderPass(Tooltip.splitTooltip(mc, tip), this::under, true);
        }

        /** Four walls with an opening, and the door that swings into the room. */
        private void walls(GuiGraphics g, int x, int y, int colour) {
            int hinge = x + width - 24;
            g.fill(x, y, x + width + 2, y + 2, colour);
            g.fill(x, y, x + 2, y + height + 2, colour);
            g.fill(x + width, y, x + width + 2, y + height + 2, colour);
            g.fill(x, y + height, hinge, y + height + 2, colour);
            g.fill(hinge + DOOR + 1, y + height, x + width + 2, y + height + 2, colour);
            // The opening, for the room below has a wall there too.
            g.fill(hinge, y + height, hinge + DOOR + 1, y + height + 2, PAPER);
            g.fill(hinge, y + height - DOOR, hinge + 1, y + height + 1, colour);
            for (int a = 0; a <= 90; a += 5) {
                int dx = Math.round(DOOR * Mth.sin(a * Mth.DEG_TO_RAD)), dy = Math.round(DOOR * Mth.cos(a * Mth.DEG_TO_RAD));
                g.fill(hinge + dx, y + height - dy, hinge + dx + 1, y + height - dy + 1, colour);
            }
        }
    }

    /** A small square button with a drawing. The menu writes its name beside the row when you point at it. */
    static final class Tool extends Button {
        static final int SIZE = 22;
        private final ResourceLocation icon;
        /** Minecraft's own icons have colours already. */
        private final boolean coloured;
        private boolean dot;

        /** A clay dot on its corner: something here is new. */
        Tool dot(boolean show) {
            dot = show;
            return this;
        }

        /** Pointed at: the menu then writes its name beside the row of them. */
        boolean lit() {
            return visible && (isHovered() || isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard());
        }

        Tool(int x, int y, Component text, ResourceLocation icon, boolean coloured, OnPress press) {
            super(x, y, SIZE, SIZE, text, press, DEFAULT_NARRATION);
            this.icon = icon;
            this.coloured = coloured;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean lit = lit();
            int x = getX(), y = getY();
            g.fill(x, y, x + SIZE, y + SIZE, lit ? Ui.IVORY : LINE);
            g.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, lit ? Ui.CLAY : PAPER);
            drawIcon(g, icon, x + 4, y + 4, coloured ? 0xFFFFFF : lit ? Ui.SLATE : Ui.IVORY);
            if (dot) {
                g.fill(x + SIZE - 5, y - 2, x + SIZE + 2, y + 5, PAPER);
                g.fill(x + SIZE - 4, y - 1, x + SIZE + 1, y + 4, Ui.CLAY);
            }
        }
    }
}
