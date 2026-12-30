package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.ItemFxClient.RANDOM;
import static com.killclaude.items.fx.client.ItemFxClient.jitter;
import static com.killclaude.items.fx.client.ItemFxClient.spawn;

import com.killclaude.items.fx.Ladder;
import com.killclaude.items.Tier;
import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.items.Passive;
import com.killclaude.items.fx.FxParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The shapes: rings, ice, lightning and missiles, drawn with the spells' canvas. */
final class Effects {
    private Effects() {}

    /** The player's teal, for what is neither fire nor ice. */
    static final Palette TEAL = new Palette(0xF0FFFC, 0x1FD4C0, 0x0F7A70, Cell.RUNE_LIGHT);
    static final Palette FIRE = new Palette(0xFFF7CC, 0xFFB12E, 0xD33A14, Cell.RUNE_FIRE);
    static final Palette ICE = new Palette(0xFFFFFF, 0xB8E8FF, 0x3C86DC, Cell.RUNE_FROST);

    static float easeOut(float t) {
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t;
    }

    static Vec3 round(Vec3 middle, double angle, double radius) {
        return middle.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    /**
     * A band on the ground whose outer edge is at {@code radius}, and a low wall of light standing on that edge.
     * The edge is the real reach, so nothing of it is drawn beyond.
     */
    static void band(FxCanvas g, Vec3 eye, Vec3 middle, double radius, double wide, double tall, Palette c, float alpha) {
        if (alpha <= 0.01f || radius <= 0.05) return;
        int n = Mth.clamp((int) (radius * 10), 20, 64);
        double inner = Math.max(0, radius - wide), half = Math.max(0, radius - wide * 0.35);
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            Vec3 o0 = round(middle, a0, radius), o1 = round(middle, a1, radius), m0 = round(middle, a0, half), m1 = round(middle, a1, half),
                    i0 = round(middle, a0, inner), i1 = round(middle, a1, inner);
            float fade = alpha * Effect.near(eye, o0);
            if (fade <= 0.01f) continue;
            g.quad(Layer.ALPHA, Cell.WHITE, i0, i1, m1, m0, c.edge(), 0, c.body(), fade * 0.8f);
            g.quad(Layer.ALPHA, Cell.WHITE, m0, m1, o1, o0, c.body(), fade * 0.8f, c.edge(), fade);
            g.quad(Layer.ADD, Cell.WHITE, m0, m1, o1, o0, c.core(), fade * 0.7f, c.body(), fade * 0.4f);
            if (tall > 0.05) g.quad(Layer.ADD, Cell.WHITE, o0, o1, o1.add(0, tall, 0), o0.add(0, tall, 0), c.body(), fade * 0.65f, c.edge(), 0);
        }
    }

    /**
     * Warm Boot Band: one burst of fire round whoever was struck, on the Uncommon rung. It burns further than that rung reaches,
     * so a thin ring runs on to the real radius.
     */
    static final class FireRing extends Effect {
        private static final int GROW = 5;
        private static final Ladder STEP = Ladder.of(Tier.UNCOMMON);
        private final Vec3 middle;
        private final double radius;

        FireRing(Vec3 middle, double radius) {
            super(STEP.ticks());
            this.middle = middle;
            this.radius = radius;
            spawn(FxParticles.FLASH, middle.add(0, 0.8, 0), 0, 0, 0, 1);
            for (int i = 0; i < STEP.pieces(); i++) {
                double a = i * Math.PI * 2 / STEP.pieces() + jitter(0.2);
                spawn(i % 3 == 0 ? FxParticles.EMBER : FxParticles.FLAME, middle.add(0, 0.4, 0), Math.cos(a) * 0.11, 0.05 + jitter(0.04), Math.sin(a) * 0.11,
                        0.8f + RANDOM.nextFloat() * 0.3f);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), out = easeOut(t / GROW), alpha = 1 - Mth.clamp((t - GROW) / (life - GROW), 0, 1);
            band(g, eye, middle, Math.min(radius, STEP.size()) * out, 0.5, 0.6 * alpha, FIRE, alpha);
            if (radius > STEP.size()) band(g, eye, middle, radius * out, 0.12, 0, FIRE, 0.8f * alpha);
            g.light(middle.add(0, 0.7, 0), STEP.light(), FIRE, alpha * Effect.near(eye, middle));
        }
    }

