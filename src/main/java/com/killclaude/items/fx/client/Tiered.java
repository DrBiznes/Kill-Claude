package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.Effects.FIRE;
import static com.killclaude.items.fx.client.Effects.ICE;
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
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.fx.FxParticles;
import com.killclaude.items.fx.Ladder;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The shapes that climb the rarity ladder ({@link Ladder}), and the flashes on worn models. */
final class Tiered {
    private Tiered() {}

    static final Palette GOLD = new Palette(0xFFFBE0, 0xFFC93C, 0xC07A10, Cell.RUNE_LIGHT);
    static final Palette CLOVER = new Palette(0xE8FFD0, 0x6FE04A, 0x1F7A22, Cell.RUNE_LIGHT);
    static final Palette STORM = new Palette(0xFFFFFF, 0x7FE8FF, 0x1C5A8E, Cell.RUNE_LIGHT);
    static final Palette BLOOD = new Palette(0xFF9A8C, 0xD81E24, 0x6E060C, Cell.RUNE_VOID);
    static final Palette VIOLET = new Palette(0xF4ECFF, 0xA77CFF, 0x4A2A9A, Cell.RUNE_VOID);

    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** Fades from 1 to 0 over the last part of a life. */
    private static float fade(float t, int life, float from) {
        return 1 - Mth.clamp((t - from) / (life - from), 0, 1);
    }

