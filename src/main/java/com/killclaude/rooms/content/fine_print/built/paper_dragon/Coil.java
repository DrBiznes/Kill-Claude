package com.killclaude.rooms.content.fine_print.built.paper_dragon;

import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The dragon's body: a paper tube on cane hoops, lying in a square coil round a court. It is made of stretches, each straight along one
 * axis, and round chambers where it turns. A stretch has its own two directions: {@code u} runs along it towards the head, {@code w}
 * across it, away from the court. The skin is two sheets thick: lantern paper inside, scales outside.
 */
final class Coil {
    /** A straight piece of the body. Positions are the level's own; {@code (ox, oz)} is where u and w are 0. */
    record Stretch(int ox, int oz, Direction head, Direction out, double from, double to, DoubleUnaryOperator inner, DoubleUnaryOperator outer, DoubleUnaryOperator rise) {
        int x(int u, int w) {
            return ox + head.getStepX() * u + out.getStepX() * w;
        }

        int z(int u, int w) {
            return oz + head.getStepZ() * u + out.getStepZ() * w;
        }

        double u(double x, double z) {
            return (x - ox - 0.5) * head.getStepX() + (z - oz - 0.5) * head.getStepZ();
        }

        double w(double x, double z) {
            return (x - ox - 0.5) * out.getStepX() + (z - oz - 0.5) * out.getStepZ();
        }

        /** Below 0 inside, about a block for each 1 outside. */
        double at(double x, double y, double z, int feet) {
            double u = u(x, z), w = w(x, z);
            double in = inner.applyAsDouble(u), o = outer.applyAsDouble(u), r = rise.applyAsDouble(u);
            double half = (in + o) / 2, mid = (o - in) / 2;
            double d = (Math.hypot((w - mid) / half, (y - feet - LIFT) / r) - 1) * Math.min(half, r);
            double past = Math.max(from - u, u - to);
            return past <= 0 ? d : Math.hypot(Math.max(d, 0), past);
        }
    }

    /** A round chamber. */
    record Chamber(double x, double z, double radius, double rise, double lift) {
        double at(double px, double py, double pz, int feet) {
            double flat = Math.hypot(px - x, pz - z) / radius, up = (py - feet - lift) / rise;
            return (Math.hypot(flat, up) - 1) * Math.min(radius, rise);
        }
    }

    /** How far over the floor the body is widest. */
    static final double LIFT = 1.5;
    /** Blocks from one hoop to the next, and from one crease to the next. */
    static final int HOOP = 6;

    final int feet;
    final List<Stretch> stretches = new ArrayList<>();
    final List<Chamber> chambers = new ArrayList<>();

    Coil(int feet) {
        this.feet = feet;
    }

    Stretch stretch(int ox, int oz, Direction head, Direction out, double from, double to, DoubleUnaryOperator inner, DoubleUnaryOperator outer, DoubleUnaryOperator rise) {
        Stretch s = new Stretch(ox, oz, head, out, from, to, inner, outer, rise);
        stretches.add(s);
        return s;
    }

    Chamber chamber(double x, double z, double radius, double rise, double lift) {
        Chamber c = new Chamber(x, z, radius, rise, lift);
        chambers.add(c);
        return c;
    }

    /** Rises from 0 to 1 between the two and stays. */
    static double ramp(double t, double from, double to) {
        double k = Math.max(0, Math.min(1, (t - from) / (to - from)));
        return k * k * (3 - 2 * k);
    }

