package com.killclaude.rooms.level.show;

import com.killclaude.net.FireworkPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.level.LiveSite;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A few seconds of celebration in a level. Only for the eyes: what it celebrates has already been counted. */
public abstract class Show {
    protected final LiveSite site;
    private final List<Prop> props = new ArrayList<>();
    private final List<Rocket> rockets = new ArrayList<>();
    protected int t;

    private record Rocket(int start, Vec3 from, Vec3 to, FireworkExplosion bang) {}

    /** Ticks a rocket climbs. */
    private static final int CLIMB = 14;

    protected Show(LiveSite site) {
        this.site = site;
    }

    /** One tick. @return true once it is over */
    protected abstract boolean play();

    public final boolean tick() {
        for (Rocket rocket : rockets) fly(rocket);
        rockets.removeIf(r -> t - r.start() >= CLIMB);
        boolean done = play() && rockets.isEmpty();
        t++;
        if (done) end();
        return done;
    }

    public void end() {
        props.forEach(Prop::discard);
        props.clear();
    }

    // ---- What shows are made of -----------------------------------------------------------------

    protected Prop keep(Prop prop) {
        props.add(prop);
        return prop;
    }

    protected static float ease(double t) {
        double c = Mth.clamp(t, 0, 1);
        return (float) (c * c * (3 - 2 * c));
    }

    protected void particles(ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        Vec3 w = site.site.world(at);
        site.level.sendParticles(what, w.x, w.y, w.z, count, spread, spread, spread, speed);
    }

    protected static DustParticleOptions dust(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f), size);
    }

    protected static FireworkExplosion bang(FireworkExplosion.Shape shape, int color, int second, boolean trail, boolean twinkle) {
        return new FireworkExplosion(shape, IntList.of(color, second), IntList.of(0xFFF6DC), trail, twinkle);
    }

    protected void burst(Vec3 at, FireworkExplosion bang) {
        FireworkPayload payload = new FireworkPayload(site.site.world(at), bang);
        site.playersHere().forEach(p -> KcNetwork.sendToPlayer(p, payload));
    }

    /** A rocket that goes off as high as {@code rise} over where it starts, or just under a ceiling. */
    protected void rocket(int in, Vec3 from, double dx, double dz, double rise, FireworkExplosion bang) {
        double top = 1;
        while (top < rise && open(from.add(dx * top / rise, top + 1.5, dz * top / rise))) top += 0.5;
        rockets.add(new Rocket(t + in, from, from.add(dx * top / rise, top, dz * top / rise), bang));
    }

    /** Blocks of air over a place, up to a limit. */
    protected int headroom(Vec3 from, int limit) {
        int n = 0;
        while (n < limit && open(from.add(0, n + 1, 0))) n++;
        return n;
    }

    private boolean open(Vec3 at) {
        BlockPos pos = BlockPos.containing(site.site.world(at));
        return site.level.getBlockState(pos).getCollisionShape(site.level, pos).isEmpty();
    }

    private void fly(Rocket r) {
        int age = t - r.start();
        if (age < 0) return;
        if (age == 0) site.sound(BlockPos.containing(r.from()), SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f, 1f);
        double k = 1 - Math.pow(1 - (age + 1) / (double) CLIMB, 2);
        particles(ParticleTypes.FIREWORK, r.from().lerp(r.to(), k), 3, 0.05, 0.02);
        if (age == CLIMB - 1) burst(r.to(), r.bang());
    }
}