    /** A star of light that faces the viewer: the spikes of a flash. */
    private static void burst(FxCanvas g, Vec3 eye, Vec3 at, int spikes, double length, double wide, double turn, Palette c, float alpha) {
        if (alpha <= 0.01f) return;
        Vec3 look = at.subtract(eye).normalize(), x = look.cross(Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize(), y = x.cross(look);
        float near = alpha * Effect.near(eye, at);
        for (int i = 0; i < spikes; i++) {
            double a = turn + i * Math.PI * 2 / spikes, l = length * (i % 2 == 0 ? 1 : 0.55);
            g.strip(Layer.ADD, Cell.BEAM, at, at.add(x.scale(Math.cos(a) * l)).add(y.scale(Math.sin(a) * l)), wide, 0.005, c.core(), near, c.body(), 0);
        }
    }

    // ---- Legendary ---------------------------------------------------------------------------

    /** A blast with a heart of fire: Blast Radius, and bigger and layered for Cascading Failure. */
    static final class Fireball extends Effect {
        private final Vec3 heart, ground;
        private final double radius;
        private final float strength;
        private final boolean cascade;

        Fireball(Vec3 heart, Vec3 ground, double radius, float strength, boolean cascade) {
            super(cascade ? Ladder.of(Tier.LEGENDARY).ticks() : 18);
            this.heart = heart;
            this.ground = ground;
            this.radius = radius;
            this.strength = strength;
            this.cascade = cascade;
            spawn(FxParticles.FLASH, heart, 0, 0, 0, cascade ? 4 : 2.2f + strength);
            int puffs = cascade ? 20 : 8;
            for (int i = 0; i < puffs; i++) {
                double a = i * Math.PI * 2 / puffs + jitter(0.2), speed = radius / 12 * (0.7 + RANDOM.nextDouble() * 0.6);
                spawn(FxParticles.SMOKE, heart, Math.cos(a) * speed, 0.02 + jitter(0.05), Math.sin(a) * speed, cascade ? 2 : 1.3f);
                spawn(FxParticles.FLAME, heart, Math.cos(a) * speed, 0.05 + jitter(0.08), Math.sin(a) * speed, cascade ? 1.6f : 1);
            }
            for (int i = 0; i < (cascade ? 24 : 8); i++) spawn(FxParticles.EMBER, heart, jitter(0.4), 0.2 + jitter(0.25), jitter(0.4), 1.5f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), out = easeOut(t / 5), near = Effect.near(eye, heart);
            // The ball: hot inside, gone in a moment.
            float hot = fade(t, 9, 2) * near;
            if (hot > 0) {
                double size = radius * (cascade ? 0.55 : 0.4) * (0.4 + 0.6 * easeOut(t / 4));
                g.light(heart, size * 1.8, FIRE, hot);
                g.sprite(Layer.ADD, Cell.GLOW, heart, size * 0.8, 0, 0xFFF7CC, hot);
            }
            band(g, eye, ground, radius * out, 0.5 + 0.3 * strength, 0.9 * fade(t, 11, 3), cascade ? FIRE : TEAL, fade(t, 11, 5));
            burst(g, eye, heart, cascade ? 10 : 7, radius * (cascade ? 1.1 : 0.8) * out, 0.14 * fade(t, 8, 2), 0.3, FIRE, fade(t, 8, 3));
            // The afterglow on the ground.
            float glow = fade(t, life, 6);
            g.floor(Layer.ADD, Cell.GLOW, ground.add(0, 0.03, 0), radius * 0.7 * out, 0, FIRE.edge(), glow * 0.55f);
            if (cascade) {
                band(g, eye, ground.add(0, 0.05, 0), radius * easeOut((t - 4) / 7), 0.35, 0.5 * fade(t, 18, 8), TEAL, t > 4 ? fade(t, 18, 10) : 0);
                g.floor(Layer.ALPHA, Cell.CRACKS, ground.add(0, 0.02, 0), radius * 0.6 * out, 0.7f, FIRE.body(), glow);
                double tall = radius * 1.3 * out;
                g.strip(Layer.ADD, Cell.BEAM, ground, ground.add(0, tall, 0), 0.7 * fade(t, 14, 2), 0.1, FIRE.core(), fade(t, 14, 4) * near, FIRE.edge(), 0);
            }
        }
    }

    /** Orphan Process: what the fallen leaves behind bursts up out of it. */
    static final class Orphans extends Effect {
        private final Vec3 at, ground;

        Orphans(Vec3 at, Vec3 ground) {
            super(Ladder.of(Tier.LEGENDARY).ticks());
            this.at = at;
            this.ground = ground;
            spawn(FxParticles.FLASH, at, 0, 0, 0, 3);
            for (int i = 0; i < 24; i++) spawn(FxParticles.SPARK, at, jitter(0.3), 0.3 + jitter(0.3), jitter(0.3), 1.3f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = fade(t, life, 8), near = Effect.near(eye, at);
            g.strip(Layer.ADD, Cell.BEAM, ground, ground.add(0, 4.5 * easeOut(t / 6), 0), 0.55 * fade(t, 20, 4), 0.05, TEAL.core(), fade(t, 20, 8) * near, TEAL.body(), 0);
            band(g, eye, ground, 3.0 * easeOut(t / 8), 0.4, 0.6 * fade(t, 16, 6), TEAL, fade(t, 16, 8));
            g.floor(Layer.ADD, Cell.SWIRL, ground.add(0, 0.04, 0), 1.6, t * 0.2f, TEAL.body(), a * 0.8f);
            if (t < 12) g.light(at, 2.0 * (1 - t / 16), TEAL, fade(t, 12, 4) * near);
        }
    }

    /** Critical Path: every crit is a starburst with a ring and a light. */
    static final class Crit extends Effect {
        private final Vec3 at;
        private final double turn = RANDOM.nextDouble() * 0.6 - 0.3;

        Crit(Vec3 at) {
            super(16);
            this.at = at;
            spawn(FxParticles.FLASH, at, 0, 0, 0, 2.4f);
            for (int i = 0; i < 14; i++) spawn(FxParticles.GOLD, at, jitter(0.3), jitter(0.3), jitter(0.3), 1.2f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), near = Effect.near(eye, at);
            burst(g, eye, at, 4, 2.6 * easeOut(t / 2), 0.17 * fade(t, 9, 3), Math.PI / 4 + turn, GOLD, fade(t, 9, 4));
            burst(g, eye, at, 8, 1.3 * easeOut(t / 3), 0.08, turn, GOLD, fade(t, 12, 5));
            if (t < 8) g.light(at, 1.6, GOLD, fade(t, 8, 2) * near);
            // A ring facing the viewer that runs out.
            Vec3 look = at.subtract(eye).normalize(), x = look.cross(UP).normalize(), y = x.cross(look);
            double r = 0.3 + 1.2 * easeOut(t / 8);
            float a = fade(t, life, 4) * near;
            for (int i = 0; i < 20; i++) {
                double a0 = i * Math.PI / 10, a1 = a0 + Math.PI / 10;
                g.strip(Layer.ADD, Cell.WHITE, at.add(x.scale(Math.cos(a0) * r)).add(y.scale(Math.sin(a0) * r)),
                        at.add(x.scale(Math.cos(a1) * r)).add(y.scale(Math.sin(a1) * r)), 0.03, 0.03, GOLD.body(), a, GOLD.body(), a);
            }
        }
    }

    /** Cherry-Pick: the second try paid off. Two cherries swing up and burst over its owner. */
    static final class Cherry extends Effect {
        private final int owner;
        private final Vec3 from;

        Cherry(Vec3 from, int owner) {
            super(24);
            this.from = from;
            this.owner = owner;
        }

        private Vec3 base(float partial) {
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(owner);
            if (e == null) return from;
            Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() + 0.35, 0);
            // In front of their own eyes, high up, where they see it.
            if (e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) at = e.getEyePosition(partial).add(e.getViewVector(partial).scale(2.2)).add(0, 0.55, 0);
            return at;
        }

        @Override
        void tick() {
            if (age != 9) return;
            Vec3 at = base(1).add(0, 0.3, 0);
            spawn(FxParticles.FLASH, at, 0, 0, 0, 1.4f);
            for (int i = 0; i < 16; i++) spawn(FxParticles.GOLD, at, jitter(0.2), jitter(0.2), jitter(0.2), 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = fade(t, life, 14);
            Vec3 at = base(partial), across = at.subtract(eye).cross(UP).normalize();
            double up = 0.3 * easeOut(t / 8);
            Vec3 stem = at.add(0, up + 0.35, 0);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 cherry = at.add(across.scale(side * (0.16 + 0.04 * Math.sin(t * 0.8)))).add(0, up, 0);
                g.strip(Layer.ALPHA, Cell.WHITE, stem, cherry, 0.012, 0.012, 0x5FAE4A, a, 0x5FAE4A, a);
                g.sprite(Layer.ALPHA, Cell.GLOW, cherry, 0.17, 0, 0xE0142C, a);
                g.sprite(Layer.ADD, Cell.GLOW, cherry.add(0, 0.04, 0), 0.06, 0, 0xFFD0D8, a);
            }
            if (t > 8) burst(g, eye, stem, 8, 0.9 * easeOut((t - 8) / 5), 0.06, t * 0.1, GOLD, fade(t, 18, 10));
        }
    }

    /** Deep Freeze: the ice bursts outward, shards fly, and a cold wave runs to its reach. */
    static final class Shatter extends Effect {
        private final Vec3 heart, ground;
        private final double radius;
        private final double[][] shards = new double[26][];

        Shatter(Vec3 heart, Vec3 ground, double radius) {
            super(Ladder.of(Tier.LEGENDARY).ticks() + 6);
            this.heart = heart;
            this.ground = ground;
            this.radius = radius;
            for (int i = 0; i < shards.length; i++) {
                double a = i * Math.PI * 2 / shards.length + jitter(0.2);
                shards[i] = new double[] {Math.cos(a) * (0.25 + RANDOM.nextDouble() * 0.3), 0.1 + RANDOM.nextDouble() * 0.45, Math.sin(a) * (0.25 + RANDOM.nextDouble() * 0.3),
                        0.25 + RANDOM.nextDouble() * 0.45};
            }
            spawn(FxParticles.FLASH, heart, 0, 0, 0, 4);
            for (int i = 0; i < 40; i++) spawn(FxParticles.FROST, heart, jitter(0.6), 0.1 + jitter(0.35), jitter(0.6), 1.7f);
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI / 7;
                spawn(FxParticles.CLOUD, ground.add(0, 0.3, 0), Math.cos(a) * radius / 6, 0.02, Math.sin(a) * radius / 6, 1.8f);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), out = easeOut(t / 7), near = Effect.near(eye, heart);
            band(g, eye, ground, radius * out, 1.1, 1.6 * fade(t, 14, 3), ICE, fade(t, 14, 6));
            band(g, eye, ground.add(0, 0.05, 0), radius * easeOut((t - 4) / 9), 0.4, 0.3, ICE, t > 4 ? fade(t, 20, 10) : 0);
            if (t < 9) g.light(heart, radius * 0.5, ICE, fade(t, 9, 2) * near);
            burst(g, eye, heart, 12, radius * 0.8 * easeOut(t / 3), 0.13 * fade(t, 10, 2), 0.1, ICE, fade(t, 10, 4));
            for (double[] s : shards) {
                if (t > 14) break;
                Vec3 way = new Vec3(s[0], s[1], s[2]);
                Vec3 at = heart.add(way.scale(t * 1.1)).add(0, -0.025 * t * t, 0);
                if (at.y < ground.y || eye.distanceTo(at) < 1.5) continue;
                g.crystal(Cell.ICE, at, at.add(way.normalize().scale(s[3] * fade(t, 14, 8))), 0.1 * fade(t, 14, 9) + 0.01, ICE.edge(), ICE.core());
            }
            // Frost left on the ground.
            g.floor(Layer.ALPHA, Cell.CRACKS, ground.add(0, 0.03, 0), radius * 0.75 * out, 0.4f, ICE.core(), fade(t, life, 18) * 0.9f);
            g.floor(Layer.ALPHA, Cell.GLOW, ground.add(0, 0.02, 0), radius * out, 0, ICE.body(), fade(t, life, 18) * 0.5f);
        }
    }

