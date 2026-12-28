package com.killclaude.physics.rope;

import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How a rope moves on one client. It always wants to hang as {@link RopeCurve} says; whoever walks through it, or a Sable body that
 * swings into it, pushes pieces of it aside, and that runs along it as a wave and dies down. Nothing of it matters to the game:
 * what a rope pulls at is decided on the server, by Sable ({@link Ropes}).
 */
public final class RopeSway {
    /** How far apart its points are, and the most there can be. */
    private static final double PIECE = 0.5;
    private static final int MOST = 96;
    /** Nobody nearer than this: it hangs still. */
    private static final double NEAR = 40;
    private static final double SPREAD = 0.32, BACK = 0.012, KEEPS = 0.955;
    /** Bodies wider than this are floors and ships, not things that brush a rope. */
    private static final double BIG = 4;

    public final RopeLook look;
    private Vec3 a, b;
    private double sag;
    private final int pieces;
    private List<Vec3> rest;
    private final Vec3[] off, was, speed;
    private boolean moving;
    private int quiet;

    RopeSway(RopeLook look, Vec3 a, Vec3 b, double sag) {
        this.look = look;
        this.a = a;
        this.b = b;
        this.sag = sag;
        pieces = (int) Math.max(4, Math.min(MOST, Math.ceil(RopeCurve.length(a, b, sag) / PIECE)));
        rest = RopeCurve.points(a, b, sag, pieces);
        off = new Vec3[pieces + 1];
        was = new Vec3[pieces + 1];
        speed = new Vec3[pieces + 1];
        settle();
    }

    /** Its ends have moved. The rest of it is a little late, and lies on the ground where it would hang into it. */
    void move(Level level, Vec3 newA, Vec3 newB, double newSag) {
        if (newA.distanceToSqr(a) + newB.distanceToSqr(b) < 1.0e-8 && Math.abs(newSag - sag) < 1.0e-4) return;
        List<Vec3> next = RopeCurve.points(newA, newB, newSag, pieces);
        for (int i = 1; i < pieces; i++) next.set(i, onGround(level, next.get(i), newA.lerp(newB, i / (double) pieces).y));
        double most = most(newSag);
        for (int i = 1; i < pieces; i++) {
            Vec3 late = rest.get(i).subtract(next.get(i)).scale(0.35);
            off[i] = cap(off[i].add(late), most);
        }
        rest = next;
        a = newA;
        b = newB;
        sag = newSag;
        moving = true;
    }

    /** Hangs still, wherever it was a moment ago. */
    void settle() {
        for (Vec3[] all : new Vec3[][] {off, was, speed}) java.util.Arrays.fill(all, Vec3.ZERO);
    }

    /** Down from as high as it could be to where it wants to be, or to the first floor on the way. */
    private Vec3 onGround(Level level, Vec3 at, double from) {
        for (int y = (int) Math.floor(from); y >= Math.floor(at.y - look.width / 2); y--) {
            BlockPos pos = BlockPos.containing(at.x, y, at.z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty()) continue;
            double top = y + shape.max(Direction.Axis.Y) + look.width / 2;
            return top <= at.y || top > from + 0.5 ? at : new Vec3(at.x, top, at.z);
        }
        return at;
    }

    /** A tight rope hardly gives. */
    private static double most(double sag) {
        return 0.12 + Math.min(1.5, sag);
    }

    private static Vec3 cap(Vec3 v, double most) {
        double length = v.length();
        return length <= most ? v : v.scale(most / length);
    }

