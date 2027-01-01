package com.killclaude.camera.client;

import com.killclaude.world.miniature.ShownWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Leaving a layer: the camera steps out of the player to a place that has the whole party and the little world they go into in view, and sees them
 * go. It stays there while the screen is black, and {@link ArrivalFilm} comes back down on the other side.
 */
final class LeaveFilm extends Film {
    private static final double OUT = 0.9;
    /** Whoever is farther from us than this doesn't have to be in the picture. */
    private static final double PARTY_RANGE = 10;
    private static final double FOV = 65, WIDEST = 100, SEEN_TALL = 0.8, SEEN_WIDE = 0.86;
    /** To which side of the way from the party to the model, and how high, in degrees. */
    private static final int[] SIDES = {45, -45, 65, -65, 25, -25, 90, -90, 120, -120, 150, -150, 180, 0};
    private static final int[] HEIGHTS = {22, 32, 12, 45, 3, 60};

    private final BooleanSupplier holds;
    private boolean asked;
    private Vec3 at = Vec3.ZERO, middle = Vec3.ZERO;
    private float fov = (float) FOV;

    /** @param holds stays out of the player while this is true */
    LeaveFilm(BooleanSupplier holds) {
        this.holds = holds;
    }

    @Override
    double length() {
        return OUT;
    }

    @Override
    boolean holds(Minecraft mc) {
        return holds.getAsBoolean();
    }

    /** They are gone in a moment anyway. */
    @Override
    boolean skippable() {
        return false;
    }

    /** A tick after it is asked for, when we have been told of everybody who goes. */
    @Override
    boolean ready(Minecraft mc) {
        if (!asked) {
            asked = true;
            return false;
        }
        place(mc, mc.player);
        return true;
    }

    /** Tries every side and height and takes the one that shows most. Between it and the player's eyes is nothing, so the way there is free as well. */
    private void place(Minecraft mc, LocalPlayer player) {
        List<Vec3> heads = new ArrayList<>(), all = new ArrayList<>();
        for (AbstractClientPlayer one : Crossing.party()) {
            if (one != player && one.distanceTo(player) > PARTY_RANGE) continue;
            // With some of the air over them: the cubes go up first.
            corners(all, one.getBoundingBox().expandTowards(0, 0.6, 0));
            if (one != player) heads.add(one.getEyePosition());
        }
        if (all.isEmpty()) corners(all, player.getBoundingBox());
        Vec3 party = middle(all), eye = player.getEyePosition();
        ShownWorld model = Crossing.model(player);
        Vec3 goal = model == null ? Cubes.ahead(player) : model.intake();
        if (model == null) all.add(goal);
        else corners(all, model.getBoundingBox());
        middle = middle(all);
        Vec3 way = goal.subtract(party).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, player.getYRot()) : way.normalize();
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()), fits = tan(FOV), widest = tan(WIDEST), best = Double.MAX_VALUE;
        double ahead = Math.toDegrees(Math.atan2(-way.x, way.z));
        for (int side : SIDES) {
            for (int height : HEIGHTS) {
                double cost = Math.abs(Math.abs(side) - 45) / 90.0 + Math.abs(height - 22) / 60.0 + Math.abs(Mth.wrapDegrees(ahead + side - player.getYRot())) / 360;
                double up = Math.toRadians(height);
                Vec3 back = way.yRot((float) Math.toRadians(-side)).scale(-Math.cos(up)).add(0, Math.sin(up), 0);
                double far = 2;
                while (far < 16 && needs(middle.add(back.scale(far)), all, aspect) > fits) far += 0.25;
                Vec3 line = middle.add(back.scale(far)).subtract(eye);
                double free = ShoulderView.free(player, eye, line);
                Vec3 spot = eye.add(line.scale(free < 1 ? free * 0.93 : 1));
                double need = needs(spot, all, aspect);
                cost += 2 * Math.max(0, need / fits - 1) + 6 * Math.max(0, Math.min(need, 9) / widest - 1);
                // Too near, and their own body isn't drawn.
                if (spot.distanceTo(eye) < 1.8) cost += 4;
                for (Vec3 head : heads) if (spot.distanceTo(head) < 1.2) cost += 2;
                if (cost >= best) continue;
                if (hidden(player, spot, goal)) cost += 3;
                for (Vec3 head : heads) if (hidden(player, spot, head)) cost += 1;
                if (cost >= best) continue;
                best = cost;
                at = spot;
                fov = (float) Mth.clamp(Math.toDegrees(2 * Math.atan(need)) * 1.04, 50, WIDEST);
            }
        }
    }

    private static double tan(double fov) {
        return Math.tan(Math.toRadians(fov / 2));
    }

    private static boolean hidden(LocalPlayer player, Vec3 from, Vec3 what) {
        return ShoulderView.free(player, from, what.subtract(from)) < 0.93;
    }

    private static void corners(List<Vec3> to, AABB box) {
        for (int i = 0; i < 8; i++) to.add(new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ));
    }

    private static Vec3 middle(List<Vec3> all) {
        AABB box = new AABB(all.getFirst(), all.getFirst());
        for (Vec3 one : all) box = box.minmax(new AABB(one, one));
        return box.getCenter();
    }

    /** How wide the picture must be from there to have all of it between the bars: half its height, a block away. */
    private double needs(Vec3 from, List<Vec3> all, double aspect) {
        Vec3 ahead = middle.subtract(from).normalize(), right = ahead.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(ahead);
        double most = 0;
        for (Vec3 one : all) {
            Vec3 to = one.subtract(from);
            double deep = to.dot(ahead);
            if (deep < 0.2) return 99;
            most = Math.max(most, Math.max(Math.abs(to.dot(up)) / deep / SEEN_TALL, Math.abs(to.dot(right)) / deep / aspect / SEEN_WIDE));
        }
        return most;
    }

    /** Once it is there it still creeps nearer, so that the picture never stands dead. */
    @Override
    View shoot(double t, View from, View live, float partialTick) {
        View there = View.towards(at.lerp(middle, 0.05 * View.easeOut((t - OUT * 0.5) / 4)), middle, fov);
        return t >= OUT ? there : from.lerp(there, View.ease(t / OUT));
    }
}
