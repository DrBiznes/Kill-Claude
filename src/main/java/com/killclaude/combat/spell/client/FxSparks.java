package com.killclaude.combat.spell.client;

import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The loose bits of a spell: sparks, embers, frost, smoke. Our own list, because vanilla particles can't be stretched or lit. */
public final class FxSparks {
    private FxSparks() {}

    private static final int MAX = 2400;
    /** Nothing loose is drawn this close to the eye; it fades in over the next two blocks. */
    private static final double NEAR = 0.8;
    static final RandomSource RANDOM = RandomSource.create();
    private static final List<Spark> LIVE = new ArrayList<>();

    public static final class Spark {
        private Vec3 at, before, speed;
        private final Cell cell;
        private final Layer layer;
        private final int life, from, to;
        private final double size;
        private double grow = -1, gravity, drag = 0.9, turn = RANDOM.nextDouble() * 6;
        private float alpha = 1;
        private int middle = -1;
        private boolean streak;
        private Vec3 toward;
        private int age;

        private Spark(Layer layer, Cell cell, Vec3 at, Vec3 speed, double size, int life, int from, int to) {
            this.layer = layer;
            this.cell = cell;
            this.at = at;
            this.before = at;
            this.speed = speed;
            this.size = size;
            this.life = Math.max(1, life);
            this.from = from;
            this.to = to;
        }

        /** Blocks per tick, per tick; positive falls. */
        public Spark gravity(double g) { gravity = g; return this; }
        public Spark drag(double d) { drag = d; return this; }
        /** Final size over first size; the default shrinks to nothing. */
        public Spark grow(double g) { grow = g; return this; }
        public Spark alpha(float a) { alpha = a; return this; }
        /** Three flat colours in turn instead of a blend, the way fire is drawn. */
        public Spark burning(int rgb) { middle = rgb; return this; }
        /** Drawn as a line along its flight. */
        public Spark streak() { streak = true; return this; }
        /** Falls in toward a point instead of flying free. */
        public Spark toward(Vec3 p) { toward = p; return this; }
    }

    public static Spark add(Layer layer, Cell cell, Vec3 at, Vec3 speed, double size, int life, int from, int to) {
        Spark s = new Spark(layer, cell, at, speed, size, life, from, to);
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        boolean skip = status == ParticleStatus.MINIMAL ? RANDOM.nextInt(4) != 0 : status == ParticleStatus.DECREASED && RANDOM.nextInt(2) != 0;
        // One in three is left out: fewer reads better at 16 pixels a block.
        if (!skip && LIVE.size() < MAX && RANDOM.nextInt(3) != 0) LIVE.add(s);
        return s;
    }

    public static Vec3 any() {
        return new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian()).normalize();
    }

    public static double range(double lo, double hi) {
        return lo + RANDOM.nextDouble() * (hi - lo);
    }

    static void tick() {
        LIVE.removeIf(s -> {
            s.before = s.at;
            if (s.toward != null) {
                Vec3 in = s.toward.subtract(s.at);
                double d = in.length();
                if (d < 0.5) return true;
                // Round and in: a spiral.
                s.speed = in.scale(0.16 / d + 0.05).add(new Vec3(-in.z, 0, in.x).scale(0.22 / Math.sqrt(d + 0.2)));
            } else {
                s.speed = s.speed.scale(s.drag).subtract(0, s.gravity, 0);
            }
            s.at = s.at.add(s.speed);
            return ++s.age >= s.life;
        });
    }

    static void draw(FxCanvas c, float partial) {
        for (Spark s : LIVE) {
            float t = (s.age + partial) / s.life;
            Vec3 at = s.before.lerp(s.at, partial);
            double near = at.distanceTo(c.eye);
            if (near < NEAR || at.subtract(c.eye).dot(c.look) < 0.1) continue;
            double size = s.grow < 0 ? s.size * (1 - t * t) : s.size * Mth.lerp(1 - (1 - t) * (1 - t), 1, s.grow);
            float alpha = s.alpha * Math.min(1, (1 - t) * 2.5f) * (float) Math.min(1, (near - NEAR) / 2);
            if (s.cell == Cell.SMOKE) {
                // Puffs shrink away instead of thinning out: big see-through circles over each other look like bubbles.
                size = s.size * Mth.lerp(t, 1, 1 + (s.grow - 1) * 0.5) * (1 - t * t);
                alpha = Math.min(0.7f, s.alpha * 1.6f) * (float) Mth.clamp((near - 2.5) / 3, 0, 1);
            }
            size = FxCanvas.pixels(size);
            int rgb = s.middle < 0 ? FxCanvas.mix(s.from, s.to, t) : t < 0.25f ? s.from : t < 0.6f ? s.middle : s.to;
            if (s.streak) {
                Vec3 tail = at.subtract(s.speed.scale(1.4));
                c.strip(s.layer, Cell.WHITE, tail, at, size * 0.5, size, rgb, alpha * 0.3f, rgb, alpha);
            } else {
                c.sprite(s.layer, s.cell, at, size, s.turn, rgb, alpha);
            }
        }
    }

    static void clear() {
        LIVE.clear();
    }
}
