package com.killclaude.rooms.kit;

import com.killclaude.rooms.kit.Frame.Rel;
import com.killclaude.rooms.shell.ShellResult.ZoneArea;
import com.killclaude.rooms.shell.Zone;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * One layer type's look (ROOM_KIT §2): its materials and how each wall piece, floor, ceiling and
 * prop is built from them. This base class is a complete plain kit drawn from slots alone; a real
 * kit sets the slots and overrides the pieces that give the layer its character.
 *
 * <p>The wall language is a tileable module: a pilaster with a base, a band and a capital that
 * step into the room, and between pilasters a panel recessed one block into the wall, with a
 * corbel in each corner. Special bays keep that frame and change what is in the recess.
 *
 * <p><b>Shape belongs to this class, looks to the kit</b> (ROOM_KIT §5, decided 2026-11-30). Every
 * skin of a room must collide the same wherever a player can get to, recesses and pilaster steps
 * included. So the module's numbers, the bay weights, the prop sizes and where the motif falls are
 * fixed here, and a kit that overrides a piece may only swap a block for one with the same
 * collision shape, or work behind a full-cube pane where nobody can go. Choices that change
 * collision roll on {@code shapeRoll}, never {@code roll}. The bake's re-skin check enforces it.
 */
public abstract class LayerKit {
    /** Fill every {@link Slot}. */
    public abstract void slots(SlotTable t);

    /** The trim stair and slab blocks (the {@code TRIM} material in its two shapes). */
    public abstract Block stairs();

    public abstract Block slab();

    // ---- Numbers every room on the layer shares -----------------------------------------------

    public static final int PILASTER_WIDTH = 1;
    /** Also the width of a door bay, so a door takes the place of exactly one panel. */
    public static final int PANEL_WIDTH = 5;
    /** Every n-th panel of a wall is a light bay. */
    public static final int LIGHT_EVERY = 3;

    /** The accent band's height above the floor: the door-head line, just over a 4-high socket. */
    public int bandHeight() {
        return 4;
    }

    /** No walkable block may be darker than this (ROOM_KIT §3b rule 9). */
    public int lightFloor() {
        return 8;
    }

    /** The share of ceiling light panels that are out at this depth. */
    public double lightsOut(float depth) {
        return 0;
    }

    /** A weighted pick of a panel role from a number in [0, 1). The same for every kit: bays differ in collision. */
    public static Roles.Bay pickBay(double unit) {
        if (unit < 0.52) return Roles.Bay.PLAIN;
        if (unit < 0.64) return Roles.Bay.ALCOVE;
        if (unit < 0.76) return Roles.Bay.WINDOW;
        if (unit < 0.88) return Roles.Bay.FEATURE_A;
        return Roles.Bay.FEATURE_B;
    }

    // ---- Walls ---------------------------------------------------------------------------------

    protected boolean isBand(int v, int h) {
        return v > 0 && v < h - 1 && v >= bandHeight() && (v - bandHeight()) % 5 == 0;
    }

    /** The wall surface inside a recess or on a flush stretch. Kits vary it by height and depth here. */
    public void infill(Frame f, int u, int v, int d) {
        f.put(u, v, d, Slot.WALL_MAIN);
    }

    /** Wall with nothing on it: short runs, leftover ends, the wall over a door. */
    public void flush(Frame f) {
        for (int u = 0; u < f.w; u++) {
            for (int v = 0; v < f.h; v++) {
                if (v == 0 || v == f.h - 1) f.put(u, v, 0, Slot.WALL_BASE);
                else if (isBand(v, f.h)) f.put(u, v, 0, Slot.WALL_ACCENT);
                else infill(f, u, v, 0);
            }
        }
    }

    /** The rhythm marker. Its base and capital step one block into the bay margin. */
    public void pilaster(Frame f) {
        for (int u = 0; u < f.w; u++) {
            for (int v = 0; v < f.h; v++) {
                if (v == 0 || v == f.h - 1) f.put(u, v, 0, Slot.WALL_BASE);
                else if (isBand(v, f.h)) f.put(u, v, 0, Slot.WALL_ACCENT);
                else f.put(u, v, 0, Slot.PILLAR);
            }
            f.stairs(u, 0, 1, Rel.BACK, false);
            f.stairs(u, f.h - 1, 1, Rel.BACK, true);
        }
    }

