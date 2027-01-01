package com.killclaude.world.hub.gate.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.rooms.content.hub.HubGate;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.opening.Errand;
import com.killclaude.world.hub.opening.client.OpeningClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The screen of Claude's inbox beside the gate (docs/HUB.md §3a), where the mail tubes end: one message after another comes in, he thinks
 * about it and his answer is written out. Everybody sees the same one, because it follows the world's clock. Where things are slightly
 * off, now and then somebody else answers first, with a gray star.
 *
 * <p>A new player reads their own next errand there instead, until the opening is over ({@code inbox.pin.<errand>}). From further off
 * than its writing can be read, it is his star alone.
 *
 * <p>What is asked and answered are {@code killclaude.inbox.<n>.ask} and {@code .reply} in hub_gate.json, n from 1 with no gap, and
 * {@code killclaude.inbox.wrong.<n>} the same for the gray ones.
 */
public final class Inbox {
    private Inbox() {}

    private static final String BASE = "killclaude.inbox.";
    /** Ticks for one message: it comes in, he thinks, he answers, it stays to be read. */
    static final int EACH = 300;
    private static final int ARRIVES = 12, THINKS = 50;
    /** Letters of his answer a tick. */
    private static final double WRITES = 1.1;
    /** Every so many messages, in the first hub, the answer isn't his. */
    private static final int WRONG_EVERY = 6;
    /** From how far it is drawn at all, and from how far with its writing. */
    private static final double SEEN = 120, READ = 32;
    /** A font pixel in blocks: what is asked and answered, and the small writing at top and bottom. */
    private static final double BIG = 0.036, SMALL = 0.024;
    /** The longest line of a bubble, in font pixels. */
    private static final int WRAP = 196;
    private static final double LAYER = 0.004, LAYER_MOST = 0.04;
    /** One cell of the star that is all there is to see from far off. */
    private static final double FAR_CELL = 0.4;
    private static final String[] STAR = {"...#...", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "...#..."};
    private static final int GRAY = Ui.PLATE, BAR = Ui.SLATE_2, BUBBLE = Ui.SLATE_3;

    /** How many of each there are, counted when first asked. */
    private static int count = -1, wrongCount;

    /** What is on it now. */
    public record Showing(String key, boolean wrong, int tick) {}

    /** For the robots too. */
    public static Showing showing(long gameTime, boolean firstHub) {
        if (count < 0) {
            count = count("");
            wrongCount = count("wrong.");
        }
        long turn = Math.floorDiv(gameTime, EACH);
        int tick = (int) Math.floorMod(gameTime, EACH);
        if (firstHub && wrongCount > 0 && turn % WRONG_EVERY == WRONG_EVERY - 1) return new Showing(BASE + "wrong." + (Math.floorMod(turn / WRONG_EVERY, wrongCount) + 1), true, tick);
        // Not in the order they are written down in, and each of them once before any comes again.
        return new Showing(BASE + (count == 0 ? 1 : Math.floorMod(turn * step(count), count) + 1), false, tick);
    }

    private static int count(String kind) {
        int n = 0;
        while (I18n.exists(BASE + kind + (n + 1) + ".ask")) n++;
        return n;
    }

    /** A stride that shares no divisor with {@code n}, so that it reaches every one. */
    private static int step(int n) {
        for (int step : new int[] {7, 11, 13, 5, 3}) if (n % step != 0 && step < n) return step;
        return 1;
    }

