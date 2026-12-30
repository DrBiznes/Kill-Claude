package com.killclaude.physics.toys;

import com.killclaude.physics.GrabController;
import com.killclaude.physics.PhysicsDamage;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps barrels rolling. Their shape is made of boxes and our slopes are made of steps, so left to the solver alone every edge
 * eats speed and a barrel stops half way down. Here it keeps most of what it had, and gains what it drops. Any one-block body
 * made of a barrel block counts, whoever built it.
 */
final class Barrels {
    private Barrels() {}

    private static final double RADIUS = 7 / 16.0;
    /** Slower than this it is left to come to rest. */
    private static final double LEAST = 0.7, MOST = 12;
    /** Share of its speed it keeps each tick on the flat, and of a drop's energy that becomes speed. */
    private static final double KEEP = 0.985, GAIN = 0.8;
    /** Falling faster than this it is in the air, not on a step. */
    private static final double FALLING = 4.5;
    /** Less than this share of what it should have left: it ran into something, and that counts. */
    private static final double KNOCKED = 0.35;

    private record Roll(double speed, double y) {}

    private static final Map<UUID, Roll> ROLLS = new HashMap<>();

    static void clear() {
        ROLLS.clear();
    }

    static void tick(ServerLevel level) {
        long now = level.getGameTime();
        ROLLS.keySet().removeIf(id -> {
            boolean gone = now % 200 == 0 && !SableBridge.exists(level, id);
            if (gone) PhysicsDamage.rolling(id, false);
            return gone;
        });
        double gravity = -SableBridge.gravity(level).y;
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            Vec3 flat = body.velocity().multiply(1, 0, 1);
            double speed = flat.length();
            if (speed < 0.2 && !ROLLS.containsKey(body.id()) || body.pinned()) continue;
            BlockState block = SableBridge.block(level, body.id());
            if (block == null || !(block.getBlock() instanceof BarrelBlock)) continue;
            Roll last = ROLLS.get(body.id());
            Vec3 way = speed < 1.0e-3 ? Vec3.ZERO : flat.scale(1 / speed);
            Direction.Axis lying = block.getValue(RotatedPillarBlock.AXIS);
            Vec3 axis = SableBridge.direction(level, body.id(), Vec3.atLowerCornerOf(Direction.get(Direction.AxisDirection.POSITIVE, lying).getNormal()));
            boolean rolls = speed > 0.2 && Math.abs(axis.y) < 0.35 && Math.abs(axis.dot(way)) < 0.45 && Math.abs(body.velocity().y) < FALLING && !GrabController.isHeld(body.id());
            PhysicsDamage.rolling(body.id(), rolls);
            if (!rolls || last == null) {
                if (speed < 0.2) ROLLS.remove(body.id());
                else ROLLS.put(body.id(), new Roll(speed, body.position().y));
                continue;
            }
            double energy = last.speed * last.speed * KEEP * KEEP + 2 * gravity * GAIN * (last.y - body.position().y);
            double want = Math.min(MOST, Math.sqrt(Math.max(0, energy)));
            if (want > LEAST && speed < want && speed > want * KNOCKED) {
                SableBridge.roll(level, body.id(), way.scale(want - speed), new Vec3(0, 1, 0).cross(way).scale(want / RADIUS));
                speed = want;
            }
            ROLLS.put(body.id(), new Roll(speed, body.position().y));
            if (speed > 2 && now % 5 == 0) {
                Vec3 at = body.position();
                level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_STEP, SoundSource.BLOCKS, (float) Math.min(1, speed / 8), 0.6f);
            }
        }
    }
}