    /** A corner post from {@code y0} to {@code y1}. */
    public void post(Painter p, int x, int z, int y0, int y1) {
        for (int y = y0; y <= y1; y++) p.set(x, y, z, y == y0 || y == y1 ? Slot.WALL_BASE : Slot.PILLAR);
    }

    /** The frame around a socket: 5 wide, a 3 by 4 opening, and the passage through the service depth. */
    public void door(Frame f) {
        flush(f);
        for (int d = 0; d >= -3; d--) {
            for (int u = 1; u <= 3; u++) {
                for (int v = 0; v <= 3; v++) f.air(u, v, d);
                f.put(u, -1, d, Slot.FLOOR_EDGE);
            }
            if (d < 0) {
                for (int v = 0; v <= 3; v++) {
                    f.put(0, v, d, Slot.WALL_MAIN);
                    f.put(4, v, d, Slot.WALL_MAIN);
                }
                for (int u = 0; u <= 4; u++) f.put(u, 4, d, Slot.WALL_MAIN);
            }
        }
        for (int v = 0; v <= 3; v++) {
            f.put(0, v, 0, Slot.WALL_BASE);
            f.put(4, v, 0, Slot.WALL_BASE);
        }
        for (int u = 0; u <= 4; u++) f.put(u, 4, 0, Slot.WALL_ACCENT);
        if (f.h >= 7) {
            f.put(2, 5, 0, Slot.GLASS);
            f.put(2, 5, -1, Slot.LIGHT);
        }
    }

    public final void bay(@Nullable Roles.Bay role, Frame f) {
        switch (role == null ? Roles.Bay.PLAIN : role) {
            case PLAIN -> plain(f);
            case ALCOVE -> alcove(f);
            case WINDOW -> window(f);
            case LIGHT -> light(f);
            case FEATURE_A -> featureA(f);
            case FEATURE_B -> featureB(f);
        }
    }

    /**
     * The panel frame every bay shares: a sill and a lintel in the wall plane with a keystone in the
     * middle of each, the wall set back one block between them, a corbel in each bottom corner and a
     * stepped pair in each top corner.
     */
    protected void recess(Frame f) {
        for (int u = 0; u < f.w; u++) {
            f.put(u, 0, 0, Slot.WALL_BASE);
            f.put(u, f.h - 1, 0, Slot.WALL_BASE);
            for (int v = 1; v < f.h - 1; v++) {
                f.air(u, v, 0);
                infill(f, u, v, -1);
            }
        }
        if (f.w % 2 == 1) {
            f.put(f.mid(), 0, 0, Slot.WALL_ACCENT);
            f.put(f.mid(), f.h - 1, 0, Slot.WALL_ACCENT);
        }
        if (f.h >= 7 && f.w >= 5) {
            // Two steps at the head, so the opening closes like an arch.
            f.put(0, f.h - 2, 0, Slot.WALL_BASE);
            f.put(f.w - 1, f.h - 2, 0, Slot.WALL_BASE);
            f.stairs(1, f.h - 2, 0, Rel.LEFT, true);
            f.stairs(f.w - 2, f.h - 2, 0, Rel.RIGHT, true);
            f.stairs(0, f.h - 3, 0, Rel.LEFT, true);
            f.stairs(f.w - 1, f.h - 3, 0, Rel.RIGHT, true);
        } else {
            f.stairs(0, f.h - 2, 0, Rel.LEFT, true);
            f.stairs(f.w - 1, f.h - 2, 0, Rel.RIGHT, true);
        }
        f.stairs(0, 1, 0, Rel.LEFT, false);
        f.stairs(f.w - 1, 1, 0, Rel.RIGHT, false);
    }

    public void plain(Frame f) {
        recess(f);
    }

    /** A niche two blocks deeper, lit from its top. */
    public void alcove(Frame f) {
        recess(f);
        int top = Math.min(3, f.h - 3);
        for (int u = 1; u < f.w - 1; u++) {
            for (int v = 1; v <= top; v++) {
                f.air(u, v, -1);
                f.put(u, v, -2, Slot.WALL_ACCENT);
            }
        }
        f.put(f.mid(), top + 1, -1, Slot.LIGHT);
    }

