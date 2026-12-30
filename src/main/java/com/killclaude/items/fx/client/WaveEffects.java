package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.Effects.TEAL;
import static com.killclaude.items.fx.client.Effects.band;
import static com.killclaude.items.fx.client.Effects.easeOut;
import static com.killclaude.items.fx.client.Effects.round;
import static com.killclaude.items.fx.client.ItemFxClient.RANDOM;
import static com.killclaude.items.fx.client.ItemFxClient.jitter;
import static com.killclaude.items.fx.client.ItemFxClient.spawn;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.items.fx.FxParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The shapes of the first wave of items 2.0. */
final class WaveEffects {
    private WaveEffects() {}

    /** A shocked enemy's passed-on lightning: one thin white strand, gone in three ticks. */
    static final class Zap extends Effect {
        private final Vec3 a, b;
        private final int from, to;
        private final long seed = RANDOM.nextInt(1 << 20);

        Zap(Vec3 a, Vec3 b, int from, int to) {
            super(3);
            this.a = a;
            this.b = b;
            this.from = from;
            this.to = to;
            spawn(FxParticles.SPARK, b, 0, 0, 0, 1.2f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            Vec3 start = Effects.Bolt.end(from, a, partial), stop = Effects.Bolt.end(to, b, partial);
            float alpha = 1 - Mth.clamp((time(partial) - 1) / life, 0, 1);
            // A new shape every tick: quicker than the other lightning.
            g.lightning(Effects.Bolt.clear(eye, start, stop), Effects.Bolt.clear(eye, stop, start), 0.015, seed + age * 7919L, 0, Auras.SPARKS, alpha);
        }
    }

    /** Jump Table: rings that leave the feet, widening as they drop, and the true reach marked on the ground. */
    static final class JumpRing extends Effect {
        private final Vec3 feet, ground;
        private final double radius;

