package com.killclaude.world.hub.bench;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What stands on the workbench, from left to right. The first five are turned step by step, the levers after them are up or down, and the last one opens a menu.
 * Between them stands the temperature, which is how hard the next run is: one for everybody, and only the host turns it. */
public enum Dial implements StringRepresentable {
    VOLUME, MUSIC, VIEW, MOUSE, DISTANCE, TEMPERATURE, BOBBING, SUBTITLES, FULLSCREEN,
    /** Not an option of Minecraft's: pulling it opens the HUD's layout ({@code client/hud/HudLayoutScreen}). */
    HUD;

    public boolean lever() {
        return ordinal() >= BOBBING.ordinal();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
