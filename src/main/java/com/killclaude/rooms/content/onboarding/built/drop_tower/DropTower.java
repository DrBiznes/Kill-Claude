package com.killclaude.rooms.content.onboarding.built.drop_tower;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Props;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Drop Tower, a wing that stands on the layer's own ground (FIRST_PLAYABLE §3): a fairground ride (STORY §5e). Up the
 * inside round its carousel, out onto the outside of the timber, over the deck at the top, and off it into the pool.
 */
public final class DropTower {
    private static final int FRAME = 10, DECK = 12;

    private final Site site;
    private final Sculpt s;
    /** The middle of the tower, its floor block, and the feet heights of its three floors. */
    private final int x, z, floor, f, mid, top;

    private DropTower(Site site, Sculpt s, int x, int z, int floor) {
        this.site = site;
        this.s = s;
        this.x = x;
        this.z = z;
        this.floor = floor;
        this.f = floor + 1;
        this.mid = f + 22;
        this.top = f + 46;
    }

    /** Takes 15 blocks round (x, z), 33 to the south for the pool, 8 down there and 66 up. The door faces west. */
    public static void build(Site site, Sculpt s, int x, int z, int floor) {
        Look before = s.look;
        float depth = s.depth;
        s.look = Looks.FAIRGROUND;
        s.depth = 0;
        DropTower tower = new DropTower(site, s, x, z, floor);
        tower.pool();
        tower.base();
        // Up to the deck, which is under the open sky.
        site.mapInsides.add(Site.box(x - FRAME + 1, floor, z - FRAME + 1, x + FRAME - 1, tower.top - 2, z + FRAME - 1));
        tower.carousel();
        tower.climb();
        tower.deck();
        // The two lower fights shut no doors, so a higher one that has begun puts them behind.
        site.hints("drop_tower")
                .step("base", live -> !live.isCleared("drop_base") && !live.isCleared("drop_mid") && !live.fighting("drop_mid") && !live.isCleared("drop_top") && !live.fighting("drop_top"))
                .step("mid", live -> !live.isCleared("drop_mid") && !live.isCleared("drop_top") && !live.fighting("drop_top"))
                .step("boss", live -> !live.isCleared("drop_top"))
                .step("wool", live -> true);
        s.look = before;
        s.depth = depth;
    }

