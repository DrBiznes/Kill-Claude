package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.items.Tier;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;

/**
 * The look every part of our UI shares (HUD_AND_UI §1): the palette, the dark box with its one-pixel edge, the
 * ivory page, thin bars and the little star. Shapes are sprites, so a resource pack can change them.
 */
public final class Ui {
    private Ui() {}

    public static final int SLATE = 0xFF1F1E1D, SLATE_2 = 0xFF30302E, SLATE_3 = 0xFF4D4C48;
    public static final int IVORY = 0xFFFAF9F5, OAT = 0xFFE3DACC, OAT_DARK = 0xFFC9BFAE;
    public static final int CLAY = 0xFFD97757, CLAY_LIGHT = 0xFFF0A283;
    public static final int HEALTH = 0xFF8FC4B3, HEALTH_ON_IVORY = 0xFF4F9C87, RED = 0xFFE5484D, PLATE = 0xFF8E8D94;
    /** The colour of the world's edges. One per layer once there is a second one. */
    public static final int EDGE = CLAY;

    private static final ResourceLocation PANEL = KcIds.id("hud/ui/panel"), EDGES = KcIds.id("hud/ui/edge"), PAGE = KcIds.id("hud/ui/page");
    private static final ResourceLocation[] STARS = {KcIds.id("hud/ui/star_0"), KcIds.id("hud/ui/star_1"), KcIds.id("hud/ui/star_2"), KcIds.id("hud/ui/star_3")};

    /**
     * The nearest whole pixel of the screen, in gui pixels. A gui pixel is several of those, so a mark that follows something and is
     * rounded to gui pixels hops about on it.
     */
    public static float snap(double gui) {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (Math.round(gui * scale) / scale);
    }

    /** The HUD's dark box. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int edge) {
        RenderSystem.enableBlend();
        g.blitSprite(PANEL, x, y, w, h);
        edge(g, x, y, w, h, edge);
    }

    /** Only the box's edge. */
    public static void edge(GuiGraphics g, int x, int y, int w, int h, int colour) {
        RenderSystem.enableBlend();
        tint(g, colour);
        g.blitSprite(EDGES, x, y, w, h);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    /** The ivory page of anything you stop to read. */
    public static void page(GuiGraphics g, int x, int y, int w, int h) {
        g.blitSprite(PAGE, x, y, w, h);
    }

    /** @param step 0 a dot, 3 the full star */
    public static void star(GuiGraphics g, int x, int y, int step, int colour) {
        tint(g, colour);
        g.blitSprite(STARS[step], x, y, 7, 7);
        g.setColor(1, 1, 1, 1);
    }

    /** The star that means "wait": it opens and closes. */
    public static void thinking(GuiGraphics g, int x, int y, int colour) {
        int beat = (int) (Util.getMillis() / 130 % 6);
        star(g, x, y, beat < 4 ? beat : 6 - beat, colour);
    }

    /** A thin line, {@code share} of it filled. */
    public static void line(GuiGraphics g, int x, int y, int w, int h, float share, int full, int empty) {
        g.fill(x, y, x + w, y + h, empty);
        int filled = share <= 0 ? 0 : Math.max(1, Math.round(w * Math.min(1, share)));
        g.fill(x, y, x + filled, y + h, full);
    }

    /**
     * The face of one of ours with a player's skin, with what they wear on their head and their eyes. The eyes are no longer on the
     * face: Just Expressions draws them from a corner of the skin (docs/MOTION.md §4a), and so do we, from the same pixels. They
     * blink. A skin without them, or with one, shows what it has.
     */
    public static void claudeFace(GuiGraphics g, ResourceLocation skin, int x, int y, int size) {
        // Now and then, not all of them at once.
        boolean shut = (Util.getMillis() + (skin.hashCode() & 0xFFF)) % 4300 < 130;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 8f, size / 8f, 1);
        g.blit(skin, 0, 0, 8, 8, 8, 8, 8, 8, 64, 64);
        // The pupil's column of each eye, where the ink was; its lid is the pixel above it.
        g.blit(skin, 2, 3, 1, 2, 29, shut ? 5 : 6, 1, shut ? 1 : 2, 64, 64);
        g.blit(skin, 5, 3, 1, 2, 30, shut ? 5 : 6, 1, shut ? 1 : 2, 64, 64);
        g.blit(skin, 0, 0, 8, 8, 40, 8, 8, 8, 64, 64);
        g.pose().popPose();
    }

