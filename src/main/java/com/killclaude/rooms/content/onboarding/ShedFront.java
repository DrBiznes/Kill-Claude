package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.content.onboarding.hidden.firework.FireworkShed;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Props;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The way into The Firework Shed: a paper-windowed shed at the edge of the clouds, away from everything that could burn,
 * with one rocket through its roof that somebody built too big. The lift stands right under the rocket.
 */
final class ShedFront {
    static final String ID = "firework_shed";

    private static final BlockState PALE = Blocks.STRIPPED_BAMBOO_BLOCK.defaultBlockState();
    private static final int X0 = 41, X1 = 55, Z0 = 121, Z1 = 131, CZ = 126, CX = 49;

    private final BranchFronts fronts;
    private final Site site;
    private final Sculpt s;

    ShedFront(BranchFronts fronts, Site site, Sculpt s) {
        this.fronts = fronts;
        this.site = site;
        this.s = s;
    }

    static void cameras(Site site) {
        site.camera("front_shed", 24, 42, 122, 44, 47, 126).camera("front_shed_entry", 10, 40.7, 128, 46, 48, 126).camera("front_shed_far", 6, 60, 74, 48, 48, 126)
                .camera("front_shed_side", 34, 42, 108, 50, 46, 126).camera("front_shed_in", 43, 41, 126, 52, 41, 126).camera("front_shed_over", 20, 72, 100, 48, 42, 126);
    }

    void build() {
        s.look = FireworkShed.SET.look();
        int f = Terraces.DOORSTEP + 1;
        s.clear(X0 - 4, f, Z0 - 3, X1 + 2, f + 34, Z1 + 2);
        fronts.walls(X0, Z0, X1, Z1, f, 8, 6, true);
        fronts.gable(X0, Z0, X1, Z1, f + 8, 2, true, Blocks.BAMBOO_STAIRS, Blocks.BAMBOO_SLAB, s.look.body, Blocks.BAMBOO_MOSAIC);
        rocket(CX + 0.5, CZ + 0.5, f + 12, 3.4, 13);
        gableEnd(f);
        fronts.way(ID, X0, f, CZ, Direction.WEST, CX, CZ);

        // Four of the right size on their sticks beside the door, and what they are made of.
        int[][] sticks = {{Z0 - 1, 3}, {Z0 + 1, 4}, {Z1 - 1, 5}, {Z1 + 1, 3}};
        for (int[] stick : sticks) small(X0 - 3, f, stick[0], stick[1]);
        Props.barrels(s, X0 - 1, f, Z0 - 2, Direction.EAST);
        for (int z : new int[] {Z0 + 2, Z1 - 2}) Props.barrels(s, X1 - 2, f, z, Direction.WEST);
        for (int x : new int[] {X0 + 3, X1 - 3}) for (int z : new int[] {Z0 + 2, Z1 - 2}) fronts.hang(x, f + 6, z);
        fronts.pave(X0 - 5, CZ - 4, X0 - 1, CZ + 4, f - 1, s.look.floor, 0.25);
        fronts.pave(X0 - 9, CZ - 2, X0 - 6, CZ + 1, f - 1, Garden.PATH, 0.35);
        fronts.notice(X0 - 5, f, CZ + 6, Direction.WEST, ID);
        Props.renovation(s, X0 + 3, f, Z0 - 1, Direction.NORTH, "killclaude.sign.order_shed");
    }

    /** Over the door: the smile, two sparks for eyes. */
    private void gableEnd(int f) {
        for (int side : new int[] {-1, 1}) s.set(X0, f + 11, CZ + side, s.look.light);
        for (int w = -2; w <= 2; w++) s.set(X0, f + (Math.abs(w) == 2 ? 10 : 9), CZ + w, Blocks.ORANGE_CONCRETE);
    }

    /** Standing upright: a striped body, a cone and four fins. {@code y} is where the body begins. */
    private void rocket(double cx, double cz, int y, double r, int high) {
        int cone = 7, px = (int) Math.floor(cx), pz = (int) Math.floor(cz);
        s.fill(Sdf.cylinder(cx, cz, r, y, y + high - 1), (x, h, z, seed, depth) -> stripe((h - y) / 3));
        s.fill(Sdf.lathe(cx, cz, r + 1.2, y + high, y + high + cone, h -> Math.max(0.6, (r + 0.9) * (1 - (h - y - high) / (cone + 0.5)))), Mix.of(Blocks.LIME_TERRACOTTA));
        s.set(px, y + high + cone + 1, pz, s.look.light);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int out = 4; out <= 6; out++) {
                for (int h = y - 3; h <= y + 11 - out * 2; h++) if (s.v.isAir(px + d.getStepX() * out, h, pz + d.getStepZ() * out)) s.set(px + d.getStepX() * out, h, pz + d.getStepZ() * out, PALE);
            }
            // A round window with a light behind it on every side: it can be found from across the lake.
            for (int h : new int[] {y + 7, y + 8}) s.set(px + d.getStepX() * 3, h, pz + d.getStepZ() * 3, s.look.light);
        }
    }

    /** One of the right size, on its stick. */
    private void small(int x, int y, int z, int high) {
        for (int h = 0; h < 2; h++) s.set(x, y + h, z, Blocks.BAMBOO_FENCE);
        for (int h = 0; h < high; h++) s.set(x, y + 2 + h, z, stripe(h));
        s.set(x, y + 2 + high, z, Blocks.LIME_TERRACOTTA);
        s.set(x, y + 3 + high, z, Blocks.BAMBOO_FENCE);
    }

    private static BlockState stripe(int band) {
        return (Math.floorMod(band, 2) == 0 ? Blocks.ORANGE_CONCRETE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
    }
}
