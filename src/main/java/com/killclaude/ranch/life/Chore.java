package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A chore: steps one after the other, each with its own count of ticks, and a limit over all of them so that it always ends. With the few things
 * they share: walking to a mark and staying on it, tools made of several blocks, and whatever flies in a bow.
 */
abstract class Chore extends Activity {
    /** No chore takes longer than this, whatever goes wrong. */
    private static final int LIMIT = 1400;

    protected int step;
    /** Ticks in this step, 0 in its first. */
    protected int since = -1;
    private final Set<HomePet> arrived = new HashSet<>();

    Chore(Meadow meadow) {
        super(meadow);
    }

    @Override
    protected final boolean tick() {
        since++;
        return age < LIMIT && work();
    }

    protected abstract boolean work();

    protected final void next(int to) {
        step = to;
        since = -1;
        arrived.clear();
    }

    /** Whoever fits best first. */
    static List<HomePet> picked(List<HomePet> free, int count, SubagentKind... liked) {
        List<SubagentKind> kinds = List.of(liked);
        List<HomePet> all = new ArrayList<>(free);
        all.sort(Comparator.comparingInt(pet -> kinds.contains(pet.kind()) ? kinds.indexOf(pet.kind()) : kinds.size()));
        return all.subList(0, Math.min(count, all.size()));
    }

    /**
     * Runs to that point of the world and stands on it, facing that way. Call it each tick of a step.
     *
     * @return whether it stands there. After {@code limit} ticks it does, with a puff if need be
     */
    protected final boolean post(HomePet pet, Vec3 mark, float yaw, int limit) {
        if (!arrived.contains(pet)) {
            if (since >= limit) pet.pop(mark);
            else if (!pet.gone(mark, HomePet.RUN)) return false;
            arrived.add(pet);
        }
        pet.hold(mark, yaw);
        return true;
    }

    /** A point of the level, on the ground there. */
    protected final Vec3 ground(Vec3 level) {
        return meadow.floor(meadow.world(level));
    }

    static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    /** So far to its front, this high and this far to its left. */
    static Vec3 ahead(Vec3 feet, float yaw, double front, double up, double left) {
        float a = yaw * Mth.DEG_TO_RAD;
        return feet.add(-Mth.sin(a) * front + Mth.cos(a) * left, up, Mth.cos(a) * front + Mth.sin(a) * left);
    }

    /** In a bow from one point to the other, {@code t} from 0 to 1, so much higher than the straight way in the middle. */
    static Vec3 bow(Vec3 from, Vec3 to, double high, double t) {
        return from.lerp(to, t).add(0, high * 4 * t * (1 - t), 0);
    }

    protected final void sound(SoundEvent what, Vec3 at, float volume, float pitch) {
        meadow.level.playSound(null, at.x, at.y, at.z, what, SoundSource.NEUTRAL, volume, pitch);
    }

    protected final void puff(ParticleOptions what, Vec3 at, int count, double wide, double speed) {
        meadow.level.sendParticles(what, at.x, at.y, at.z, count, wide, wide, wide, speed);
    }

    /** A long thin thing from one point to the other: a rod, a line, the handle of a spoon. */
    static void beam(Prop prop, Vec3 from, Vec3 to, double thick) {
        Vec3 d = to.subtract(from);
        prop.to(from.add(d.scale(0.5))).size(thick, thick, d.length())
                .turn(yaw(from, to), -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())), 0);
    }

    /** Several blocks that move and tip as one thing. */
    final class Tool {
        private record Part(Prop prop, Vector3f off, float tipped) {}

        private final List<Part> parts = new ArrayList<>();
        private Vec3 origin = Vec3.ZERO;
        private float yaw, pitch;

        /** A box of that block with its middle so far from the tool's: to the side, up and to the front. */
        Tool part(Block block, double x, double y, double z, double wide, double high, double deep, double tipped) {
            Prop prop = prop(meadow.world(Vec3.ZERO).add(0, -30, 0)).block(block).size(wide, high, deep);
            parts.add(new Part(prop, new Vector3f((float) x, (float) y, (float) z), (float) tipped));
            return this;
        }

        /** Its middle is there, turned that way and tipped forward by so many degrees. */
        void at(Vec3 to, float turned, float tip) {
            origin = to;
            yaw = turned;
            pitch = tip;
            for (Part part : parts) part.prop.to(point(part.off.x, part.off.y, part.off.z)).turn(turned, tip + part.tipped, 0);
        }

        /** Where that point of it is in the world. */
        Vec3 point(double x, double y, double z) {
            Vector3f v = new Vector3f((float) x, (float) y, (float) z).rotateX(pitch * Mth.DEG_TO_RAD).rotateY(-yaw * Mth.DEG_TO_RAD);
            return origin.add(v.x, v.y, v.z);
        }
    }
}