    private void base() {
        s.box(x - 13, floor, z - 13, x + 13, floor, z + 13, s.look.floor);
        s.clear(x - 13, f, z - 13, x + 13, f + 8, z + 13);
        frame();
        // The booth between the legs: white boards, open windows, one way in.
        for (int i = -FRAME + 1; i < FRAME; i++) {
            for (int y = f; y < f + 7; y++) {
                int h = y - f;
                for (int[] p : new int[][] {{i, -FRAME}, {i, FRAME}, {-FRAME, i}, {FRAME, i}}) {
                    boolean post = Math.floorMod(i, 4) == 2, window = h >= 2 && h <= 4 && !post;
                    Block block = window ? null : h == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : post ? Blocks.STRIPPED_BIRCH_WOOD : BuildingBlocks.CLAPBOARD_WHITE.get();
                    boolean band = !post && (h == 1 || h == 5);
                    if (block != null) s.set(x + p[0], y, z + p[1], band ? BuildingBlocks.TERRACES.along(Math.abs(p[0]) == FRAME ? Direction.Axis.Z : Direction.Axis.X) : block.defaultBlockState());
                    else s.set(x + p[0], y, z + p[1], h == 2 ? Sculpt.slab(Blocks.BIRCH_SLAB, false) : Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
                }
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) Props.awning(s, x + d.getStepX() * (FRAME + 1), f + 8, z + d.getStepZ() * (FRAME + 1), d, 9, 4, Blocks.YELLOW_CONCRETE);
        s.clear(x - 14, f, z - 3, x - FRAME - 1, f + 5, z + 3);
        Halls.gate(site, s, "gate_drop_tower", x - FRAME, f, z, Direction.WEST, true);
        site.slots.add("drop_tower");
        site.arrival("gate_drop_tower", x - 15 + 0.5, f, z + 0.5, 90);
        site.arrival("in_drop_tower", x - 7.5, f, z + 0.5, -90);
        // Low down only the booth and the pool. Higher up the climb goes round the outside.
        site.buildings.put("drop_tower", new Site.Building("drop_tower", List.of(box(x - FRAME, f - 9, z - 15, x + 15, f + 14, z + 34),
                box(x - 17, f + 15, z - 17, x + 17, top + 40, z + 34)), box(x - 13, f, z - 2, x - FRAME - 1, f + 2, z + 2)));
        site.labels.put("gate_drop_tower", new Vec3(x - FRAME - 0.8, f + 6, z + 0.5));
        site.supply("drop_base", x + 7, f, z + 7, Direction.WEST);
        site.fights.add(new Site.Fight("drop_base", box(x - 8, f, z - 9, x + 9, f + 3, z + 9), List.of(), List.of(), List.of(ground(x + 7, f, z - 7), ground(x, f, z + 7), ground(x + 7, f, z), ground(x, f, z - 7),
                air(x, f + 10, z - 7)), 6, 1, false, null, null));
        for (int[] c : new int[][] {{-7, -7}, {-7, 7}, {7, -7}}) Props.lantern(s, x + c[0], f + 6, z + c[1]);
    }

    /** Four legs of timber, lattice between them, a lamp in every joint. */
    private void frame() {
        for (int cx = -1; cx <= 1; cx += 2) {
            for (int cz = -1; cz <= 1; cz += 2) {
                int px = x + cx * FRAME, pz = z + cz * FRAME;
                s.box(px, f, pz, px + cx, top - 2, pz + cz, (bx, y, bz, seed, depth) -> ((y - f) % 12 == 10 ? s.look.light : (y - f) % 12 < 1 ? Blocks.WHITE_CONCRETE.defaultBlockState()
                        : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()));
            }
        }
        for (int y : new int[] {f + 10, f + 22, f + 34, top - 2}) {
            for (int i = -FRAME + 1; i < FRAME; i++) {
                for (int[] p : new int[][] {{i, -FRAME}, {i, FRAME}, {-FRAME, i}, {FRAME, i}}) s.set(x + p[0], y, z + p[1], Math.floorMod(i, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE);
            }
        }
        // Crossed braces where nobody climbs through: all of the north side, and the upper south and east.
        for (int y0 = f + 10; y0 < top - 10; y0 += 12) {
            for (int i = 1; i < 20; i++) {
                int y = y0 + i * 12 / 20;
                for (int side : new int[] {i, 20 - i}) {
                    if (s.v.isAir(x - FRAME + side, y, z - FRAME)) s.set(x - FRAME + side, y, z - FRAME, Blocks.STRIPPED_BIRCH_WOOD);
                    if (y0 > f + 20 && s.v.isAir(x - FRAME + side, y, z + FRAME)) s.set(x - FRAME + side, y, z + FRAME, Blocks.STRIPPED_BIRCH_WOOD);
                    if (y0 > f + 20 && s.v.isAir(x + FRAME, y, z - FRAME + side)) s.set(x + FRAME, y, z - FRAME + side, Blocks.STRIPPED_BIRCH_WOOD);
                }
            }
        }
    }

    /** What the climb goes round: a striped mast with a carousel's canopy at its foot and lamps all the way up. */
    private void carousel() {
        s.fill(Sdf.lathe(x + 0.5, z + 0.5, 4, f, top - 2, y -> y < f + 1 ? 3.9 : y > top - 4 ? 3.9 : 2.9), (bx, y, bz, seed, depth) -> {
            double turn = (Math.atan2(bz - z, bx - x) / (Math.PI * 2) + 1) * 4 + (y - f) * 0.16;
            if (y == f) return Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            if ((y - f) % 11 == 6) return s.look.light;
            return (Math.floorMod((int) Math.floor(turn), 2) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState();
        });
    }

    private void climb() {
        // Inside: a turn and a bit round the mast.
        for (int i = 0; i < 10; i++) step(180 + 45 * (i + 1), 7, f + 2 * (i + 1));
        int last = 180 + 45 * 10;
        s.fill(Sdf.box(x - 9, mid - 1, z - 9, x + 9, mid - 1, z + 9), (bx, y, bz, seed, depth) -> {
            double a = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(bz - z, bx - x))) - last - 30, 360);
            var there = s.v.at(bx, y, bz);
            return !there.isAir() || a > 225 ? there : (Math.max(Math.abs(bx - x), Math.abs(bz - z)) == 9 ? s.look.rim : s.look.floor).at(bx, y, bz, seed, depth);
        });
        s.set(x + 7, mid - 1, z + 7, s.look.floor);
        s.clear(x + 7, mid, z + 7, x + 7, mid + 1, z + 7);
        site.supply("drop_mid", x + 7, mid, z + 7, Direction.NORTH);
        site.fights.add(new Site.Fight("drop_mid", box(x - 9, mid, z - 9, x + 9, mid + 4, z + 9), List.of(), List.of(),
                List.of(air(x + 16, mid + 5, z), air(x, mid + 6, z + 17), air(x - 16, mid + 5, z + 2), air(x, mid + 5, z - 16)), 9, 2, false, null, null));

        // Outside: the same again with nothing between you and the view. Each step is a swing boat on a bracket.
        int[][] out = {{-13, 8}, {-13, 2}, {-13, -3}, {-13, -8}, {-14, -14}, {-8, -13}, {-2, -13}, {3, -13}, {8, -13}, {14, -14}, {14, -8}};
        for (int i = 0; i < out.length; i++) {
            int px = x + out[i][0], pz = z + out[i][1], y = mid + 2 * (i + 1) - 1;
            s.box(px - 1, y, pz - 1, px + 1, y, pz + 1, s.look.deck);
            s.set(px, y, pz, s.look.light);
            boolean alongX = Math.abs(out[i][0]) >= 13;
            for (int k = 0; k <= 4; k++) {
                int bx = alongX ? px - Integer.signum(out[i][0]) * k : px, bz = alongX ? pz : pz - Integer.signum(out[i][1]) * k;
                if (s.v.isAir(bx, y - 1, bz)) s.set(bx, y - 1, bz, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
    }

    /**
     * The deck: 25 across with nothing over its middle, and three smaller ones above its edges. The branch's boss is
     * fought here (docs/BOSSES.md).
     */
    private void deck() {
        s.fill(Sdf.box(x - DECK, top - 1, z - DECK, x + DECK, top - 1, z + DECK), (bx, y, bz, seed, depth) -> {
            int r = Math.max(Math.abs(bx - x), Math.abs(bz - z));
            return (r == DECK ? s.look.rim : r == DECK - 1 ? s.look.border : s.look.floor).at(bx, y, bz, seed, depth);
        });
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 4.4, top - 1, top - 1).cut(Sdf.cylinder(x + 0.5, z + 0.5, 3.4, top - 1, top - 1)), Mix.of(Blocks.YELLOW_CONCRETE));
        // Brackets from the legs, and a striped skirt under the edge.
        for (int i = -DECK; i <= DECK; i++) {
            for (int[] p : new int[][] {{i, -DECK}, {i, DECK}, {-DECK, i}, {DECK, i}}) {
                int px = x + p[0], pz = z + p[1];
                Block stripe = Math.floorMod(i, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE;
                if (s.v.isAir(px, top - 2, pz)) s.set(px, top - 2, pz, stripe);
                if (Math.floorMod(i, 4) == 0 && s.v.isAir(px, top - 3, pz)) s.set(px, top - 3, pz, stripe);
            }
        }
        // The last two steps come up outside the edge: the skirt must not be in the way.
        s.clear(x + DECK, top - 3, z - 10, x + DECK, top - 2, z - 6);

        // Stands at six, ten and fourteen up, each on two timbers, with steps from one to the next.
        int[][] stands = {{-9, -9, 6}, {9, -9, 10}, {9, 7, 14}};
        for (int[] d : stands) {
            int px = x + d[0], pz = z + d[1], feet = top + d[2];
            s.box(px - 3, feet - 1, pz - 3, px + 3, feet - 1, pz + 3, (bx, y, bz, seed, depth) -> (Math.max(Math.abs(bx - px), Math.abs(bz - pz)) == 3 ? s.look.rim : s.look.floor).at(bx, y, bz, seed, depth));
            int ox = Integer.signum(d[0]) * 2;
            for (int sz : new int[] {-2, 2}) s.box(px + ox, top, pz + sz, px + ox, feet - 2, pz + sz, Blocks.STRIPPED_SPRUCE_WOOD);
            s.set(px + ox, feet - 3, pz, s.look.light);
            for (int sz = -2; sz <= 2; sz++) if (sz != 0) s.set(px + ox, feet - 3, pz + sz, Blocks.STRIPPED_BIRCH_WOOD);
        }
        int[][] steps = {{-11, -1, 2}, {-11, -4, 4}, {-3, -11, 8}, {2, -11, 9}, {11, -3, 12}, {11, 1, 13}};
        for (int[] p : steps) {
            s.box(x + p[0] - 1, top + p[2] - 1, z + p[1] - 1, x + p[0] + 1, top + p[2] - 1, z + p[1] + 1, s.look.deck);
            s.set(x + p[0], top + p[2] - 1, z + p[1], s.look.light);
        }
        // Flag poles, and bunting between them round the outside.
        int[][] poles = {{-DECK, DECK}, {-DECK, -DECK}, {DECK, -DECK}, {DECK, DECK}};
        for (int[] p : poles) {
            for (int y = top; y < top + 17; y++) if (s.v.isAir(x + p[0], y, z + p[1])) s.set(x + p[0], y, z + p[1], Blocks.SPRUCE_FENCE);
            s.set(x + p[0], top + 17, z + p[1], s.look.light);
        }
        for (int i = 0; i < 4; i++) {
            int[] a = poles[i], b = poles[(i + 1) % 4];
            Props.bunting(s, new Vec3(x + a[0] + 0.5, top + 16.5, z + a[1] + 0.5), new Vec3(x + b[0] + 0.5, top + 16.5, z + b[1] + 0.5), 2.2);
        }

        // The plank, the wool and the way down.
        s.box(x - 1, top - 1, z + DECK, x + 1, top - 1, z + 16, s.look.deck);
        s.set(x, top - 1, z + 16, s.look.light);
        com.killclaude.rooms.style.WoolStand.build(site, s, "drop_tower", x + 9, top, z, Direction.WEST);
        site.supply("drop_top", x - 10, top, z + 6, Direction.EAST, SupplyKind.MONEY);
        HighStrikerArena.build(site, s, x, top, z, stands, floor - 8);
        s.text(x + 3, top, z + 10, "killclaude.sign.dive", 3);
        site.camera("rig", x - 34, f + 14, z + 34, x, f + 28, z).camera("rig_in", x - 6, f + 2, z + 6, x + 2, f + 14, z - 4).camera("rig_top", x - 14, top + 12, z + 14, x + 3, top + 3, z - 4)
                .camera("rig_mid", x - 8, mid + 3, z + 8, x + 6, mid + 1, z - 6).camera("rig_wool", x + 3, top + 2.4, z + 0.5, x + 9, top + 2, z + 0.5).camera("rig_door", x - 24, f + 4, z + 5, x, f + 6, z).camera("rig_dive", x, top + 3, z + 9, x, floor, z + 24);
    }

    /** At the foot of the plank: a round pool with a striped rim, and sand round it. */
    private void pool() {
        double cx = x + 0.5, cz = z + 22.5;
        s.fill(Sdf.cylinder(cx, cz, 9.5, floor - 7, floor), (bx, y, bz, seed, depth) -> y < floor ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                : (Math.floorMod((int) Math.floor((Math.atan2(bz + 0.5 - cz, bx + 0.5 - cx) / (Math.PI * 2) + 1) * 24), 2) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
        s.carve(Sdf.cylinder(cx, cz, 9.5, f, f + 6));
        s.fill(Sdf.cylinder(cx, cz, 8, floor - 6, floor - 1), Mix.of(Blocks.WATER));
        s.carve(Sdf.cylinder(cx, cz, 8, floor, floor));
        s.fill(Sdf.cylinder(cx, cz, 5, floor - 7, floor - 7), Mix.of(Blocks.WHITE_CONCRETE));
        s.fill(Sdf.cylinder(cx, cz, 2.6, floor - 7, floor - 7), Mix.of(s.look.light));
    }

    /** A plate three across whose top a player stands on at {@code feet}. */
    private void step(double degrees, double r, int feet) {
        double a = Math.toRadians(degrees);
        int px = (int) Math.floor(x + 0.5 + Math.cos(a) * r), pz = (int) Math.floor(z + 0.5 + Math.sin(a) * r);
        s.box(px - 1, feet - 1, pz - 1, px + 1, feet - 1, pz + 1, s.look.deck);
        s.set(px, feet - 1, pz, s.look.light);
    }
}
