package com.killclaude.camera.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import io.github.leawind.perspectiveapi.api.PerspectiveAPI;
import io.github.leawind.perspectiveapi.api.PerspectiveBehavior;
import io.github.leawind.perspectiveapi.api.PerspectiveContext;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** Plays the {@link Film}s, one at a time (docs/CAMERA.md §4). */
final class Projector implements PerspectiveBehavior {
    static final String ID = KcIds.id("film").toString();
    static final Projector INSTANCE = new Projector();

    /** A film whose boss never turned up is forgotten. */
    private static final int WAIT_TICKS = 15;
    private static final double SKIP_FROM = 0.25, BAR = 0.09, BAR_SECONDS = 0.35;

    private static @Nullable Film waiting, playing;
    private static int waited;
    private static @Nullable View from;
    private static double time;
    private static long last;
    private static boolean skipped;

    static void play(Film film) {
        if (waiting != null) waiting.ended(Minecraft.getInstance());
        waiting = film;
        waited = 0;
        tick(Minecraft.getInstance());
    }

    static @Nullable Film playing() {
        return playing;
    }

    static boolean locked() {
        return playing != null && playing.locks();
    }

    static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (playing != null) playing.ended(mc);
        if (waiting != null) waiting.ended(mc);
        playing = waiting = null;
        from = null;
    }

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.isDeadOrDying() || player.isSpectator() && playing != null) {
            stop();
            return;
        }
        if (waiting != null) {
            if (waiting.ready(mc)) {
                start(mc, waiting);
                waiting = null;
            } else if (++waited > WAIT_TICKS) {
                waiting.ended(mc);
                waiting = null;
            }
        }
        // Over, and also if nothing is drawn for a while.
        if (playing != null && time >= playing.length() && !playing.holds(mc)) stop();
    }

    private static void start(Minecraft mc, Film film) {
        if (playing != null) playing.ended(mc);
        PerspectiveState now = PerspectiveAPI.getPreviousCameraState();
        from = now == null ? null : View.of(now);
        playing = film;
        time = 0;
        last = System.nanoTime();
        skipped = false;
        while (mc.options.keyJump.consumeClick()) ;
    }

    static void skip() {
        if (playing == null || !playing.skippable() || time < SKIP_FROM || !playing.skip(Minecraft.getInstance())) return;
        cut();
    }

    /** Ends it at once and lets the view find its way back. */
    static void cut() {
        if (playing == null) return;
        stop();
        skipped = true;
    }

    /** It starts from where the camera is. */
    @Override
    public boolean allowTransitionIn() {
        return false;
    }

    /** And ends where the camera goes on, unless somebody has had enough. */
    @Override
    public boolean allowTransitionOut() {
        return skipped;
    }

    @Override
    public void computeCameraState(PerspectiveState.Mutable state, PerspectiveContext context) {
        Film film = playing;
        if (film == null) return;
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        if (!mc.isPaused()) time += Mth.clamp((now - last) / 1e9, 0, 0.1);
        last = now;
        View live = live(View.of(state), context.cameraEntity(), context.partialTicks());
        if (from == null) from = live;
        film.shoot(time, from, live, context.partialTicks()).write(state);
    }

    /** What the player would see without the film. The game's own camera stands behind them while it runs. */
    private static View live(View behind, Entity entity, float partialTick) {
        if (ShoulderView.INSTANCE.wanted()) return ShoulderView.INSTANCE.place(behind, entity, partialTick);
        return VanillaView.INSTANCE.type() == CameraType.FIRST_PERSON ? behind.at(entity.getEyePosition(partialTick)) : behind;
    }

    static void bars(GuiGraphics g) {
        Film film = playing;
        if (film == null || !film.bars()) {
            BossCard.draw(g);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        double in = View.ease(Math.min(time, film.holds(mc) ? time : film.length() - time) / BAR_SECONDS);
        int high = (int) Math.round(g.guiHeight() * BAR * in);
        if (high <= 0) return;
        g.fill(0, 0, g.guiWidth(), high, 0xFF000000);
        g.fill(0, g.guiHeight() - high, g.guiWidth(), g.guiHeight(), 0xFF000000);
        BossCard.draw(g);
        if (!film.skippable() || in < 1) return;
        Component skip = Fonts.small(film.hint(mc));
        g.drawString(mc.font, skip, g.guiWidth() - mc.font.width(skip) - 8, g.guiHeight() - high / 2 - 5, 0xFF8C8880, false);
    }
}