    /**
     * Shards of ice break out of the ground round whoever was struck, then sink: the Cold Boot Band's on the Uncommon rung,
     * and the smaller one of a freeze.
     */
    static final class Frost extends Effect {
        private final Vec3 middle;
        private final double radius;
        private final double[][] shards;

        Frost(Vec3 middle, double reach, boolean band) {
            super(band ? Ladder.of(Tier.UNCOMMON).ticks() : 18);
            this.middle = middle;
            this.radius = band ? Math.min(reach, Ladder.of(Tier.UNCOMMON).size()) : reach;
            shards = new double[Mth.clamp((int) (radius * 9), 9, band ? Ladder.of(Tier.UNCOMMON).pieces() : 36)][];
            for (int i = 0; i < shards.length; i++) {
                double a = i * Math.PI * 2 / shards.length + jitter(0.15);
                // Angle, how far out, how tall, how far it leans out.
                shards[i] = new double[] {a, radius * (0.7 + RANDOM.nextDouble() * 0.3), 0.5 + RANDOM.nextDouble() * 0.7, 0.15 + RANDOM.nextDouble() * 0.3};
            }
            for (int i = 0; i < (band ? 10 : 20); i++) spawn(FxParticles.FROST, middle.add(0, 0.6, 0), jitter(0.25), 0.1 + jitter(0.15), jitter(0.25), 1);
            for (int i = 0; i < (band ? 6 : 8); i++) {
                double a = i * Math.PI / (band ? 3 : 4);
                spawn(FxParticles.CLOUD, middle.add(0, 0.2, 0), Math.cos(a) * 0.12, 0.01, Math.sin(a) * 0.12, 1);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), up = easeOut(t / 3), down = Mth.clamp((t - life * 0.6f) / (life * 0.4f), 0, 1);
            band(g, eye, middle, radius * up, 0.45, 0, ICE, 1 - down);
            for (double[] shard : shards) {
                Vec3 base = round(middle, shard[0], shard[1]);
                double tall = shard[2] * up * (1 - down);
                // Ice is solid and can't fade: right in front of the eyes it is left out.
                if (tall < 0.05 || eye.distanceTo(base) < 2) continue;
                Vec3 tip = base.add(Math.cos(shard[0]) * shard[3] * tall, tall, Math.sin(shard[0]) * shard[3] * tall);
                g.crystal(Cell.ICE, base, tip, 0.11 * (1 - down) + 0.02, ICE.edge(), ICE.core());
            }
        }
    }

    /** A blast: a flash where it went off and a plain wave over the ground, as strong as the damage. */
    static final class Shockwave extends Effect {
        private static final int GROW = 5;
        private final Vec3 heart, middle;
        private final double radius;
        private final float strength;

        Shockwave(Vec3 heart, Vec3 middle, double radius, float strength) {
            super(11);
            this.heart = heart;
            this.middle = middle;
            this.radius = radius;
            this.strength = strength;
            spawn(FxParticles.FLASH, heart, 0, 0, 0, 1 + 2 * strength);
            int puffs = 6 + Math.round(14 * strength);
            for (int i = 0; i < puffs; i++) {
                double a = i * Math.PI * 2 / puffs + jitter(0.2), speed = radius / 10 * (0.8 + RANDOM.nextDouble() * 0.6);
                spawn(FxParticles.SMOKE, heart, Math.cos(a) * speed, jitter(0.05) + 0.02, Math.sin(a) * speed, 0.8f + strength);
            }
            for (int i = 0; i < 4 + Math.round(10 * strength); i++) spawn(FxParticles.SPARK, heart, jitter(0.5), jitter(0.35), jitter(0.5), 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), out = easeOut(t / GROW), alpha = (1 - Mth.clamp((t - GROW) / (life - GROW), 0, 1)) * (0.6f + 0.4f * strength);
            band(g, eye, middle, radius * out, 0.35 + 0.5 * strength, (0.3 + 0.8 * strength) * (1 - t / (life + 1)), TEAL, alpha);
            if (t < 4) g.light(heart, (0.6 + 1.2 * strength) * (0.5 + t / 8), TEAL, (1 - t / 4) * near(eye, heart));
        }
    }

    /** Lightning between two, jagged and branching, a new shape every other tick. */
    static final class Bolt extends Effect {
        private final Vec3 a, b;
        private final int from, to;
        private final long seed = RANDOM.nextInt(1 << 20);

        private final boolean heavy;
        /** The worn model it leaves from, or null. */
        private final Passive item;

        /** Which of Load Balancer's jumps, from 1; 0 for any other bolt. */
        private final int jump;