    /** Glass in front of a lit box. Never a real opening (ROOM_KIT §7a); a kit builds its diorama inside. */
    public void window(Frame f) {
        recess(f);
        for (int u = 1; u < f.w - 1; u++) {
            for (int v = 2; v <= f.h - 3; v++) {
                f.put(u, v, -1, Slot.GLASS);
                f.air(u, v, -2);
            }
        }
        f.put(f.mid(), f.h - 2, -2, Slot.LIGHT);
    }

    /** A light strip up the middle of the panel. */
    public void light(Frame f) {
        recess(f);
        for (int v = 2; v <= f.h - 3; v++) {
            f.put(f.mid(), v, -1, Slot.GLASS);
            f.put(f.mid(), v, -2, Slot.LIGHT);
        }
    }

    /** Free to the kit, as long as it collides like a plain panel: build behind a full-cube pane. */
    public void featureA(Frame f) {
        plain(f);
    }

    /**
     * A shelf along the sill with things standing on it, under a lamp. The shape is fixed: full cubes
     * along the sill, a full cube on top of the middle one and, more often with depth, on the others.
     * A kit says what they are with {@link #shelf} and {@link #shelfTop}.
     */
    public final void featureB(Frame f) {
        recess(f);
        for (int u = 1; u < f.w - 1; u++) {
            f.put(u, 1, 0, shelf(f, u));
            if (u % 2 == 0 || f.shapeRoll(u, 2, 0, 19) < 0.4 + 0.6 * f.depth()) f.put(u, 2, 0, shelfTop(f, u));
        }
        f.put(f.mid(), f.h - 2, -1, Slot.GLASS);
        f.put(f.mid(), f.h - 2, -2, Slot.LIGHT);
    }

    /** Feature B's shelf block at {@code u}. Must be a full cube. */
    protected BlockState shelf(Frame f, int u) {
        return f.pick(Slot.PLATFORM, u, 1, 0);
    }

    /** What stands on feature B's shelf at {@code u}. Must be a full cube. */
    protected BlockState shelfTop(Frame f, int u) {
        return f.pick(Slot.PILLAR, u, 2, 0);
    }

    // ---- Floors and ceilings -------------------------------------------------------------------

    /**
     * The floor tile follows the wall rhythm: a line under every pilaster, a node where two lines
     * cross, an inset at the middle of each panel, and a border along the walls.
     */
    public void floor(Painter p, ZoneArea area) {
        Zone zone = area.zone;
        int y = zone.lo() - 1;
        for (int[] column : area.columns) {
            int x = column[0], z = column[1];
            if (zone.isPit()) {
                p.set(x, y, z, Slot.BACKING);
            } else if (zone.isFlatFloor()) {
                p.set(x, y, z, Slot.FLOOR_MAIN);
            } else if (area.edge(x, z)) {
                p.set(x, y, z, Slot.FLOOR_EDGE);
            } else {
                byte kx = area.kindX(x), kz = area.kindZ(z);
                boolean lineX = kx == ZoneArea.BEAM, lineZ = kz == ZoneArea.BEAM;
                if (lineX && lineZ) p.set(x, y, z, Slot.FLOOR_EDGE);
                else if (lineX || lineZ) p.set(x, y, z, Slot.FLOOR_ALT);
                else if (kx == ZoneArea.CENTRE && kz == ZoneArea.CENTRE) p.set(x, y, z, Slot.FLOOR_ALT);
                else p.set(x, y, z, Slot.FLOOR_MAIN);
            }
        }
    }

