package com.killclaude.camera.client;

import com.killclaude.camera.SideZone;
import com.killclaude.client.hud.ScreenPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Aiming from the side (docs/CAMERA.md §3b). The camera can't turn there, so the mouse moves a pointer over the picture instead of
 * turning the player, and the player's look is turned onto what the pointer is on: before every tick and every frame, as
 * {@link ShoulderAim} does it from behind. Guns, spells, the Hookshot, Tool Use, a throw, a swing and a click all go by the player's
 * look and need to know nothing of this, on the client and on the server.
 *
 * <p>What the pointer is on, in this order: somebody; a block that takes a click, within reach; what a {@link CameraClient.Pull}
 * names; and else the point behind it on the upright plane the player stands in, so that a shot at nothing flies along the picture
 * and not into its back wall.
 */
final class SideAim {
    private SideAim() {}

    private static final double FAR = 96;
    /** With the pointer closer to the eyes than this, the look stays as it was: it would spin. */
    private static final double NEAR = 0.45;
    /** How far the pointer keeps from the picture's edges, as parts of it. */
    private static final double EDGE = 0.02;
    /** Where the pointer starts: this far ahead of the player, the way they looked. */
    private static final double AHEAD = 4;

    /** Blocks that take a click and are aimed at for real ({@link CameraClient#clicked}). */
    static final List<BiPredicate<Level, BlockPos>> CLICKED = new ArrayList<>();

    /** The pointer, from the picture's left and from its top, 0 to 1. */
    private static double u = 0.5, v = 0.5;
    private static boolean placed;
    /** The mouse as it was read last, or NaN when it wasn't ours. */
    private static double mouseX = Double.NaN, mouseY;
    private static @Nullable Vec3 on;

    /** Another view has the camera: the pointer is put anew when this one comes back. */
    static void leave() {
        placed = false;
        mouseX = Double.NaN;
        on = null;
    }

    static boolean placed() {
        return placed;
    }

    static double u() {
        return u;
    }

    static double v() {
        return v;
    }

    /** What the pointer is on, in the world, or null before the first picture. */
    static @Nullable Vec3 on() {
        return on;
    }

    /** For a robot, and for whoever wants the pointer on something: onto this place of the world. False if it isn't in the picture. */
    static boolean point(Vec3 world) {
        double[] at = ScreenPoint.fraction(world);
        if (at == null) return false;
        u = Mth.clamp(at[0], EDGE, 1 - EDGE);
        v = Mth.clamp(at[1], EDGE, 1 - EDGE);
        placed = true;
        return true;
    }

    /** What the mouse has moved since last time goes into the pointer. The game is told to turn nobody meanwhile ({@link CameraClient}). */
    private static void mouse(Minecraft mc) {
        if (mc.screen != null || !mc.mouseHandler.isMouseGrabbed() || !mc.isWindowActive()) {
            mouseX = Double.NaN;
            return;
        }
        double x = mc.mouseHandler.xpos(), y = mc.mouseHandler.ypos();
        if (!Double.isNaN(mouseX)) moved(mc, x - mouseX, y - mouseY);
        mouseX = x;
        mouseY = y;
    }

    /** The mouse has gone this far, in the window's own pixels. */
    static void moved(Minecraft mc, double dx, double dy) {
        // The game's own curve for its sensitivity, so that the slider in the options means here what it means everywhere.
        double s = mc.options.sensitivity().get() * 0.6 + 0.2, by = Mth.clamp(s * s * s * 8, 0.3, 3);
        u = Mth.clamp(u + dx * by / Math.max(1, mc.getWindow().getScreenWidth()), EDGE, 1 - EDGE);
        v = Mth.clamp(v + dy * by / Math.max(1, mc.getWindow().getScreenHeight()), EDGE, 1 - EDGE);
    }

    /**
     * Moves the pointer by the mouse and turns the player's look onto what it is on.
     *
     * @param spot where this view's camera stands. The picture on the screen may still be on its way there
     */
    static void aim(LocalPlayer player, SideZone zone, Vec3 spot, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = player.getEyePosition(partialTick), into = Vec3.atLowerCornerOf(zone.looks().getNormal());
        if (!placed) {
            // Where they looked when they came in, laid flat onto the picture.
            Vec3 looked = player.getViewVector(partialTick), along = looked.subtract(into.scale(looked.dot(into)));
            if (along.lengthSqr() < 0.04) along = Vec3.atLowerCornerOf(zone.looks().getClockWise().getNormal());
            // By this view's own camera: the picture last drawn was another view's.
            Vec3 to = eye.add(along.normalize().scale(AHEAD)).subtract(spot), right = Vec3.atLowerCornerOf(zone.looks().getClockWise().getNormal());
            double half = Math.max(0.5, to.dot(into)) * Math.tan(Math.toRadians(zone.fov() / 2)), aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
            u = Mth.clamp(0.5 + to.dot(right) / (2 * half * aspect), EDGE, 1 - EDGE);
            v = Mth.clamp(0.5 - to.y / (2 * half), EDGE, 1 - EDGE);
            placed = true;
            mouseX = Double.NaN;
        }
        mouse(mc);
        Vec3[] line = ScreenPoint.line(u, v);
        if (line == null) return;
        Vec3 camera = line[0], way = line[1];
        double towards = way.dot(into);
        if (towards < 1e-3) return;
        // The plane they stand in.
        Vec3 to = camera.add(way.scale(eye.subtract(camera).dot(into) / towards));
        // From where the line comes into the place: between it and the camera is the house, a pane, whatever.
        Vec3 from = zone.box().contains(camera) ? camera : zone.box().clip(camera, camera.add(way.scale(FAR * 2))).orElse(null);
        if (from != null) {
            ShoulderAim.Seen seen = ShoulderAim.seen(player, from.add(way.scale(0.02)), way, FAR, true);
            if (seen.somebody()) to = seen.at().add(way.scale(0.3));
            else if (seen.block() != null && seen.at().distanceTo(eye) <= player.blockInteractionRange() && clicked(player.level(), seen.block())) to = seen.at().add(way.scale(0.05));
            double nearest = 2, far = seen.at().distanceTo(camera);
            for (CameraClient.Pull pull : ShoulderAim.PULLS) {
                Vec3 pulled = pull.at(player, camera, way, seen.block(), seen.somebody(), far);
                if (pulled == null || pulled.distanceToSqr(eye) < 0.25) continue;
                double off = 1 - pulled.subtract(camera).normalize().dot(way);
                if (off >= nearest) continue;
                nearest = off;
                to = pulled;
            }
        }
        on = to;
        Vec3 look = to.subtract(eye);
        ShoulderAim.distance(Math.max(1, look.length()));
        if (look.length() < NEAR) return;
        float yaw = player.getYRot() + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-look.x, look.z)) - player.getYRot());
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
        // As a turn of the mouse does it: then and now alike, so nothing in between swings.
        player.yRotO += yaw - player.getYRot();
        player.xRotO += pitch - player.getXRot();
        player.setYRot(yaw);
        player.setXRot(pitch);
    }

    private static boolean clicked(Level level, BlockPos pos) {
        // A lever, a button: what stops nobody was put there to be used.
        if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return true;
        for (BiPredicate<Level, BlockPos> one : CLICKED) if (one.test(level, pos)) return true;
        return false;
    }
}