        Bolt(Vec3 a, Vec3 b, int from, int to, boolean heavy, @Nullable Passive item, int jump) {
            super(heavy ? 10 : item == Passive.LOAD_BALANCER ? 8 : 6);
            this.jump = jump;
            if (jump > 0) {
                spawn(FxParticles.FLASH, b, 0, 0, 0, 0.5f + 0.35f * Math.min(5, jump));
                for (int i = 0; i < 2 + 2 * Math.min(5, jump); i++) spawn(FxParticles.GOLD, b, jitter(0.25), jitter(0.25), jitter(0.25), 0.9f);
            }
            this.a = a;
            this.b = b;
            this.from = from;
            this.to = to;
            this.heavy = heavy;
            this.item = item;
            if (heavy) {
                spawn(FxParticles.FLASH, b, 0, 0, 0, 1.6f);
                for (int i = 0; i < 6; i++) spawn(FxParticles.SPARK, b, jitter(0.3), jitter(0.3), jitter(0.3), 1.2f);
            }
        }

        /** Where an end is now: on its entity while that is there. */
        static Vec3 end(int id, Vec3 fallback, float partial) {
            Minecraft mc = Minecraft.getInstance();
            Entity e = id < 0 || mc.level == null ? null : mc.level.getEntity(id);
            return e == null ? fallback : e.getPosition(partial).add(0, e.getBbHeight() * (e == mc.player ? 0.65 : 0.5), 0);
        }

        /** An end close to the viewer's eyes is moved along the bolt until it is clear of them. */
        static Vec3 clear(Vec3 eye, Vec3 end, Vec3 other) {
            Vec3 at = end;
            for (int i = 1; i <= 8 && eye.distanceTo(at) < 2.2; i++) at = end.lerp(other, i / 10.0);
            return at;
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            Vec3 start = end(from, a, partial), stop = end(to, b, partial);
            Minecraft mc = Minecraft.getInstance();
            // Load Balancer says which jump with it; its own model is not where it starts.
            WornSpot.At spot = item == null || item == Passive.LOAD_BALANCER || mc.level == null || !(mc.level.getEntity(from) instanceof Player wearer) ? null : WornSpot.of(wearer, item, partial);
            if (spot != null) start = spot.pos();
            // From a worn model it starts right there; else it is kept clear of the viewer's eyes.
            Vec3 p = spot != null ? start : clear(eye, start, stop), q = clear(eye, stop, start);
            float t = time(partial), alpha = 1 - Mth.clamp((t - 3) / (life - 2), 0, 1);
            long shape = seed + age / 2 * 7919L;
            // What runs from the chain's unit to its first enemy only feeds it: a thin line, clearly not a hit.
            if (item == Passive.CHAIN_OF_THOUGHT) {
                g.lightning(p, q, 0.012, shape, 0, TEAL, alpha * 0.45f);
                return;
            }
            if (jump > 0) {
                // Thicker, further forked and more golden with every jump.
                int n = Math.min(5, jump);
                g.lightning(p, q, 0.045 * n, shape, n, TEAL, alpha);
                if (n > 1) g.lightning(p, q, 0.018 * n, shape + 2, 0, Tiered.GOLD, alpha);
                g.light(q, 0.3 + 0.22 * n, n > 2 ? Tiered.GOLD : TEAL, alpha * near(eye, q));
                return;
            }
            g.lightning(p, q, heavy ? 0.13 : 0.06, shape, heavy ? 5 : 2, TEAL, alpha);
            if (heavy) g.light(q, 1.1, TEAL, alpha * near(eye, q));
            // A thinner second strand, so that it reads as current and not as a rope.
            g.lightning(p, q, 0.025, shape + 1, 0, TEAL, alpha * 0.7f);
            g.light(p, 0.3, TEAL, alpha * near(eye, p));
            g.light(q, 0.55, TEAL, alpha * near(eye, q));
        }
    }

    /** Where a Legendary's missile struck: a ring and a light that linger a moment. */
    static final class Strike extends Effect {
        private final Vec3 at;

        Strike(Vec3 at) {
            super(14);
            this.at = at;
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = 1 - Mth.clamp((t - 4) / (life - 4), 0, 1), near = near(eye, at);
            g.light(at, 1.5 * (1 - t / (life * 1.5)), TEAL, a * near);
            g.light(at, 0.8, FIRE, a * near);
            band(g, eye, at, 1.8 * easeOut(t / 6), 0.3, 0.2, TEAL, a);
        }
    }

