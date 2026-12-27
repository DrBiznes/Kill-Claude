package com.killclaude.world.hub.bench;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What stands on the workbench, from left to right. The first five are turned step by step, the others are up or down. */
public enum Dial implements StringRepresentable {
    VOLUME, MUSIC, VIEW, MOUSE, DISTANCE, BOBBING, SUBTITLES, FULLSCREEN;

    public boolean lever() {
        return ordinal() >= BOBBING.ordinal();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
