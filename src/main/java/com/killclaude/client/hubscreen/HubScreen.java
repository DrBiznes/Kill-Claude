package com.killclaude.client.hubscreen;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * The frame of a hub person's screen: the panel, their face and the line they say, the foot, and closing when you walk away.
 * A screen of this kind draws its three columns in {@link #draw} with {@link Grid} and {@link Parts}, and says what the mouse is on
 * with {@link #about}: that is all the help there is, so every part that can be clicked says something.
 */
public abstract class HubScreen extends Screen {
    public static final int WIDE = 400, TALL = 212, PAD = 8, GAP = 4, TOP = 38;
    private static final int FACE = 22;

    /** The panel's top left corner. */
    protected int x, y;
    private @Nullable Component about;
    private List<FormattedCharSequence> tip = List.of();

    protected HubScreen(Component title) {
        super(title);
    }

    /** Their skin, laid out like a player's, 64 by 64. */
    protected abstract ResourceLocation face();

    /** What they say while the mouse is on nothing. At most two rows are shown. */
    protected abstract Component line();

    /** Whether the player is still with them. The screen shuts when not. */
    protected abstract boolean here();

    /** Buttons and other widgets, once {@link #x} and {@link #y} are known. */
    protected void layout() {}

    /** Everything between their line and the foot, after the widgets. */
    protected abstract void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick);

    /** One gray line along the bottom, such as how much there is to collect. */
    protected @Nullable Component foot() {
        return null;
    }

    /** They say this instead of {@link #line} until the next frame. Call it for whatever the mouse is on. */
    protected final void about(Component says) {
        about = says;
    }

    /** A tooltip at the mouse until the next frame: a name, and a second row in {@link Ui#OAT_DARK} if there is more. */
    protected final void tip(List<Component> rows) {
        tip = rows.stream().map(Component::getVisualOrderText).toList();
    }

    /** Where the columns begin, and how tall they may be. */
    protected final int bodyY() {
        return y + TOP;
    }

    protected final int bodyTall() {
        return TALL - TOP - PAD - (foot() == null ? 0 : 12);
    }

    /** How wide the panel is inside its padding. */
    protected static int inner() {
        return WIDE - 2 * PAD;
    }

    @Override
    protected final void init() {
        x = (width - WIDE) / 2;
        y = Math.max(2, (height - TALL) / 2);
        layout();
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !here()) onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** The hub goes on behind it. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** No blur: the place stays in sight around it. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(x + 1, y + 1, x + WIDE - 1, y + TALL - 1, 0xD0000000 | Ui.SLATE & 0xFFFFFF);
        Ui.panel(g, x, y, WIDE, TALL, Ui.EDGE);
    }

    @Override
    public final void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        about = null;
        tip = List.of();
        draw(g, mouseX, mouseY, partialTick);
        Component foot = foot();
        if (foot != null) g.drawString(font, Fonts.small(font.getSplitter().plainHeadByWidth(foot.getString(), inner(), Fonts.SMALL_STYLE)), x + PAD, y + TALL - PAD - 9, Ui.PLATE, false);
        says(g);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    private void says(GuiGraphics g) {
        int fx = x + PAD, fy = y + PAD, tx = fx + FACE + 6;
        ResourceLocation skin = face();
        g.blit(skin, fx, fy, FACE, FACE, 8, 8, 8, 8, 64, 64);
        // What they wear on their head.
        g.blit(skin, fx, fy, FACE, FACE, 40, 8, 8, 8, 64, 64);
        List<FormattedCharSequence> lines = font.split(about != null ? about : line(), inner() - FACE - 6);
        int ty = fy + (lines.size() == 1 ? 7 : 2);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), tx, ty + i * 10, Ui.IVORY, false);
        g.fill(x + PAD, y + TOP - 5, x + WIDE - PAD, y + TOP - 4, Ui.SLATE_3);
    }

    /** The sound of anything of ours that was clicked. */
    protected final void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    public static boolean in(double mouseX, double mouseY, int ax, int ay, int wide, int tall) {
        return mouseX >= ax && mouseX < ax + wide && mouseY >= ay && mouseY < ay + tall;
    }
}