    public static void face(GuiGraphics g, UUID player, int x, int y, int size) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player);
        PlayerFaceRenderer.draw(g, info != null ? info.getSkin() : DefaultPlayerSkin.get(player), x, y, size);
    }

    /** A teammate's face with a border, 10 wide, around the origin. */
    public static void friend(GuiGraphics g, UUID player, int border, float shade) {
        g.fill(-5, -5, 5, 5, border);
        g.setColor(shade, shade, shade, 1);
        face(g, player, -4, -4, 8);
        g.setColor(1, 1, 1, 1);
    }

    /** Somewhere to find again: its item in a small dark box, 10 wide, around the origin. */
    public static void place(GuiGraphics g, ItemStack icon, int edge) {
        g.fill(-5, -5, 5, 5, edge);
        g.fill(-4, -4, 4, 4, SLATE_2);
        g.pose().pushPose();
        g.pose().translate(-4, -4, 0);
        g.pose().scale(0.5f, 0.5f, 0.5f);
        g.renderItem(icon, 0, 0);
        g.pose().popPose();
    }

    /** The smallest a line is drawn before it is cut instead. Below this the font stops being readable at GUI scale 2. */
    public static final float SMALLEST_TEXT = 0.75f;

    /**
     * One line that never leaves its room, whatever the window and the GUI scale: at {@code size} if it fits, smaller down to
     * {@link #SMALLEST_TEXT} of that if it doesn't, and beyond that cut with "...". For every heading and label whose words we don't control:
     * names, translations, what Claude says.
     *
     * @param x      the left end, or the middle when {@code centred}
     * @param size   1 for the font's own size, 2 for a heading
     * @return the height it took, in gui pixels
     */
    public static int fitted(GuiGraphics g, Font font, Component text, int x, int y, int width, float size, int colour, boolean centred) {
        int wide = font.width(text);
        float scale = wide * size <= width ? size : Math.max(size * SMALLEST_TEXT, width / (float) Math.max(1, wide));
        net.minecraft.util.FormattedCharSequence line = wide * scale <= width ? text.getVisualOrderText()
                : net.minecraft.locale.Language.getInstance().getVisualOrder(net.minecraft.network.chat.FormattedText.composite(
                        font.substrByWidth(text, Math.max(0, (int) (width / scale) - font.width("..."))), net.minecraft.network.chat.FormattedText.of("...")));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, line, centred ? -font.width(line) / 2 : 0, 0, colour, false);
        g.pose().popPose();
        return Math.round(9 * scale);
    }

    /** How wide a box may be on this screen: what it wants, less whatever the window can't give, with {@code margin} kept free on both sides. */
    public static int room(GuiGraphics g, int wanted, int margin) {
        return Math.max(40, Math.min(wanted, g.guiWidth() - 2 * margin));
    }

    /** As much of the text as fits. */
    public static String fit(Font font, String text, int width) {
        return font.width(text) <= width ? text : font.plainSubstrByWidth(text, width);
    }

    /** The colour of the item's tier; plain ivory for a common one. */
    public static int rarity(ItemStack stack) {
        for (Tier tier : Tier.values()) if (tier != Tier.COMMON && stack.getRarity() == tier.rarity()) return 0xFF000000 | tier.color;
        return IVORY;
    }

    private static void tint(GuiGraphics g, int colour) {
        g.setColor(FastColor.ARGB32.red(colour) / 255f, FastColor.ARGB32.green(colour) / 255f, FastColor.ARGB32.blue(colour) / 255f,
                FastColor.ARGB32.alpha(colour) / 255f);
    }
}
