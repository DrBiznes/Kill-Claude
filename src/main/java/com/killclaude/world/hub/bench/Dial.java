package com.killclaude.world.hub.bench;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What stands on the workbench, from left to right. The first five are turned step by step, the last three are up or down.
 * Between them stands the temperature, which is how hard the next run is: one for everybody, and only the host turns it. */
public enum Dial implements StringRepresentable {
    VOLUME, MUSIC, VIEW, MOUSE, DISTANCE, TEMPERATURE, BOBBING, SUBTITLES, FULLSCREEN;

    public boolean lever() {
        return ordinal() >= BOBBING.ordinal();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
