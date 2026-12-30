package com.killclaude.camera.client;

import com.killclaude.KcIds;
import io.github.leawind.perspectiveapi.api.PerspectiveModifier;
import io.github.leawind.perspectiveapi.api.PerspectiveModifierContext;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How moving feels: leaning into a step to the side and into a turn, knees that give on landing, a slow breath when standing still.
 * <b>Nothing that lasts moves the point you aim at:</b> what lasts only rolls the view or shifts it by a few centimetres, and a nod is over
 * within a moment (docs/CAMERA.md §1).
 */
final class Feel implements PerspectiveModifier {
    static final String ID = KcIds.id("feel").toString();
    static final Feel INSTANCE = new Feel();

    /** Degrees at most, and the speed in blocks a tick at which three quarters of it are reached. A walk is 0.22, a dash about 1. */
    private static final double LEAN = 2.3, LEAN_AT = 0.5;
    private static final double TURN = 0.8, TURN_AT = 320;
    private static final double NOD = 0.7, NOD_AT = 0.3;
    /** Blocks. */
    private static final double DIP = 0.15, RISE = 0.05;
    private static final double BREATH_ROLL = 0.1, WATER_ROLL = 0.5, BREATH_UP = 0.006;

    // Per tick.
    private double side, ahead, up;
    private boolean grounded = true;
    private double fall;

    // Per frame, each running after the ones above.
    private double lean, turn, slowAhead, slowUp, fastAhead, fastUp, drop, dropSpeed, still, wet;
    private float yaw;
    private double time;
    private long last;

    void tick(LocalPlayer player) {
        // What it really moved: running into a wall leans nowhere.
        Vec3 moved = player.position().subtract(player.xo, player.yo, player.zo);
        if (moved.lengthSqr() > 16) moved = Vec3.ZERO;
        double a = Math.toRadians(CameraClient.lookYaw(player, 1));
        side = -moved.x * Math.cos(a) - moved.z * Math.sin(a);
        ahead = -moved.x * Math.sin(a) + moved.z * Math.cos(a);
        up = moved.y;
        if (player.isPassenger()) {
            side *= 0.5;
            ahead *= 0.5;
            up *= 0.5;
        }
        boolean ground = player.onGround();
        if (ground && !grounded && fall > 0.15) dropSpeed -= Math.min(2.4, 1 + fall * 1.3);
        else if (!ground && grounded && up > 0.2) dropSpeed -= 0.35;
        grounded = ground;
        fall = ground ? 0 : Math.max(0, -up);
    }

    void reset() {
        side = ahead = up = fall = lean = turn = slowAhead = slowUp = fastAhead = fastUp = drop = dropSpeed = 0;
        grounded = true;
        last = 0;
    }

    @Override
    public boolean isAvailable() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.getCameraEntity() == mc.player && !mc.player.isSpectator() && !mc.player.getAbilities().flying && !mc.player.isSleeping()
                && Projector.playing() == null && CameraOptions.movement() > 0;
    }

    @Override
    public void apply(PerspectiveState.Mutable state, PerspectiveModifierContext context) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float yawNow = CameraClient.lookYaw(mc.player, context.partialTicks());
        if (last == 0 || now - last > 500_000_000L) {
            last = now;
            yaw = yawNow;
        }
        double seconds = mc.isPaused() ? 0 : Math.min(0.1, (now - last) / 1e9);
        last = now;
        if (seconds > 0) {
            time += seconds;
            lean = follow(lean, LEAN * Math.tanh(side / LEAN_AT), 9, seconds);
            turn = follow(turn, TURN * Math.tanh(Mth.degreesDifference(yaw, yawNow) / seconds / TURN_AT), 6, seconds);
            fastAhead = follow(fastAhead, ahead, 12, seconds);
            slowAhead = follow(slowAhead, ahead, 3.5, seconds);
            fastUp = follow(fastUp, up, 12, seconds);
            slowUp = follow(slowUp, up, 3.5, seconds);
            boolean standing = Math.abs(side) + Math.abs(ahead) + Math.abs(up) < 0.02;
            still = follow(still, standing ? 1 : 0, 2, seconds);
            wet = follow(wet, mc.player.isInWater() ? 1 : 0, 2, seconds);
            // A spring that has almost stopped by the time it is back up.
            for (double left = seconds; left > 0; left -= 0.01) {
                double step = Math.min(left, 0.01);
                dropSpeed += (-190 * drop - 20 * dropSpeed) * step;
                drop += dropSpeed * step;
            }
        }
        yaw = yawNow;

        double much = CameraOptions.movement() * mc.options.screenEffectScale().get();
        // From behind you see the body move, and the ground would only swim.
        if (!mc.options.getCameraType().isFirstPerson()) much *= 0.5;
        double breath = Math.sin(time * 1.1);
        double roll = lean + turn + still * BREATH_ROLL * Math.sin(time * 0.7) + wet * WATER_ROLL * Math.sin(time * 0.9);
        // Off and falling, the view stays behind a little.
        double shift = Mth.clamp(drop - 0.06 * (fastUp - slowUp), -DIP, RISE) + still * BREATH_UP * breath;
        double nod = NOD * Math.tanh((fastAhead - slowAhead) / NOD_AT) - 0.5 * NOD * Math.tanh((fastUp - slowUp) / NOD_AT);
        state.position().add(0, shift * much, 0);
        Shake.turn(state.rotation(), (float) (nod * much), 0, (float) (roll * much));
    }

    private static double follow(double now, double to, double speed, double seconds) {
        return now + (to - now) * (1 - Math.exp(-speed * seconds));
    }
}
