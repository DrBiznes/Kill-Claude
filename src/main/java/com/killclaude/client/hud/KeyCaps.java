package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.items.ItemText;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.KeybindResolver;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * Keys and mouse buttons as pictures in a line of text (docs/HUD_AND_UI.md §1b). A prompt names a button with {@link #of}, and common
 * code with {@code Component.keybind("key.use")}, which every client draws as the cap of its own binding. A key we have no picture of
 * is written by its name.
 */
public final class KeyCaps {
    private KeyCaps() {}

    private static final Style STYLE = Style.EMPTY.withFont(KcIds.id("keys")).withColor(0xFFFFFF).withBold(false).withItalic(false)
            .withUnderlined(false).withStrikethrough(false);
    private static final int FIRST = 0xE000;

    /** In the order of the sheet: {@code art/gui/keycaps.py} draws them. */
    private static final List<String> NAMES = List.of(
            "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z",
            "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12",
            "SHIFT", "CTRL", "ALT", "SPACE", "TAB", "ESC", "ENTER", "CAPS", "BKSP", "DEL", "INS", "HOME", "END", "PGUP", "PGDN",
            "↑", "↓", "←", "→", "MOUSE_LEFT", "MOUSE_RIGHT", "MOUSE_MIDDLE", "MOUSE_4", "MOUSE_5");

    /**
     * Buttons in a line that the server handles as plain words, such as a hint Claude says: written "[use]", "[attack]" or "[sneak]"
     * and swapped for this player's cap where the line is shown. The character stands in our own fonts, in the colour of the line.
     */
    public static String fill(String line) {
        if (line.indexOf('[') < 0) return line;
        var options = Minecraft.getInstance().options;
        return line.replace("[use]", plain(options.keyUse)).replace("[attack]", plain(options.keyAttack)).replace("[sneak]", plain(options.keyShift));
    }

    /** The same for a whole message, whose colours and clicks stay as they were. */
    public static Component fill(Component message) {
        String all = message.getString();
        if (fill(all).equals(all)) return message;
        MutableComponent out = Component.empty();
        message.visit((style, part) -> {
            out.append(Component.literal(fill(part)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    /**
     * A line that was turned into a plain string, for a speech bubble drawn letter by letter: the cap characters in it get the caps'
     * font again, which Minecraft's own does not hold, and everything else the style given.
     */
    public static Component glyphs(String line, Style base) {
        MutableComponent out = Component.empty();
        int from = 0;
        for (int i = 0; i < line.length(); i++) {
            int at = line.charAt(i) - FIRST;
            if (at < 0 || at >= NAMES.size()) continue;
            if (i > from) out.append(Component.literal(line.substring(from, i)).withStyle(base));
            out.append(glyph(at));
            from = i + 1;
        }
        if (from < line.length()) out.append(Component.literal(line.substring(from)).withStyle(base));
        return out;
    }

    private static String plain(KeyMapping key) {
        return of(key).getString();
    }

    /** Once, on the client: keybinds in any text, and the LMB, RMB, SNEAK and JUMP of item texts, are drawn as caps. */
    public static void init() {
        KeybindResolver.setKeyResolver(name -> {
            var plain = KeyMapping.createNameSupplier(name);
            return () -> {
                for (KeyMapping key : Minecraft.getInstance().options.keyMappings) if (key.getName().equals(name)) return of(key);
                return plain.get();
            };
        });
        ItemText.button = word -> {
            var options = Minecraft.getInstance().options;
            return of(switch (word) {
                case "LMB" -> options.keyAttack;
                case "SNEAK" -> options.keyShift;
                case "JUMP" -> options.keyJump;
                default -> options.keyUse;
            });
        };
    }

    /** The cap of whatever the player has this bound to. */
    public static Component of(KeyMapping key) {
        // Unbound, or with Ctrl or the like held: no one cap says that.
        if (key.isUnbound() || key.getKeyModifier() != KeyModifier.NONE) return key.getTranslatedKeyMessage();
        return of(key.getKey());
    }

    public static Component of(InputConstants.Key key) {
        int at = NAMES.indexOf(name(key));
        return at < 0 ? key.getDisplayName() : glyph(at);
    }

    private static MutableComponent glyph(int at) {
        return Component.literal(String.valueOf((char) (FIRST + at))).withStyle(STYLE);
    }

    private static String name(InputConstants.Key key) {
        int code = key.getValue();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return switch (code) {
                case 0 -> "MOUSE_LEFT";
                case 1 -> "MOUSE_RIGHT";
                case 2 -> "MOUSE_MIDDLE";
                case 3 -> "MOUSE_4";
                case 4 -> "MOUSE_5";
                default -> "";
            };
        }
        if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F12) return "F" + (code - GLFW.GLFW_KEY_F1 + 1);
        return switch (code) {
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> "SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL -> "CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT -> "ALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_ESCAPE -> "ESC";
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS";
            case GLFW.GLFW_KEY_BACKSPACE -> "BKSP";
            case GLFW.GLFW_KEY_DELETE -> "DEL";
            case GLFW.GLFW_KEY_INSERT -> "INS";
            case GLFW.GLFW_KEY_HOME -> "HOME";
            case GLFW.GLFW_KEY_END -> "END";
            case GLFW.GLFW_KEY_PAGE_UP -> "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PGDN";
            case GLFW.GLFW_KEY_UP -> "↑";
            case GLFW.GLFW_KEY_DOWN -> "↓";
            case GLFW.GLFW_KEY_LEFT -> "←";
            case GLFW.GLFW_KEY_RIGHT -> "→";
            // Letters go by what is printed on this player's keyboard, not by where the key sits on an American one.
            default -> code >= GLFW.GLFW_KEY_KP_0 && code <= GLFW.GLFW_KEY_KP_EQUAL ? "" : key.getDisplayName().getString().toUpperCase(Locale.ROOT);
        };
    }
}
