package com.killclaude.camera.client;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.ending.drive.GuardianRideEntity;
import com.killclaude.physics.SableBridge;
import io.github.leawind.perspectiveapi.api.PerspectiveBehavior;
import io.github.leawind.perspectiveapi.api.PerspectiveContext;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Behind the player and a little to one side, close enough to fight from. V turns it on and off; F5 is still Minecraft's (docs/CAMERA.md §3). */
final class ShoulderView implements PerspectiveBehavior {
    static final String ID = KcIds.id("shoulder").toString();
    static final ShoulderView INSTANCE = new ShoulderView();

    private static final double SIDE = 0.75, UP = 0.15, BACK = 2.6;
    /** Kept free around the camera, or the corner of a wall fills the screen. */
    private static final double ROOM = 0.12;
    /** If the game's own camera is farther from the player than this, something else has it. */
    private static final double LOST = 8;

    private boolean on;
    private double eyes, eyesBefore;
    /** How much of the way out there was room for: at once when a wall comes, slowly when it goes. */
    private double side = 1, back = 1;
    private long last;

    boolean on() {
        return on;
    }

    void set(boolean to) {
        on = to;
    }

    /** On, and nothing going on that needs another view. */
    boolean wanted() {
        LocalPlayer player = Minecraft.getInstance().player;
        return on && player != null && Minecraft.getInstance().getCameraEntity() == player && !player.isSpectator() && !player.isSleeping()
                && !player.isScoping() && !ArtificeBridge.isScoping(player) && !GuardianRideEntity.isDriving(player);
    }

    void tick(LocalPlayer player) {
        eyesBefore = eyes;
        double now = player.getEyeHeight();
        eyes = Math.abs(eyes - now) > 1 ? now : Mth.lerp(0.5, eyes, now);
        if (Math.abs(eyesBefore - eyes) > 1) eyesBefore = eyes;
    }

    @Override
    public void onActivate() {
        side = back = 1;
    }

    @Override
    public void computeCameraState(PerspectiveState.Mutable state, PerspectiveContext context) {
        place(View.of(state), context.cameraEntity(), context.partialTicks()).write(state);
    }

    /** @param vanilla the game's own camera from behind, which knows the shakes and the recoil */
    View place(View vanilla, Entity entity, float partialTick) {
        Vec3 eye = entity.getPosition(partialTick).add(0, Mth.lerp(partialTick, eyesBefore, eyes), 0);
        if (eye.distanceTo(vanilla.at()) > LOST) return vanilla;
        long now = System.nanoTime();
        double seconds = Mth.clamp((now - last) / 1e9, 0, 0.1);
        last = now;
        Vec3 look = Vec3.directionFromRotation(vanilla.pitch(), vanilla.yaw());
        double a = Math.toRadians(vanilla.yaw()), hand = CameraOptions.left() ? -1 : 1;
        Vec3 out = new Vec3(-Math.cos(a) * SIDE * hand, UP, -Math.sin(a) * SIDE * hand);
        side = towards(side, free(entity, eye, out), seconds);
        Vec3 shoulder = eye.add(out.scale(side)), behind = look.scale(-BACK);
        back = towards(back, free(entity, shoulder, behind), seconds);
        return vanilla.at(shoulder.add(behind.scale(back)));
    }

    private static double towards(double now, double room, double seconds) {
        return room < now ? room : now + (room - now) * (1 - Math.exp(-seconds * 6));
    }

    /** How much of {@code way} the camera can go, 0 to 1. */
    static double free(Entity entity, Vec3 from, Vec3 way) {
        double length = way.length(), best = length;
        if (length < 1e-4) return 1;
        for (int i = 0; i < 8; i++) {
            Vec3 start = from.add(((i & 1) * 2 - 1) * ROOM, ((i >> 1 & 1) * 2 - 1) * ROOM, ((i >> 2 & 1) * 2 - 1) * ROOM);
            HitResult hit = entity.level().clip(new ClipContext(start, start.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
            if (hit.getType() != HitResult.Type.MISS) best = Math.min(best, SableBridge.toWorld(entity.level(), hit.getLocation()).distanceTo(start));
        }
        return Math.max(0, best) / length;
    }
}
