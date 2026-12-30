package com.killclaude.client.hud;

import com.killclaude.KcIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * The four kinds of letters our UI is written in (HUD_AND_UI §1a). Body text is Minecraft's own font and needs nothing; the other
 * three are fonts of ours ({@code assets/killclaude/font}), put on a text with one of these. A letter one of them lacks is drawn in
 * Minecraft's, so every language still shows.
 *
 * <p>All three stand on the same line as Minecraft's font, so one may follow another in a row. The width of a text is asked as
 * before: {@code font.width(component)} knows which font the text is in.
 */
public final class Fonts {
    private Fonts() {}

    /** Headings and names: capitals only, five pixels high, two-pixel strokes. Never together with bold. */
    public static final ResourceLocation DISPLAY = KcIds.id("display");
    /** Chat, numbers, labels, hints: five pixels high where Minecraft's is seven, and about a quarter narrower. */
    public static final ResourceLocation SMALL = KcIds.id("small");
    /** What Claude says, and nobody else. */
    public static final ResourceLocation VOICE = KcIds.id("voice");

    /** How far apart rows of {@link #SMALL} stand, where Minecraft's stand 9 apart. */
    public static final int SMALL_LINE = 7;
    /** How far above its row a line of {@link #SMALL} is drawn: its capitals begin two pixels under where it is drawn. */
    public static final int SMALL_RISE = 2;

    public static final Style DISPLAY_STYLE = Style.EMPTY.withFont(DISPLAY), SMALL_STYLE = Style.EMPTY.withFont(SMALL), VOICE_STYLE = Style.EMPTY.withFont(VOICE);

    public static MutableComponent display(Component text) {
        return in(DISPLAY_STYLE, text);
    }

    public static MutableComponent display(String text) {
        return Component.literal(text).withStyle(DISPLAY_STYLE);
    }

    public static MutableComponent small(Component text) {
        return in(SMALL_STYLE, text);
    }

    public static MutableComponent small(String text) {
        return Component.literal(text).withStyle(SMALL_STYLE);
    }

    public static MutableComponent voice(Component text) {
        return in(VOICE_STYLE, text);
    }

    public static MutableComponent voice(String text) {
        return Component.literal(text).withStyle(VOICE_STYLE);
    }

    /** The text itself is left as it was: whatever in it names no font of its own takes this one. */
    private static MutableComponent in(Style style, Component text) {
        return Component.empty().withStyle(style).append(text);
    }
}
