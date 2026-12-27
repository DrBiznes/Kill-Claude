package com.killclaude.client.fx;

import com.killclaude.net.HitFeedbackPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * World-space floating damage numbers. Spawned from {@link HitFeedbackPayload}, aged on the client
 * tick, drawn in {@code RenderLevelStageEvent.Stage.AFTER_LEVEL} (after the whole level including
 * translucents, particles, weather and the Fabulous transparency composite; before the first-person
 * hand) with the see-through text render type, i.e. depth test off: numbers always read, even
 * through enemies and walls. Client thread only.
 */
public final class DamageNumbers {
    private DamageNumbers() {}

    private static final String KEY_CRIT = "hud.killclaude.damage.crit";

    private static final class Num {
        double x, y, z;
        String text;
        float halfWidth;
        int rgb;
        float size;
        float overshoot;
        float drift;
        int age;
    }

    private static final ArrayDeque<Num> LIVE = new ArrayDeque<>();
    private static final Random RANDOM = new Random();

    /** One decimal, trailing ".0" dropped; never below 0.1. */
    private static String playerAmount(double amount) {
        double rounded = Math.max(0.1, Math.round(amount * 10.0) / 10.0);
        long whole = Math.round(rounded);
        return Math.abs(rounded - whole) < 1.0e-6 ? Long.toString(whole) : String.format(java.util.Locale.ROOT, "%.1f", rounded);
    }

    public static void spawn(HitFeedbackPayload p) {
        Minecraft mc = Minecraft.getInstance();
        Num n = new Num();
        float j = FxTuning.NUMBER_SPAWN_JITTER;
        n.x = p.x() + (RANDOM.nextFloat() * 2f - 1f) * j;
        n.y = p.y() + (RANDOM.nextFloat() * 2f - 1f) * j;
        n.z = p.z() + (RANDOM.nextFloat() * 2f - 1f) * j;

        // Hits on you are small at 20 HP (a Token bite is 1.6), so they keep one decimal; hits on enemies stay whole.
        String amount = p.targetIsPlayer() ? playerAmount(p.amount()) : Integer.toString(Math.max(1, Math.round(p.amount())));
        n.text = p.crit() ? I18n.get(KEY_CRIT, amount) : amount;
        n.halfWidth = mc.font.width(n.text) / 2f;

        if (p.targetIsPlayer()) {
            n.rgb = FxTuning.NUMBER_COLOR_PLAYER_HURT;
            n.size = FxTuning.NUMBER_SIZE_PLAYER_HURT;
        } else if (p.crit()) {
            n.rgb = FxTuning.NUMBER_COLOR_CRIT;
            n.size = FxTuning.NUMBER_SIZE_CRIT;
        } else {
            n.rgb = FxTuning.NUMBER_COLOR_NORMAL;
            n.size = FxTuning.NUMBER_SIZE_NORMAL;
        }
        if (p.killed()) {
            n.size *= FxTuning.NUMBER_SIZE_KILL_BONUS;
            n.overshoot = FxTuning.NUMBER_POP_OVERSHOOT_KILL;
        } else {
            n.overshoot = FxTuning.NUMBER_POP_OVERSHOOT;
        }
        n.drift = (RANDOM.nextFloat() * 2f - 1f) * FxTuning.NUMBER_DRIFT;

        while (LIVE.size() >= FxTuning.NUMBER_CAP) LIVE.pollFirst();
        LIVE.addLast(n);
    }

    public static void tick() {
        Iterator<Num> it = LIVE.iterator();
        while (it.hasNext()) {
            if (++it.next().age >= FxTuning.NUMBER_LIFE_TICKS) it.remove();
        }
    }

    public static void clear() {
        LIVE.clear();
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || LIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.level == null) return;

        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Vector3f look = camera.getLookVector();
        Vector3f left = camera.getLeftVector();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Font font = mc.font;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        // At AFTER_LEVEL the RenderSystem model-view stack is back to identity, so the camera
        // rotation has to go into the pose we hand to the font.
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());

        boolean drew = false;
        for (Num n : LIVE) {
            float age = n.age + partial;
            float t = Mth.clamp(age / FxTuning.NUMBER_LIFE_TICKS, 0f, 1f);
            float ease = 1f - (1f - t) * (1f - t) * (1f - t);

            float side = n.drift * ease;
            double dx = n.x - cam.x + left.x() * side;
            double dy = n.y - cam.y + FxTuning.NUMBER_RISE * ease;
            double dz = n.z - cam.z + left.z() * side;

            // Behind (or on) the camera plane: skip.
            double depth = dx * look.x() + dy * look.y() + dz * look.z();
            if (depth < 0.15) continue;

            float alpha = t <= FxTuning.NUMBER_FADE_START ? 1f
                    : 1f - (t - FxTuning.NUMBER_FADE_START) / (1f - FxTuning.NUMBER_FADE_START);
            int a = Math.round(alpha * 255f);
            // Font treats alpha < 4 as "no alpha given" and draws fully opaque.
            if (a < 8) continue;

            float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            float distScale = Mth.clamp(dist, FxTuning.NUMBER_MIN_DISTANCE, FxTuning.NUMBER_MAX_DISTANCE)
                    / FxTuning.NUMBER_REF_DISTANCE;
            float scale = FxTuning.NUMBER_BASE_SCALE * n.size * distScale * pop(age, n.overshoot);

            pose.pushPose();
            pose.translate(dx, dy, dz);
            pose.mulPose(camera.rotation());
            pose.scale(scale, -scale, scale);
            Matrix4f matrix = pose.last().pose();

            float x = -n.halfWidth;
            float y = -4f;
            int outline = (a << 24) | FxTuning.NUMBER_COLOR_OUTLINE;
            int fill = (a << 24) | n.rgb;
            // Depth test is off, so draw order is paint order: outline copies first, fill last.
            for (int ox = -1; ox <= 1; ox++) {
                for (int oy = -1; oy <= 1; oy++) {
                    if (ox == 0 && oy == 0) continue;
                    draw(font, n.text, x + ox, y + oy, outline, matrix, buffers);
                }
            }
            // Drawn on its own: within one batch the outline is sorted over the number when you see it at an angle.
            buffers.endBatch();
            draw(font, n.text, x, y, fill, matrix, buffers);
            buffers.endBatch();
            pose.popPose();
            drew = true;
        }
        if (drew) buffers.endBatch();
    }

    private static void draw(Font font, String text, float x, float y, int argb, Matrix4f matrix, MultiBufferSource buffers) {
        font.drawInBatch(text, x, y, argb, false, matrix, buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
    }

    /** Back-ease pop: starts small, overshoots 1, settles at 1. */
    private static float pop(float age, float overshoot) {
        float p = Mth.clamp(age / FxTuning.NUMBER_POP_TICKS, 0f, 1f);
        float q = p - 1f;
        float back = 1f + (overshoot + 1f) * q * q * q + overshoot * q * q;
        return FxTuning.NUMBER_POP_START + (1f - FxTuning.NUMBER_POP_START) * back;
    }
}
