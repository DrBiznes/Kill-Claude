package com.killclaude.client.fx;

import com.killclaude.net.HitFeedbackPayload;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Client hit-stop / impact feel (CONTRACT design call 7). Purely cosmetic: a decaying camera shake,
 * a small FOV punch, a red vignette when the local player is hurt, and a hold of the first-person
 * swing animation for the hit-stop ticks. Never touches input, movement or the client tick.
 *
 * Rapid hits do not accumulate: a new hit only replaces an effect if it is at least as strong as
 * what is left of the running one. Client thread only.
 */
public final class ImpactFx {
    private ImpactFx() {}

    private static final Random RANDOM = new Random();

    // Shake
    private static float shakeAmp;
    private static long shakeStart;
    private static float shakeDurMs;
    private static float shakeKickSign = -1f;
    private static float shakeRollSign = 1f;
    private static float shakePhase;

    // FOV punch (signed fraction)
    private static float fovAmp;
    private static long fovStart;
    private static float fovDurMs;

    // Hurt vignette
    private static float vignetteAmp;
    private static long vignetteStart;

    // Arm hold
    private static int holdTicks;
    private static boolean preSwinging;
    private static int preSwingTime;
    private static float preAttackAnim;
    private static boolean preValid;

    public static void onHit(HitFeedbackPayload p, int localPlayerId) {
        int stop = Mth.clamp(p.hitStopTicks(), 0, FxTuning.MAX_HIT_STOP_TICKS);
        if (p.targetId() == localPlayerId) {
            shake(FxTuning.SHAKE_DEG_HURT, Math.max(stop, 2));
            fov(FxTuning.FOV_PUNCH_HURT, Math.max(stop, 2));
            vignetteAmp = Math.max(vignetteNow(), FxTuning.VIGNETTE_ALPHA);
            vignetteStart = Util.getMillis();
        } else if (p.attackerId() == localPlayerId && stop > 0) {
            boolean kill = p.killed();
            shake(kill ? FxTuning.SHAKE_DEG_KILL : FxTuning.SHAKE_DEG_HIT, stop);
            fov(kill ? FxTuning.FOV_PUNCH_KILL : FxTuning.FOV_PUNCH_HIT, stop);
            if (FxTuning.ARM_HOLD_ENABLED) {
                holdTicks = Math.max(holdTicks, stop + (kill ? FxTuning.KILL_EXTRA_HOLD_TICKS : 0));
            }
        }
    }

    /** A shake for something big going off nearby, such as a spell. Never adds up with a running one. */
    public static void kick(float degrees, int ticks) {
        shake(degrees, ticks);
    }

    public static void reset() {
        shakeAmp = 0f;
        fovAmp = 0f;
        vignetteAmp = 0f;
        holdTicks = 0;
        preValid = false;
    }

    // ---- Shake ----------------------------------------------------------------------------

    private static void shake(float degrees, int stopTicks) {
        if (degrees < shakeNow()) return;
        shakeAmp = degrees;
        shakeStart = Util.getMillis();
        shakeDurMs = stopTicks * 50f + FxTuning.SHAKE_TAIL_MS;
        shakeKickSign = -1f; // negative pitch = camera kicks up
        shakeRollSign = RANDOM.nextBoolean() ? 1f : -1f;
        shakePhase = RANDOM.nextFloat() * Mth.TWO_PI;
    }

    /** Current shake amplitude in degrees after decay. */
    private static float shakeNow() {
        return shakeAmp <= 0f ? 0f : shakeAmp * envelope(shakeStart, shakeDurMs);
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float amp = shakeNow();
        if (amp <= 0.001f) return;
        amp *= Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (amp <= 0.001f) return;
        float seconds = (Util.getMillis() - shakeStart) / 1000f;
        float wave = seconds * FxTuning.SHAKE_FREQ_HZ * Mth.TWO_PI + shakePhase;
        float wobble = amp * FxTuning.SHAKE_WOBBLE_SHARE;
        event.setPitch(event.getPitch() + amp * FxTuning.SHAKE_KICK_SHARE * shakeKickSign + wobble * Mth.sin(wave));
        event.setYaw(event.getYaw() + wobble * Mth.cos(wave * 1.3f));
        event.setRoll(event.getRoll() + amp * FxTuning.SHAKE_ROLL_SHARE * shakeRollSign * Mth.cos(wave * 0.5f));
    }

    // ---- FOV ------------------------------------------------------------------------------

    private static void fov(float fraction, int stopTicks) {
        if (Math.abs(fraction) < Math.abs(fovNow())) return;
        fovAmp = fraction;
        fovStart = Util.getMillis();
        fovDurMs = stopTicks * 50f + FxTuning.FOV_TAIL_MS;
    }

    private static float fovNow() {
        return fovAmp == 0f ? 0f : fovAmp * envelope(fovStart, fovDurMs);
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        // Only the world FOV; the first-person hand pass (usedConfiguredFov == false) stays steady.
        if (!event.usedConfiguredFov()) return;
        float f = fovNow();
        if (f == 0f) return;
        f *= Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        event.setFOV(event.getFOV() * (1.0 + f));
    }

    // ---- Vignette (drawn by the HUD) ------------------------------------------------------

    /** Current hurt-vignette alpha, 0..1. */
    public static float vignetteNow() {
        return vignetteAmp <= 0f ? 0f : vignetteAmp * envelope(vignetteStart, FxTuning.VIGNETTE_MS);
    }

    // ---- Arm hold -------------------------------------------------------------------------

    /** Before the client tick: remember where the swing animation is. */
    public static void preTick() {
        preValid = false;
        if (holdTicks <= 0) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        preSwinging = player.swinging;
        preSwingTime = player.swingTime;
        preAttackAnim = player.attackAnim;
        preValid = true;
    }

    /**
     * After the client tick: if the swing merely advanced one step, put it back, so the arm hangs
     * on the impact frame. A swing that was (re)started this tick is left alone.
     */
    public static void postTick() {
        if (holdTicks <= 0) return;
        holdTicks--;
        if (!preValid) return;
        preValid = false;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !preSwinging) return;
        boolean advanced = player.swinging && player.swingTime == preSwingTime + 1;
        boolean finished = !player.swinging && player.swingTime == 0;
        if (advanced || finished) {
            player.swinging = true;
            player.swingTime = preSwingTime;
            player.attackAnim = preAttackAnim;
            player.oAttackAnim = preAttackAnim;
        }
    }

    /** Quadratic decay 1 -> 0 over {@code durMs}. */
    private static float envelope(long startMs, float durMs) {
        if (durMs <= 0f) return 0f;
        float t = (Util.getMillis() - startMs) / durMs;
        if (t >= 1f || t < 0f) return 0f;
        float k = 1f - t;
        return k * k;
    }
}
