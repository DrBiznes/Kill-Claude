package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;

import com.killclaude.director.LootRolls.Source;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Moving Parts, the parkour wing (FIRST_PLAYABLE §3): one shuttle over a drop, a turntable with bites
 * out of it, three lifts out of step, then a shaft you climb with all of them.
 */
public final class MovingParts {
    private MovingParts() {}

    public static Site build() {
        Site site = new Site("moving_parts", new BlockPos(1024, 112, 0), 0x30F1A9L);
        Sculpt s = site.sculpt;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, "killclaude.sign.moving_parts");
        gap(site, s);
        disc(site, s);
        lifts(site, s);
        shaft(site, s);
        Halls.corridor(s, 0, 9, 0, 21, 1);
        Halls.corridor(s, 0, 67, 0, 80, 1);
        Halls.corridor(s, 0, 116, 0, 129, 1);
        Halls.corridor(s, 0, 163, 0, 176, 28);
        Halls.corridor(s, -17, 192, -26, 192, 58);
        s.depth = 0.7f;
        Halls.woolRoom(site, s, "moving_parts", -34, 192, 58, Direction.EAST);
        s.clear(-26, 58, 190, -23, 61, 194);
        for (int[] d : new int[][] {{12, 1}, {70, 1}, {119, 1}, {166, 28}}) Onb.doorFrame(s, -2, d[1], d[0], Direction.SOUTH, 5, 4, 1);
        site.camera("lobby", 0, 4, 8, 0, 3, -8).camera("gap", -9, 6, 22, 3, 0, 60).camera("disc", -8, 8, 82, 3, 0, 102).camera("lifts", -13, 5, 131, 4, 16, 158)
                .camera("shaft", 10, 34, 178, -6, 48, 204).camera("shaft_top", -8, 61, 200, 4, 40, 186).camera("wool", -26, 61, 197, -36, 59, 190);
        return site;
    }

    private static void gap(Site site, Sculpt s) {
        s.depth = 0.12f;
        Sdf hall = Sdf.slabRound(-14, -27, 20, 14, 17, 68, 4);
        Halls.hall(s, hall, 1, Halls.STRAIGHT);
        Halls.pool(s, hall, -27);
        Halls.platform(s, hall, Sdf.box(-20, 0, 18, 20, 0, 27), 1);
        Halls.platform(s, hall, Sdf.box(-20, 0, 60, 20, 0, 70), 1);
        Halls.platform(s, hall, Sdf.slabRound(6, 0, 41, 20, 0, 47, 2), 1);
        Halls.shuttle(site, s, "gap", -2, 28, 2, 32, 1, Direction.SOUTH, 27, 3.2, 1.6);
        site.link(0, 1, 44, 8, 1, 44).route(0, 1, 30, 0, 1, 44).route(0, 1, 44, 0, 1, 57);
        site.chest("gap", 12, 1, 44, Direction.WEST, Source.CHEST, 1, null);
        for (int[] p : new int[][] {{-7, 36}, {-13, 52}, {11, 40}}) Halls.pipe(s, new Vec3(-16, p[0], p[1]), new Vec3(17, p[0], p[1] + 5), 1.4);
        Onb.observationWindow(s, 15, 5, 34, Direction.WEST);
        site.pits.add(box(-20, -32, 16, 20, -4, 72));
    }

    private static void disc(Site site, Sculpt s) {
        s.depth = 0.3f;
        Sdf hall = Sdf.cylinder(0.5, 98.5, 20, -27, 15);
        Halls.hall(s, hall, 1, Halls.round(0.5, 98.5, 16));
        Halls.pool(s, hall, -27);
        Halls.platform(s, hall, Sdf.box(-22, 0, 76, 22, 0, 86), 1);
        Halls.platform(s, hall, Sdf.box(-22, 0, 111, 22, 0, 120), 1);
        Halls.platform(s, hall, Sdf.box(-22, 0, 95, -14, 0, 102), 1);
        Halls.turntable(site, s, "disc", 0, 98, 1, 0.25);
        // What turns it.
        s.fill(Sdf.lathe(0.5, 98.5, 7, -27, -4, y -> 2.4 + 3.5 * Math.pow(Math.min(1, (y + 27) / 24.0), 6)), Onb.PANEL);
        s.fill(Sdf.cylinder(0.5, 98.5, 1, -3, -2), Onb.METAL);
        site.chest("disc", -18, 1, 98, Direction.EAST, Source.CHEST, 1, null);
        site.pits.add(box(-22, -32, 76, 22, -2, 120));
        site.fights.add(new Site.Fight("disc", box(-10, 1, 88, 10, 5, 108), List.of(), List.of(), List.of(air(-14, 6, 108), air(14, 6, 104), air(14, 5, 92)), 6, 1, false, null, null));
        Onb.plants(s, -20, 0, 78, 20, 0, 119, 0.5);
    }

    private static void lifts(Site site, Sculpt s) {
        s.depth = 0.5f;
        Sdf hall = Sdf.slabRound(-16, 1, 128, 16, 44, 164, 5);
        Halls.hall(s, hall, 1, Halls.STRAIGHT);
        column(s, -11, 144, 1, 7);
        column(s, -5, 145, 1, 7);
        column(s, 9, 146, 1, 16);
        Halls.platform(s, hall, Sdf.box(-13, 9, 142, -3, 9, 147), 10);
        Halls.platform(s, hall, Sdf.box(5, 18, 142, 13, 18, 150), 19);
        Halls.platform(s, hall, Sdf.box(-5, 27, 158, 20, 27, 166), 28);
        Halls.lift(site, s, "lift_a", -10, 136, -6, 140, 1, 9, 2.6, 1.6);
        Halls.lift(site, s, "lift_b", -1, 142, 3, 146, 10, 9, 2.2, 1.3);
        Halls.lift(site, s, "lift_c", 7, 152, 11, 156, 19, 9, 3.0, 1.2);
        site.chest("lifts", 13, 28, 162, Direction.WEST, Source.CHEST, 1, null);
        site.chest("under", -13, 1, 161, Direction.NORTH, Source.HIDDEN_CHEST, 1, null);
        s.box(-15, 1, 158, -10, 3, 158, Onb.WALL);
        site.fights.add(new Site.Fight("lifts", box(-13, 10, 142, -3, 13, 147), List.of(), List.of(), List.of(air(0, 20, 154), air(-9, 18, 156), air(9, 14, 134), air(-2, 24, 136)), 9, 2,
                false, null, null));
        for (int[] p : new int[][] {{33, 134}, {38, 150}}) Halls.pipe(s, new Vec3(-18, p[0], p[1]), new Vec3(18, p[0], p[1] + 4), 1.6);
        Onb.tree(s, 10, 1, 136, 6, 3.6);
        s.box(9, 0, 135, 11, 0, 137, Onb.MOSS);
        Onb.face(s, 0, 32, 165, Direction.NORTH, 7, 9, true);
    }

    static void column(Sculpt s, int x, int z, int y0, int y1) {
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.6, y0, y1), (bx, y, bz, seed, depth) -> (y - y0) % 7 == 3 ? Onb.PANEL.at(bx, y, bz, seed, depth) : Onb.WALL.at(bx, y, bz, seed, depth));
    }

    private static void shaft(Site site, Sculpt s) {
        s.depth = 0.75f;
        Sdf hall = Sdf.cylinder(0.5, 192.5, 18.3, 28, 74);
        Halls.hall(s, hall, 28, Halls.round(0.5, 192.5, 14));
        s.fill(Sdf.lathe(0.5, 192.5, 5, 28, 30, y -> 4.5 - (y - 28) * 0.6), Onb.PANEL);
        // Two steps up to the turntable.
        s.box(-15, 28, 184, -12, 29, 187, Onb.WALL);
        s.box(-15, 28, 190, -12, 31, 193, Onb.WALL);
        Halls.turntable(site, s, "shaft_disc", 0, 192, 33, -0.3);
        Halls.platform(s, hall, Sdf.box(12, 33, 188, 20, 33, 196), 34);
        Halls.lift(site, s, "shaft_lift", 11, 198, 14, 201, 34, 12, 3.2, 1.5);
        Halls.platform(s, hall, Sdf.box(4, 45, 203, 20, 45, 212), 46);
        Halls.shuttle(site, s, "shaft_shuttle", 5, 198, 8, 201, 46, Direction.NORTH, 17, 3.2, 1.4);
        Halls.platform(s, hall, Sdf.box(-20, 45, 172, 20, 45, 179), 46);
        Halls.lift(site, s, "shaft_lift2", -12, 181, -9, 184, 46, 12, 3.4, 1.4);
        Halls.platform(s, hall, Sdf.box(-20, 57, 186, 4, 57, 212).cut(Sdf.cylinder(0.5, 192.5, 9, 57, 57)), 58);
        Onb.drips(s, -18, 28, 174, 18, 60, 211, 0.02);
        site.chest("shaft", -4, 46, 175, Direction.SOUTH, Source.CHEST, 1, null);
        site.fights.add(new Site.Fight("shaft", box(4, 46, 203, 16, 50, 211), List.of(), List.of(), List.of(air(0, 52, 192), air(-9, 50, 201), air(9, 54, 185), air(-3, 56, 184)), 12, 2,
                false, null, null));
    }
}
