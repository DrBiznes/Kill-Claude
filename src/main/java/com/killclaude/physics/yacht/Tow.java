package com.killclaude.physics.yacht;

import com.killclaude.physics.PhysicsDamage;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.rope.RopeEnd;
import com.killclaude.physics.rope.RopeLook;
import com.killclaude.physics.rope.Ropes;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a yacht drags behind it: loose bodies on ropes, the first tied to the stern and each further one to the one before.
 * The ropes only pull. Whatever the crates run into, they run into.
 */
final class Tow {
    static final double MASS = 6;
    /** From the stern to the middle of the first crate, and from crate to crate. */
    static final double ROPE = 7;
    /** Nearer than this they don't come to what pulls them. */
    private static final double NEAR = 5;
    /** The most a rope speeds a crate up, blocks per second each second. */
    private static final double HARDEST = 140;
    /** How far from the middle of the way a crate may swing before the banks turn it back. */
    private static final double SWING = 1.6;
    /** Further behind than this it is stuck somewhere, or was asleep, and is put back on its rope. */
    private static final double LOST = 32;

    record Crate(Buried what, UUID body) {}

    private final List<Crate> train = new ArrayList<>();
    private final UUID yacht;
    private final Supplier<Vec3> stern;

    /** @param stern where the first rope is tied to the yacht, in the world */
    Tow(UUID yacht, Supplier<Vec3> stern) {
        this.yacht = yacht;
        this.stern = stern;
    }

    List<Crate> train() {
        return List.copyOf(train);
    }

    /** Takes the crate's blocks out of the world and ties them on. @return false if there was nothing */
    boolean hook(ServerLevel level, Rut rut, Buried what, String owner) {
        BlockPos base = what.at(rut);
        UUID id = SableBridge.assemble(level, base.offset(-Buried.HALF, 0, -Buried.HALF), base.offset(Buried.HALF, Buried.HIGH - 1, Buried.HALF), base, Yacht.name(owner));
        if (id == null) return false;
        SableBridge.setMass(level, id, MASS);
        PhysicsRegistry.track(level, owner, id);
        Vec3 at = Vec3.atCenterOf(base).add(0, 0.5, 0);
        // The rope you see. pull() does the work.
        UUID before = train.isEmpty() ? yacht : train.getLast().body;
        Vec3 knot = train.isEmpty() ? stern.get() : SableBridge.position(level, before);
        if (knot != null) Ropes.show(level, owner, RopeEnd.on(before, knot), RopeEnd.on(id, at), ROPE + 1, RopeLook.ROPE);
        train.add(new Crate(what, id));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y + 1, at.z, 90, 1.4, 0.8, 1.4, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 1.5f, 0.6f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 2, 0.5f);
        return true;
    }

    /**
     * Before every physics substep.
     *
     * @param stern where the rope is tied on, in the world
     * @param speed how fast that point goes
     * @param along where the yacht is on its way
     */
    void pull(ServerLevel level, Rut rut, Vec3 stern, Vec3 speed, double along, double dt) {
        Vec3 tied = stern, goes = speed;
        double back = along;
        for (Crate crate : train) {
            Vec3 at = SableBridge.position(level, crate.body), v = SableBridge.velocity(level, crate.body);
            if (at == null || v == null) return;
            Vec3 rope = tied.subtract(at);
            double far = rope.length();
            double before = back;
            back = behind(rut, back, at);
            Vec3 way = rut.at(back), right = rut.right(back);
            if (far > LOST) {
                double s = back = before - ROPE;
                SableBridge.place(level, crate.body, java.util.Objects.requireNonNull(SableBridge.toBody(level, crate.body, at)), rut.at(s).add(0, 0.8, 0), rut.yaw(s));
                SableBridge.steer(level, crate.body, goes, 1, true, 1);
                tied = rut.at(s).add(0, 0.8, 0);
                continue;
            }
            Vec3 more = Vec3.ZERO;
            Vec3 taut = rope.scale(1 / Math.max(far, 1.0e-6));
            if (far > ROPE) {
                double wanted = goes.dot(taut) + Math.min(9, (far - ROPE) * 5);
                more = taut.scale(Math.clamp(wanted - v.dot(taut), 0, HARDEST * dt));
            } else if (far < NEAR) {
                // It must not run into the crew when they brake or land: it digs in and drops back.
                double closing = v.subtract(goes).dot(taut) + (NEAR - far) * 5;
                more = taut.scale(-Math.max(0, closing) * Math.min(1, 25 * dt));
            }
            double off = at.subtract(way).dot(right), over = Math.abs(off) - SWING;
            if (over > 0) more = more.add(right.scale((-Math.signum(off) * over * 5 - v.dot(right)) * Math.min(1, 6 * dt)));
            // It rides up steps instead of catching on their edges.
            double low = way.y - Rut.DEEP + Buried.HIGH / 2.0 + 0.1 - at.y;
            if (low > 0 && Math.abs(off) < SWING + 1.5) more = more.add(0, Math.max(0, Math.min(10, low * 12) - v.y) * Math.min(1, 20 * dt), 0);
            SableBridge.steer(level, crate.body, v.add(more), 1, true, Math.min(1, 2 * dt));
            tied = at;
            goes = v;
        }
    }

    /** The place on the way nearest to something that is dragged along behind {@code from}. */
    private static double behind(Rut rut, double from, Vec3 at) {
        double best = from, least = 1e9;
        for (double s = from + 2; s > from - LOST; s -= 0.5) {
            double far = rut.at(s).subtract(at).horizontalDistanceSqr();
            if (far >= least) continue;
            least = far;
            best = s;
        }
        return best;
    }

    void tick(ServerLevel level, @Nullable ServerPlayer helm) {
        train.removeIf(crate -> !SableBridge.exists(level, crate.body));
        for (Crate crate : train) {
            Vec3 v = SableBridge.velocity(level, crate.body), at = SableBridge.position(level, crate.body);
            // Whatever it knocks over is the work of whoever set the sail.
            if (helm != null && !helm.hasDisconnected()) PhysicsDamage.credit(level, crate.body, helm);
            if (v == null || at == null || v.lengthSqr() < 9) continue;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y - 0.9, at.z, 5, 1, 0.1, 1, 0.15);
        }
    }

    /** Breaks the crates open where they lie. @return where each was */
    List<Found> open(ServerLevel level) {
        List<Found> out = new ArrayList<>();
        for (Crate crate : train) {
            Vec3 at = SableBridge.position(level, crate.body);
            if (at == null) continue;
            SableBridge.remove(level, List.of(crate.body));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), at.x, at.y, at.z, 80, 1, 0.7, 1, 0.3);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + 0.5, at.z, 40, 0.6, 0.5, 0.6, 0.4);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 1, 1);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1, 1.2f);
            out.add(new Found(crate.what, at));
        }
        train.clear();
        return out;
    }

    /** @param at in the world */
    record Found(Buried what, Vec3 at) {}
}
