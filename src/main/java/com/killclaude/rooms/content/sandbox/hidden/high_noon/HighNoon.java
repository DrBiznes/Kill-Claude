package com.killclaude.rooms.content.sandbox.hidden.high_noon;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.building.PuzzleTile;
import com.killclaude.rooms.content.sandbox.HookBranch;
import com.killclaude.rooms.content.sandbox.SandboxLook;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Space;
import com.killclaude.rooms.sun.SunRoom;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * High Noon, a hidden fight branch of The Sandbox (docs/layers/sandbox/NOON_AND_TOYS.md §2): the sun stands straight overhead and burns
 * whoever is in it, you and them. First you hide from it, then you point it at things: with a shutter, with three, and with mirrors.
 */
public final class HighNoon {
    private HighNoon() {}

    /** Ways a mirror can point, in eighths of a turn from north. The branch runs south. */
    private static final int N = 0, E = 2, S = 4, SW = 5, W = 6;

    private static final int PZ = 114, PARASOL_Y = 10;
    /** Radians a second: a brisk walk in the middle of the shade. */
    private static final double SPIN = 0.27;
    /** Half the angle of one of the parasol's two leaves. */
    private static final double LEAF = Math.toRadians(34);
    private static final double LEAF_LONG = 12.6;

    public static Site build() {
        Site site = new Site("high_noon", new BlockPos(1536, 112, 1536), 0x4004001L);
        site.mapInside = true;
        site.biome = Biomes.DESERT;
        Sculpt s = site.sculpt;
        s.look = SandboxLook.PLAIN;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        yardOfAwnings(site, s);
        shutters(site, s);
        parasol(site, s);
        mirrors(site, s);
        porch(site, s);
        lastYard(site, s);
        Halls.corridor(s, 0, 9, 0, 17, 1);
        Halls.corridor(s, 0, 49, 0, 57, 1);
        Halls.corridor(s, 0, 89, 0, 98, 1);
        Halls.corridor(s, 0, 130, 0, 137, 1);
        Halls.corridor(s, 0, 171, 0, 182, 1);
        Halls.corridor(s, 0, 196, 0, 203, 1);
        Halls.corridor(s, 0, 241, 0, 249, 1);
        Halls.woolRoom(site, s, "high_noon", 0, 259, 1, Direction.NORTH);
        gate(site, s, "lesson_out", 51, true);
        gate(site, s, "shutters_in", 55, false);
        gate(site, s, "shutters_out", 92, true);
        gate(site, s, "mirrors_in", 134, false);
        gate(site, s, "mirrors_out", 175, true);
        gate(site, s, "yard_in", 200, false);
        gate(site, s, "yard_out", 245, true);
        HookBranch.mouths(s, new int[][] {{1, 18, 0}, {1, 48, 1}, {1, 58, 0}, {1, 88, 1}, {1, 138, 0}, {1, 170, 1}, {1, 183, 0}, {1, 195, 1}});
        HookBranch.asked(site);
        site.hints(site.id)
                .step("pen", live -> !live.isCleared("pen"))
                .step("shutters", live -> !live.isCleared("shutters"))
                .step("mirrors", live -> !live.isCleared("mirrors"))
                .step("ice", live -> !live.facts().has("melted", "west") || !live.facts().has("melted", "east"))
                .step("boss", live -> !live.isCleared("yard"))
                .step("wool", live -> true);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("lesson", -8, 9, 19, 1, 1, 36).camera("lesson_pen", -7, 6, 37, 6, 2, 45).camera("shutters", -13, 10, 59, 3, 1, 76)
                .camera("shutters_low", -5, 3, 60, 5, 2, 80).camera("parasol", -10, 8, 103, 3, 2, 118).camera("parasol_low", 0, 3, 100, 2, 6, 116).camera("mirrors", -13, 10, 139, 3, 1, 158)
                .camera("mirrors_low", 0, 3, 140, 2, 2, 165).camera("porch", -6, 5, 184, 2, 2, 194).camera("yard", -13, 11, 209, 3, 1, 226).camera("yard_low", 0, 3, 205, 0, 4, 228).camera("wool", 6, 5, 251, -2, 2, 261);
        return site;
    }