        JumpRing(Vec3 feet, Vec3 ground, double radius) {
            super(10);
            this.feet = feet;
            this.ground = ground;
            this.radius = radius;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                spawn(FxParticles.CLOUD, feet, Math.cos(a) * radius / 9, -0.18, Math.sin(a) * radius / 9, 0.8f);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), fade = 1 - Mth.clamp((t - 5) / (life - 5), 0, 1);
            double deep = Math.min(1.6, feet.y - ground.y + 0.6);
            for (int i = 0; i < 3; i++) {
                float out = easeOut((t - i) / 6);
                if (t <= i) continue;
                band(g, eye, feet.add(0, -deep * out, 0), radius * out, 0.22, 0, TEAL, fade * (1 - 0.25f * i));
            }
            // Streaks down and out, so that it reads as a push and not as a blast.
            float out = easeOut(t / 5);
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                Vec3 tip = round(feet.add(0, -deep * out, 0), a, radius * out * 0.9);
                Vec3 tail = feet.lerp(tip, 0.55);
                g.strip(Layer.ADD, Cell.BEAM, tail, tip, 0.01, 0.06, TEAL.body(), 0, TEAL.core(), fade * Effect.near(eye, tip));
            }
        }
    }

    /** Return Call: the bolt wheels round where its enemy fell and is off again. */
    static final class Turn extends Effect {
        private final Vec3 at, way;

        Turn(Vec3 at, Vec3 way) {
            super(9);
            this.at = at;
            this.way = way.lengthSqr() < 1.0e-6 ? new Vec3(0, 1, 0) : way.normalize();
            spawn(FxParticles.FLASH, at, 0, 0, 0, 1.3f);
            for (int i = 0; i < 10; i++) spawn(FxParticles.SPARK, at, this.way.x * 0.3 + jitter(0.12), this.way.y * 0.3 + jitter(0.12), this.way.z * 0.3 + jitter(0.12), 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), alpha = (1 - Mth.clamp((t - 5) / (life - 5), 0, 1)) * near(eye, at);
            // A hook of light facing the viewer, three quarters of a circle, chasing its own head.
            Vec3 look = at.subtract(eye).normalize(), x = look.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(look);
            double turned = easeOut(t / 6) * Math.PI * 1.6, size = 0.75;
            Vec3 last = null;
            for (int i = 0; i <= 12; i++) {
                double a = -Math.PI / 2 + turned * i / 12;
                Vec3 p = at.add(x.scale(Math.cos(a) * size)).add(y.scale(Math.sin(a) * size));
                float strong = alpha * (i / 12f);
                if (last != null) g.strip(Layer.ADD, Cell.WHITE, last, p, 0.015 + i * 0.006, 0.015 + (i + 1) * 0.006, TEAL.body(), strong, TEAL.core(), strong);
                last = p;
            }
            if (last != null) g.light(last, 0.35, TEAL, alpha);
            g.strip(Layer.ADD, Cell.BEAM, at, at.add(way.scale(1.6 * easeOut(t / 4))), 0.12, 0.02, TEAL.core(), alpha, TEAL.body(), 0);
        }
    }

    /** A heal or a piece of gold: it flies from where it came to its owner and breaks into little signs in front of them. */
    static final class Gift extends Effect {
        private static final int FLIGHT = 8;
        private final Vec3 from;
        private final int owner;
        private final DeferredHolder<ParticleType<?>, SimpleParticleType> sort;
        private final int signs;

        Gift(Vec3 from, int owner, DeferredHolder<ParticleType<?>, SimpleParticleType> sort, int signs) {
            super(FLIGHT + 1);
            this.from = from;
            this.owner = owner;
            this.sort = sort;
            this.signs = signs;
        }

        /** In front of them, where their own eyes find it. */
        private Vec3 chest(float partial) {
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(owner);
            if (e == null) return from;
            Vec3 look = e.getViewVector(partial);
            return e.getPosition(partial).add(look.x * 1.1, e.getBbHeight() * 0.55, look.z * 1.1);
        }

        /** What came from their own feet has no way to go. */
        private boolean near() {
            return from.distanceToSqr(chest(1)) < 4;
        }

        @Override
        void tick() {
            boolean here = near();
            if (age != (here ? 1 : FLIGHT)) return;
            Vec3 at = chest(1);
            for (int i = 0; i < signs; i++) {
                spawn(sort, at.add(jitter(0.45), jitter(0.3) - 0.15, jitter(0.45)), jitter(0.01), 0.03 + RANDOM.nextDouble() * 0.04, jitter(0.01), 1);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial) / FLIGHT;
            if (t > 1 || near()) return;
            Vec3 to = chest(partial);
            double k = t * t;
            Vec3 at = from.lerp(to, k).add(0, Math.sin(Math.PI * k) * 0.8, 0), back = from.lerp(to, k * 0.7).add(0, Math.sin(Math.PI * k * 0.7) * 0.8, 0);
            boolean gold = sort == FxParticles.GOLD;
            int body = gold ? 0xFFCC40 : 0xFF7AAC, core = gold ? 0xFFFAD6 : 0xFFEBF4;
            float alpha = (float) Mth.clamp((eye.distanceTo(at) - 0.4) / 0.8, 0, 1);
            g.sprite(Layer.ALPHA, Cell.GLOW, at, 0.22, 0, body, alpha);
            g.sprite(Layer.ADD, Cell.STAR, at, 0.16, t * 4, core, alpha);
            g.strip(Layer.ADD, Cell.BEAM, back, at, 0.01, 0.07, body, 0, body, alpha);
        }
    }

    /** What Payload adds to a blast: white spears out to the rim and a second wave behind the first. */
    static final class Payload extends Effect {
        private final Vec3 heart, middle;
        private final double radius;
        private final double turn = RANDOM.nextDouble() * Math.PI;

        Payload(Vec3 heart, Vec3 middle, double radius) {
            super(12);
            this.heart = heart;
            this.middle = middle;
            this.radius = radius;
            spawn(FxParticles.FLASH, heart, 0, 0, 0, 2.6f);
            for (int i = 0; i < 12; i++) spawn(FxParticles.EMBER, heart, jitter(0.35), 0.2 + jitter(0.2), jitter(0.35), 1.6f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), fade = 1 - Mth.clamp((t - 6) / (life - 6), 0, 1);
            if (t > 3) band(g, eye, middle, radius * easeOut((t - 3) / 6), 0.3, 0.7 * fade, Auras.SPARKS, fade);
            float out = easeOut(t / 4), gone = 1 - Mth.clamp((t - 3) / 5, 0, 1);
            for (int i = 0; i < 9 && gone > 0; i++) {
                double a = turn + i * Math.PI * 2 / 9;
                Vec3 tip = heart.add(Math.cos(a) * radius * out, 0.2 + (i % 3) * 0.5 * out, Math.sin(a) * radius * out);
                g.strip(Layer.ADD, Cell.BEAM, heart, tip, 0.16 * gone, 0.01, 0xFFFFFF, gone * near(eye, heart), TEAL.body(), gone * near(eye, tip));
            }
        }
    }
}