    /** A small rocket with a bright head. The server says where it is every tick; it leaves smoke behind. */
    static final class Missile {
        private static final int WHITE = 0xE8EEEE, TEAL_BODY = 0x1FD4C0, DARK = 0x3A4A4E;
        private Vec3 from, to;
        /** Ticks since it was last told of. */
        private int quiet;
        private boolean moved;

        private final boolean heavy;
        /** How far from where the server has it, it is drawn as it leaves the launcher; gone after a few ticks. */
        private final Vec3 launch;
        private int age;

        Missile(Vec3 at, boolean heavy, Vec3 launch) {
            this.from = this.to = at;
            this.heavy = heavy;
            this.launch = launch;
            Vec3 start = at.add(launch);
            for (int i = 0; i < (heavy ? 8 : 4); i++) spawn(FxParticles.SMOKE, start, jitter(0.1), jitter(0.06), jitter(0.1), heavy ? 1.4f : 1);
        }

        private Vec3 off(float partial) {
            return launch.scale(Math.max(0, 1 - (age + partial) / 8));
        }

        void move(Vec3 from, Vec3 to) {
            this.from = from;
            this.to = to;
            this.quiet = 0;
            this.moved = true;
        }

        /** @return whether it is gone */
        boolean tick() {
            age++;
            if (moved) {
                Vec3 back = from.subtract(to), off = off(0);
                for (int i = 0; i < (heavy ? 5 : 3); i++) {
                    Vec3 at = to.add(off).add(back.scale((i + 1.0) / (heavy ? 5 : 3)));
                    spawn(FxParticles.SMOKE, at.add(jitter(0.05), jitter(0.05), jitter(0.05)), jitter(0.008), jitter(0.008), jitter(0.008), heavy ? 1.5f : 0.8f);
                }
                if (heavy) spawn(FxParticles.SPARK, to.add(off), jitter(0.08), jitter(0.08), jitter(0.08), 0.8f);
                spawn(FxParticles.EMBER, to, back.x * 0.2 + jitter(0.06), back.y * 0.2 + jitter(0.06), back.z * 0.2 + jitter(0.06), 1);
                moved = false;
            }
            return ++quiet > 3;
        }

        void draw(FxCanvas g, Vec3 eye, float partial) {
            Vec3 way = to.subtract(from);
            if (way.lengthSqr() < 1.0e-6) return;
            Vec3 at = from.lerp(to, quiet > 1 ? 1 : partial).add(off(partial)), d = way.normalize();
            double big = heavy ? 1.6 : 1;
            if (eye.distanceTo(at) < 1.5) return;
            Vec3 x = d.cross(Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), y = d.cross(x);
            Vec3 tail = at.subtract(d.scale(0.28 * big)), neck = at.add(d.scale(0.14 * big)), nose = at.add(d.scale(0.36 * big));
            Vec3[] corner = {x.add(y), y.subtract(x), x.add(y).scale(-1), x.subtract(y)};
            for (int i = 0; i < 4; i++) {
                Vec3 a = corner[i].scale(0.07 * big), b = corner[(i + 1) & 3].scale(0.07 * big);
                float shade = i < 2 ? 1 : 0.7f;
                int body = FxCanvas.mix(DARK, WHITE, shade), cone = FxCanvas.mix(DARK, TEAL_BODY, shade);
                g.quad(Layer.SOLID, Cell.WHITE, tail.add(a), tail.add(b), neck.add(b), neck.add(a), body, 1, body, 1);
                g.quad(Layer.SOLID, Cell.WHITE, neck.add(a), neck.add(b), nose, nose, cone, 1, cone, 1);
                // A fin on each corner.
                Vec3 out = corner[i].scale(0.15 * big);
                g.quad(Layer.SOLID, Cell.WHITE, tail.add(a), tail.add(out).subtract(d.scale(0.06)), tail.add(out).add(d.scale(0.06)), tail.add(a).add(d.scale(0.2)),
                        TEAL_BODY, 1, TEAL_BODY, 1);
            }
            float near = Effect.near(eye, at);
            g.light(nose, 0.3 * big * big, TEAL, near);
            g.light(tail.subtract(d.scale(0.08)), 0.34 * big * big, FIRE, near);
            g.strip(Layer.ADD, Cell.BEAM, tail, tail.subtract(d.scale(heavy ? 2.2 : 0.8)), 0.09 * big * big, 0.02, TEAL.core(), near, TEAL.body(), 0);
        }
    }
}
