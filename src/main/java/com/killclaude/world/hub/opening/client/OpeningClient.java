package com.killclaude.world.hub.opening.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.world.hub.opening.Opening;
import com.killclaude.world.hub.opening.Seen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Shows Claude's letter: before the first game, and again from the playground. Client thread only. */
public final class OpeningClient {
    private OpeningClient() {}

    public static void init() {
        LessonClient.init();
        Opening.onLetter = payload -> Minecraft.getInstance().setScreen(new LetterScreen(null, () -> Minecraft.getInstance().setScreen(null)));
    }

    /**
     * Before a game is opened from the main menu. Nobody who has met him gets the letter, and nobody who has saved him.
     *
     * @param open what the button was going to do; the letter does it when it is answered
     */
    public static void before(boolean saved, Runnable open) {
        Minecraft mc = Minecraft.getInstance();
        Screen menu = mc.screen;
        if (Opening.OFF || saved || MyProfile.get(Seen.PART).met()) open.run();
        else mc.setScreen(new LetterScreen(menu, open));
    }
}
