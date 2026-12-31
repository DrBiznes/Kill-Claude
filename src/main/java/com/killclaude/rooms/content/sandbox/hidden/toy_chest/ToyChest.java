package com.killclaude.rooms.content.sandbox.hidden.toy_chest;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.items.tool.Tool;
import com.killclaude.physics.PhysicsModule;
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
import com.killclaude.rooms.toys.Marbles;
import com.killclaude.rooms.toys.Scales;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The Toy Chest, a hidden puzzle branch of The Sandbox (docs/layers/sandbox/NOON_AND_TOYS.md §3), and the one that lends you Tool Use: tidy up.
 * Every room asks for a crate somewhere and never how it got there, so pulling, carrying, stacking and throwing all count.
 */
public final class ToyChest {
    private ToyChest() {}

    private static final BlockPos BUTTON = new BlockPos(-4, 2, 6);
    private static final List<String> CUBBIES = List.of("low", "middle", "high");
    /** From the top of the scales on, everything is this much higher. */
    private static final int HIGH = 10;

    public static Site build() {
        Site site = new Site("toy_chest", new BlockPos(1536, 112, 2048), 0x70C4E57L);
        site.mapInside = true;
        site.biome = Biomes.DESERT;
        Sculpt s = site.sculpt;
        s.look = SandboxLook.TOYBOX;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        site.hints(site.id)
                .step("tool", live -> !live.facts().has("progress", "tool"))
                .step("reach", live -> !live.facts().has("plate", "reach"))
                .step("shelves", live -> !CUBBIES.stream().allMatch(id -> live.facts().has("cubby", id)))
                .step("scales", live -> !live.facts().has("progress", "scales"))
                .step("umbrella", live -> !live.facts().has("plate", "umbrella"))
                .step("playroom", live -> !live.isCleared("playroom"))
                .step("boss", live -> !live.isCleared("chest"))
                .step("wool", live -> true);
        pedestal(site, s);
        reach(site, s);
        shelves(site, s);
        scales(site, s);
        umbrella(site, s);
        playroom(site, s);
        porch(site, s);
        lastRoom(site, s);
        Halls.corridor(s, 0, 9, 0, 19, 1);
        Halls.corridor(s, 0, 43, 0, 51, 1);
        Halls.corridor(s, 0, 81, 0, 89, 1);
        Halls.corridor(s, 0, 117, 0, 125, HIGH);
        Halls.corridor(s, 0, 171, 0, 179, HIGH);
        Halls.corridor(s, 0, 211, 0, 217, HIGH);
        Halls.corridor(s, 0, 231, 0, 238, HIGH);
        Halls.corridor(s, 0, 275, 0, 283, HIGH);
        Halls.woolRoom(site, s, "toy_chest", 0, 293, HIGH, Direction.NORTH);
        Halls.gate(site, s, "tool_out", 0, 1, 14, Direction.SOUTH, true);
        Halls.gate(site, s, "reach_out", 0, 1, 47, Direction.SOUTH, true);
        Halls.gate(site, s, "shelves_out", 0, 1, 85, Direction.SOUTH, true);
        Halls.gate(site, s, "scales_out", 0, HIGH, 121, Direction.SOUTH, true);
        Halls.gate(site, s, "umbrella_out", 0, HIGH, 173, Direction.SOUTH, true);
        Halls.gate(site, s, "playroom_in", 0, HIGH, 177, Direction.SOUTH, false);
        Halls.gate(site, s, "playroom_out", 0, HIGH, 214, Direction.SOUTH, true);
        Halls.gate(site, s, "chest_in", 0, HIGH, 235, Direction.SOUTH, false);
        Halls.gate(site, s, "chest_out", 0, HIGH, 279, Direction.SOUTH, true);
        HookBranch.mouths(s, new int[][] {{1, 20, 0}, {1, 42, 1}, {1, 52, 0}, {1, 80, 1}, {1, 90, 0}, {HIGH, 116, 1}, {HIGH, 126, 0}, {HIGH, 170, 1}, {HIGH, 180, 0}, {HIGH, 210, 1}, {HIGH, 218, 0}, {HIGH, 230, 1}});
        HookBranch.asked(site);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("reach", -7, 7, 21, 4, 4, 38).camera("shelves", -11, 8, 53, 10, 4, 70).camera("shelves_far", -8, 5, 78, 12, 6, 62)
                .camera("scales", 11, 9, 91, -4, 3, 106).camera("scales_top", -9, 14, 114, 2, 3, 98).camera("umbrella", -3, 13, 127, 1, 11, 145).camera("umbrella_end", 3, 14, 156, 0, 10, 168).camera("umbrella_eyes", 0, 11.6, 130, 0, 10, 136).camera("umbrella_top", 0, 18, 128, 0, 9, 142).camera("umbrella_hole", 1.5, 12, 132.5, 1.5, 5, 134.8)
                .camera("playroom", -12, 18, 181, 3, 10, 200).camera("porch", -6, 14, 219, 2, 11, 229).camera("chest", -13, 20, 243, 3, 10, 260).camera("wool", 6, 14, 285, -2, 11, 295);
        return site;
    }

