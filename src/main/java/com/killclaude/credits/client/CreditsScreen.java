package com.killclaude.credits.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.credits.Roll;
import com.killclaude.sound.client.GameMusic;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The credits (docs/HUD_AND_UI.md §6a): a few cards, then the names roll by. Escape or the button skips them, Space hurries them.
 * The world goes on behind them, so nobody's friends have to wait.
 */
public final class CreditsScreen extends Screen {
    private static final ResourceLocation LOGO_BEFORE = KcIds.id("textures/gui/title/logo_before.png"), LOGO_AFTER = KcIds.id("textures/gui/title/logo_after.png");
    private static final int LOGO_W = 256, LOGO_H = 64;
    /** Seconds. */
    private static final float FADE = 1, CARD = 2.2f, CARD_FADE = 0.45f, REST = 0.5f;
    /** Gui pixels a second. */
    private static final float SPEED = 34;
    private static final int HURRY = 5, ROW = 11, GUTTER = 8;
    /** The strip with the buttons, which the names stay out of. */
    private static final int BAR = 32;

    private final @Nullable Screen parent;
    private final boolean saved;
    private final Roll roll;
    private final List<Drawn> drawn = new ArrayList<>();
    private int tall;
    /** Seconds of the credits gone by. Runs faster while Space is held. */
    private float at;
    private long last;
    private boolean hurry;

    /** One line of text. @param side -1 ends left of the middle, 0 is centred, 1 begins right of it */
    private record Drawn(FormattedCharSequence text, int y, int side, int colour) {}

    /** @param parent where they lead back to, or null for the world */
    public CreditsScreen(@Nullable Screen parent, boolean saved) {
        super(Component.translatable("killclaude.menu.credits"));
        this.parent = parent;
        this.saved = saved;
        roll = read();
    }

    private Roll read() {
        Minecraft mc = Minecraft.getInstance();
        List<String> players = mc.getConnection() == null ? List.of() : mc.getConnection().getOnlinePlayers().stream().map(PlayerInfo::getProfile).map(p -> p.getName()).sorted().toList();
        try (BufferedReader file = mc.getResourceManager().openAsReader(KcIds.id(Roll.FILE))) {
            return Roll.read(file.lines().toList(), saved, players);
        } catch (IOException | IllegalArgumentException e) {
            // A resource pack's, perhaps. Nobody should be stuck because of the credits.
            KillClaude.LOGGER.error("[credits] can't read them", e);
            return new Roll(List.of(), List.of());
        }
    }

    @Override
    protected void init() {
        layOut();
        addRenderableWidget(Button.builder(Component.translatable("killclaude.credits.skip"), b -> onClose()).bounds(width - 66, height - 26, 60, 20).build());
        if (parent != null) {
            addRenderableWidget(Button.builder(Component.translatable("killclaude.credits.minecraft"), b -> minecraft.setScreen(new CreditsAndAttributionScreen(this)))
                    .bounds(6, height - 26, 110, 20).build());
        }
        last = Util.getMillis();
    }

    /** No button is chosen beforehand: Space is for hurrying. */
    @Override
    protected void setInitialFocus() {}

    @Override
    public void added() {
        // Before init, so the screen has no game of its own yet. On the menu its music goes on.
        if (Minecraft.getInstance().level != null) GameMusic.credits(true);
    }

    @Override
    public void removed() {
        GameMusic.credits(false);
    }

    private void layOut() {
        drawn.clear();
        int half = width / 2 - GUTTER - 6, wide = Math.min(width - 40, 360), y = LOGO_H + 24;
        for (Roll.Line line : roll.lines()) {
            switch (line) {
                case Roll.Gap gap -> y += ROW;
                case Roll.Heading heading -> {
                    y += ROW;
                    y = text(Fonts.display(heading.text()), y, 0, wide, Ui.CLAY) + 4;
                }
                case Roll.Note note -> y = text(Component.literal(note.text()), y, 0, wide, Ui.OAT);
                case Roll.Job job -> {
                    int left = text(Fonts.small(job.role()), y, -1, half, Ui.OAT_DARK), right = y;
                    for (String name : job.names()) right = text(Component.literal(name), right, 1, half, Roll.isClaude(name) ? Ui.CLAY_LIGHT : Ui.IVORY);
                    y = Math.max(left, right) + 3;
                }
            }
        }
        y = text(Fonts.small(Component.translatable("killclaude.menu.legal")), y + 2 * ROW, 0, wide, Ui.PLATE);
        tall = y;
    }

