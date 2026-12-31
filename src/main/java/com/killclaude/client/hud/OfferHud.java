package com.killclaude.client.hud;

import com.killclaude.net.OfferAnswerPayload;
import com.killclaude.net.OfferPayload;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * What Claude offers, at the left edge with a key for yes and one for no (HUD_AND_UI §2o). The note still floats in the world and can
 * still be used or answered in the chat; this is for whoever is in the middle of something. It runs out with the note.
 */
public final class OfferHud {
    private OfferHud() {}

    static final int WIDTH = 150, HEIGHT = 66;
    private static final int GOLD = 0xFFFFC83D;

    /** Ours, against the rule of no keys of our own in a run: james asked for these two (playtest of 28 Dec). */
    public static final KeyMapping ACCEPT = new KeyMapping("key.killclaude.offer.accept", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_Y, "key.categories.killclaude");
    public static final KeyMapping DECLINE = new KeyMapping("key.killclaude.offer.decline", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_N, "key.categories.killclaude");

    private static @Nullable OfferPayload offer;
    private static long heard, answered;

    static void accept(OfferPayload payload) {
        boolean fresh = offer == null && payload.open();
        offer = payload.open() ? payload : null;
        heard = Util.getMillis();
        if (fresh) {
            answered = 0;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f, 0.8f));
        }
    }

    static void reset() {
        offer = null;
    }

    /** For pictures and the playground: an offer nobody made. */
    public static void pretend(@Nullable OfferPayload payload) {
        accept(payload == null ? OfferPayload.NONE : payload);
    }

    public static boolean open() {
        return offer != null;
    }

    /** Not through the key's own clicks: another binding may share the key (Ready in the hub does), and only one of them would hear of it. */
    static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (offer == null || event.getAction() != GLFW.GLFW_PRESS || mc.screen != null || mc.player == null) return;
        InputConstants.Key key = InputConstants.getKey(event.getKey(), event.getScanCode());
        boolean yes = ACCEPT.isActiveAndMatches(key), no = DECLINE.isActiveAndMatches(key);
        if (yes == no) return;
        PacketDistributor.sendToServer(new OfferAnswerPayload(yes));
        answered = Util.getMillis();
        // The server takes it away, or says why not.
        mc.getSoundManager().play(SimpleSoundInstance.forUI(yes ? SoundEvents.BOOK_PUT : SoundEvents.UI_BUTTON_CLICK.value(), 1, 0.7f));
    }

    static void render(GuiGraphics g, Minecraft mc) {
        if (offer == null) return;
        long now = Util.getMillis();
        // The server went quiet without a last word: the run is over.
        if (now - heard > 3000) {
            offer = null;
            return;
        }
        Font font = mc.font;
        // Never past the middle: that is the fight's.
        final int WIDTH = Math.min(OfferHud.WIDTH, g.guiWidth() / 2 - 12);
        int x = 6, y = g.guiHeight() / 2 - OfferHud.HEIGHT / 2;
        float left = Math.max(0, offer.left() - (now - heard) / 50f), share = offer.total() <= 0 ? 0 : left / offer.total();
        boolean hurry = left < 200;
        List<FormattedCharSequence> rows = font.split(Fonts.voice(offer.body()), WIDTH - 10);
        // A long name can make a fourth or fifth row of his hand: the box grows down for them.
        final int lines = Math.min(5, rows.size()), HEIGHT = OfferHud.HEIGHT + Math.max(0, lines - 3) * 10;
        Ui.panel(g, x, y, WIDTH, HEIGHT, hurry && now / 250 % 2 == 0 ? Ui.RED : GOLD);
        Ui.star(g, x + 5, y + 5, 3, GOLD);
        Ui.fitted(g, font, Fonts.display(offer.head()), x + 16, y + 4, WIDTH - 22, 1, GOLD, false);
        for (int i = 0; i < lines; i++) g.drawString(font, rows.get(i), x + 5, y + 15 + i * 10, Ui.IVORY, false);
        Ui.line(g, x + 5, y + HEIGHT - 20, WIDTH - 10, 2, share, hurry ? Ui.RED : GOLD, Ui.SLATE_3);
        if (now - answered < 1500) {
            Ui.thinking(g, x + 5, y + HEIGHT - 13, Ui.CLAY);
            return;
        }
        int at = key(g, font, ACCEPT, Component.translatable("killclaude.offer.accept"), x + 5, y + HEIGHT - 15, Ui.HEALTH);
        key(g, font, DECLINE, Component.translatable("killclaude.offer.decline"), at + 8, y + HEIGHT - 15, Ui.RED);
        if (offer.need() > 0) {
            Component said = Fonts.small(offer.said() + "/" + offer.need());
            g.drawString(font, said, x + WIDTH - 5 - font.width(said), y + HEIGHT - 13, Ui.OAT, false);
        }
    }

    /** A key's cap and what it does. @return where it ends */
    private static int key(GuiGraphics g, Font font, KeyMapping key, Component does, int x, int y, int colour) {
        // A key that has no cap is a bare name, in the colour of its answer.
        Component name = Fonts.small(KeyCaps.of(key));
        int w = font.width(name);
        g.drawString(font, name, x, y + 1, colour, false);
        return g.drawString(font, Fonts.small(does), x + w + 3, y + 1, Ui.IVORY, false);
    }
}