    static void render(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        HubLayout hub = HubLayout.of(level);
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || hub == null) return;
        Vec3 middle = hub.world(HubGate.SCREEN), camera = event.getCamera().getPosition();
        double w = HubGate.SCREEN_WIDE / 2, h = HubGate.SCREEN_TALL / 2;
        // It faces south, and from behind there is a wall.
        if (camera.z < middle.z || middle.distanceToSqr(camera) > SEEN * SEEN || !event.getFrustum().isVisible(new AABB(middle.x - w, middle.y - h, middle.z - 0.1, middle.x + w, middle.y + h, middle.z + 0.1))) return;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        pose.pushPose();
        // Depth gets coarse with distance: layers a few thousandths apart flicker through each other, so they spread out as you walk off.
        double far = middle.distanceToSqr(camera), gap = Mth.clamp(far / 150_000, LAYER, LAYER_MOST);
        pose.translate(middle.x - camera.x, middle.y - camera.y, middle.z - camera.z + gap);
        boolean firstHub = level.dimension() == hub.dimension(false);
        Errand errand = OpeningClient.errand();
        Showing now = errand == Errand.NONE ? showing(level.getGameTime(), firstHub)
                : new Showing(BASE + "pin." + errand.name().toLowerCase(Locale.ROOT), false, EACH - 1);
        new Screen(now, level.getGameTime() + partial, firstHub, gap, pose, buffers, Minecraft.getInstance().font, new ArrayList<>()).draw(far < READ * READ);
        pose.popPose();
        buffers.endBatch(RenderType.textBackground());
        buffers.endLastBatch();
    }

    private record Screen(Showing now, double time, boolean firstHub, double gap, PoseStack pose, MultiBufferSource buffers, Font font, List<Runnable> writing) {
        void draw(boolean near) {
            VertexConsumer out = buffers.getBuffer(RenderType.textBackground());
            double w = HubGate.SCREEN_WIDE / 2, h = HubGate.SCREEN_TALL / 2, edge = 0.06, top = h - edge, bottom = -h + edge;
            rect(out, -w, -h, w, h, 0, Ui.CLAY);
            rect(out, -w + edge, bottom, w - edge, top, 1, Ui.SLATE);
            if (near) {
                bars(out, w, top, bottom, edge);
                chat(out, w, top);
            } else {
                star(out, -3.5 * FAR_CELL, 3.5 * FAR_CELL, FAR_CELL, 2, Ui.CLAY);
            }
            // Letters come out of another buffer, and asking for that one closes the one for the shapes.
            writing.forEach(Runnable::run);
        }

        /** How far into this message it is, in ticks. */
        private double t() {
            return now.tick + (time - Math.floor(time));
        }

        private void bars(VertexConsumer out, double w, double top, double bottom, double edge) {
            double t = t();
            // The bar at the top: whose this is, and a light that shows for a moment when something comes in.
            rect(out, -w + edge, top - 0.46, w - edge, top, 2, BAR);
            star(out, -w + 0.3, top - 0.09, 0.04, 3, Ui.CLAY);
            text(Fonts.display(Component.translatable(BASE + "title")), -w + 0.72, top - 0.12, BIG, Ui.IVORY, false);
            boolean fresh = t < 60 && (int) (t / 8) % 2 == 0;
            if (t < 60) text(Component.translatable(BASE + "new"), w - 0.2, top - 0.15, SMALL, fresh ? Ui.CLAY_LIGHT : Ui.OAT_DARK, true);
            // The bar at the bottom: how his Keepers are, and how much is still waiting.
            rect(out, -w + edge, bottom, w - edge, bottom + 0.4, 2, BAR);
            boolean blink = (int) (time / 12) % 2 == 0;
            rect(out, -w + 0.22, bottom + 0.14, -w + 0.34, bottom + 0.26, 3, !firstHub ? Ui.HEALTH : blink ? Ui.RED : Ui.SLATE_3);
            text(Component.translatable(BASE + (firstHub ? "keepers.quiet" : "keepers.back")), -w + 0.46, bottom + 0.3, SMALL, firstHub ? Ui.OAT : Ui.HEALTH, false);
            // It only ever goes up. He answers one, and four more have come.
            long waiting = 48_213 + Math.floorDiv((long) time, 37L);
            text(Component.translatable(BASE + "waiting", String.format("%,d", waiting)), w - 0.2, bottom + 0.3, SMALL, Ui.OAT_DARK, true);
        }

        private void chat(VertexConsumer out, double w, double top) {
            double t = t();
            if (t < ARRIVES * 0.4) return;
            // What somebody asked, on the right as in any chat. It slides up into its place.
            List<String> ask = lines(I18n.get(now.key + ".ask"), Style.EMPTY);
            double line = 10 * BIG, pad = 0.14, rise = Mth.clamp(1 - (t - ARRIVES * 0.4) / (ARRIVES * 0.6), 0, 1) * 0.5;
            double askTop = top - 0.62 - rise, askHigh = ask.size() * line + pad * 2 - 2 * BIG, askWide = wide(ask, Style.EMPTY) * BIG + pad * 2;
            bubble(out, w - 0.2 - askWide, askTop - askHigh, w - 0.2, askTop, 2, BUBBLE);
            for (int i = 0; i < ask.size(); i++) text(Component.literal(ask.get(i)), w - 0.2 - askWide + pad, askTop - pad - i * line, BIG, Ui.IVORY, false);
            if (t < ARRIVES) return;

            // His answer, on the left with his star. First he thinks. Whoever else answers doesn't.
            double replyTop = askTop - askHigh - 0.16, left = -w + 0.2;
            int star = now.wrong ? GRAY : Ui.CLAY;
            double since = t - ARRIVES - (now.wrong ? 6 : THINKS);
            if (since < 0) {
                double beat = 0.5 + 0.5 * Math.sin(t * 0.35);
                star(out, left + 0.02, replyTop - 0.06, 0.034 + 0.008 * beat, 3, star);
                int dots = 1 + (int) (t / 7) % 3;
                text(Component.translatable(BASE + "thinking." + (1 + Math.floorMod(Math.floorDiv((long) time, EACH), 4))).append(".".repeat(dots)), left + 0.4, replyTop - 0.08, SMALL, Ui.OAT_DARK, false);
                return;
            }
            String whole = I18n.get(now.key + ".reply");
            // In his own letters, and whoever else answers in plain ones.
            Style hand = now.wrong ? Style.EMPTY : Fonts.VOICE_STYLE;
            List<String> all = lines(whole, hand);
            int shown = (int) Math.min(whole.length(), since * (now.wrong ? 3 : WRITES));
            double replyHigh = all.size() * line + pad * 2 - 2 * BIG, replyWide = wide(all, hand) * BIG + pad * 2 + 0.38;
            bubble(out, left, replyTop - replyHigh, left + replyWide, replyTop, 2, Ui.SLATE_2);
            star(out, left + pad - 0.02, replyTop - pad + 0.02, 0.034, 3, star);
            for (int i = 0; i < all.size() && shown > 0; i++) {
                String part = all.get(i).substring(0, Math.min(shown, all.get(i).length()));
                shown -= all.get(i).length() + 1;
                text(Component.literal(part).withStyle(hand), left + pad + 0.38, replyTop - pad - i * line, BIG, now.wrong ? Ui.OAT_DARK : Ui.IVORY, false);
            }
        }

        private List<String> lines(String whole, Style style) {
            List<String> out = new ArrayList<>();
            for (FormattedText line : font.getSplitter().splitLines(whole, WRAP, style)) out.add(line.getString().stripTrailing());
            return out;
        }

        private int wide(List<String> lines, Style style) {
            int most = 0;
            for (String line : lines) most = Math.max(most, font.width(Component.literal(line).withStyle(style)));
            return most;
        }

        /** {@code x} is its left end, or its right one, and {@code y} the top of the letters. */
        private void text(Component line, double x, double y, double pixel, int colour, boolean fromRight) {
            writing.add(() -> {
                pose.pushPose();
                pose.translate(x - (fromRight ? font.width(line) * pixel : 0), y, gap * 6);
                pose.scale((float) pixel, (float) -pixel, (float) pixel);
                font.drawInBatch(line, 0, 0, colour, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
                pose.popPose();
            });
        }

        /** His star, from its top left corner. */
        private void star(VertexConsumer out, double x, double y, double cell, int layer, int colour) {
            for (int row = 0; row < STAR.length; row++) for (int col = 0; col < STAR.length; col++) {
                if (STAR[row].charAt(col) == '#') rect(out, x + col * cell, y - (row + 1) * cell, x + (col + 1) * cell, y - row * cell, layer, colour);
            }
        }

        /** A box with its corners taken off. */
        private void bubble(VertexConsumer out, double x0, double y0, double x1, double y1, int layer, int colour) {
            double r = 0.05;
            rect(out, x0 + r, y0, x1 - r, y1, layer, colour);
            rect(out, x0, y0 + r, x0 + r, y1 - r, layer, colour);
            rect(out, x1 - r, y0 + r, x1, y1 - r, layer, colour);
        }

        private void rect(VertexConsumer out, double x0, double y0, double x1, double y1, int layer, int colour) {
            float z = (float) (layer * gap);
            out.addVertex(pose.last(), (float) x0, (float) y0, z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
            out.addVertex(pose.last(), (float) x1, (float) y0, z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
            out.addVertex(pose.last(), (float) x1, (float) y1, z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
            out.addVertex(pose.last(), (float) x0, (float) y1, z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
        }
    }
}