    /** Power Surge: a storm that stands where the enemy fell for as long as it lasts. */
    static final class Surge extends Effect {
        private final Vec3 at, top, ground;
        private final double range;
        private final long seed = RANDOM.nextInt(1 << 20);
        /** The puffs of the cloud: where round its middle, how high, how big, how light. */
        private final double[][] puffs = new double[22][];

        Surge(Vec3 at, Vec3 top, Vec3 ground, double range, int ticks) {
            super(ticks + 8);
            this.at = at;
            this.top = top;
            this.ground = ground;
            this.range = range;
            for (int i = 0; i < puffs.length; i++) {
                // A dark underside first, then the body, then a few lighter heads on top.
                int layer = i < 9 ? 0 : i < 17 ? 1 : 2;
                double a = i * 2.4, r = (layer == 2 ? 0.55 : 1.05) * Math.sqrt(RANDOM.nextDouble());
                puffs[i] = new double[] {Math.cos(a) * r, -0.2 + layer * 0.2 + jitter(0.06), Math.sin(a) * r, 0.5 + RANDOM.nextDouble() * 0.35 - layer * 0.08, layer};
            }
            spawn(FxParticles.FLASH, at, 0, 0, 0, 3.5f);
            for (int i = 0; i < 20; i++) spawn(FxParticles.SPARK, at, jitter(0.6), jitter(0.6), jitter(0.6), 1.4f);
        }

