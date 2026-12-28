package com.killclaude.rooms.style;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Onboarding's style (ROOM_KIT §2d): a clean lab somewhere too high up. White shells with dark ribbon
 * windows, pale rock where the lab stops, moss in every joint, and more of it the deeper you go.
 */
public final class Onb {
    private Onb() {}

    // ---- Palette ----------------------------------------------------------------------------

    public static final Mix WALL = Mix.patches(Blocks.WHITE_CONCRETE, 6, Blocks.SMOOTH_QUARTZ, 3, Blocks.CALCITE, 1);
    /** Dark panels: white on white has no shape. */
    public static final Mix PANEL = Mix.patches(Blocks.GRAY_CONCRETE, 5, Blocks.SMOOTH_BASALT, 2);
    public static final Mix BASE = Mix.uniform(Blocks.QUARTZ_BRICKS, 5, Blocks.POLISHED_DIORITE, 1);
    public static final Mix ROOF = Mix.patches(Blocks.SMOOTH_QUARTZ, 5, Blocks.WHITE_CONCRETE, 3);
    public static final Mix METAL = Mix.uniform(Blocks.WAXED_CUT_COPPER, 5, Blocks.WAXED_EXPOSED_CUT_COPPER, 2);
    public static final Mix DECK = Mix.of(Blocks.WAXED_CUT_COPPER);
    public static final Mix STEEL = Mix.uniform(Blocks.LIGHT_GRAY_CONCRETE, 4, Blocks.ANDESITE, 1);
    public static final Mix GLASS = Mix.of(Blocks.GLASS);
    public static final Mix MOSS = Mix.of(Blocks.MOSS_BLOCK);
    public static final Mix GROUND = Mix.patches(Blocks.MOSS_BLOCK, 7, Blocks.GRASS_BLOCK, 2, Blocks.MOSS_BLOCK, 4);
    public static final Mix SOIL = Mix.patches(Blocks.ROOTED_DIRT, 2, Blocks.CALCITE, 2, Blocks.DIORITE, 1);
    public static final Mix PATH = Mix.patches(Blocks.LIGHT_GRAY_CONCRETE, 4, Blocks.POLISHED_ANDESITE, 2, Blocks.POLISHED_DIORITE, 2);

    /** Pale cliff in level bands, a little wavy, with the odd crack of darker stone. */
    public static final Mix ROCK = (x, y, z, seed, depth) -> {
        double wave = Noise.at(seed + 5, x / 14.0, 0, z / 14.0) * 5;
        double n = Mix.unit(Mix.hash(seed, x, y, z));
        int band = Math.floorMod((int) Math.floor((y + wave) / 2.5), 9);
        return (switch (band) {
            case 0, 4 -> n < 0.75 ? Blocks.CALCITE : Blocks.DIORITE;
            case 1, 7 -> n < 0.8 ? Blocks.WHITE_TERRACOTTA : Blocks.CALCITE;
            case 2 -> n < 0.7 ? Blocks.STONE : Blocks.ANDESITE;
            case 3, 8 -> n < 0.7 ? Blocks.DIORITE : Blocks.CALCITE;
            case 5 -> n < 0.7 ? Blocks.ANDESITE : Blocks.STONE;
            default -> n < 0.7 ? Blocks.CALCITE : Blocks.WHITE_TERRACOTTA;
        }).defaultBlockState();
    };

    /** Lab floor: 4x4 tiles, white on off-white, with a thin grey joint. Calm enough to read telegraphs on. */
    public static final Mix FLOOR = (x, y, z, seed, depth) -> {
        int u = Math.floorMod(x, 5), w = Math.floorMod(z, 5);
        if (u == 0 && w == 0) return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        // Deeper in, moss has the joints (the layer's motif).
        if ((u == 0 || w == 0) && Mix.unit(Mix.hash(seed ^ 77, x, y, z)) < depth * 0.55) return Blocks.MOSS_BLOCK.defaultBlockState();
        if (u == 0 || w == 0) return Blocks.SMOOTH_QUARTZ.defaultBlockState();
        return Blocks.WHITE_CONCRETE.defaultBlockState();
    };

    public static final BlockState LIGHT = Blocks.SEA_LANTERN.defaultBlockState();
    public static final BlockState RAIL = Blocks.IRON_BARS.defaultBlockState();
    public static final BlockState PANE = Blocks.LIGHT_GRAY_STAINED_GLASS_PANE.defaultBlockState();
    /** What shuts a door: you can see it is a door and see what is behind it. */
    public static final BlockState DOOR = Blocks.TINTED_GLASS.defaultBlockState();
    public static final BlockState LEAVES = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    public static final BlockState FLOWERS = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    // ---- Growth -----------------------------------------------------------------------------

