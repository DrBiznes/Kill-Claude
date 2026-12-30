package com.killclaude.items.fx.client;

import com.killclaude.items.Tier;
import static com.killclaude.items.fx.client.Effects.FIRE;
import static com.killclaude.items.fx.client.Effects.TEAL;
import static com.killclaude.items.fx.client.Effects.band;
import static com.killclaude.items.fx.client.Effects.easeOut;
import static com.killclaude.items.fx.client.Effects.round;
import static com.killclaude.items.fx.client.ItemFxClient.RANDOM;
import static com.killclaude.items.fx.client.ItemFxClient.jitter;
import static com.killclaude.items.fx.client.ItemFxClient.spawn;
import static com.killclaude.items.fx.client.Tiered.BLOOD;
import static com.killclaude.items.fx.client.Tiered.GOLD;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.items.Passive;
import com.killclaude.items.fx.FxParticles;
import com.killclaude.items.fx.ItemFxPayload;
import com.killclaude.items.fx.Ladder;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The signs of the items from before 2.0, each on the rung of its item's tier ({@link Ladder}). One payload
 * ({@link ItemFxPayload.Kind#SIGN}) says which item; what its numbers mean is here, sign by sign.
 */
final class Signs {
    private Signs() {}

    private static final Vec3 UP = new Vec3(0, 1, 0);

    static @Nullable Effect of(Passive item, ItemFxPayload p, Vec3 ground) {
        int ticks = Ladder.of(item.tier).ticks();
        return switch (item) {
            case BACKPROP -> new Sign(item, p, ticks + 4, ground, Signs::backprop) {
                @Override
                void tick() {
                    // The second beat: what was drawn in goes off.
                    if (age != 4) return;
                    spawn(FxParticles.FLASH, p.a(), 0, 0, 0, 1.6f + p.strength());
                    for (int i = 0; i < 20; i++) {
                        double a = i * Math.PI / 10;
                        spawn(FxParticles.SMOKE, p.a(), Math.cos(a) * p.size() / 10, 0.02, Math.sin(a) * p.size() / 10, 1);
                        spawn(FxParticles.GOLD, p.a(), jitter(0.3), jitter(0.3), jitter(0.3), 1);
                    }
                }
            };
            case GRADIENT_DESCENT -> new Sign(item, p, ticks, ground, Signs::descent);
            case BURN_RATE -> {
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    spawn(FxParticles.FLAME, ground.add(0, 0.25, 0), Math.cos(a) * p.size() / 8, 0.03, Math.sin(a) * p.size() / 8, 0.7f);
                }
                yield new Sign(item, p, ticks, ground, Signs::burnRate);
            }
            case CIRCUIT_BREAKER -> new Sign(item, p, ticks, ground, Signs::breaker) {
                @Override
                void tick() {
                    if (age == 5) spawn(FxParticles.FLASH, p.a(), 0, 0, 0, 2);
                }
            };
            case FIRST_IMPRESSION -> {
                for (int i = 0; i < 5; i++) spawn(FxParticles.SPARK, p.a(), jitter(0.2), jitter(0.2), jitter(0.2), 0.7f);
                yield new Sign(item, p, ticks, ground, Signs::stamp);
            }
            case STACK_TRACE -> HeadMarks.trace(p.a(), p.id());
            case ZERO_SHOT -> new Sign(item, p, ticks, ground, Signs::reticle) {
                @Override
                void tick() {
                    if (age != 4) return;
                    Vec3 at = on(p, 1);
                    spawn(FxParticles.FLASH, at, 0, 0, 0, 2);
                    for (int i = 0; i < 14; i++) spawn(FxParticles.SPARK, at, jitter(0.4), jitter(0.4), jitter(0.4), 1.1f);
                }
            };
            case QUICK_DRAW -> {
                for (int i = 0; i < 8; i++) spawn(FxParticles.GOLD, p.a(), jitter(0.2), jitter(0.2), jitter(0.2), 1);
                yield new Sign(item, p, 12, ground, Signs::draw);
            }
            case WARM_CACHE -> new Sign(item, p, 8, ground, Signs::mote);
            case BUG_REPORT -> HeadMarks.bug(p.a(), p.id());
            case LUCKY_SEED -> HeadMarks.luck(p.a(), p.id());
            case HIGH_CONFIDENCE -> HeadMarks.gauge(p.a(), p.id());
            case TOKEN_LIMIT -> new Sign(item, p, ticks, ground, Signs::tokens) {
                @Override
                void tick() {
                    // The coins land.
                    if (age != 7) return;
                    Vec3 at = on(p, 1);
                    spawn(FxParticles.FLASH, at, 0, 0, 0, 1.6f);
                    for (int i = 0; i < 24; i++) spawn(FxParticles.GOLD, at, jitter(0.35), 0.1 + jitter(0.25), jitter(0.35), 1);
                }
            };
            case POSITIVE_FEEDBACK -> new Sign(item, p, ticks, ground, Signs::feedback);
            case FINE_TUNE -> new Sign(item, p, ticks, ground, Signs::tuned);
            case HOT_RELOAD -> new Sign(item, p, ticks, ground, Signs::reload);
            case ROLLBACK -> new Sign(item, p, ticks + 6, ground, Signs::rollback) {
                @Override
                void tick() {
                    if (age == 1) for (int i = 0; i < 20; i++) spawn(FxParticles.SPARK, p.a().add(jitter(0.8), 2 + jitter(0.4), jitter(0.8)), 0, -0.2, 0, 1);
                    if (age == 12) spawn(FxParticles.FLASH, p.a().add(0, 1, 0), 0, 0, 0, 2);
                }
            };
            case FAILOVER_NECKLACE -> new Sign(item, p, ticks, ground, Signs::failover);
            // The guard shields: the item only says which rung.
            case CHECKSUM_RING, ROUNDING_RING, GRACE_PERIOD, RATE_LIMIT_BRACELET, FIREWALL_BRACELET, BACKOFF_ANKLET, THERMAL_THROTTLE ->
                    new Sign(item, p, ticks, ground, Signs::guard);
            default -> null;
        };
    }

    /** How one sign is drawn. */
    @FunctionalInterface
    private interface Shape {
        void draw(Sign sign, FxCanvas g, Vec3 eye, float t, float partial);
    }

    private static class Sign extends Effect {
        final Passive item;
        final ItemFxPayload p;
        final Vec3 ground;
        private final Shape shape;

        Sign(Passive item, ItemFxPayload p, int ticks, Vec3 ground, Shape shape) {
            super(ticks);
            this.item = item;
            this.p = p;
            this.ground = ground;
            this.shape = shape;
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            shape.draw(this, g, eye, time(partial), partial);
        }

        /** Fades from 1 to 0 from tick {@code from} to the end. */
        float fade(float t, float from) {
            return 1 - Mth.clamp((t - from) / (life - from), 0, 1);
        }
    }

    /** Where the entity of a sign is now. */
    private static Vec3 on(ItemFxPayload p, float partial) {
        return Effects.Bolt.end(p.id(), p.a(), partial);
    }

    /** The viewer's right and up, as seen looking at a point. */
    private static Vec3[] facing(Vec3 eye, Vec3 at) {
        Vec3 look = at.subtract(eye).normalize(), x = look.cross(Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize();
        return new Vec3[] {x, x.cross(look)};
    }

    /** A flat ring that faces the viewer, of {@code sides} straight pieces. */
    private static void polygon(FxCanvas g, Vec3 at, Vec3[] axes, double radius, int sides, double turn, double wide, int rgb, float alpha) {
        if (alpha <= 0.01f) return;
        for (int i = 0; i < sides; i++) {
            double a0 = turn + i * Math.PI * 2 / sides, a1 = turn + (i + 1) * Math.PI * 2 / sides;
            g.strip(Layer.ADD, Cell.WHITE, at.add(axes[0].scale(Math.cos(a0) * radius)).add(axes[1].scale(Math.sin(a0) * radius)),
                    at.add(axes[0].scale(Math.cos(a1) * radius)).add(axes[1].scale(Math.sin(a1) * radius)), wide, wide, rgb, alpha, rgb, alpha);
        }
    }

    private static void line(FxCanvas g, Vec3 a, Vec3 b, double wide, int rgb, float alpha) {
        g.strip(Layer.ADD, Cell.WHITE, a, b, wide, wide, rgb, alpha, rgb, alpha);
    }

    /** Where an item's sign starts: its worn model, or what the server said. */
    private static Vec3 model(Sign s, Passive item, float partial, Vec3 fallback) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(s.p.other()) instanceof Player wearer)) return fallback;
        WornSpot.At spot = WornSpot.of(wearer, item, partial);
        return spot == null ? fallback : spot.pos();
    }

    // ---- Rare ---------------------------------------------------------------------------------

    /** Backprop: drawn in from its reach, then thrown out again in gold. {@code size} the reach. */
    private static void backprop(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 at = s.p.a();
        double r = s.p.size();
        float near = Effect.near(eye, at);
        if (t < 4) {
            double in = r * (1 - t / 4.5);
            band(g, eye, s.ground, in, 0.3, 0.4, GOLD, t / 4);
            for (int i = 0; i < 8; i++) {
                Vec3 far = round(at, i * Math.PI / 4, in + 0.8), close = round(at, i * Math.PI / 4, in * 0.6);
                g.strip(Layer.ADD, Cell.BEAM, far, close, 0.02, 0.09, GOLD.edge(), 0, GOLD.core(), near);
            }
            return;
        }
        float since = t - 4;
        band(g, eye, s.ground, r * easeOut(since / 5), 0.7, 0.9 * s.fade(t, 8), GOLD, s.fade(t, 10));
        band(g, eye, s.ground.add(0, 0.05, 0), r * easeOut((since - 2) / 6), 0.3, 0, TEAL, since > 2 ? s.fade(t, 14) : 0);
        if (since < 8) g.light(at, 1.0 + s.p.strength(), GOLD, (1 - since / 8) * near);
    }

    /** Circuit Breaker: a many-sided fence of current snaps out to its reach, and a second ring follows. */
    private static void breaker(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 at = s.p.a(), middle = at.add(0, -0.4, 0);
        double r = s.p.size() * easeOut(t / 4);
        float a = s.fade(t, 8);
        Vec3 last = round(middle, 0, r);
        for (int i = 1; i <= 10; i++) {
            Vec3 next = round(middle, i * Math.PI / 5, r);
            g.lightning(last, next, 0.05, s.age / 2 * 31L + i, 1, Auras.SPARKS, a * Effect.near(eye, next));
            g.strip(Layer.ADD, Cell.BEAM, next, next.add(0, 1.3, 0), 0.07, 0.01, TEAL.core(), a * Effect.near(eye, next), TEAL.body(), 0);
            last = next;
        }
        if (t > 5) band(g, eye, s.ground, s.p.size() * easeOut((t - 5) / 5), 0.4, 0.5 * s.fade(t, 8), TEAL, s.fade(t, 10));
        if (t < 8) g.light(at, 1.0, Auras.SPARKS, (1 - t / 8) * Effect.near(eye, at));
    }

    /** Zero-Shot: a crosshair closes on them, then strikes. {@code id} the enemy. */
    private static void reticle(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 at = on(s.p, partial);
        Vec3[] axes = facing(eye, at);
        double r = t < 4 ? 1.7 - t * 0.28 : 0.6 + 0.6 * easeOut((t - 4) / 5);
        float a = s.fade(t, 9) * Effect.near(eye, at);
        polygon(g, at, axes, r, 24, 0, 0.03, BLOOD.body(), a);
        for (int i = 0; i < 4; i++) {
            Vec3 way = i < 2 ? axes[0].scale(i == 0 ? 1 : -1) : axes[1].scale(i == 2 ? 1 : -1);
            line(g, at.add(way.scale(r * 0.55)), at.add(way.scale(r * 1.45)), 0.035, 0xFFFFFF, a);
        }
        if (t >= 4 && t < 11) g.light(at, 1.1, TEAL, (1 - (t - 4) / 7) * Effect.near(eye, at));
    }

    /** Quick Draw: a gold tracer from the revolver on them to what it hit. {@code id} the enemy, {@code other} the player. */
    private static void draw(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 to = on(s.p, partial), from = model(s, Passive.QUICK_DRAW, partial, s.p.b());
        float head = Math.min(1, t / 2), a = s.fade(t, 2);
        Vec3 at = from.lerp(to, head);
        g.strip(Layer.ADD, Cell.BEAM, from, at, 0.015, 0.09 * a, GOLD.body(), a * 0.5f, GOLD.core(), a * Effect.near(eye, at));
        if (t > 2) {
            Vec3[] axes = facing(eye, to);
            float b = s.fade(t, 4) * Effect.near(eye, to);
            polygon(g, to, axes, 0.25 + 0.8 * easeOut((t - 2) / 4), 4, Math.PI / 4, 0.04, GOLD.body(), b);
            if (t < 8) g.light(to, 0.9, GOLD, b);
        }
    }

    /** Rollback: a spiral runs backwards down over them, then closes in a ring. */
    private static void rollback(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 feet = s.p.a();
        float a = s.fade(t, 16);
        Vec3 last = null;
        double head = Mth.clamp(t / 12, 0, 1);
        for (int i = 0; i <= 40; i++) {
            double k = i / 40.0;
            if (k > head) break;
            Vec3 at = round(feet.add(0, 2.4 * (1 - k), 0), -k * Math.PI * 6, 0.9);
            if (last != null) line(g, last, at, 0.015 + 0.04 * (float) (k / Math.max(0.05, head)), TEAL.core(), a * Effect.near(eye, at));
            last = at;
        }
        if (t > 12) band(g, eye, feet.add(0, 0.1, 0), 2.4 * easeOut((t - 12) / 6), 0.3, 0.6, TEAL, s.fade(t, 16));
        g.light(feet.add(0, 1, 0), 1.0, TEAL, a * 0.6f * Effect.near(eye, feet.add(0, 1, 0)));
    }

    /** Failover: a dome of light snaps shut round them, and pulses once more. */
    private static void failover(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 middle = on(s.p, partial);
        float a = s.fade(t, 8) * (t > 7 && t < 9 ? 1 : 0.8f);
        double r = 1.3 + 0.5 * Math.max(0, 1 - t / 3);
        for (int ring = -1; ring <= 1; ring++) {
            double y = ring * 0.65, across = r * (ring == 0 ? 1 : 0.75);
            for (int i = 0; i < 12; i++) {
                Vec3 from = round(middle.add(0, y, 0), i * Math.PI / 6, across), to = round(middle.add(0, y, 0), (i + 1) * Math.PI / 6, across);
                line(g, from, to, 0.025, GOLD.body(), a * Effect.near(eye, from));
                if (ring == 0) line(g, from, round(middle.add(0, 1.2, 0), i * Math.PI / 6, 0.1), 0.012, GOLD.core(), a * 0.6f * Effect.near(eye, from));
            }
        }
        if (t < 6) g.light(middle, 1.0, GOLD, (1 - t / 6) * Effect.near(eye, middle));
    }

    /** Token Limit: six coins drop onto the enemy from a ring above and a gold ring goes out where they land. */
    private static void tokens(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 at = on(s.p, partial);
        double fall = Math.min(1, t / 7);
        float alpha = s.fade(t, 12) * Effect.near(eye, at);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + t * 0.12, far = 1.0 * (1 - fall * fall);
            Vec3 coin = at.add(Math.cos(a) * far, 1.4 * (1 - fall * fall), Math.sin(a) * far);
            if (t >= 7) break;
            g.sprite(Layer.ALPHA, Cell.GLOW, coin, 0.17, 0, GOLD.body(), alpha);
            g.sprite(Layer.ADD, Cell.STAR, coin, 0.13, t * 0.4f, GOLD.core(), alpha);
        }
        if (t >= 7) Effects.band(g, eye, at.add(0, -0.3, 0), 1.6 * Effects.easeOut((t - 7) / 5), 0.25, 0, GOLD, alpha);
        g.light(at, Ladder.of(Tier.RARE).light(), GOLD, alpha * (float) fall);
    }

    // ---- Uncommon ----------------------------------------------------------------------------

    /** Gradient Descent: arrows driving down into a ring at its reach. */
    private static void descent(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        double r = s.p.size();
        float a = s.fade(t, 6);
        band(g, eye, s.ground, r * easeOut(t / 4), 0.4, 0.25 * a, TEAL, a);
        double drop = 1.6 * (1 - easeOut(t / 4));
        for (int i = 0; i < 6; i++) {
            Vec3 tip = round(s.ground, i * Math.PI / 3, r * 0.65).add(0, 0.15 + drop, 0);
            Vec3[] axes = facing(eye, tip);
            float b = a * Effect.near(eye, tip);
            line(g, tip.add(axes[0].scale(-0.25)).add(0, 0.35, 0), tip, 0.035, TEAL.core(), b);
            line(g, tip.add(axes[0].scale(0.25)).add(0, 0.35, 0), tip, 0.035, TEAL.core(), b);
        }
    }

    /** Burn Rate: one ring of fire tongues out to its reach. */
    private static void burnRate(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        double r = s.p.size() * easeOut(t / 6);
        float a = s.fade(t, 6);
        band(g, eye, s.ground, r, 0.35, 0, FIRE, a);
        for (int i = 0; i < 12; i++) {
            Vec3 foot = round(s.ground, i * Math.PI / 6 + 0.2, r);
            g.strip(Layer.ADD, Cell.BEAM, foot, foot.add(0, 0.35 + 0.25 * Math.sin(i * 2.6 + t), 0), 0.1, 0.01, FIRE.body(), a * Effect.near(eye, foot), FIRE.edge(), 0);
        }
    }

    /** Positive Feedback: a column of rising arrows in front of them, one for each step. {@code other} the steps. */
    private static void feedback(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 base = s.p.a().add(0, 0.25 * easeOut(t / 6), 0);
        Vec3[] axes = facing(eye, base);
        float a = s.fade(t, 6);
        int steps = Mth.clamp(s.p.other(), 1, 8);
        for (int i = 0; i < steps; i++) {
            Vec3 tip = base.add(axes[0].scale(0.55)).add(0, i * 0.09, 0);
            float b = a * (i + 1f) / steps;
            line(g, tip.add(axes[0].scale(-0.1)).add(0, -0.07, 0), tip, 0.013, GOLD.body(), b);
            line(g, tip.add(axes[0].scale(0.1)).add(0, -0.07, 0), tip, 0.013, GOLD.body(), b);
        }
    }

    /** Fine-Tune: a hexagon that tightens on them as it reaches full strength. */
    private static void tuned(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 at = on(s.p, partial);
        float a = s.fade(t, 8) * Effect.near(eye, at);
        polygon(g, at, facing(eye, at), 0.55 + 0.9 * (1 - easeOut(t / 6)), 6, t * 0.15, 0.028, TEAL.core(), a);
    }

    /** Hot Reload: two arrows that chase each other round their middle. */
    private static void reload(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 middle = on(s.p, partial);
        float a = s.fade(t, 6);
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 9; i++) {
                double from = t * 0.5 + side * Math.PI + i * 0.25;
                Vec3 p = round(middle, from, 0.85), q = round(middle, from + 0.25, 0.85);
                line(g, p, q, 0.012 + 0.004 * i, GOLD.body(), a * i / 9f * Effect.near(eye, p));
            }
        }
    }

    // ---- Common ------------------------------------------------------------------------------

    /** First Impression: one small mark stamped on them. */
    private static void stamp(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 at = on(s.p, partial);
        Vec3[] axes = facing(eye, at);
        Vec3 front = at.add(eye.subtract(at).normalize().scale(0.45));
        float a = s.fade(t, 2) * Effect.near(eye, front);
        double r = 0.45 - 0.2 * Math.min(1, t / 2);
        polygon(g, front, axes, r, 4, Math.PI / 4, 0.035, 0xFFFFFF, a);
        polygon(g, front, axes, r * 0.5, 4, 0, 0.03, TEAL.body(), a);
    }

    /** Warm Cache: one warm mote from the fallen to their hands. {@code b} the hands. */
    private static void mote(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        float k = Math.min(1, t / s.life);
        Vec3 at = s.p.a().lerp(s.p.b(), k * k).add(0, Math.sin(Math.PI * k) * 0.5, 0);
        float a = (float) Mth.clamp((eye.distanceTo(at) - 0.4) / 0.8, 0, 1);
        g.sprite(Layer.ADD, Cell.GLOW, at, 0.1, 0, FIRE.body(), a);
    }

    /** {@code far} from {@code from} the level way {@code way}, or a little before the block that is in that way. */
    private static Vec3 clearOf(Vec3 from, Vec3 way, double far) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return from.add(way.scale(far));
        HitResult hit = mc.level.clip(new ClipContext(from, from.add(way.scale(far + 0.15)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        double room = hit.getType() == HitResult.Type.MISS ? far : Math.max(0, hit.getLocation().distanceTo(from) - 0.15);
        return from.add(way.scale(Math.min(far, room)));
    }

    /**
     * What made a hit on them smaller, on the side it came from ({@code b}): a thin arc for a Common, a clear pane of
     * hexagons for an Uncommon. {@code strength} how much it took.
     */
    private static void guard(Sign s, FxCanvas g, Vec3 eye, float t, float partial) {
        Vec3 middle = s.p.a().add(0, 1.0, 0), way = s.p.b().subtract(middle).multiply(1, 0, 1);
        if (way.lengthSqr() < 1.0e-4) way = new Vec3(0, 0, 1);
        way = way.normalize();
        // Close to them, on that side, and short of any wall that is closer still.
        Vec3 side = new Vec3(-way.z, 0, way.x), front = clearOf(middle, way, 0.8).add(0, -0.15, 0);
        float a = s.fade(t, 3) * (0.55f + 0.45f * s.p.strength());
        if (Ladder.of(s.item.tier).light() <= 0) {
            Vec3 last = null;
            for (int i = -4; i <= 4; i++) {
                Vec3 at = front.add(side.scale(i * (0.05 + 0.03 * s.p.strength()))).add(way.scale(-0.012 * i * i)).add(0, -0.012 * i * i, 0);
                if (last != null) line(g, last, at, 0.018, TEAL.core(), a);
                last = at;
            }
            return;
        }
        Vec3[] axes = {side, UP};
        double r = 0.16 + 0.09 * s.p.strength();
        polygon(g, front, axes, r * 1.5, 6, 0, 0.02, TEAL.body(), a);
        polygon(g, front, axes, r, 6, 0, 0.015, TEAL.core(), a * 0.7f);
        g.light(front, r, TEAL, a * 0.6f);
    }
}