        @Override
        void tick() {
            spawn(FxParticles.SPARK, at.add(jitter(0.8), jitter(0.6), jitter(0.8)), jitter(0.1), jitter(0.1), jitter(0.1), 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = Math.min(easeOut(t / 4), fade(t, life, life - 10f)), near = Effect.near(eye, at);
            float seen = a * Effect.near(eye, top);
            double grow = 0.4 + 0.6 * easeOut(t / 6);
            for (int i = 0; i < puffs.length; i++) {
                double[] p = puffs[i];
                double turn = t * 0.04 * (p[4] == 1 ? -1 : 1), cos = Math.cos(turn), sin = Math.sin(turn);
                Vec3 puff = top.add((p[0] * cos - p[2] * sin) * grow, p[1] + 0.03 * Math.sin(t * 0.3 + i), (p[0] * sin + p[2] * cos) * grow);
                int rgb = p[4] == 0 ? 0x161E2E : p[4] == 1 ? 0x39485E : 0x7A8CA6;
                g.sprite(Layer.ALPHA, Cell.SMOKE, puff, p[3] * grow, (float) (i + turn), rgb, seen);
                g.sprite(Layer.ALPHA, Cell.GLOW, puff, p[3] * grow * 0.7, 0, rgb, seen * 0.8f);
            }
            // It flickers from the inside.
            RandomSource flicker = RandomSource.create(seed + (int) (t / 2));
            if (flicker.nextInt(3) > 0) {
                Vec3 spot = top.add(flicker.nextDouble() - 0.5, -0.1, flicker.nextDouble() - 0.5);
                g.light(spot, 0.55 + 0.5 * flicker.nextDouble(), STORM, seen * 0.9f);
                g.lightning(spot, spot.add(flicker.nextDouble() * 1.4 - 0.7, -0.1, flicker.nextDouble() * 1.4 - 0.7), 0.025, flicker.nextLong(), 1, STORM, seen);
            }
            g.floor(Layer.ADD, Cell.SWIRL, top.add(0, -0.3, 0), 1.3 * grow, t * 0.35f, STORM.body(), a * 0.6f);
            band(g, eye, ground, range * easeOut(t / 6), 0.25, 0.25, STORM, a * 0.7f);
            long shape = seed + age / 2 * 7919L;
            // The stem of it, down to the ground, and arcs that lick round the foot.
            g.lightning(top.add(0, -0.25, 0), ground, 0.09, shape, 3, STORM, a * near);
            for (int i = 0; i < 4; i++) {
                double angle = t * 0.4 + i * Math.PI / 2;
                g.lightning(at, round(ground, angle, 1.3), 0.03, shape + 1 + i, 1, STORM, a * near);
            }
        }
    }

    /** Terminal Velocity's landing: the ground breaks in a crater to the reach of the hit. */
    static final class Crater extends Effect {
        private final Vec3 ground;
        private final double radius;

