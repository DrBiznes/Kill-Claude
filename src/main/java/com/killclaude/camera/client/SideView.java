package com.killclaude.camera.client;

import com.killclaude.KcIds;
import com.killclaude.camera.SideZone;
import com.killclaude.combat.gun.ArtificeBridge;
import io.github.leawind.perspectiveapi.api.PerspectiveBehavior;
import io.github.leawind.perspectiveapi.api.PerspectiveContext;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A stage seen from its stalls (docs/CAMERA.md §3b): the camera stands off to one side of a narrow place and looks straight at it. The
 * server says where such places are ({@link SideZone}). While it is on, the keys move you by the picture: left and right along it, up
 * into it and down towards the camera. The mouse moves a pointer over the picture, and you look at what it is on ({@link SideAim}).
 */
final class SideView implements PerspectiveBehavior {
    static final String ID = KcIds.id("side").toString();
    static final SideView INSTANCE = new SideView();

    /** Still in a zone this far outside it, so that a step over its edge doesn't flick the view. */
    private static final double KEEPS = 0.75;

    private List<SideZone> zones = List.of();
    private @Nullable SideZone in;
    private double slide;
    private boolean placed;
    /** Where the camera stands just now. */
    private @Nullable Vec3 spot;
    private long last;

    void zones(List<SideZone> zones) {
        // Said again now and then for whoever comes late: the same places leave the view as it is.
        if (this.zones.equals(zones)) return;
        this.zones = List.copyOf(zones);
        in = null;
    }

    void reset() {
        zones = List.of();
        in = null;
        SideAim.leave();
    }

    /** Before a tick: the look goes onto what the pointer is on. */
    void aim(LocalPlayer player, float partialTick) {
        SideZone zone = in;
        if (zone != null) SideAim.aim(player, zone, spot == null ? zone.eye() : spot, partialTick);
    }

    /** The zone the player is in, if nothing needs another view. */
    @Nullable SideZone zone() {
        return in;
    }

    boolean wanted() {
        return in != null;
    }

    void tick(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (zones.isEmpty() || mc.getCameraEntity() != player || player.isSpectator() || player.isSleeping() || player.isScoping() || ArtificeBridge.isScoping(player)) {
            in = null;
            SideAim.leave();
            return;
        }
        Vec3 at = player.position();
        if (in != null && in.box().inflate(KEEPS).contains(at)) return;
        in = null;
        for (SideZone zone : zones) {
            if (!zone.box().contains(at)) continue;
            in = zone;
            return;
        }
        SideAim.leave();
    }

    @Override
    public void onActivate() {
        placed = false;
        spot = null;
        SideAim.leave();
    }

    @Override
    public void computeCameraState(PerspectiveState.Mutable state, PerspectiveContext context) {
        SideZone zone = in;
        if (zone == null) return;
        Minecraft mc = Minecraft.getInstance();
        Direction right = zone.looks().getClockWise();
        Vec3 along = Vec3.atLowerCornerOf(right.getNormal()), into = Vec3.atLowerCornerOf(zone.looks().getNormal());
        // How much of the zone's width the picture holds, at the far side of it.
        Vec3 far = new Vec3(into.x > 0 ? zone.box().maxX : zone.box().minX, 0, into.z > 0 ? zone.box().maxZ : zone.box().minZ);
        double depth = Math.abs(far.subtract(zone.eye()).dot(into)), aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        double half = depth * Math.tan(Math.toRadians(zone.fov() / 2)) * aspect;
        double a = new Vec3(zone.box().minX, 0, zone.box().minZ).subtract(zone.eye()).dot(along), b = new Vec3(zone.box().maxX, 0, zone.box().maxZ).subtract(zone.eye()).dot(along);
        double low = Math.min(a, b) + half, high = Math.max(a, b) - half;
        double wants = low >= high ? 0 : Mth.clamp(context.cameraEntity().getPosition(context.partialTicks()).subtract(zone.eye()).dot(along), low, high);
        long now = System.nanoTime();
        double seconds = Mth.clamp((now - last) / 1e9, 0, 0.1);
        last = now;
        slide = placed ? slide + (wants - slide) * (1 - Math.exp(-seconds * 5)) : wants;
        placed = true;
        spot = zone.eye().add(along.scale(slide));
        new View(spot, 0, zone.looks().toYRot(), 0, zone.fov()).write(state);
        if (context.cameraEntity() instanceof LocalPlayer player && !mc.isPaused()) SideAim.aim(player, zone, spot, context.partialTicks());
    }

    /** Turns the keys from the player's own front and left into the picture's right and up. */
    void steer(Input input, float yaw) {
        SideZone zone = in;
        if (zone == null) return;
        Vec3 right = Vec3.atLowerCornerOf(zone.looks().getClockWise().getNormal()), up = Vec3.atLowerCornerOf(zone.looks().getNormal());
        Vec3 go = right.scale(-input.leftImpulse).add(up.scale(input.forwardImpulse));
        double rad = Math.toRadians(yaw);
        // The player's front and left, as the game has them: yaw 0 looks south.
        Vec3 front = new Vec3(-Math.sin(rad), 0, Math.cos(rad)), left = new Vec3(Math.cos(rad), 0, Math.sin(rad));
        input.forwardImpulse = (float) go.dot(front);
        input.leftImpulse = (float) go.dot(left);
    }
}