    void tick(Level level) {
        if (quiet > 0) quiet--;
        System.arraycopy(off, 0, was, 0, off.length);
        Vec3 middle = rest.get(pieces / 2);
        if (!level.hasNearbyAlivePlayer(middle.x, middle.y, middle.z, NEAR + a.distanceTo(b) / 2)) {
            if (moving) java.util.Arrays.fill(off, Vec3.ZERO);
            moving = false;
            return;
        }
        push(level);
        if (!moving) return;
        double most = most(sag), left = 0;
        for (int round = 0; round < 2; round++) {
            Vec3 before = Vec3.ZERO;
            for (int i = 1; i < pieces; i++) {
                Vec3 here = off[i], pull = before.add(off[i + 1]).subtract(here.scale(2)).scale(SPREAD).subtract(here.scale(BACK));
                speed[i] = speed[i].add(pull).scale(KEEPS);
                before = here;
            }
            for (int i = 1; i < pieces; i++) {
                off[i] = cap(off[i].add(speed[i]), most);
                left = Math.max(left, off[i].lengthSqr() + speed[i].lengthSqr());
            }
        }
        if (left < 1.0e-6) {
            java.util.Arrays.fill(off, Vec3.ZERO);
            java.util.Arrays.fill(speed, Vec3.ZERO);
            moving = false;
        }
    }

    private void push(Level level) {
        AABB all = bounds().inflate(0.3);
        List<AABB> boxes = new ArrayList<>();
        double fastest = 0;
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, all, e -> !e.isSpectator() && e.isAlive())) {
            boxes.add(one.getBoundingBox());
            fastest = Math.max(fastest, speed(one));
        }
        int people = boxes.size();
        boxes.addAll(SableBridge.boxes(level, all, BIG));
        if (boxes.isEmpty()) return;
        double most = most(sag);
        boolean touched = false;
        for (int k = 0; k < boxes.size(); k++) {
            AABB box = boxes.get(k).inflate(look.width / 2);
            for (int i = 1; i < pieces; i++) {
                Vec3 at = rest.get(i).add(off[i]);
                if (!box.contains(at)) continue;
                // Out by the nearest side, never up or down: it slides round whoever stands in it.
                double west = at.x - box.minX, east = box.maxX - at.x, north = at.z - box.minZ, south = box.maxZ - at.z;
                double least = Math.min(Math.min(west, east), Math.min(north, south));
                Vec3 out = least == west ? new Vec3(-west, 0, 0) : least == east ? new Vec3(east, 0, 0) : least == north ? new Vec3(0, 0, -north) : new Vec3(0, 0, south);
                Vec3 next = cap(off[i].add(out), most);
                speed[i] = speed[i].scale(0.5).add(next.subtract(off[i]).scale(0.25));
                off[i] = next;
                moving = true;
                touched |= k < people;
            }
        }
        if (touched && quiet == 0 && fastest > 0.06) {
            Vec3 middle = rest.get(pieces / 2);
            for (Vec3 at : rest) if (boxes.getFirst().getCenter().distanceToSqr(at) < boxes.getFirst().getCenter().distanceToSqr(middle)) middle = at;
            level.playLocalSound(middle.x, middle.y, middle.z, look.touched(), SoundSource.BLOCKS, 0.5f, 0.8f + level.random.nextFloat() * 0.4f, false);
            quiet = 9;
        }
    }

    private static double speed(Entity one) {
        return Math.hypot(one.getX() - one.xo, one.getZ() - one.zo);
    }

    public int pieces() {
        return pieces;
    }

    /** Where point {@code i} hangs between two ticks, with a breath of wind in it. */
    public Vec3 point(int i, float partial, double time) {
        Vec3 at = rest.get(i);
        if (moving) at = at.add(was[i].lerp(off[i], partial));
        double t = i / (double) pieces, swing = Math.min(0.18, sag * 0.05) * Math.sin(Math.PI * t) * Math.sin(time * 0.045 + a.x + b.z);
        Vec3 along = b.subtract(a);
        double flat = Math.hypot(along.x, along.z);
        return flat < 0.01 ? at.add(swing, 0, 0) : at.add(-along.z / flat * swing, 0, along.x / flat * swing);
    }

    public Vec3 resting(int i) {
        return rest.get(i);
    }

    public AABB bounds() {
        double most = most(sag) + look.width;
        return new AABB(a, b).expandTowards(0, -sag, 0).inflate(most);
    }
}
