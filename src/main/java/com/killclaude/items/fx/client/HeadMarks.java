package com.killclaude.items.fx.client;

import static com.killclaude.items.fx.client.Effects.ICE;
import static com.killclaude.items.fx.client.Effects.TEAL;
import static com.killclaude.items.fx.client.Effects.easeOut;
import static com.killclaude.items.fx.client.Tiered.BLOOD;
import static com.killclaude.items.fx.client.Tiered.CLOVER;
import static com.killclaude.items.fx.client.Tiered.GOLD;

import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.killclaude.combat.spell.client.FxCanvas.Palette;
import com.killclaude.items.Passive;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The marks that stand over an enemy's head. Each has a place of its own in a shallow arc over that head, the higher tier
 * further left, smaller when there are more than three, so that they never lie on one another. The arc rides on the enemy's
 * own height.
 */
final class HeadMarks {
    private HeadMarks() {}

    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** From one mark to the next, at full size; each is at most half a block across. */
    private static final double APART = 0.62;

    /** Draws a mark round its middle: {@code x} is the viewer's right. */
    @FunctionalInterface
    private interface Shape {
        void draw(FxCanvas g, Vec3 at, Vec3 x, double size, float t, float alpha);
    }

    static final class Mark extends Effect {
        private final int target;
        private final Passive item;
        private final Vec3 from;
        private final Shape shape;
        /** Where among those on the same head, and how big: set every frame. */
        private double across, size = 1;

        private Mark(Passive item, Vec3 from, int target, Shape shape) {
            super(12);
            this.item = item;
            this.from = from;
            this.target = target;
            this.shape = shape;
        }

        /** Takes the place of an older mark of the same item on the same head, without starting its entrance again. */
        void replace(List<Effect> live) {
            live.removeIf(e -> {
                if (!(e instanceof Mark old) || old.target != target || old.item != item) return false;
                age = Math.min(old.age, 6);
                return true;
            });
        }

        @Override
        void draw(FxCanvas g, Vec3 eye, float partial) {
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(target);
            Vec3 head = e == null ? from.add(0, 1.2, 0) : e.getPosition(partial).add(0, e.getBbHeight() + 0.5, 0);
            Vec3 look = head.subtract(eye).normalize(), x = look.cross(Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize();
            // The ends of the arc hang a little lower.
            Vec3 at = head.add(x.scale(across)).add(0, -0.07 * across * across, 0);
            float t = time(partial), alpha = (1 - Mth.clamp((t - 8) / (life - 8), 0, 1)) * Effect.near(eye, at);
            shape.draw(g, at, x, size, t, alpha);
        }
    }

    /** Gives every mark its slot. */
    static void arrange(List<Effect> live) {
        Map<Integer, List<Mark>> heads = new HashMap<>();
        for (Effect e : live) if (e instanceof Mark mark) heads.computeIfAbsent(mark.target, id -> new ArrayList<>()).add(mark);
        for (List<Mark> marks : heads.values()) {
            marks.sort(Comparator.<Mark>comparingInt(m -> -m.item.tier.ordinal()).thenComparingInt(m -> m.item.ordinal()));
            double size = marks.size() > 3 ? 0.75 : 1;
            for (int i = 0; i < marks.size(); i++) {
                Mark mark = marks.get(i);
                mark.size = size;
                mark.across = (i - (marks.size() - 1) / 2.0) * APART * size;
            }
        }
    }

    private static void line(FxCanvas g, Vec3 a, Vec3 b, double wide, int rgb, float alpha) {
        g.strip(Layer.ADD, Cell.WHITE, a, b, wide, wide, rgb, alpha, rgb, alpha);
    }

    /** Stack Trace: three red error lines, the lower ones indented. */
    static Mark trace(Vec3 from, int target) {
        return new Mark(Passive.STACK_TRACE, from, target, (g, at, x, size, t, alpha) -> {
            for (int i = 0; i < 3; i++) {
                if (t < i * 1.5f) continue;
                Vec3 start = at.add(x.scale((-0.24 + i * 0.07) * size)).add(0, (0.11 - i * 0.11) * size, 0);
                line(g, start, start.add(x.scale((0.48 - i * 0.08) * size)), 0.025 * size, BLOOD.body(), alpha);
            }
        });
    }

