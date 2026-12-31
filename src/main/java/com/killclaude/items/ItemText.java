package com.killclaude.items;

import com.killclaude.combat.gun.GunBuilds;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * How an item's text reads (docs/COMBAT_AND_ITEMS.md §3b): numbers in bold white, and every effect always in its own colour. The
 * language files hold plain text; this finds what matters in it, so a new item looks like all the others by itself.
 */
public final class ItemText {
    private ItemText() {}

    public static final int BLEED = 0xF0525A, FIRE = 0xFF9A3D, COLD = 0x7FD0FF, CRIT = 0xFFD23A, LUCK = 0x9BE15D, HEAL = 0xFF9EB5, GOLD = 0xFFC83D;
    /** A button a line is about: "LMB", "RMB", "SNEAK" or "JUMP". A client draws its cap instead ({@code client/hud/KeyCaps}). */
    public static Function<String, Component> button = word -> Component.literal(word).withStyle(Style.EMPTY.withBold(true).withColor(ItemText.BUTTON));
    /** The mouse button a line is about: the first thing to find on a weapon. */
    public static final int BUTTON = 0xF0A283;

    /** A pattern group for each effect, in the order of {@link #COLOURS}; what is left is a number, with what it counts. */
    private static final Pattern MATTERS = Pattern.compile("\\b(?:(bleed(?:s|ing)?)|(on fire|wall of fire|fireballs?|burn(?:s|ing)?)"
            + "|(slow(?:s|ed)?|chill(?:s|ed)?|freez(?:e|es|ing)|frozen)|(crits?)|(luck)|(heals?|healing)|(golden hearts?)|(LMB|RMB|SNEAK|JUMP))\\b"
            + "|(?<![\\w.])[+-]?\\d+(?:\\.\\d+)?(?:%|st|nd|rd|th)?(?: (?:seconds?|hearts?|damage|chance|blocks?|charges?|drinks?|copies)\\b)?");
    private static final int[] COLOURS = {BLEED, FIRE, COLD, CRIT, LUCK, HEAL, GOLD, BUTTON};

    /** A line of the language file with what matters in it standing out. The rest keeps the colour of whatever it is drawn in. */
    public static MutableComponent line(String key, Object... args) {
        return line(Component.translatable(key, args));
    }

    public static MutableComponent line(Component text) {
        String all = text.getString();
        MutableComponent out = Component.empty().withStyle(text.getStyle());
        Matcher found = MATTERS.matcher(all);
        int done = 0;
        while (found.find()) {
            if (found.start() > done) out.append(all.substring(done, found.start()));
            int colour = 0xFFFFFF;
            for (int i = 0; i < COLOURS.length; i++) if (found.group(i + 1) != null) colour = COLOURS[i];
            out.append(colour == BUTTON ? button.apply(found.group()) : Component.literal(found.group()).withStyle(Style.EMPTY.withBold(true).withColor(colour)));
            done = found.end();
        }
        return done < all.length() ? out.append(all.substring(done)) : out;
    }

    /** What an item's lines are filed under. Guns are all the same few items, so theirs are under the build's name. */
    private static String key(ItemStack stack) {
        String build = GunBuilds.buildId(stack);
        return build != null ? "killclaude.gun." + build : stack.getDescriptionId();
    }

    /** What it does, in one sentence short enough for the middle of a fight, or null if nobody has written it. */
    public static @Nullable Component brief(ItemStack stack) {
        String key = key(stack);
        for (String line : new String[] {key + ".desc", key + ".lore"}) if (Language.getInstance().has(line)) return line(line);
        return null;
    }

    /** The same sentence, and under it the details for whoever has the time. */
    public static void describe(ItemStack stack, List<Component> lines) {
        add(lines, key(stack) + ".desc");
        add(lines, key(stack) + ".more");
    }

    /** Adds the line in the grey of a tooltip, if there is one. */
    public static void add(List<Component> lines, String key) {
        if (Language.getInstance().has(key)) lines.add(line(key).withStyle(ChatFormatting.GRAY));
    }
}