    /** Builds the whole body: air inside, a card floor, paper, hoops and scales. Only where nothing stands yet. */
    void build(Sculpt s, int x0, int z0, int x1, int z1) {
        BlockState rice = PaperBlocks.RICE.get().defaultBlockState(), scales = PaperBlocks.SCALES.get().defaultBlockState(), band = PaperBlocks.BAND.get().defaultBlockState(),
                card = PaperBlocks.CARD.get().defaultBlockState(), cloth = PaperBlocks.CLOTH.get().defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int top = Integer.MIN_VALUE, airTop = Integer.MIN_VALUE, fin = 0;
            boolean spine = false, lamp = false;
            for (int y = feet - 3; y <= feet + 16; y++) {
                double best = 99;
                Stretch on = null;
                Chamber in = null;
                for (Stretch t : stretches) {
                    double d = t.at(x + 0.5, y + 0.5, z + 0.5, feet);
                    if (d < best) {
                        best = d;
                        on = t;
                        in = null;
                    }
                }
                for (Chamber c : chambers) {
                    double d = c.at(x + 0.5, y + 0.5, z + 0.5, feet);
                    if (d < best) {
                        best = d;
                        on = null;
                        in = c;
                    }
                }
                if (best > 2.2) continue;
                boolean hoop;
                Direction.Axis lies;
                boolean ridge;
                if (on != null) {
                    double u = on.u(x + 0.5, z + 0.5), w = on.w(x + 0.5, z + 0.5);
                    hoop = Math.floorMod((int) Math.floor(u), HOOP) == HOOP / 2;
                    double mid = (on.outer().applyAsDouble(u) - on.inner().applyAsDouble(u)) / 2;
                    ridge = Math.abs(w - mid) < 1;
                    int k = Math.floorMod((int) Math.floor(u), HOOP);
                    fin = 4 - Math.abs(k - HOOP / 2);
                    lamp = k == 0 && Math.floorMod((int) Math.floor(u), HOOP * 2) == 0 && Math.abs(w - mid) < 0.5;
                    lies = Math.abs(w - mid) < (on.outer().applyAsDouble(u) + on.inner().applyAsDouble(u)) / 4 ? on.out().getAxis() : Direction.Axis.Y;
                } else {
                    double a = Math.atan2(z + 0.5 - in.z(), x + 0.5 - in.x()), far = Math.hypot(x + 0.5 - in.x(), z + 0.5 - in.z());
                    hoop = Math.abs(Math.IEEEremainder(a, Math.PI / 4)) * far < 0.55 && far > 1.5;
                    ridge = far < 1.2;
                    fin = 3;
                    lamp = false;
                    lies = far < in.radius() * 0.6 ? (Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Direction.Axis.X : Direction.Axis.Z) : Direction.Axis.Y;
                }
                BlockState put;
                if (best <= 0) put = y >= feet ? Sculpt.AIR : y == feet - 1 ? card : scales;
                else if (y < feet + 1 && best > 1) put = hoop ? band : PaperBlocks.CARD_PALE.get().defaultBlockState();
                else if (y < feet - 1) put = hoop ? band : scales;
                else if (best <= 1) put = hoop ? PaperBlocks.cane(lies) : rice;
                else put = hoop ? band : scales;
                if (s.v.get(x, y, z) == null) s.set(x, y, z, put);
                if (best <= 0 && y >= feet && lamp) airTop = y;
                if (best > 0) {
                    top = y;
                    spine = ridge && on != null;
                }
            }
            // A saw of red fins along its back, tallest over each hoop, with a gold tip.
            if (spine && top > feet + 6 && s.v.get(x, top + 1, z) == null) {
                for (int i = 1; i <= fin; i++) s.set(x, top + i, z, i == fin && fin >= 3 ? band : cloth);
            }
            // And inside, a lantern hangs from every other hoop.
            if (airTop >= feet + 5) {
                s.set(x, airTop, z, PaperBlocks.cane(Direction.Axis.Y));
                s.set(x, airTop - 1, z, PaperBlocks.SHADE.get());
            }
        }
    }

    /** Whether this cell of the level is inside the body, above its floor. */
    boolean inside(double x, double y, double z) {
        if (y < feet) return false;
        for (Stretch t : stretches) if (t.at(x, y, z, feet) <= 0) return true;
        for (Chamber c : chambers) if (c.at(x, y, z, feet) <= 0) return true;
        return false;
    }

    static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }
}
