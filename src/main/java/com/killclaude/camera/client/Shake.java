package com.killclaude.camera.client;

import com.killclaude.KcIds;
import io.github.leawind.perspectiveapi.api.PerspectiveModifier;
import io.github.leawind.perspectiveapi.api.PerspectiveModifierContext;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import org.joml.Quaternionf;

/**
 * The ground shaking under something heavy. One number from 0 to 1 that falls off by itself; more on top adds only a part, so a volley never
 * throws the view about. A boss needs no line of its own for it: its heavy sounds are what shakes (docs/CAMERA.md §2). The small kick of a hit
 * that you give or take is {@code client/fx/ImpactFx}.
 */
final class Shake implements PerspectiveModifier {
    static final String ID = KcIds.id("shake").toString();
    static final Shake INSTANCE = new Shake();

    /** Degrees and blocks at full strength. */
    private static final float ROLL = 1.7f, PITCH = 1.1f, YAW = 0.8f, MOVE = 0.07f;
    private static final double FADE_PER_SECOND = 1.15;
    /** How far a sound of volume 1 is felt, and nobody feels more than this. */
    private static final double RANGE = 22, MOST_RANGE = 52;

    /** How heavy a sound is at volume 1 and its own pitch. */
    private static final Map<SoundEvent, Float> HEAVY = Map.of(
            SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.75f,
            SoundEvents.MACE_SMASH_GROUND, 0.55f,
            SoundEvents.GENERIC_EXPLODE.value(), 0.6f,
            SoundEvents.ANVIL_LAND, 0.45f,
            SoundEvents.WARDEN_SONIC_BOOM, 0.6f,
            SoundEvents.WARDEN_EMERGE, 0.4f,
            SoundEvents.RAVAGER_ROAR, 0.35f);

    private double strength;
    private double time;
    private long last;

    static void add(double amount) {
        INSTANCE.strength = Mth.clamp(Math.max(INSTANCE.strength, amount) + 0.25 * Math.min(INSTANCE.strength, amount), 0, 1);
    }

    static void reset() {
        INSTANCE.strength = 0;
    }

    static void onSound(PlayLevelSoundEvent.AtPosition event) {
        heard(event, event.getPosition());
    }

    static void onSound(PlayLevelSoundEvent.AtEntity event) {
        heard(event, event.getEntity().position());
    }

    private static void heard(PlayLevelSoundEvent event, Vec3 at) {
        // What players do has its own feel.
        if (!event.getLevel().isClientSide || event.getSource() == SoundSource.PLAYERS || event.getSound() == null) return;
        Float heavy = HEAVY.get(event.getSound().value());
        if (heavy == null) return;
        double volume = event.getNewVolume(), range = Math.min(MOST_RANGE, RANGE * Math.max(0.5, volume));
        double near = 1 - Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(at) / range;
        // The same sound higher up is used for small things.
        if (near > 0) add(heavy * Math.min(1.3, volume) * Mth.clamp(1.6 - 0.75 * event.getNewPitch(), 0.15, 1.3) * Math.sqrt(near));
    }

    @Override
    public boolean isAvailable() {
        return strength > 0;
    }

    @Override
    public void apply(PerspectiveState.Mutable state, PerspectiveModifierContext context) {
        long now = System.nanoTime();
        double seconds = Minecraft.getInstance().isPaused() ? 0 : Mth.clamp((now - last) / 1e9, 0, 0.1);
        last = now;
        time += seconds;
        strength = Math.max(0, strength - FADE_PER_SECOND * seconds);
        float amount = (float) (strength * strength * CameraOptions.shake() * Minecraft.getInstance().options.screenEffectScale().get());
        if (amount < 1e-4f) return;
        state.position().add(MOVE * amount * noise(3), MOVE * amount * noise(4), MOVE * amount * noise(5));
        turn(state.rotation(), PITCH * amount * noise(0), YAW * amount * noise(1), ROLL * amount * noise(2));
    }

    /** About the camera's own axes, in degrees. */
    static void turn(Quaternionf rotation, float pitch, float yaw, float roll) {
        rotation.rotateY((float) -Math.toRadians(yaw)).rotateX((float) Math.toRadians(pitch)).rotateZ((float) Math.toRadians(roll)).normalize();
    }

    /** Smooth, about -1 to 1, another one for each {@code line}. */
    private float noise(int line) {
        double t = time * Mth.TWO_PI;
        return (float) (0.6 * Math.sin(t * (7.3 + line * 0.63) + line * 2.1) + 0.4 * Math.sin(t * (12.1 - line * 0.77) + line * 4.7));
    }
}
