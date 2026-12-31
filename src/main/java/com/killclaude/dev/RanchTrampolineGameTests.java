package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.Pads;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.content.hub.RanchTrampoline;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The trampoline yard at its three levels (docs/RANCH.md §4): mats that carry, room to jump, a ladder and steps one can use. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchTrampolineGameTests {
    private RanchTrampolineGameTests() {}

    private static final double F = HubRanch.MIDDLE.y, CX = HubRanch.MIDDLE.x - 0.5, CZ = HubRanch.MIDDLE.z - 0.5;

    /** That level by itself. What lies under the ground's surface is not painted, so it counts as solid. */
    private static Volume painted(int level) {
        Sculpt s = new Sculpt(new Volume(), 0);
        RanchTrampoline.paint(s, RanchSites.of(Building.TRAMPOLINE), level);
        s.connect();
        return s.v;
    }

    /** Whether anything solid reaches into the box. */
    private static boolean hits(Volume v, AABB box) {
        for (int x = (int) Math.floor(box.minX); x <= Math.floor(box.maxX); x++) {
            for (int y = (int) Math.floor(box.minY) - 1; y <= Math.floor(box.maxY); y++) {
                for (int z = (int) Math.floor(box.minZ); z <= Math.floor(box.maxZ); z++) {
                    if (y < F) {
                        if (box.minY < F) return true;
                        continue;
                    }
                    VoxelShape shape = v.at(x, y, z).getCollisionShape(EmptyBlockGetter.INSTANCE, new BlockPos(x, y, z));
                    for (AABB part : shape.toAabbs()) if (part.move(x, y, z).intersects(box)) return true;
                }
            }
        }
        return false;
    }

    /** The body of a pet with its feet there. */
    private static AABB body(Vec3 feet) {
        return new AABB(feet.x - 0.3, feet.y + 0.001, feet.z - 0.3, feet.x + 0.3, feet.y + 0.7, feet.z + 0.3);
    }

    @GameTest(template = "empty")
    public static void ranchTrampolineMatsCarry(GameTestHelper helper) {
        for (int level = 1; level <= Building.TOP; level++) {
            Volume v = painted(level);
            var pads = Pads.of(Building.TRAMPOLINE, level);
            check(helper, !pads.isEmpty(), "no mats at level " + level);
            for (Pads.Pad pad : pads) {
                AABB top = pad.top();
                int y = (int) Math.round(top.maxY) - 1;
                for (int x = (int) Math.floor(top.minX); x < top.maxX; x++) for (int z = (int) Math.floor(top.minZ); z < top.maxZ; z++) {
                    BlockState state = v.at(x, y, z);
                    check(helper, state.is(Blocks.BARRIER), "level " + level + ": under a pad is " + state + " at " + x + " " + y + " " + z);
                }
                check(helper, !hits(v, new AABB(top.minX, top.maxY + 0.001, top.minZ, top.maxX, top.maxY + 2.5, top.maxZ)), "level " + level + ": no room over " + top);
                if (pad.board()) continue;
                // As high as it throws anybody, and a body more; only the boards hang over its side.
                double high = pad.most() > 1 ? top.maxY + 11 : top.maxY + 7;
                for (int x = (int) Math.floor(top.minX); x < top.maxX; x++) for (int z = (int) Math.floor(top.minZ); z < top.maxZ; z++) {
                    int px = x, pz = z;
                    boolean board = pads.stream().anyMatch(p -> p.board() && p.top().intersects(px, p.top().minY, pz, px + 1, p.top().maxY, pz + 1));
                    check(helper, board || !hits(v, new AABB(x + 0.05, top.maxY + 0.001, z + 0.05, x + 0.95, high, z + 0.95)), "level " + level + ": something hangs over the mat at " + x + " " + z);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ranchTrampolinePlacesHaveRoom(GameTestHelper helper) {
        for (int level = 1; level <= Building.TOP; level++) {
            Volume v = painted(level);
            for (PlaySpots.Place place : PlaySpots.Place.values()) for (PlaySpots.Spot spot : PlaySpots.of(Building.TRAMPOLINE, level, place)) {
                Vec3 feet = spot.feet();
                check(helper, !hits(v, body(feet)), "level " + level + ": no room at " + place + " " + feet);
                if (place == PlaySpots.Place.BOUNCE) continue;
                boolean rung = v.at((int) Math.floor(feet.x), (int) Math.floor(feet.y - 0.5), (int) Math.floor(feet.z)).is(Blocks.LADDER);
                check(helper, rung || hits(v, new AABB(feet.x - 0.3, feet.y - 0.1, feet.z - 0.3, feet.x + 0.3, feet.y - 0.001, feet.z + 0.3)), "level " + level + ": nothing under " + place + " " + feet);
            }
        }
        helper.succeed();
    }

    /** The ladder has every rung, and each mat's steps go up from the grass a little at a time. */
    @GameTest(template = "empty")
    public static void ranchTrampolineWaysUp(GameTestHelper helper) {
        Volume tower = painted(Building.TOP);
        for (int y = (int) F; y < F + PlaySpots.HIGH_SPRINGBOARD; y++) {
            BlockState rung = tower.at((int) CX - 11, y, (int) CZ - 8);
            check(helper, rung.is(Blocks.LADDER) && rung.getValue(LadderBlock.FACING) == Direction.SOUTH, "no rung at " + y + ": " + rung);
        }
        double[][] ways = {{-7}, {-10, -7, -4}, {-5.5}};
        for (int level = 1; level <= Building.TOP; level++) {
            Volume v = painted(level);
            for (double x : ways[level - 1]) {
                double height = F;
                for (double z = -6.5; z >= -10.5; z -= 0.1) {
                    double up = height;
                    while (hits(v, new AABB(CX + x - 0.3, up + 0.001, CZ + z - 0.3, CX + x + 0.3, up + 1.8, CZ + z + 0.3))) up += 0.125;
                    check(helper, up - height <= 0.6, "level " + level + ": a step of " + (up - height) + " at x " + x + " z " + z);
                    height = up;
                }
                check(helper, height == F + PlaySpots.MAT, "level " + level + ": the steps end at " + (height - F));
            }
        }
        helper.succeed();
    }
}
