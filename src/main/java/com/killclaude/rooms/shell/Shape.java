package com.killclaude.rooms.shell;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

/** A floor-plan mask: a set of (x, z) columns. Built from shape ops (ROOM_KIT §3a). */
public final class Shape {
    final LongOpenHashSet cells = new LongOpenHashSet();

    private Shape() {}

    public static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    public static int keyX(long key) {
        return (int) (key >> 32);
    }

    public static int keyZ(long key) {
        return (int) key;
    }

    /** {@code w} along x, {@code d} along z, with its minimum corner at (0, 0). */
    public static Shape rect(int w, int d) {
        Shape shape = new Shape();
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) shape.cells.add(key(x, z));
        }
        return shape;
    }

    /** A rectangle with each corner cut off diagonally by {@code cut} blocks. */
    public static Shape octagon(int w, int d, int cut) {
        Shape shape = new Shape();
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                int fromX = Math.min(x, w - 1 - x), fromZ = Math.min(z, d - 1 - z);
                if (fromX + fromZ >= cut) shape.cells.add(key(x, z));
            }
        }
        return shape;
    }

    public static Shape circle(int diameter) {
        return ellipse(diameter, diameter);
    }

    public static Shape ellipse(int w, int d) {
        Shape shape = new Shape();
        double rx = w / 2.0, rz = d / 2.0;
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                double nx = (x + 0.5 - rx) / rx, nz = (z + 0.5 - rz) / rz;
                if (nx * nx + nz * nz <= 1.0) shape.cells.add(key(x, z));
            }
        }
        return shape;
    }

    /** This shape moved by (dx, dz). */
    public Shape at(int dx, int dz) {
        Shape shape = new Shape();
        for (long k : cells) shape.cells.add(key(keyX(k) + dx, keyZ(k) + dz));
        return shape;
    }

    public Shape union(Shape other) {
        Shape shape = new Shape();
        shape.cells.addAll(cells);
        shape.cells.addAll(other.cells);
        return shape;
    }

    public Shape cut(Shape other) {
        Shape shape = new Shape();
        shape.cells.addAll(cells);
        shape.cells.removeAll(other.cells);
        return shape;
    }

    public boolean has(int x, int z) {
        return cells.contains(key(x, z));
    }
}
