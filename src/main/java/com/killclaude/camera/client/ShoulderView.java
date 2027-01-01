package com.killclaude.camera.client;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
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

/** Behind the player and a little to one side, close enough to fight from: the view the game is played in unless a player would rather have their own eyes. V goes from one to the other; F5 is still Minecraft's (docs/CAMERA.md §3). */
final class ShoulderView implements PerspectiveBehavior {
    static final String ID = KcIds.id("shoulder").toString();
    static final ShoulderView INSTANCE = new ShoulderView();

    private static final double SIDE = 0.75, UP = 0.15;
    /** Kept free around the camera, or the corner of a wall fills the screen. */
    static final double ROOM = 0.12;
    /** If the game's own camera is farther from the player than this, something else has it. */
    private static final double LOST = 8;

    /** On a seat that is part of a moving body, a sled: how much higher and farther back the camera stands, to see the way ahead. */
    private static final double RIDE_UP = 0.7, RIDE_BACK = 1.5;

    private boolean on = true, forced;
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

    void force(boolean to) {
        forced = to;
    }

    /** On or forced, and nothing going on that needs another view. */
    boolean wanted() {
        LocalPlayer player = Minecraft.getInstance().player;
        return (on || forced) && player != null && Minecraft.getInstance().getCameraEntity() == player && !player.isSpectator() && !player.isSleeping()
                && !player.isScoping() && !ArtificeBridge.isScoping(player) && !GuardianRideEntity.isDriving(player);
    }

    void tick(LocalPlayer player) {
        eyesBefore = eyes;
        double now = player.getEyeHeight();
        eyes = Math.abs(eyes - now) > 1 ? now : Mth.lerp(0.5, eyes, now);
        if (Math.abs(eyesBefore - eyes) > 1) eyesBefore = eyes;
    }

    /** Before a tick: whatever the game does in it goes by where the player looks, so that is put right first ({@link ShoulderAim}). */
    void aim(LocalPlayer player) {
        // A rider's look is told from the seat, not from the world: nothing here may turn it.
        if (riding(player)) {
            ShoulderAim.release();
            return;
        }
        Vec3 eye = player.position().add(0, eyes, 0);
        ShoulderAim.follow(player, eye);
        ShoulderAim.converge(player, player.getEyePosition(), spot(eye, ShoulderAim.yaw(), ShoulderAim.pitch()));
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
        if (riding(entity)) return ride(vanilla, entity, partialTick);
        Vec3 eye = entity.getPosition(partialTick).add(0, Mth.lerp(partialTick, eyesBefore, eyes), 0);
        if (eye.distanceTo(vanilla.at()) > LOST || !(entity instanceof LocalPlayer player)) return vanilla;
        // What the game has added to the player's look for the picture alone: the kick of a gun.
        float kickPitch = vanilla.pitch() - player.getViewXRot(partialTick), kickYaw = Mth.wrapDegrees(vanilla.yaw() - player.getViewYRot(partialTick));
        ShoulderAim.follow(player, eye);
        float yaw = ShoulderAim.yaw(), pitch = ShoulderAim.pitch();
        long now = System.nanoTime();
        double seconds = Mth.clamp((now - last) / 1e9, 0, 0.1);
        last = now;
        Vec3 out = out(yaw), behind = Vec3.directionFromRotation(pitch, yaw).scale(-CameraOptions.distance());
        side = towards(side, free(entity, eye, out), seconds);
        back = towards(back, free(entity, eye.add(out.scale(side)), behind), seconds);
        Vec3 at = spot(eye, yaw, pitch);
        ShoulderAim.converge(player, player.getEyePosition(partialTick), at);
        return new View(at, pitch + kickPitch, yaw + kickYaw, vanilla.roll(), vanilla.fov());
    }

    private static boolean riding(Entity entity) {
        Entity seat = entity.getVehicle();
        return seat != null && SableBridge.bodyAt(entity.level(), seat.blockPosition()) != null;
    }

    /**
     * Behind a rider, in the middle, turning with what they ride. Sable has already turned the game's own camera by the body, so its
     * angles are the ones to take; the player's look is in the body's own grid, and {@link ShoulderAim} knows only the world's.
     */
    private View ride(View vanilla, Entity entity, float partialTick) {
        ShoulderAim.release();
        Entity seat = entity.getVehicle();
        Vec3 sits = seat.getPassengerRidingPosition(entity).subtract(entity.getVehicleAttachmentPoint(seat)).add(0, Mth.lerp(partialTick, eyesBefore, eyes), 0);
        Vec3 eye = SableBridge.shownAt(entity.level(), seat.blockPosition(), sits, partialTick);
        long now = System.nanoTime();
        double seconds = Mth.clamp((now - last) / 1e9, 0, 0.1);
        last = now;
        Vec3 way = Vec3.directionFromRotation(vanilla.pitch(), vanilla.yaw()).scale(-(CameraOptions.distance() + RIDE_BACK)).add(0, RIDE_UP, 0);
        side = 1;
        back = towards(back, free(entity, eye, way), seconds);
        return vanilla.at(eye.add(way.scale(back)));
    }

    private static Vec3 out(float yaw) {
        double a = Math.toRadians(yaw), hand = CameraOptions.left() ? -1 : 1;
        return new Vec3(-Math.cos(a) * SIDE * hand, UP, -Math.sin(a) * SIDE * hand);
    }

    /** Where the camera stands when it looks this way, with the room there is just now. */
    Vec3 spot(Vec3 eye, float yaw, float pitch) {
        return eye.add(out(yaw).scale(side)).add(Vec3.directionFromRotation(pitch, yaw).scale(-CameraOptions.distance() * back));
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