    /** @return where the next line goes */
    private int text(Component text, int y, int side, int wide, int colour) {
        for (FormattedCharSequence line : font.split(text, wide)) {
            drawn.add(new Drawn(line, y, side, colour));
            y += ROW;
        }
        return y;
    }

    // ---- Keys -----------------------------------------------------------------------------------

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == InputConstants.KEY_SPACE) {
            hurry = true;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == InputConstants.KEY_SPACE) hurry = false;
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- Drawing --------------------------------------------------------------------------------

    private float cards() {
        return FADE + roll.cards().size() * CARD;
    }

    /** Seconds from the first card to the end. */
    private float length() {
        return cards() + (height - BAR + tall) / SPEED + REST;
    }

    @Override
    public void tick() {
        // A moment after the last line has gone.
        if (at >= length()) onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null) renderPanorama(g, partialTick);
        g.fill(0, 0, width, height, (int) (0xE6 * Mth.clamp(at / FADE, 0, 1)) << 24 | 0x0B0A12);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        // A hitch must not swallow half the names.
        at += Math.min(now - last, 100) / 1000f * (hurry ? HURRY : 1);
        last = now;
        renderBackground(g, mouseX, mouseY, partialTick);
        RenderSystem.enableBlend();
        if (at < cards()) card(g, at - FADE);
        else names(g, (at - cards()) * SPEED);
        renderables.forEach(r -> r.render(g, mouseX, mouseY, partialTick));
        Component hint = Fonts.small(Component.translatable("killclaude.credits.hurry", KeyCaps.of(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_SPACE))));
        g.drawString(font, hint, width - 72 - font.width(hint), height - 21, Ui.PLATE);
    }

    private void card(GuiGraphics g, float time) {
        if (time < 0) return;
        int i = (int) (time / CARD);
        float into = time - i * CARD, shown = Mth.clamp(Math.min(into, CARD - into) / CARD_FADE, 0, 1);
        int alpha = (int) (shown * 255);
        // Minecraft draws text that is nearly clear as if it were solid.
        if (i >= roll.cards().size() || alpha < 8) return;
        String words = roll.cards().get(i);
        // The one in capitals is the title, so it is the big one.
        boolean big = words.equals(words.toUpperCase(java.util.Locale.ROOT));
        Component text = big ? Fonts.display(words) : Component.literal(words);
        float size = Math.min(big ? 4 : 2, (width - 40f) / font.width(text));
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, -font.width(text) / 2, -4, alpha << 24 | Ui.IVORY & 0xFFFFFF);
        g.pose().popPose();
    }

    private void names(GuiGraphics g, float gone) {
        float top = Ui.snap(height - BAR - gone);
        g.enableScissor(0, 0, width, height - BAR);
        g.pose().pushPose();
        g.pose().translate(width / 2f, top, 0);
        g.blit(saved ? LOGO_AFTER : LOGO_BEFORE, -LOGO_W / 2, 0, LOGO_W, LOGO_H, 0, 0, 2 * LOGO_W, 2 * LOGO_H, 2 * LOGO_W, 2 * LOGO_H);
        for (Drawn line : drawn) {
            if (top + line.y() < -ROW || top + line.y() > height) continue;
            int wide = font.width(line.text());
            g.drawString(font, line.text(), line.side() == 0 ? -wide / 2 : line.side() < 0 ? -GUTTER - wide : GUTTER, line.y(), line.colour());
        }
        g.pose().popPose();
        g.disableScissor();
    }

    /** For the robot. */
    public void jump(float seconds) {
        at = seconds;
    }
}
