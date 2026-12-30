package com.killclaude.world.hub.bench;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What stands on the workbench, from left to right. The first five are turned step by step, the levers after them are up or down, and the last one puts
 * everything back. Between them stands the big one, which opens the HUD's layout. */
public enum Dial implements StringRepresentable {
    VOLUME, MUSIC, VIEW, MOUSE, DISTANCE,
    /** Not an option of Minecraft's: it opens the HUD's layout ({@code client/hud/HudLayoutScreen}). A block of its own, {@code Bench.HUD}. */
    HUD, BOBBING, SUBTITLES, FULLSCREEN,
    /** Pulled twice, it sets everything on the bench as the game starts with it ({@code client/FirstOptions}). */
    RESET;

    public boolean lever() {
        return ordinal() >= BOBBING.ordinal();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
