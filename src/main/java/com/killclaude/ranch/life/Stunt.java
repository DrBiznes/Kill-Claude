package com.killclaude.ranch.life;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** An act with an ability, played in scenes on one spot of the meadow. Every scene counts its own ticks, and the whole act has a limit. */
abstract class Stunt extends Activity {
    /** No act is longer than this, whatever goes wrong. */
    private static final int LIMIT = 900;

    /** The middle of it, on the ground, in the world. */
    protected final Vec3 stage;
    protected int scene;
    /** Ticks since the scene began. */
    protected int t;

    /** @param spot the middle of it, seen from {@link HubRanch#MIDDLE} */
    Stunt(Meadow meadow, Vec3 spot) {
        super(meadow);
        stage = meadow.world(HubRanch.MIDDLE.add(spot));
    }

    /** One of this kind out of those who have time, or null. */
    static @Nullable HomePet one(List<HomePet> free, SubagentKind kind) {
        for (HomePet pet : free) if (pet.kind() == kind) return pet;
        return null;
    }

    /** A view of a spot, both seen from the middle of the meadow. */
    static Idea.View look(Vec3 eyes, Vec3 at) {
        return new Idea.View(HubRanch.MIDDLE.add(eyes), HubRanch.MIDDLE.add(at));
    }

    /** One scene, once a tick. @return false when the act is over */
    protected abstract boolean play();

    @Override
    protected final boolean tick() {
        t++;
        return age < LIMIT && play();
    }

    protected final void next() {
        scene++;
        t = 0;
    }

    protected final Vec3 at(double x, double y, double z) {
        return stage.add(x, y, z);
    }

    /** On its way there, and once there it stands, looking at {@code face}. @return whether it is there */
    protected final boolean place(HomePet pet, Vec3 spot, Vec3 face) {
        // Pinned is there: gone() would let it loose again.
        if (pet.propped() && pet.position().distanceToSqr(spot) < 0.3) {
            stand(pet, spot, face);
            return true;
        }
        if (!pet.gone(spot, HomePet.RUN)) return false;
        stand(pet, spot, face);
        return true;
    }

    /** Right there, this tick, looking at {@code face}. */
    protected static void stand(HomePet pet, Vec3 spot, Vec3 face) {
        pet.hold(spot, yaw(spot, face));
    }

    protected static float yaw(Vec3 from, Vec3 to) {
        return KcEnemyEntity.yawOf(to.x - from.x, to.z - from.z);
    }

    protected final void puff(ParticleOptions what, Vec3 where, int count, double wide, double speed) {
        meadow.level.sendParticles(what, where.x, where.y, where.z, count, wide, wide, wide, speed);
    }

    protected final void sound(SoundEvent what, Vec3 where, float volume, float pitch) {
        meadow.level.playSound(null, where.x, where.y, where.z, what, SoundSource.NEUTRAL, volume, pitch);
    }

    /** From 0 to 1, slow at both ends. */
    protected static double ease(double k) {
        k = Math.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }
}
