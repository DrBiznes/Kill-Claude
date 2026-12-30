package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.Effects.band;
import static com.killclaude.items.fx.client.Effects.easeOut;
import static com.killclaude.items.fx.client.ItemFxClient.RANDOM;
import static com.killclaude.items.fx.client.ItemFxClient.jitter;
import static com.killclaude.items.fx.client.ItemFxClient.spawn;
import static com.killclaude.items.fx.client.Tiered.BLOOD;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.items.fx.FxParticles;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What bleeding looks like: the wound, every beat of it, the drops left on the ground, and Segfault's burst. */
final class Blood {
    private Blood() {}

    private static final int DROP_TICKS = 100, MOST_DROPS = 160;

    private static final class Drop {
        final Vec3 at;
        final double size;
        int left = DROP_TICKS;

        Drop(Vec3 at, double size) {
            this.at = at;
            this.size = size;
        }
    }

    /** The trail: drops that lie where somebody bled. */
    private static final Deque<Drop> DROPS = new ArrayDeque<>();

    static void clear() {
        DROPS.clear();
    }

    static boolean none() {
        return DROPS.isEmpty();
    }

    static void drop(Vec3 ground, double size) {
        if (DROPS.size() >= MOST_DROPS) DROPS.removeFirst();
        DROPS.addLast(new Drop(ground.add(jitter(0.25), 0.02, jitter(0.25)), size * (0.7 + RANDOM.nextDouble() * 0.6)));
    }

    static void tick() {
        DROPS.removeIf(d -> --d.left <= 0);
    }

    static void draw(FxCanvas g, Vec3 eye) {
        for (Drop d : DROPS) {
            if (eye.distanceToSqr(d.at) > 900) continue;
            float a = Mth.clamp(d.left / 30f, 0, 1);
            g.floor(Layer.ALPHA, Cell.GLOW, d.at, d.size * 1.7, 0, BLOOD.body(), a);
            g.floor(Layer.ALPHA, Cell.GLOW, d.at.add(0, 0.004, 0), d.size, 0, BLOOD.edge(), a);
        }
    }

    /** One beat of the bleeding: it pumps out, more the more wounds there are. */
    static void beat(Vec3 middle, double half, int wounds) {
        int n = Math.min(18, 4 + 2 * wounds);
        for (int i = 0; i < n; i++) {
            spawn(FxParticles.DROP, middle.add(jitter(half), jitter(0.3), jitter(half)), jitter(0.12), 0.08 + jitter(0.08), jitter(0.12), 1.2f);
        }
    }

    /** A wound is opened: a red slash across them. */
    static final class Wound extends Effect {
        private final Vec3 from;
        private final int target;
        private final double lean = jitter(0.5);

        Wound(Vec3 at, int target) {
            super(8);
            this.from = at;
            this.target = target;
            for (int i = 0; i < 7; i++) spawn(FxParticles.DROP, at, jitter(0.18), 0.1 + jitter(0.1), jitter(0.18), 1.3f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = 1 - Mth.clamp((t - 3) / (life - 3), 0, 1);
            Vec3 at = Effects.Bolt.end(target, from, partial);
            Vec3 toward = eye.subtract(at).normalize();
            // In front of the body, or it would be inside it.
            Vec3 middle = at.add(toward.scale(0.45)), side = toward.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 slant = side.add(0, -0.9 + lean, 0).normalize();
            double reach = 0.55 * easeOut(t / 2);
            Vec3 one = middle.subtract(slant.scale(reach)), two = middle.add(slant.scale(reach));
            float near = a * Effect.near(eye, middle);
            g.strip(Layer.ALPHA, Cell.WHITE, one, middle, 0.005, 0.07, BLOOD.edge(), near, BLOOD.body(), near);
            g.strip(Layer.ALPHA, Cell.WHITE, middle, two, 0.07, 0.005, BLOOD.body(), near, BLOOD.edge(), near);
            g.strip(Layer.ADD, Cell.BEAM, one, two, 0.03, 0.03, BLOOD.core(), near, BLOOD.body(), near);
        }
    }

    /** Segfault: the fallen one bursts, and a ring shows how far it reaches. */
    static final class Burst extends Effect {
        private final Vec3 heart, ground;
        private final double radius;

        Burst(Vec3 heart, Vec3 ground, double radius) {
            super(18);
            this.heart = heart;
            this.ground = ground;
            this.radius = radius;
            for (int i = 0; i < 32; i++) spawn(FxParticles.DROP, heart, jitter(0.35), 0.15 + jitter(0.25), jitter(0.35), 1.7f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = 1 - Mth.clamp((t - 7) / (life - 7), 0, 1);
            band(g, eye, ground, radius * easeOut(t / 6), 0.55, 0.5 * a, BLOOD, a);
            if (t < 6) g.light(heart, 1.1, BLOOD, (1 - t / 6) * Effect.near(eye, heart));
            g.floor(Layer.ALPHA, Cell.CRACKS, ground.add(0, 0.03, 0), Math.min(1.6, radius * 0.5) * easeOut(t / 4), 1.1f, BLOOD.edge(), a);
        }
    }

    /** And it reaches each one it infects: a gout that arcs over to them and splashes. */
    static final class Link extends Effect {
        private static final int FLIGHT = 6;
        private final Vec3 from, to;
        private final int target;

        Link(Vec3 from, Vec3 to, int target) {
            super(FLIGHT + 4);
            this.from = from;
            this.to = to;
            this.target = target;
        }

        private Vec3 end(float partial) {
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(target);
            return e == null ? to : e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0);
        }

        private Vec3 along(Vec3 stop, double k) {
            return from.lerp(stop, k).add(0, Math.sin(Math.PI * k) * 1.0, 0);
        }

        @Override
        void tick() {
            if (age != FLIGHT) return;
            Vec3 at = end(1);
            spawn(FxParticles.FLASH, at, 0, 0, 0, 0.6f);
            beat(at, 0.3, 4);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float head = Math.min(1, time(partial) / FLIGHT), tail = Mth.clamp((time(partial) - 3) / (FLIGHT + 1), 0, 1);
            if (tail >= head) return;
            Vec3 stop = end(partial), last = along(stop, tail);
            for (int i = 1; i <= 8; i++) {
                double k = tail + (head - tail) * i / 8.0;
                Vec3 at = along(stop, k);
                float a = Effect.near(eye, at);
                g.strip(Layer.ALPHA, Cell.WHITE, last, at, 0.02 + 0.008 * i, 0.02 + 0.008 * (i + 1), BLOOD.edge(), a, BLOOD.body(), a);
                last = at;
            }
            g.sprite(Layer.ALPHA, Cell.GLOW, last, 0.2, 0, BLOOD.body(), Effect.near(eye, last));
        }
    }
}