    /** Bug Report: a circled cross. */
    static Mark bug(Vec3 from, int target) {
        return new Mark(Passive.BUG_REPORT, from, target, (g, at, x, size, t, alpha) -> {
            double r = (0.2 + 0.05 * Math.max(0, 1 - t / 3)) * size;
            Vec3 y = UP;
            for (int i = 0; i < 14; i++) {
                double a0 = i * Math.PI / 7, a1 = (i + 1) * Math.PI / 7;
                line(g, at.add(x.scale(Math.cos(a0) * r)).add(y.scale(Math.sin(a0) * r)), at.add(x.scale(Math.cos(a1) * r)).add(y.scale(Math.sin(a1) * r)), 0.022 * size, BLOOD.body(), alpha);
            }
            for (int side = -1; side <= 1; side += 2) {
                Vec3 way = x.add(y.scale(side)).normalize().scale(r * 0.75);
                line(g, at.subtract(way), at.add(way), 0.028 * size, 0xFFFFFF, alpha);
            }
        });
    }

    /** Lucky Seed: the green tick of a roll the second try saved, with a clover leaf at its foot. */
    static Mark luck(Vec3 from, int target) {
        return new Mark(Passive.LUCKY_SEED, from, target, (g, at, x, size, t, alpha) -> {
            double drawn = Math.min(1, t / 4) * size;
            Vec3 foot = at.add(0, -0.12 * size, 0), start = foot.add(x.scale(-0.14 * size)).add(0, 0.13 * size, 0);
            line(g, start, foot, 0.035 * size, CLOVER.body(), alpha);
            line(g, foot, foot.add(x.scale(0.24 * drawn)).add(0, 0.3 * drawn, 0), 0.035 * size, CLOVER.body(), alpha);
            for (int i = 0; i < 4; i++) {
                double turn = Math.PI / 4 + i * Math.PI / 2;
                g.sprite(Layer.ALPHA, Cell.GLOW, at.add(x.scale(-0.18 * size + Math.cos(turn) * 0.045 * size)).add(0, -0.1 * size + Math.sin(turn) * 0.045 * size, 0),
                        0.055 * size, 0, CLOVER.body(), alpha);
            }
        });
    }

    /** High Confidence: a little gauge whose needle swings over to full. */
    static Mark gauge(Vec3 from, int target) {
        return new Mark(Passive.HIGH_CONFIDENCE, from, target, (g, at, x, size, t, alpha) -> {
            double r = 0.2 * size;
            Vec3 middle = at.add(0, -0.08 * size, 0);
            for (int i = 0; i < 7; i++) {
                double a0 = i * Math.PI / 7, a1 = (i + 1) * Math.PI / 7;
                line(g, middle.add(x.scale(Math.cos(a0) * r)).add(0, Math.sin(a0) * r, 0), middle.add(x.scale(Math.cos(a1) * r)).add(0, Math.sin(a1) * r, 0),
                        0.018 * size, GOLD.body(), alpha);
            }
            double needle = Math.PI * (0.85 - 0.7 * easeOut(t / 4));
            line(g, middle, middle.add(x.scale(Math.cos(needle) * r * 0.85)).add(0, Math.sin(needle) * r * 0.85, 0), 0.025 * size, 0xFFFFFF, alpha);
        });
    }

    /** Thermal Throttle's cold chevrons pointing down, Root Access's gold ones pointing up. */
    static Mark chevron(Vec3 from, int target, boolean down) {
        Palette c = down ? ICE : GOLD;
        int way = down ? -1 : 1;
        return new Mark(down ? Passive.THERMAL_THROTTLE : Passive.ROOT_ACCESS, from, target, (g, at, x, size, t, alpha) -> {
            for (int i = 0; i < 2; i++) {
                Vec3 tip = at.add(0, way * (i * 0.17 - 0.05 + 0.08 * easeOut(t / 6)) * size, 0);
                for (int s = -1; s <= 1; s += 2) {
                    g.strip(Layer.ALPHA, Cell.WHITE, tip.add(x.scale(s * 0.21 * size)).add(0, -way * 0.15 * size, 0), tip, 0.038 * size, 0.038 * size, c.body(), alpha, c.core(), alpha);
                }
            }
        });
    }
}
