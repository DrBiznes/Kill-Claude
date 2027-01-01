package com.killclaude.talk;

import net.minecraft.network.chat.Component;

/**
 * The one way to say a line in a scene where people take turns. Say it, wait as long as {@link #say} answers, and let the next one
 * speak. Nobody has to be hushed: the line before stays up a while, and the client moves it out of the way.
 */
public final class Talk {
    private Talk() {}

    /** A short line has this long at least; a longer one a breath, and a tick for every letter. */
    private static final int LEAST = 50, BREATH = 34;
    /** How long a line is still up after the next one has begun. */
    public static final int LINGERS = 60;

    /** How long a line has for itself, in ticks: written, and read once. */
    public static int takes(Component line) {
        return Math.max(LEAST, BREATH + line.getString().length());
    }

    /** @return ticks until the next one may speak */
    public static int say(Speaker who, Component line) {
        int takes = takes(line);
        who.say(line, takes + LINGERS);
        return takes;
    }
}
