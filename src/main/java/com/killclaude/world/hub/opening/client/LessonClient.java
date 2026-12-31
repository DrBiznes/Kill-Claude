package com.killclaude.world.hub.opening.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.world.hub.opening.Lesson;
import com.killclaude.world.hub.opening.Lesson.Step;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** The three steps of the {@link Lesson}, at the foot of the inventory's list. Client thread only. */
public final class LessonClient {
    private LessonClient() {}

    private static final int ROW = 10, GAP = 3, HEAD = 16;
    /** How long the three ticks stay after the last one. */
    private static final long BYE_MS = 2500;

    private static int done = -1;
    private static long finished;

    static void init() {
        Lesson.onState = state -> {
            if (state.done() == Lesson.ALL && done != Lesson.ALL) finished = Util.getMillis();
            done = state.done();
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> done = -1);
    }

    private static boolean shown() {
        return done >= 0 && (done != Lesson.ALL || Util.getMillis() - finished < BYE_MS);
    }

    /** The inventory saw it happen. */
    public static void did(Step step) {
        if (done < 0 || Lesson.has(done, step)) return;
        // At once: the answer only says the same.
        done |= 1 << step.ordinal();
        if (done == Lesson.ALL) finished = Util.getMillis();
        PacketDistributor.sendToServer(new Lesson.Did(step.ordinal()));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(done == Lesson.ALL ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f, 0.4f));
    }

    /** @param bottom where it ends. It is drawn from there up, if there is room below {@code top} */
    public static void render(GuiGraphics g, int left, int right, int top, int bottom) {
        if (!shown()) return;
        Font font = Minecraft.getInstance().font;
        int height = HEAD;
        for (Step step : Step.values()) height += lines(font, step, right - left).size() * ROW + GAP;
        int y = bottom - height;
        if (y < top) return;
        g.fill(left, y, right, y + 1, Ui.SLATE_3);
        Ui.fitted(g, font, Fonts.display(Component.translatable(done == Lesson.ALL ? "killclaude.lesson.done" : "killclaude.lesson.title")), left, y + 5, right - left, 1, Ui.CLAY_LIGHT, false);
        y += HEAD;
        boolean next = true;
        for (Step step : Step.values()) {
            boolean has = Lesson.has(done, step), now = !has && next;
            if (now) {
                next = false;
                Ui.thinking(g, left, y, Ui.CLAY);
            } else {
                Ui.star(g, left, y, has ? 3 : 0, has ? Ui.HEALTH : Ui.PLATE);
            }
            for (FormattedCharSequence line : lines(font, step, right - left)) {
                g.drawString(font, line, left + 11, y, has ? Ui.HEALTH : now ? Ui.IVORY : Ui.PLATE, false);
                y += ROW;
            }
            y += GAP;
        }
    }

    private static List<FormattedCharSequence> lines(Font font, Step step, int width) {
        return font.split(Component.translatable("killclaude.lesson." + step.name().toLowerCase(java.util.Locale.ROOT),
                KeyCaps.of(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT))), width - 11);
    }
}