    private static void gate(Site site, Sculpt s, String id, int z, boolean shut) {
        Halls.gate(site, s, id, 0, 1, z, Direction.SOUTH, shut);
    }

    /** From shade to shade over an open yard, then some Tokens behind glass and one shutter. There is no other way to get at them. */
    private static void yardOfAwnings(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 18, 12, 12, 48, 2), null, 1, Space.Bays.STRAIGHT);
        for (int[] at : new int[][] {{-6, 27}, {5, 31}, {-3, 36}}) awning(s, at[0], at[1]);
        // The pen: glass to the ceiling, its own hole in the roof.
        for (int x = 2; x <= 10; x++) {
            for (int z = 41; z <= 47; z++) {
                boolean post = (x == 2 || x == 10) && (z == 41 || z == 47);
                if (post) s.box(x, 1, z, x, 12, z, s.look.shaft);
                else if (x == 2 || x == 10 || z == 41 || z == 47) s.box(x, 1, z, x, 12, z, s.look.glass);
                else s.box(x, 1, z, x, 12, z, Sculpt.AIR);
            }
        }
        new SunRoom.Plan("lesson", -12, 18, 12, 48, 1, 13).hole(SunRoom.Hole.rect(-10, 22, 10, 38, false), true).hole(SunRoom.Hole.rect(3, 42, 9, 46, true), false)
                .switchAt(-5, 44).onSwitch(sun -> sun.openToo(1)).build(site, s);
        site.fights.add(new Site.Fight("pen", box(-12, 1, 36, 12, 6, 48), List.of(), List.of("lesson_out"), List.of(ground(4, 1, 43), ground(6, 1, 45), ground(8, 1, 43), ground(6, 1, 43)), 4, 1, false, null, null)
                .only("token"));
        HookBranch.words(site, "lesson", 0.5, 3.8, 20.5);
        HookBranch.words(site, "pen", -4.5, 4.4, 44.5);
    }

    /** Cloth on four poles. */
    private static void awning(Sculpt s, int x, int z) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) s.set(x + dx, 5, z + dz, (dx & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.RED_TERRACOTTA);
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) s.box(x + dx, 1, z + dz, x + dx, 4, z + dz, Blocks.ACACIA_FENCE);
    }

    /** One of three strips of roof is open. Hit a sun, and the light goes to the next. The two lanes between them are never lit. */
    private static void shutters(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-16, 1, 58, 16, 13, 88, 2), null, 1, Space.Bays.STRAIGHT);
        for (int side : new int[] {-1, 1}) {
            Halls.cover(s, 5 * side, 1, 67);
            Halls.cover(s, 5 * side, 1, 80);
        }
        new SunRoom.Plan("shutters", -16, 58, 16, 88, 1, 14).hole(SunRoom.Hole.rect(-14, 62, -7, 85, true), false).hole(SunRoom.Hole.rect(-3, 62, 3, 85, true), true)
                .hole(SunRoom.Hole.rect(7, 62, 14, 85, true), false).switchAt(-5, 73).switchAt(5, 73).onSwitch(sun -> sun.openInstead((sun.openHole() + 1) % sun.holes())).build(site, s);
        site.fights.add(new Site.Fight("shutters", box(-16, 1, 59, 16, 6, 88), List.of("shutters_in"), List.of("shutters_out"),
                List.of(ground(-11, 1, 64), ground(11, 1, 64), ground(-11, 1, 83), ground(11, 1, 83), ground(0, 1, 84), ground(-11, 1, 74), ground(11, 1, 74), Site.air(-6, 8, 80), Site.air(6, 8, 80)), 15, 3, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.NORMAL)));
        site.supply("shutters", 15, 1, 83, Direction.WEST);
        HookBranch.words(site, "shutters", 0.5, 3.8, 60.5);
    }

    // ---- The parasol ----------------------------------------------------------------------------

    /** A parasol as wide as the room turns over it, and you walk with its shade. The floor has gaps, so you also have to jump in time. */
    private static void parasol(Site site, Sculpt s) {
        double cx = 0.5, cz = PZ + 0.5;
        Sdf hall = Sdf.cylinder(cx, cz, 15.3, -5, 13);
        Space.build(s, hall, null, 1, Space.Bays.round(cx, cz, 12));
        List<BlockPos> sunny = new ArrayList<>();
        for (int x = -16; x <= 16; x++) {
            for (int z = PZ - 16; z <= PZ + 16; z++) {
                double r = Math.hypot(x, z - PZ);
                if (hall.at(x + 0.5, 1.5, z + 0.5) > 0) continue;
                // Four gaps on the diagonals, three wide. Each door has whole floor before it.
                boolean gap = r > 5 && Math.min(Math.abs(x - (z - PZ)), Math.abs(x + (z - PZ))) <= 2;
                if (!gap) {
                    s.set(x, 0, z, s.look.floor);
                    s.box(x, -5, z, x, -1, z, s.look.pier);
                }
                boolean door = Math.abs(x) <= 4 && Math.abs(z - PZ) > 10;
                if (r < 14.2 && !door) sunny.add(new BlockPos(x, 0, z));
            }
        }
        site.pits.add(box(-17, -8, PZ - 17, 17, -3, PZ + 17));
        s.fill(Sdf.cylinder(cx, cz, 3.4, 1, 1), s.look.dark);
        s.fill(Sdf.cylinder(cx, cz, 2.4, 1, PARASOL_Y - 2), s.look.body);
        for (int side : new int[] {-1, 1}) roofOver(s, side);
        for (int x = -7; x <= 7; x++) {
            for (int z = -12; z <= 12; z++) {
                double r = Math.hypot(x, z);
                if (r > LEAF_LONG || r > 1.6 && !leaf(x, z)) continue;
                s.set(x, PARASOL_Y, PZ + z, r < 1.6 ? Blocks.STRIPPED_ACACIA_WOOD : (int) (r / 2.2) % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.RED_TERRACOTTA);
            }
        }
        site.body(new Site.Body("parasol", new BlockPos(-7, PARASOL_Y, PZ - 12), new BlockPos(7, PARASOL_Y, PZ + 12), 100, KinematicMover.turntable(Vec3.ZERO, SPIN), null, null));
        new SunRoom.Plan("parasol", -16, PZ - 16, 16, PZ + 16, 1, 14).hole(new SunRoom.Hole(sunny, false), true).cover(HighNoon::shade).build(site, s);
        site.supply("parasol", 13, 1, PZ, Direction.WEST, SupplyKind.MONEY);
        HookBranch.words(site, "parasol", 0.5, 3.8, PZ - 12.5);
    }

    /** Solid shade over each door, where you wait for a leaf to come round. */
    private static void roofOver(Sculpt s, int side) {
        for (int x = -3; x <= 3; x++) for (int z = 11; z <= 14; z++) if (Math.hypot(x, z) < 15) s.set(x, 7, PZ + side * z, (x & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.RED_TERRACOTTA);
    }

    private static boolean leaf(double x, double z) {
        return Math.atan2(Math.abs(x), Math.abs(z)) <= LEAF;
    }

    /** Whether one of the leaves is over this spot. While it is not there yet, everything is shade. */
    private static boolean shade(LiveSite live, double x, double z, int ahead) {
        UUID id = live.bodyId("parasol");
        if (id == null) return true;
        double a = SableBridge.yaw(live.level, id) + SPIN * ahead / 20, dx = x - 0.5, dz = z - PZ - 0.5;
        if (Math.hypot(dx, dz) > LEAF_LONG + 0.4) return false;
        // Turned back to where the leaves were built.
        return leaf(dx * Math.cos(a) - dz * Math.sin(a), dx * Math.sin(a) + dz * Math.cos(a));
    }

    // ---- The mirrors ----------------------------------------------------------------------------

    /** Two shafts of light on two mirrors, a third in between, and the way out behind ice: one block in plain line, one round a corner. */
    private static void mirrors(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-16, 1, 138, 16, 12, 170, 2), null, 1, Space.Bays.STRAIGHT);
        // Between the second mirror and the second ice.
        s.box(8, 1, 155, 13, 5, 157, s.look.body);
        s.box(8, 6, 155, 13, 6, 157, s.look.course);
        Halls.cover(s, 5, 1, 143);
        for (String lamp : new String[] {"west", "east"}) {
            int x = lamp.equals("west") ? -9 : 12;
            s.set(x, 4, 171, BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.ON));
            site.stage("lamp_" + lamp, o -> o.set(x, 4, 171, BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.DONE)));
        }
        new SunRoom.Plan("mirrors", -16, 138, 16, 170, 1, 13).hole(SunRoom.Hole.rect(-10, 147, -8, 149, true), true).hole(SunRoom.Hole.rect(8, 147, 10, 149, true), true)
                .mirror(-9, 148, W).mirror(9, 148, N).mirror(0, 157, E)
                .ice("west", -10, 168, -8, 170, live -> melted(live, "west")).ice("east", 11, 168, 13, 170, live -> melted(live, "east")).build(site, s);
        site.fights.add(new Site.Fight("mirrors", box(-16, 1, 139, 16, 6, 170), List.of("mirrors_in"), List.of(),
                List.of(ground(-13, 1, 143), ground(13, 1, 143), ground(-13, 1, 160), ground(14, 1, 161), ground(0, 1, 166), ground(-4, 1, 166), ground(4, 1, 166), Site.air(-6, 7, 160), Site.air(6, 7, 164)), 16, 3, false,
                null, HighNoon::mayLeave).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.SHOOTER)));
        site.onSetup.add(HighNoon::mayLeave);
        site.supply("mirrors", 15, 1, 168, Direction.WEST);
        HookBranch.words(site, "mirrors", 0.5, 3.8, 140.5);
    }

    private static void melted(LiveSite live, String lamp) {
        live.stage("lamp_" + lamp);
        mayLeave(live);
    }

    /** The door wants both: nobody left to fight, and no ice. */
    private static void mayLeave(LiveSite live) {
        if (!live.isCleared("mirrors") || !live.facts().has("melted", "west") || !live.facts().has("melted", "east")) return;
        live.openDoor("mirrors_out");
        live.sound(new BlockPos(0, 2, 175), SoundEvents.BELL_BLOCK, 1f, 1.2f);
    }

    /** Shade, supplies, and room for four. */
    private static void porch(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-8, 1, 183, 8, 8, 195, 2), null, 1, Space.Bays.STRAIGHT);
        site.supply("porch", -7, 1, 189, Direction.EAST);
        site.arrival("boss", 0.5, 1, 190.5, 0);
    }

    /** Four mirrors in a square, and light on two of them that stand across from each other. */
    private static void lastYard(Site site, Sculpt s) {
        int cz = 222;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, 18.3, 1, 16), null, 1, Space.Bays.round(0.5, cz + 0.5, 12));
        new SunRoom.Plan("yard", -19, cz - 19, 19, cz + 19, 1, 17).hole(SunRoom.Hole.rect(-10, cz - 10, -8, cz - 8, true), true).hole(SunRoom.Hole.rect(8, cz + 8, 10, cz + 10, true), true)
                .mirror(-9, cz - 9, SW).mirror(9, cz - 9, S).mirror(9, cz + 9, E).mirror(-9, cz + 9, N).build(site, s);
        site.fights.add(new Site.Fight("yard", box(-17, 1, cz - 17, 17, 6, cz + 17), List.of("yard_in"), List.of("yard_out"),
                List.of(ground(-14, 1, cz), ground(14, 1, cz), ground(0, 1, cz + 14), ground(-5, 1, cz + 12), ground(5, 1, cz + 12), ground(-13, 1, cz - 4), ground(13, 1, cz + 4), Site.air(-7, 9, cz + 5), Site.air(7, 9, cz + 5)), 24, 3,
                true, null, null));
        BrainFreezeArena.build(site, "yard", "yard", new Vec3(0.5, 1, cz + 0.5), 18);
    }
}
