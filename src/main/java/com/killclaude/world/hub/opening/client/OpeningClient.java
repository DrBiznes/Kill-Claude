package com.killclaude.world.hub.opening.client;

import com.killclaude.client.hud.HudState;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.world.hub.opening.Errand;
import com.killclaude.world.hub.opening.Opening;
import com.killclaude.world.hub.opening.Seen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** Shows Claude's message: over the hub before the first pick of a class, and again from the playground. Client thread only. */
public final class OpeningClient {
    private OpeningClient() {}

    /** Whether it was answered in this game, for whoever hasn't met him yet. */
    private static boolean read;

    private static Errand errand = Errand.NONE;

    /** What this player has to do next on the first walk. */
    public static Errand errand() {
        return errand;
    }

    /** Whether the first walk's prompts are up: an errand of it, or the practice chest's card. */
    public static boolean teaching() {
        return errand != Errand.NONE || PracticeCard.done() >= 0;
    }

    public static void init() {
        PracticeCard.init();
        GoalCard.init();
        FirstCard.init();
        Opening.onGoal = payload -> GoalCard.show();
        Opening.onNext = payload -> {
            Errand[] all = Errand.values();
            errand = payload.errand() >= 0 && payload.errand() < all.length ? all[payload.errand()] : Errand.NONE;
            HudState.errand(errand == Errand.NONE ? null : Component.translatable(errand.key()));
        };
        Opening.onMessage = payload -> Minecraft.getInstance().setScreen(new MessageScreen(() -> Minecraft.getInstance().setScreen(null)));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            read = false;
            errand = Errand.NONE;
            HudState.errand(null);
        });
    }

    /**
     * Before the classes, the first time. Nobody who has met him gets the message, and nobody who has saved him.
     *
     * @return what to show first, or null
     */
    public static @Nullable Screen before(boolean saved) {
        if (Opening.OFF || saved || read || MyProfile.get(Seen.PART).met()) return null;
        return new MessageScreen(() -> {
            read = true;
            Minecraft.getInstance().setScreen(null);
        });
    }

    /** Whether it is up. */
    public static boolean showing() {
        return Minecraft.getInstance().screen instanceof MessageScreen;
    }
}