    /** Moss, carpets and small plants on the ground of a box: thick in patches, never everywhere. */
    public static void plants(Sculpt s, int x0, int y0, int z0, int x1, int y1, int z1, double amount) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    BlockState under = s.v.at(x, y, z);
                    if (!under.is(Blocks.MOSS_BLOCK) && !under.is(Blocks.GRASS_BLOCK) || !s.v.isAir(x, y + 1, z)) continue;
                    double patch = Noise.at(s.seed + 91, x / 7.0, 0, z / 7.0), r = s.roll(x, y, z, 31);
                    if (r > amount * patch) continue;
                    double k = s.roll(x, y, z, 32);
                    if (k < 0.5) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
                    else if (k < 0.72) s.set(x, y + 1, z, Blocks.MOSS_CARPET);
                    else if (k < 0.8) s.set(x, y + 1, z, Blocks.FERN);
                    else if (k < 0.86) s.set(x, y + 1, z, Blocks.AZURE_BLUET);
                    else if (k < 0.92) s.set(x, y + 1, z, Blocks.OXEYE_DAISY);
                    else if (k < 0.97) s.set(x, y + 1, z, Blocks.AZALEA);
                    else s.set(x, y + 1, z, Blocks.FLOWERING_AZALEA);
                }
            }
        }
    }

    /** An azalea tree with a bent trunk and a flat, layered crown. */
    public static void tree(Sculpt s, int x, int y, int z, int height, double crown) {
        double lean = s.roll(x, y, z, 41) * Math.PI * 2, bend = 1.5 + s.roll(x, y, z, 42) * 2;
        BlockState wood = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        double tx = x + 0.5, tz = z + 0.5;
        for (int i = 0; i < height; i++) {
            double t = i / (double) height;
            tx = x + 0.5 + Math.cos(lean) * bend * t * t;
            tz = z + 0.5 + Math.sin(lean) * bend * t * t;
            s.set((int) Math.floor(tx), y + i, (int) Math.floor(tz), wood);
            if (height > 7 && i < 2) for (Direction d : Direction.Plane.HORIZONTAL) if (s.roll(x + d.getStepX(), i, z + d.getStepZ(), 43) < 0.6) s.set(x + d.getStepX(), y + i, z + d.getStepZ(), Blocks.OAK_WOOD);
        }
        int puffs = 3 + (int) (crown / 1.6);
        for (int i = 0; i < puffs; i++) {
            double a = i * 2.4 + lean, r = i == 0 ? 0 : crown * 0.55;
            double px = tx + Math.cos(a) * r, pz = tz + Math.sin(a) * r, py = y + height - 1 + (i == 0 ? 1.2 : -s.roll(i, x, z, 44) * 2);
            double w = crown * (i == 0 ? 0.75 : 0.6);
            s.fillAir(Sdf.ellipsoid(px, py, pz, w, Math.max(1.5, w * 0.55), w).rough(s.seed + i + x, 2.2, 0.7),
                    (bx, by, bz, seed, depth) -> Mix.unit(Mix.hash(seed ^ 5, bx, by, bz)) < 0.22 ? FLOWERS : LEAVES);
        }
    }

    /** Hanging moss and vines under ledges, for rooms the plants are winning. */
    public static void drips(Sculpt s, int x0, int y0, int z0, int x1, int y1, int z1, double chance) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    if (!s.v.isAir(x, y, z) || !s.v.isFull(x, y + 1, z) || s.roll(x, y, z, 51) > chance) continue;
                    int len = 1 + (int) (s.roll(x, y, z, 52) * 4);
                    int n = 0;
                    while (n < len && s.v.isAir(x, y - n, z) && s.v.isAir(x, y - n - 3, z)) n++;
                    for (int i = 0; i < n; i++) {
                        s.set(x, y - i, z, (i == n - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                                .setValue(net.minecraft.world.level.block.CaveVines.BERRIES, s.roll(x, y - i, z, 53) < 0.25));
                    }
                }
            }
        }
    }

    // ---- Pieces -----------------------------------------------------------------------------

    /** The layer's lamp: a slim post with a glowing head. */
    public static void lamp(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.POLISHED_ANDESITE);
        s.set(x, y + 1, z, Blocks.IRON_BARS);
        s.set(x, y + 2, z, Blocks.IRON_BARS);
        s.set(x, y + 3, z, s.look.light);
        s.set(x, y + 4, z, slab(s.look.slab, false));
    }

    /**
     * The layer's door frame around an opening {@code width} wide and {@code height} high: dark jambs, a white lintel and a
     * light in the middle of it.
     *
     * @param x,y,z the opening's lowest corner on its left, seen from where {@code faces} points
     */
    public static void doorFrame(Sculpt s, int x, int y, int z, Direction faces, int width, int height, int deep) {
        Direction right = faces.getCounterClockWise();
        for (int d = 0; d < deep; d++) {
            for (int w = -1; w <= width; w++) {
                for (int h = 0; h <= height; h++) {
                    int px = x + right.getStepX() * w - faces.getStepX() * d, pz = z + right.getStepZ() * w - faces.getStepZ() * d;
                    boolean jamb = w < 0 || w == width;
                    if (s.look.trim != null && (jamb || h == height && w != width / 2)) {
                        s.set(px, y + h, pz, h < height ? s.look.trim.along(Direction.Axis.Y) : jamb ? s.look.trim.corner().get().defaultBlockState() : s.look.trim.along(right.getAxis()));
                    } else if (h == height) s.set(px, y + h, pz, !jamb && w == width / 2 ? s.look.light : s.look.frame);
                    else if (jamb) s.set(px, y + h, pz, h == 0 ? s.look.foot : s.look.jamb);
                    else s.set(px, y + h, pz, Sculpt.AIR);
                }
            }
        }
    }

    /** A dark booth behind tinted glass, with one light and something watching. {@code faces} points at the players. */
    public static void observationWindow(Sculpt s, int x, int y, int z, Direction faces) {
        Direction right = faces.getCounterClockWise(), in = faces.getOpposite();
        for (int w = -3; w <= 3; w++) {
            for (int h = -1; h <= 3; h++) {
                for (int d = 0; d <= 3; d++) {
                    int px = x + right.getStepX() * w + in.getStepX() * d, pz = z + right.getStepZ() * w + in.getStepZ() * d;
                    boolean rim = Math.abs(w) == 3 || h == -1 || h == 3;
                    if (d == 0) s.set(px, y + h, pz, rim ? s.look.frame : Blocks.TINTED_GLASS.defaultBlockState());
                    else s.set(px, y + h, pz, rim || d == 3 ? s.look.dark.at(px, y + h, pz, s.seed, s.depth) : Sculpt.AIR);
                }
            }
        }
        s.set(x + in.getStepX() * 2, y, z + in.getStepZ() * 2, Blocks.LANTERN);
        s.set(x + in.getStepX() * 3, y + 1, z + in.getStepZ() * 3, facing(Blocks.OBSERVER, faces));
    }

    /**
     * Claude's simple face on a dark screen, {@code w} wide, flat against a wall facing {@code faces}. (x, y, z) is the
     * middle of the bottom row.
     */
    public static void face(Sculpt s, int x, int y, int z, Direction faces, int halfW, int h, boolean happy) {
        Direction right = faces.getCounterClockWise();
        int eye = Math.max(2, halfW / 2), eyeH = Math.max(1, h / 4);
        for (int w = -halfW; w <= halfW; w++) {
            for (int v = 0; v < h; v++) {
                BlockState state = Blocks.BLACK_CONCRETE.defaultBlockState();
                boolean rim = Math.abs(w) == halfW || v == 0 || v == h - 1;
                int a = Math.abs(w);
                if (rim) state = Blocks.GRAY_CONCRETE.defaultBlockState();
                else if ((a == eye || (halfW > 8 && a == eye - 1)) && v >= h / 2 && v < h / 2 + eyeH) state = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                else if (happy && v == h / 4 + (a >= eye - 1 ? 1 : 0) && a <= eye) state = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                else if (!happy && v == h / 4 && a < eye) state = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                s.set(x + right.getStepX() * w, y + v, z + right.getStepZ() * w, state);
            }
        }
    }

    /** Bench, monitors, crates: small things that say somebody works here. */
    public static void desk(Sculpt s, int x, int y, int z, Direction faces) {
        Direction right = faces.getCounterClockWise();
        for (int w = 0; w < 4; w++) {
            int px = x + right.getStepX() * w, pz = z + right.getStepZ() * w;
            s.set(px, y, pz, w == 0 || w == 3 ? Blocks.IRON_BLOCK.defaultBlockState() : slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
            if (w == 1) s.set(px, y + 1, pz, Blocks.POTTED_AZALEA);
            if (w == 2) s.set(px, y + 1, pz, facing(Blocks.OBSERVER, faces));
            if (w == 3) s.set(px, y + 1, pz, Blocks.IRON_TRAPDOOR);
        }
        s.set(x + right.getStepX() * 2 + faces.getStepX(), y, z + right.getStepZ() * 2 + faces.getStepZ(), stairs(Blocks.SMOOTH_QUARTZ_STAIRS, faces.getOpposite(), false));
    }

    public static void planter(Sculpt s, int x0, int y, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                s.set(x, y, z, rim ? s.look.frame : Blocks.MOSS_BLOCK.defaultBlockState());
                if (rim) continue;
                double r = s.roll(x, y, z, 61);
                s.set(x, y + 1, z, r < 0.3 ? Blocks.FLOWERING_AZALEA.defaultBlockState() : r < 0.6 ? Blocks.AZALEA.defaultBlockState()
                        : r < 0.8 ? Blocks.FERN.defaultBlockState() : Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
    }

    /**
     * A lab block with rounded corners: dark plinth line, white shell, a ribbon window on every floor, an
     * overhanging roof with a parapet. Hollow, with floors in. Openings are the caller's to cut.
     */
    public static void lab(Sculpt s, int x0, int z0, int x1, int z1, int y, int floors, int storey, double r) {
        int top = y + floors * storey;
        Sdf plan = Sdf.slabRound(x0, y, z0, x1, top, z1, r), inside = Sdf.slabRound(x0 + 1, y, z0 + 1, x1 - 1, top - 1, z1 - 1, Math.max(0.5, r - 1));
        s.fill(plan, (x, yy, z, seed, depth) -> {
            int v = Math.floorMod(yy - y, storey);
            if (yy >= top - 1) return ROOF.at(x, yy, z, seed, depth);
            if (yy == y) return BASE.at(x, yy, z, seed, depth);
            if (v >= 2 && v <= storey - 3) {
                // Mullions every fourth block along whichever way the wall runs.
                boolean post = Math.floorMod(x + z, 5) == 0;
                return post ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState();
            }
            if (v == storey - 2) return PANEL.at(x, yy, z, seed, depth);
            return WALL.at(x, yy, z, seed, depth);
        });
        s.carve(inside);
        for (int f = 0; f < floors; f++) {
            s.fill(Sdf.slabRound(x0 + 1, y + f * storey - 1, z0 + 1, x1 - 1, y + f * storey - 1, z1 - 1, Math.max(0.5, r - 1)), FLOOR);
            int ceiling = y + f * storey + storey - 2;
            for (int x = x0 + 4; x <= x1 - 4; x += 5) for (int z = z0 + 4; z <= z1 - 4; z += 5) if (inside.at(x + 0.5, ceiling + 0.5, z + 0.5) < -2) s.set(x, ceiling + (f == floors - 1 ? 1 : 0), z, LIGHT);
        }
        // Roof edge: one block proud all round, then a low parapet.
        Sdf eave = Sdf.slabRound(x0 - 1, top, z0 - 1, x1 + 1, top, z1 + 1, r + 1);
        s.fill(eave, ROOF);
        s.fill(Sdf.slabRound(x0 - 1, top + 1, z0 - 1, x1 + 1, top + 1, z1 + 1, r + 1).cut(Sdf.slabRound(x0, top, z0, x1, top + 2, z1, r)),
                Mix.of(slab(Blocks.SMOOTH_QUARTZ_SLAB, false)));
    }

    /** Vents, panels and an aerial for a flat roof. */
    public static void roofGear(Sculpt s, int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x += 6) {
            for (int z = z0; z <= z1; z += 6) {
                double r = s.roll(x, y, z, 71);
                if (r < 0.35) {
                    s.box(x, y, z, x + 2, y, z + 1, Blocks.IRON_BLOCK);
                    s.box(x, y + 1, z, x + 2, y + 1, z + 1, slab(Blocks.POLISHED_ANDESITE_SLAB, false));
                } else if (r < 0.7) {
                    for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) s.set(x + i, y, z + j, Blocks.IRON_TRAPDOOR);
                } else if (r < 0.85) {
                    s.set(x, y, z, Blocks.IRON_BLOCK);
                    for (int i = 1; i < 6; i++) s.set(x, y + i, z, Blocks.IRON_BARS);
                    s.set(x, y + 6, z, Blocks.LIGHTNING_ROD);
                }
            }
        }
    }

    /** Pebbles and broken blocks at the foot of things. */
    public static void rubble(Sculpt s, int cx, int cz, double r, int yTop, int yBottom, double chance) {
        for (int x = (int) (cx - r); x <= cx + r; x++) {
            for (int z = (int) (cz - r); z <= cz + r; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > r || s.roll(x, 0, z, 81) > chance * (1 - d / r)) continue;
                int y = s.top(x, z, yTop, yBottom);
                if (y == Integer.MIN_VALUE || !s.v.isFull(x, y, z)) continue;
                double k = s.roll(x, 1, z, 82);
                s.set(x, y + 1, z, k < 0.4 ? slab(Blocks.DIORITE_SLAB, false) : k < 0.7 ? slab(Blocks.STONE_SLAB, false) : k < 0.85 ? Blocks.CALCITE.defaultBlockState() : Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
    }
}
