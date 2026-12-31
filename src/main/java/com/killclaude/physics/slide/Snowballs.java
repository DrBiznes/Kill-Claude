package com.killclaude.physics.slide;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Big snowballs that drop onto a chute in front of whoever comes down it and roll ahead of them, slower than a sled. They are loose bodies
 * that only get a push down the ice. One that a sled runs into goes to pieces and takes most of the sled's speed.
 */
public final class Snowballs {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int RADIUS = 2;
    private static final double REACH = 2.5, MASS = 4, AHEAD = 42, HIGH = 9, ROLLS = 9.5, BRAKES = 0.6;
    private static final int LIVES = 320, REST = 200;
    private static final net.minecraft.core.particles.DustParticleOptions DANGER = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, 0.12f, 0.1f), 2.2f);

    private final ServerLevel level;
    private final SledRun run;
    private final String owner;
    private final List<Double> places;
    private final Consumer<ServerPlayer> hurts;
    private final Map<Integer, Integer> ready = new HashMap<>();
    private final List<Ball> balls = new ArrayList<>();
    private int t;

    private static final class Ball {
        final UUID id;
        final int born;
        final double lane;
        double along;

        Ball(UUID id, int born, double lane, double along) {
            this.id = id;
            this.born = born;
            this.lane = lane;
            this.along = along;
        }
    }

    /**
     * @param places how far along a sled is when the next one drops
     * @param hurts  told who sat on a sled that hit one
     */
    public Snowballs(ServerLevel level, SledRun run, String owner, List<Double> places, Consumer<ServerPlayer> hurts) {
        this.level = level;
        this.run = run;
        this.owner = owner + "/balls";
        this.places = List.copyOf(places);
        this.hurts = hurts;
    }

    public int count() {
        return balls.size();
    }

    public void tick() {
        t++;
        for (FreeSled sled : run.sleds()) {
            if (sled.riders().isEmpty()) continue;
            double along = run.along(sled);
            for (int i = 0; i < places.size(); i++) {
                if (along < places.get(i) || along > places.get(i) + 12 || t < ready.getOrDefault(i, 0)) continue;
                ready.put(i, t + REST);
                drop(places.get(i) + AHEAD, i % 2 == 0 ? 1 : -1);
            }
        }
        balls.removeIf(this::over);
    }

    private void drop(double along, int side) {
        Chute chute = run.chute;
        double lane = side * chute.half(along) * 0.4;
        BlockPos middle = BlockPos.containing(chute.at(along).add(chute.right(along).scale(lane)).add(0, HIGH, 0));
        BlockPos from = middle.offset(-RADIUS, -RADIUS, -RADIUS), to = middle.offset(RADIUS, RADIUS, RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) if (!level.getBlockState(pos).isAir()) return;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) if (pos.distSqr(middle) <= 6.5) level.setBlock(pos, Blocks.SNOW_BLOCK.defaultBlockState(), FLAGS);
        UUID id = SableBridge.assemble(level, from, to, middle, FreeSled.name(owner));
        if (id == null) return;
        SableBridge.setMass(level, id, MASS);
        // What a ball does to a sled is told below; as a moving body it would hit a second time, and harder.
        SableBridge.harmless(id, true);
        PhysicsRegistry.track(level, owner, id);
        balls.add(new Ball(id, t, lane, along));
        level.playSound(null, middle, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 4, 0.5f);
    }

    private boolean over(Ball ball) {
        Vec3 at = SableBridge.position(level, ball.id), speed = SableBridge.velocity(level, ball.id);
        if (at == null || speed == null) return true;
        Chute chute = run.chute;
        ball.along = chute.nearest(at, ball.along);
        for (FreeSled sled : run.sleds()) {
            if (sled.position(level).add(0, 1, 0).distanceTo(at) > REACH + 2) continue;
            SableBridge.addVelocity(level, sled.id, SableBridge.velocity(level, sled.id).scale(-BRAKES).add(0, 2, 0));
            sled.riders().forEach(hurts);
            return burst(ball, at);
        }
        if (t - ball.born > LIVES || at.y < chute.at(ball.along).y - 8 || ball.along > chute.length() - 30 || chute.kind(ball.along + 6) == Chute.Kind.GAP) return burst(ball, at);
        if (at.y - chute.at(ball.along).y > REACH + 2.5) return false;
        // Down the ice, and back to its own lane.
        Vec3 way = chute.at(ball.along + 4).subtract(chute.at(ball.along)).normalize(), right = chute.right(ball.along);
        double off = at.subtract(chute.at(ball.along)).dot(right);
        Vec3 wanted = way.scale(ROLLS).add(right.scale((ball.lane - off) * 1.5)), more = wanted.subtract(speed).multiply(0.15, 0, 0.15);
        SableBridge.roll(level, ball.id, more, new Vec3(0, 1, 0).cross(wanted).scale(1 / REACH));
        if (t % 4 == 0) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y - 1.5, at.z, 6, 1, 0.3, 1, 0.05);
            // Red is for what hurts on a ride: a ring of it goes along under the ball, on the ice where it will be.
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.2;
                level.sendParticles(DANGER, at.x + Math.cos(a) * 2.4, at.y - 2.1, at.z + Math.sin(a) * 2.4, 1, 0, 0, 0, 0);
            }
            level.playSound(null, BlockPos.containing(at), SoundEvents.SNOW_STEP, SoundSource.BLOCKS, 2.5f, 0.5f);
        }
        return false;
    }

    private boolean burst(Ball ball, Vec3 at) {
        SableBridge.remove(level, List.of(ball.id));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), at.x, at.y, at.z, 120, 1.3, 1.3, 1.3, 0.2);
        level.playSound(null, BlockPos.containing(at), SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 4, 0.6f);
        return true;
    }

    public void clear() {
        PhysicsRegistry.remove(level, owner);
        balls.clear();
    }
}