    // ---- The tool -------------------------------------------------------------------------------

    private static void pedestal(Site site, Sculpt s) {
        s.fill(Sdf.cylinder(-3.5, 6.5, 1.8, 0, 0), s.look.dark);
        s.set(-4, 0, 6, s.look.light);
        s.set(-4, 1, 6, s.look.stand);
        s.set(BUTTON.getX(), BUTTON.getY(), BUTTON.getZ(), Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        site.onSetup.add(live -> {
            if (live.facts().has("progress", "tool")) {
                live.openDoor("tool_out");
                return;
            }
            live.label("tool", Component.translatable("item.killclaude.tool_use"), 0xFFFFFF, new Vec3(-3.5, 4.1, 6.5));
            live.show("tool", new ItemStack(PhysicsModule.TOOL_USE.get()), new Vec3(-3.5, 3.1, 6.5));
        });
        site.interacts.add(new Site.Interact("tool", BUTTON, (live, player) -> take(live)));
        // Someone who joined late, and whoever starts at the last room.
        site.sensors.add(new Site.Sensor("tool_again", box(-6, 1, 20, 6, 5, 25), true, 1e9, ToyChest::take, null));
        site.sensors.add(new Site.Sensor("tool_porch", box(-8, HIGH, 218, 8, HIGH + 5, 230), true, 1e9, ToyChest::take, null));
        site.lendTool(Tool.TOOL_USE, "tool");
    }

    private static void take(LiveSite live) {
        if (!live.facts().mark("progress", "tool")) return;
        live.hide("tool");
        live.openDoor("tool_out");
        live.sound(BUTTON, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.4f);
    }

    // ---- The rooms ------------------------------------------------------------------------------

    /** Pull it down, put it on the plate. */
    private static void reach(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-9, 1, 20, 9, 13, 42, 2), null, 1, Space.Bays.STRAIGHT);
        shelf(s, 6, 4, 29, 9, 33);
        // At the edge, or the shelf hides it from below.
        Halls.crate(site, s, "reach_0", 6, 5, 31);
        Halls.plate(site, s, "reach", 0, 1, 37, live -> live.openDoor("reach_out"));
        Halls.reset(site, s, "reach_", -5, 2, 42, Direction.NORTH);
        HookBranch.words(site, "reach", 0.5, 4, 27.5);
    }

    /** A board out of the wall. {@code y} is its block. */
    private static void shelf(Sculpt s, int x0, int y, int z0, int x1, int z1) {
        s.box(x0, y, z0, x1, y, z1, s.look.stand);
    }

    /** Three holes in the wall, each higher than the last. The highest is for a throw, or a tower. */
    private static void shelves(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-13, 1, 52, 13, 14, 80, 2), null, 1, Space.Bays.STRAIGHT);
        for (int i = 0; i < CUBBIES.size(); i++) cubby(site, s, CUBBIES.get(i), 1 + 4 * i, 58 + 8 * i);
        site.onSetup.add(ToyChest::tidy);
        int[][] at = {{-9, 58}, {-7, 64}, {-9, 70}, {-6, 74}};
        for (int i = 0; i < at.length; i++) Halls.crate(site, s, "shelves_" + i, at[i][0], 1, at[i][1]);
        Halls.reset(site, s, "shelves_", -5, 2, 80, Direction.NORTH);
        site.supply("shelves", -12, 1, 74, Direction.EAST, SupplyKind.MONEY);
        HookBranch.words(site, "shelves", 0.5, 4, 56.5);
    }

    /** A box in the east wall, five wide, with a lip so that what lands in it stays. Its back shows whether it is filled. */
    private static void cubby(Site site, Sculpt s, String id, int y, int z) {
        s.box(14, y - 1, z - 3, 19, y + 5, z + 3, s.look.pier);
        s.box(14, y, z - 2, 18, y + 4, z + 2, Sculpt.AIR);
        s.box(14, y, z - 2, 14, y, z + 2, s.look.rim);
        s.box(19, y + 1, z - 1, 19, y + 3, z + 1, BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.OFF));
        site.stage("cubby_" + id, o -> o.box(19, y + 1, z - 1, 19, y + 3, z + 1, BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.DONE)));
        site.sensors.add(new Site.Sensor("cubby_" + id, box(15, y, z - 2, 18, y + 4, z + 2), false, Halls.CRATE_MASS * 0.8, live -> {
            if (!live.facts().mark("cubby", id)) return;
            live.sound(new BlockPos(15, y, z), SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.6f, 0.8f + 0.2f * CUBBIES.indexOf(id));
            tidy(live);
        }, null));
    }

    private static void tidy(LiveSite live) {
        List<String> filled = CUBBIES.stream().filter(id -> live.facts().has("cubby", id)).toList();
        for (String id : filled) live.stage("cubby_" + id);
        if (filled.size() == CUBBIES.size()) live.openDoor("shelves_out");
    }

    /** What is in the bin lifts you. */
    private static void scales(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-13, 1, 90, 13, 22, 116, 2);
        Space.build(s, hall, null, 1, Space.Bays.STRAIGHT);
        HookBranch.solid(s, hall, -13, 109, 13, 116, 1, HIGH - 3);
        Halls.platform(s, hall, Sdf.box(-15, 0, 109, 15, 0, 118), HIGH);
        // The bin: a low box, open on top.
        s.box(-11, 1, 95, -5, 1, 101, s.look.stand);
        s.box(-10, 1, 96, -6, 1, 100, Sculpt.AIR);
        s.box(-10, 0, 96, -6, 0, 100, s.look.dark);
        // Two on the floor, one on a pole, one on a shelf over the door.
        Halls.crate(site, s, "scales_0", 6, 1, 94);
        Halls.crate(site, s, "scales_1", 9, 1, 98);
        s.box(9, 1, 104, 9, 5, 104, s.look.shaft);
        Halls.crate(site, s, "scales_2", 9, 6, 104);
        shelf(s, 9, 4, 90, 12, 92);
        Halls.crate(site, s, "scales_3", 9, 5, 91);
        new Scales.Plan("scales", box(-10, 1, 96, -6, 5, 100), List.of(new BlockPos(-2, 4, 109), new BlockPos(0, 4, 109), new BlockPos(2, 4, 109)), HIGH - 1, live -> live.openDoor("scales_out"))
                .build(site, s, -2, 104, 2, 108, 1);
        Halls.reset(site, s, "scales_", -5, 2, 90, Direction.SOUTH);
        HookBranch.words(site, "scales", -7.5, 4.6, 98.5);
    }

    /** Down to the dark under the marble room, and where in the shaft somebody counts as fallen. */
    private static final int SHAFT = 13, FALLEN = 5;
    /** The marbles' stretches of floor, and the holes in them: x0, z0, x1, z1. A straight walk ends in one, and beside each is a way of three blocks or more. */
    private static final int[][] RAIN = {{132, 140}, {145, 153}, {157, 162}}, HOLES = {{0, 134, 3, 135}, {-5, 137, -3, 139}, {-5, 146, 0, 147}, {1, 150, 5, 151}, {-5, 158, 0, 159}};

    /** It rains marbles. A crate over your head is a roof, and the door at the end wants one anyway. With your eyes up there, you have to know where the floor has holes. */
    private static void umbrella(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-5, HIGH, 126, 5, HIGH + 9, 170, 2), null, HIGH, Space.Bays.STRAIGHT);
        // The map would draw the holes from above, and then nobody has to remember them.
        site.mapHidden.add(box(-5, HIGH - 6, 126, 5, HIGH + 9, 170));
        for (int[] z : RAIN) {
            s.box(-5, HIGH - 1, z[0], 5, HIGH - 1, z[1], s.look.dark);
            // The holes they come out of.
            for (int x = -4; x <= 4; x += 2) for (int at = z[0]; at <= z[1]; at += 2) s.set(x, HIGH + 10, at, Blocks.BLACK_CONCRETE);
        }
        for (int[] h : HOLES) hole(site, s, h[0], h[1], h[2], h[3]);
        // Back on the dry strip before it, two steps from its edge.
        Marbles.build(site, java.util.Arrays.stream(RAIN).map(z -> new Marbles.Stretch(box(-5, HIGH, z[0], 5, HIGH + 9, z[1]), new BlockPos(0, HIGH, z[0] - 2))).toList(), "umbrella_");
        for (int i = 0; i < 4; i++) Halls.crate(site, s, "umbrella_" + i, i % 2 == 0 ? -3 : 3, HIGH, 128 + i / 2 * 2);
        Halls.plate(site, s, "umbrella", 0, HIGH, 166, live -> live.openDoor("umbrella_out"));
        Halls.reset(site, s, "umbrella_", 4, HIGH + 1, 126, Direction.SOUTH);
        HookBranch.words(site, "umbrella", 0.5, HIGH + 3, 129.5);
    }

    /** A shaft that is black from the floor down, with a white cloth round it: that is what you see of it from the dry floor. You can stand on the cloth. */
    private static void hole(Site site, Sculpt s, int x0, int z0, int x1, int z1) {
        int low = HIGH - SHAFT;
        s.box(Math.max(-5, x0 - 1), HIGH - 1, z0 - 1, Math.min(5, x1 + 1), HIGH - 1, z1 + 1, Blocks.BLACK_CONCRETE);
        s.box(x0 - 1, low, z0 - 1, x1 + 1, HIGH - 2, z1 + 1, Blocks.BLACK_CONCRETE);
        for (int x = Math.max(-5, x0 - 1); x <= Math.min(5, x1 + 1); x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean over = x >= x0 && x <= x1 && z >= z0 && z <= z1;
            // Not into the foot of a pier.
            if (!over && s.v.isAir(x, HIGH, z)) s.set(x, HIGH, z, Blocks.WHITE_CARPET);
        }
        s.box(x0, low + 1, z0, x1, HIGH - 1, z1, Sculpt.AIR);
        site.pits.add(box(x0, low, z0, x1, HIGH - FALLEN, z1));
    }

    /** Now throw them. And one that has to be pulled out of the floor first. */
    private static void playroom(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-15, HIGH, 180, 15, HIGH + 12, 210, 2), null, HIGH, Space.Bays.STRAIGHT);
        int[][] at = {{-4, 184}, {4, 184}, {-9, 190}, {9, 190}, {-3, 194}, {3, 194}, {-9, 200}, {9, 200}, {0, 188}, {0, 202}};
        for (int i = 0; i < at.length; i++) Halls.crate(site, s, "playroom_" + i, at[i][0], HIGH, at[i][1]);
        Halls.cover(s, -8, HIGH, 195);
        Halls.cover(s, 8, HIGH, 195);
        site.fights.add(new Site.Fight("playroom", box(-15, HIGH, 181, 15, HIGH + 5, 210), List.of("playroom_in"), List.of("playroom_out"),
                List.of(ground(-12, HIGH, 184), ground(12, HIGH, 184), ground(-12, HIGH, 206), ground(12, HIGH, 206), ground(0, HIGH, 207), ground(-5, HIGH, 206), ground(5, HIGH, 206), Site.air(-6, HIGH + 7, 203), Site.air(6, HIGH + 7, 203)),
                15, 3, false, null, null).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.NORMAL))
                // The branch's own: under the floor until Tool Use takes it by the handle.
                .endsWith("stub"));
        Halls.reset(site, s, "playroom_", -5, HIGH + 1, 180, Direction.SOUTH);
        HookBranch.words(site, "playroom", 0.5, HIGH + 3, 182.5);
    }

    private static void porch(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-8, HIGH, 218, 8, HIGH + 7, 230, 2), null, HIGH, Space.Bays.STRAIGHT);
        site.supply("porch", -7, HIGH, 224, Direction.EAST);
        site.arrival("boss", 0.5, HIGH, 225.5, 0);
        // For the playground.
        site.arrival("umbrella", 0.5, HIGH, 122.5, 0);
    }

    private static void lastRoom(Site site, Sculpt s) {
        int cz = 256;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, 18.3, HIGH, HIGH + 15), null, HIGH, Space.Bays.round(0.5, cz + 0.5, 12));
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + Math.PI / 6;
            Halls.crate(site, s, "chest_" + i, (int) Math.round(Math.sin(a) * 9), HIGH, cz + (int) Math.round(Math.cos(a) * 9));
        }
        site.fights.add(new Site.Fight("chest", box(-17, HIGH, cz - 17, 17, HIGH + 5, cz + 17), List.of("chest_in"), List.of("chest_out"),
                List.of(ground(-14, HIGH, cz), ground(14, HIGH, cz), ground(0, HIGH, cz + 14), ground(-5, HIGH, cz + 12), ground(5, HIGH, cz + 12), ground(-13, HIGH, cz - 4), ground(13, HIGH, cz + 4), Site.air(-7, HIGH + 8, cz + 5),
                        Site.air(7, HIGH + 8, cz + 5)), 24, 3, true, null, null));
        JackArena.build(site, "chest", "chest_", new Vec3(0.5, HIGH, cz + 0.5));
    }
}
