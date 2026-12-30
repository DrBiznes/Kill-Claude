package com.killclaude.camera.client;

import com.killclaude.KcIds;
import io.github.leawind.perspectiveapi.api.PerspectiveModifier;
import io.github.leawind.perspectiveapi.api.PerspectiveModifierContext;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * A room going over (docs/CAMERA.md §3a), as The Wreck's ship did. The server has just put the player into a copy of the room that lies on another side. Turned back by as
 * much, the picture is the one from before, and then it is let go: nothing jumps, and the ship seems to roll round the player.
 */
final class ShipRoll implements PerspectiveModifier {
    static final String ID = KcIds.id("ship_roll").toString();
    static final ShipRoll INSTANCE = new ShipRoll();

    private double degrees, ticks, gone;
    private long last;

    /** @param degrees how far the ship went over, against the clock when you look to its stern */
    void start(double degrees, int ticks) {
        // Whoever has turned the leaning off gets a cut instead.
        if (CameraOptions.movement() <= 0) return;
        this.degrees = degrees;
        this.ticks = Math.max(1, ticks);
        gone = 0;
        last = System.nanoTime();
    }

    void reset() {
        degrees = 0;
    }

    @Override
    public boolean isAvailable() {
        return degrees != 0;
    }

    @Override
    public void apply(PerspectiveState.Mutable state, PerspectiveModifierContext context) {
        long now = System.nanoTime();
        if (!Minecraft.getInstance().isPaused()) gone += Mth.clamp((now - last) / 5e7, 0, 4);
        last = now;
        double left = 1 - View.ease(gone / ticks);
        if (left <= 0 || Minecraft.getInstance().player == null) {
            degrees = 0;
            return;
        }
        Quaternionf turn = new Quaternionf().rotateZ((float) Math.toRadians(degrees * left));
        state.rotation().premul(turn).normalize();
        // From behind, the camera goes round the player.
        Vec3 eye = Minecraft.getInstance().player.getEyePosition(context.partialTicks());
        Vector3d off = new Vector3d(state.position().x() - eye.x, state.position().y() - eye.y, state.position().z() - eye.z);
        turn.transform(off);
        state.position().set(eye.x + off.x, eye.y + off.y, eye.z + off.z);
    }
}