    /**
     * @param top the highest block the shell may write; the ceiling block itself is at {@code zone.ceiling()}
     */
    public void ceiling(Painter p, ZoneArea area, int top) {
        Zone zone = area.zone;
        int y = zone.ceiling();
        Roles.Ceiling type = zone.ceilingType();
        if (type == Roles.Ceiling.OPEN) return;
        for (int[] column : area.columns) {
            int x = column[0], z = column[1];
            byte kx = area.kindX(x), kz = area.kindZ(z);
            boolean beam = kx == ZoneArea.BEAM || kz == ZoneArea.BEAM;
            boolean flush = kx == ZoneArea.FLUSH || kz == ZoneArea.FLUSH || area.edge(x, z);
            boolean lit = kx == ZoneArea.CENTRE && kz == ZoneArea.CENTRE && !flush && p.roll(x, y, z, 7) >= lightsOut(p.depth);
            switch (type) {
                case FLAT -> {
                    p.set(x, y, z, Slot.CEILING);
                    if (lit) {
                        p.set(x, y, z, Slot.GLASS);
                        p.set(x, y + 1, z, Slot.LIGHT);
                    }
                }
                case COFFERED -> {
                    if (beam || flush) {
                        p.set(x, y, z, Slot.BEAM);
                    } else {
                        p.air(x, y, z);
                        p.set(x, y + 1, z, lit ? Slot.GLASS : Slot.CEILING);
                        if (lit) p.set(x, y + 2, z, Slot.LIGHT);
                    }
                }
                case SKYLIGHT -> {
                    if (beam || flush) {
                        p.set(x, y, z, Slot.BEAM);
                    } else {
                        p.set(x, y, z, Slot.GLASS);
                        p.air(x, y + 1, z);
                        p.set(x, y + 2, z, Slot.LIGHT);
                    }
                }
                default -> { }
            }
        }
    }

    /**
     * The motif's floor litter: the kit's {@code GROWTH} film on some of the floor blocks that touch
     * a wall (never in front of doors), a trace by the hall and a border by the capstone. Which
     * blocks get it is the room's roll, because even a carpet is collision; what it is, is the kit's.
     * {@code y} is where feet go.
     */
    public final void motif(Painter p, int x, int y, int z) {
        if (p.isAir(x, y, z) && p.shapeRoll(x, y, z, 13) < 0.03 + 0.45 * p.depth) p.set(x, y, z, Slot.GROWTH);
    }

    // ---- Props ---------------------------------------------------------------------------------

    /**
     * A prop's box: width along the wall, depth into the room and height. The same in every kit, and
     * so is what collides inside it (ROOM_KIT §2b lists each prop's mould).
     */
    public static int[] propSize(Roles.Prop role) {
        return switch (role) {
            case TABLE -> new int[] {3, 2, 2};
            case SEAT -> new int[] {1, 1, 1};
            case STORAGE -> new int[] {2, 1, 3};
            case MACHINE -> new int[] {2, 1, 2};
            case GREENERY -> new int[] {1, 1, 2};
            case SIGNAGE -> new int[] {1, 1, 1};
            case CLUTTER -> new int[] {1, 1, 2};
        };
    }

    /**
     * Draws a prop to its mould. In its frame, {@code d = 0} is the row of floor against the wall.
     * A kit overrides this to change the blocks, keeping each block's collision shape.
     */
    public void prop(Roles.Prop role, Frame f) {
        switch (role) {
            case TABLE -> {
                // A top-slab counter three wide, a pot and a rod on it, a stair seat in front.
                for (int u = 0; u < 3; u++) f.slab(u, 0, 0, true);
                f.put(0, 1, 0, Blocks.FLOWER_POT.defaultBlockState());
                f.put(2, 1, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
                f.stairs(1, 0, 1, Rel.FRONT, false);
            }
            case SEAT -> f.stairs(0, 0, 0, Rel.BACK, false);
            case STORAGE -> {
                // Two columns of two full cubes under a bottom slab.
                for (int u = 0; u < 2; u++) {
                    f.put(u, 0, 0, Slot.PLATFORM);
                    f.put(u, 1, 0, Slot.PLATFORM);
                    f.slab(u, 2, 0, false);
                }
            }
            case MACHINE -> {
                // Two columns of two full cubes.
                for (int u = 0; u < 2; u++) {
                    f.put(u, 0, 0, Slot.PLATFORM);
                    f.put(u, 1, 0, Slot.GLASS);
                }
            }
            case GREENERY -> {
                // A full cube with a flower pot on it.
                f.put(0, 0, 0, Slot.PLATFORM);
                f.put(0, 1, 0, Blocks.FLOWER_POT.defaultBlockState());
            }
            case SIGNAGE -> { }
            case CLUTTER -> {
                // A full cube with three candles on it.
                f.put(0, 0, 0, Slot.PILLAR);
                f.put(0, 1, 0, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3));
            }
        }
    }
}