        Crater(Vec3 ground, double radius) {
            super(Ladder.of(Tier.LEGENDARY).ticks() + 8);
            this.ground = ground;
            this.radius = radius;
            spawn(FxParticles.FLASH, ground.add(0, 0.6, 0), 0, 0, 0, 3.5f);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                spawn(FxParticles.DUST, ground.add(0, 0.3, 0), Math.cos(a) * radius / 5, 0.04 + jitter(0.04), Math.sin(a) * radius / 5, 2);
                spawn(FxParticles.EMBER, ground.add(Math.cos(a) * radius * 0.4, 0.2, Math.sin(a) * radius * 0.4), Math.cos(a) * 0.12, 0.3 + jitter(0.15), Math.sin(a) * 0.12, 1.8f);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), out = easeOut(t / 4);
            band(g, eye, ground, radius * out, 0.9, 1.3 * fade(t, 12, 2), TEAL, fade(t, 12, 5));
            g.floor(Layer.ALPHA, Cell.CRACKS, ground.add(0, 0.03, 0), radius * out, 0.2f, 0x1A1410, fade(t, life, 26));
            g.floor(Layer.ADD, Cell.CRACKS, ground.add(0, 0.04, 0), radius * 0.85 * out, 0.2f, TEAL.body(), fade(t, 24, 6));
            // Slabs thrown up round the rim, which sink again.
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + 0.2, tall = (0.55 + (i % 3) * 0.25) * out * fade(t, life, 22);
                Vec3 base = round(ground, a, radius * 0.55);
                if (tall > 0.05 && eye.distanceTo(base) > 2) {
                    g.crystal(Cell.ROCK, base, base.add(Math.cos(a) * tall * 0.6, tall, Math.sin(a) * tall * 0.6), 0.2, 0x4A4038, 0x8A7C6C);
                }
            }
        }
    }

    /** And the way up again: a column of rings left where they took off. */
    static final class Column extends Effect {
        private final Vec3 ground;

        Column(Vec3 ground) {
            super(18);
            this.ground = ground;
            for (int i = 0; i < 16; i++) spawn(FxParticles.CLOUD, ground.add(jitter(0.5), RANDOM.nextDouble(), jitter(0.5)), jitter(0.04), 0.3 + jitter(0.15), jitter(0.04), 1.2f);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = fade(t, life, 6) * Effect.near(eye, ground.add(0, 1.5, 0));
            g.strip(Layer.ADD, Cell.BEAM, ground, ground.add(0, 6 * easeOut(t / 6), 0), 0.6 * fade(t, life, 3), 0.15, TEAL.core(), a, TEAL.body(), 0);
            for (int i = 0; i < 4; i++) {
                float at = t - i * 2;
                if (at > 0) band(g, eye, ground.add(0, 0.2 + i * 1.3, 0), 1.6 - 0.25 * i + 0.1 * at, 0.2, 0, TEAL, fade(at, 9, 2));
            }
        }
    }

    /**
     * A ghost of a hit on its way: it closes in on its target and lands after {@code delay} ticks. Double Dispatch's is
     * legendary, Recursion's a step smaller and violet.
     */
    static final class Ghost extends Effect {
        private final Vec3 from;
        private final int target, delay;
        private final boolean legendary;

        Ghost(Vec3 at, int target, int delay, boolean legendary) {
            super(delay + (legendary ? 16 : 10));
            this.from = at;
            this.target = target;
            this.delay = Math.max(1, delay);
            this.legendary = legendary;
        }

        private Vec3 at(float partial) {
            return Effects.Bolt.end(target, from, partial);
        }

        @Override
        void tick() {
            if (age != delay) return;
            Vec3 at = at(1);
            spawn(FxParticles.FLASH, at, 0, 0, 0, legendary ? 2.6f : 1.2f);
            for (int i = 0; i < (legendary ? 18 : 8); i++) spawn(FxParticles.SPARK, at, jitter(0.4), jitter(0.4), jitter(0.4), legendary ? 1.3f : 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial);
            Vec3 at = at(partial), look = at.subtract(eye).normalize(), x = look.cross(UP).normalize(), y = x.cross(look);
            float near = Effect.near(eye, at);
            Palette c = legendary ? STORM : VIOLET;
            double big = legendary ? 2.0 : 1.0;
            if (t < delay) {
                // Three afterimages that close in from three sides.
                float k = t / delay;
                for (int i = 0; i < 3; i++) {
                    double a = i * Math.PI * 2 / 3 + k * 4;
                    Vec3 p = at.add(x.scale(Math.cos(a) * big * (1 - k))).add(y.scale(Math.sin(a) * big * (1 - k)));
                    g.sprite(Layer.ADD, Cell.GLOW, p, 0.18 * big, 0, c.body(), (0.4f + 0.6f * k) * near);
                    g.strip(Layer.ADD, Cell.BEAM, p, p.lerp(at, -0.5), 0.09 * big, 0.01, c.core(), k * near, c.edge(), 0);
                }
                return;
            }
            float since = t - delay;
            int after = life - delay;
            burst(g, eye, at, legendary ? 10 : 6, 1.2 * big * easeOut(since / 3), 0.07 * big, 0.5, c, fade(since, after, 4));
            if (legendary) {
                burst(g, eye, at, 4, 2.8 * easeOut(since / 4), 0.1, Math.PI / 2, c, fade(since, after, 6));
                if (since < 8) g.light(at, 1.8, c, fade(since, 8, 2) * near);
            } else {
                // A loop: it comes round again.
                for (int i = 0; i < 14; i++) {
                    double a0 = since * 0.5 + i * 0.36, a1 = a0 + 0.36;
                    g.strip(Layer.ADD, Cell.WHITE, at.add(x.scale(Math.cos(a0) * 0.6)).add(y.scale(Math.sin(a0) * 0.6)),
                            at.add(x.scale(Math.cos(a1) * 0.6)).add(y.scale(Math.sin(a1) * 0.6)), 0.04, 0.04, c.core(), fade(since, after, 3) * near * i / 14f, c.body(), fade(since, after, 3) * near * i / 14f);
                }
                if (since < 6) g.light(at, 0.9, c, fade(since, 6, 1) * near);
            }
        }
    }

    // ---- Rare and Uncommon -------------------------------------------------------------------

    /** Last Token: the last shot is a golden lance from the shooter to what it struck. */
    static final class Lance extends Effect {
        private final Vec3 from, to;

        Lance(Vec3 from, Vec3 to) {
            super(Ladder.of(Tier.RARE).ticks());
            this.from = from;
            this.to = to;
            spawn(FxParticles.FLASH, to, 0, 0, 0, 2);
            for (int i = 0; i < 12; i++) spawn(FxParticles.GOLD, to, jitter(0.25), jitter(0.25), jitter(0.25), 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = fade(t, life, 5);
            Vec3 start = Effects.Bolt.clear(eye, from, to);
            g.strip(Layer.ADD, Cell.BEAM, start, to, 0.03, 0.2 * a, GOLD.body(), a * 0.6f, GOLD.core(), a * near(eye, to));
            burst(g, eye, to, 6, 1.3 * easeOut(t / 3), 0.1 * a, 0.2, GOLD, a);
            if (t < 8) g.light(to, 1.0, GOLD, fade(t, 8, 2) * near(eye, to));
        }
    }

    /** Flush: water spun out in a spiral. */
    static final class Flush extends Effect {
        private final Vec3 middle;
        private final double radius;

        Flush(Vec3 middle, double radius) {
            super(Ladder.of(Tier.UNCOMMON).ticks());
            this.middle = middle;
            this.radius = radius;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                spawn(FxParticles.CLOUD, middle, Math.cos(a) * radius / 8, 0.03, Math.sin(a) * radius / 8, 0.8f);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), out = easeOut(t / 8), a = fade(t, life, 6);
            for (int arm = 0; arm < 3; arm++) {
                Vec3 last = null;
                for (int i = 0; i <= 10; i++) {
                    double angle = arm * Math.PI * 2 / 3 + t * 0.35 + i * 0.22, r = radius * out * (0.25 + 0.75 * i / 10.0);
                    Vec3 p = round(middle, angle, r);
                    if (last != null) {
                        g.strip(Layer.ADD, Cell.WHITE, last, p, 0.01 * i, 0.01 * (i + 1), TEAL.body(), a * near(eye, p), TEAL.core(), a * near(eye, p));
                    }
                    last = p;
                }
            }
        }
    }

    /** Follow-Through: a crescent that travels out ahead of the blade, as fast as it hits. */
    static final class Crescent extends Effect {
        private final Vec3 from, way;
        private final double length, wide;
        private final int travel;

        Crescent(Vec3 from, Vec3 to, double wide) {
            super((int) Math.round(from.distanceTo(to)) + 4);
            this.from = from;
            this.way = to.subtract(from).normalize();
            this.length = from.distanceTo(to);
            this.wide = wide;
            this.travel = life - 4;
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = fade(t, life, travel);
            Vec3 middle = from.add(way.scale(Math.min(length, 1.5 + t))), side = way.cross(UP).normalize();
            Vec3 lastFront = null, lastBack = null;
            for (int i = 0; i <= 12; i++) {
                double u = i / 6.0 - 1, bend = 1 - u * u;
                Vec3 front = middle.add(side.scale(u * wide)).add(way.scale(bend * 0.8 - 0.4)), back = front.subtract(way.scale(0.1 + 0.6 * bend));
                if (lastFront != null) {
                    float fade = a * near(eye, front);
                    g.quad(Layer.ADD, Cell.WHITE, lastBack, back, front, lastFront, TEAL.body(), 0, TEAL.core(), fade * 0.85f);
                }
                lastFront = front;
                lastBack = back;
            }
        }
    }

    /** Under Load: a ring at the feet with a pip for each enemy that counts. Once, as the count rises. */
    static final class Load extends Effect {
        private final int owner, pips;
        private final Vec3 from;

        Load(Vec3 from, int owner, int pips) {
            super(Ladder.of(Tier.UNCOMMON).ticks());
            this.from = from;
            this.owner = owner;
            this.pips = pips;
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial), a = fade(t, life, 6);
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(owner);
            Vec3 feet = (e == null ? from : e.getPosition(partial)).add(0, 0.1, 0);
            double r = 0.8 + 0.5 * easeOut(t / 5);
            band(g, eye, feet, r, 0.1, 0, TEAL, a);
            for (int i = 0; i < pips; i++) {
                Vec3 p = round(feet, i * Math.PI * 2 / pips, r);
                g.sprite(Layer.ADD, Cell.STAR, p.add(0, 0.25 * easeOut(t / 5), 0), 0.14, 0, TEAL.core(), a);
            }
        }
    }

    /** Package Manager: a parcel drops into its owner's arms and pops. */
    static final class Parcel extends Effect {
        private static final int FALL = 9;
        private final int owner;
        private final Vec3 from;

        Parcel(Vec3 from, int owner) {
            super(Ladder.of(Tier.RARE).ticks() + FALL);
            this.from = from;
            this.owner = owner;
        }

        private Vec3 chest(float partial) {
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(owner);
            if (e == null) return from.add(0, 1, 0);
            Vec3 look = e.getViewVector(partial);
            return e.getPosition(partial).add(look.x * 1.3, e.getBbHeight() * 0.6, look.z * 1.3);
        }

        @Override
        void tick() {
            if (age != FALL) return;
            Vec3 at = chest(1);
            spawn(FxParticles.FLASH, at, 0, 0, 0, 1.2f);
            for (int i = 0; i < 20; i++) spawn(FxParticles.GOLD, at, jitter(0.2), 0.05 + jitter(0.2), jitter(0.2), 1);
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            float t = time(partial);
            Vec3 at = chest(partial);
            if (t < FALL) {
                float k = t / FALL;
                Vec3 box = at.add(0, 2.5 * (1 - k * k), 0);
                Vec3 base = box.add(0, -0.16, 0);
                g.crystal(Cell.WHITE, box, box.add(0, 0.2, 0), 0.2, 0x7A5A2E, 0xC89A54);
                g.crystal(Cell.WHITE, box, base, 0.2, 0x7A5A2E, 0x5A4020);
                g.strip(Layer.ADD, Cell.BEAM, box.add(0, 1.2, 0), box, 0.02, 0.1, GOLD.body(), 0, GOLD.core(), 0.8f);
            } else {
                float since = t - FALL;
                burst(g, eye, at, 8, 1.0 * easeOut(since / 4), 0.06, since * 0.08, GOLD, fade(since, life - FALL, 5));
                if (since < 8) g.light(at, 0.8, GOLD, fade(since, 8, 2) * near(eye, at));
            }
        }
    }

    // ---- On the worn model -------------------------------------------------------------------

    /** A short flash at the model of the item that just did something. Small: the player must stay readable. */
    static final class Spot extends Effect {
        private final Player wearer;
        private final Passive item;
        private final boolean heavy;

        Spot(Player wearer, Passive item, boolean heavy) {
            super(ticks(item, heavy));
            this.wearer = wearer;
            this.item = item;
            this.heavy = heavy;
        }

        private static int ticks(Passive item, boolean heavy) {
            return switch (item) {
                case BLAST_RADIUS, OVERHEAT, POWER_SURGE, TOKEN_LIMIT -> 14;
                case LUCKY_SEED -> 10;
                default -> heavy ? 10 : 6;
            };
        }

        private static Palette palette(Passive item) {
            return switch (item) {
                case WARM_BOOT_BAND, BLAST_RADIUS, OVERHEAT -> FIRE;
                case COLD_BOOT_BAND -> ICE;
                case CRITICAL_PATH -> GOLD;
                case STATIC_CHARGE, POWER_SURGE -> STORM;
                case EXCEPTION_HANDLER, MEMORY_LEAK, STACK_TRACE -> BLOOD;
                case BURN_RATE -> FIRE;
                case QUICK_DRAW, BACKPROP -> GOLD;
                case RECURSION -> VIOLET;
                case HIGH_CONFIDENCE, TOKEN_LIMIT -> GOLD;
                case LUCKY_SEED -> CLOVER;
                default -> TEAL;
            };
        }

        @Override
        void tick() {
            if (age != 1) return;
            for (WornSpot.At spot : WornSpot.all(wearer, item, 1)) cough(spot.pos(), spot.out());
        }

        private void cough(Vec3 at, Vec3 out) {
            // The leaking chip flicks a little red and nothing else.
            if (item == Passive.MEMORY_LEAK) {
                for (int i = 0; i < 4; i++) spawn(FxParticles.DROP, at, out.x * 0.1 + jitter(0.06), 0.05 + jitter(0.06), out.z * 0.1 + jitter(0.06), 0.8f);
                return;
            }
            // The clover is all the seed shows.
            if (item == Passive.LUCKY_SEED) return;
            // Tokens jump out of the jar.
            if (item == Passive.TOKEN_LIMIT) {
                for (int i = 0; i < 14; i++) spawn(FxParticles.GOLD, at, out.x * 0.08 + jitter(0.09), 0.16 + jitter(0.08), out.z * 0.08 + jitter(0.09), 1);
                return;
            }
            int n = heavy ? 8 : 4;
            for (int i = 0; i < n; i++) {
                spawn(FxParticles.SPARK, at, out.x * 0.12 + jitter(0.1), 0.04 + jitter(0.1), out.z * 0.12 + jitter(0.1), 0.6f);
            }
            // A launcher coughs: smoke back out of it.
            if (item == Passive.WEBHOOK || item == Passive.FAN_OUT) {
                for (int i = 0; i < (heavy ? 5 : 2); i++) spawn(FxParticles.SMOKE, at, out.x * 0.07 + jitter(0.03), 0.02, out.z * 0.07 + jitter(0.03), 0.6f);
            }
            if (item == Passive.JUMP_TABLE || item == Passive.TERMINAL_VELOCITY) {
                for (int i = 0; i < 6; i++) spawn(FxParticles.CLOUD, at, jitter(0.06), -0.2, jitter(0.06), 0.5f);
            }
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            for (WornSpot.At spot : WornSpot.all(wearer, item, partial)) draw(g, spot, partial);
        }

        private void draw(FxCanvas g, WornSpot.At spot, float partial) {
            float t = time(partial), a = fade(t, life, 2);
            Palette c = palette(item);
            Vec3 at = spot.pos().add(spot.out().scale(0.1));
            // A Common's flash is small, whatever it is.
            double size = heavy ? 0.45 : item.tier == Tier.COMMON ? 0.18 : 0.28;
            // The bomb beats twice as it goes off.
            if (item == Passive.BLAST_RADIUS) size *= 1 + 0.6 * Math.abs(Math.sin(t * Math.PI / 7));
            g.light(at, size, c, a);
            switch (item) {
                case CRITICAL_PATH -> {
                    g.sprite(Layer.ADD, Cell.STAR, at, 0.3 * a + 0.05, t * 0.4f, c.core(), a);
                    g.strip(Layer.ADD, Cell.BEAM, at, at.add(spot.out().scale(0.7)), 0.05 * a, 0.01, c.core(), a, c.body(), 0);
                }
                case POWER_SURGE, STATIC_CHARGE -> {
                    for (int i = 0; i < 3; i++) {
                        Vec3 to = at.add(Math.cos(i * 2.1 + age) * 0.35, Math.sin(i * 1.7 + age) * 0.35, Math.sin(i * 2.1 + age) * 0.35);
                        g.lightning(at, to, 0.012, age * 31L + i, 0, STORM, a);
                    }
                }
                case LUCKY_SEED -> {
                    Vec3 x = spot.out().cross(UP).normalize();
                    double leaf = 0.075 * Math.min(1, t / 3 + 0.3);
                    for (int i = 0; i < 4; i++) {
                        double turn = Math.PI / 4 + i * Math.PI / 2;
                        g.sprite(Layer.ADD, Cell.GLOW, at.add(x.scale(Math.cos(turn) * leaf)).add(0, Math.sin(turn) * leaf, 0), leaf * 1.1, 0, c.body(), a);
                    }
                    g.sprite(Layer.ADD, Cell.STAR, at, 0.12, t * 0.3f, c.core(), a);
                }
                case TOKEN_LIMIT -> g.sprite(Layer.ADD, Cell.STAR, at, 0.35 * a + 0.05, t * 0.3f, c.core(), a);
                case OVERHEAT -> g.sprite(Layer.ADD, Cell.GLOW, at, 0.16, 0, 0xFFB12E, a);
                default -> {
                }
            }
        }
    }
}
