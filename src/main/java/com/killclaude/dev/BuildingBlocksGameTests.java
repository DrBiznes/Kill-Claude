package com.killclaude.dev;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.killclaude.KillClaude;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.building.Edges;
import com.killclaude.rooms.building.StripBlock;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Our building blocks: that they join, turn and lie as the pictures say. How they look is {@code KC_SELFTEST_ONLY=blocks}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class BuildingBlocksGameTests {
    private BuildingBlocksGameTests() {}

    /** A wall sculpted from panels is one panel, whatever stands beside it. */
    @GameTest(template = "empty")
    public static void panelsJoinInALevel(GameTestHelper helper) {
        Sculpt s = new Sculpt(new Volume(), 1);
        s.box(0, 0, 0, 3, 2, 0, BuildingBlocks.PANEL_DARK.get());
        s.box(4, 0, 0, 4, 2, 0, BuildingBlocks.PANEL_LIGHT.get());
        s.connect();
        for (int x = 0; x <= 3; x++) {
            for (int y = 0; y <= 2; y++) {
                BlockState state = s.v.at(x, y, 0);
                boolean[] want = {y > 0, y < 2, false, false, x > 0, x < 3};
                for (Direction dir : Direction.values()) {
                    helper.assertTrue(state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir)) == want[dir.ordinal()], "the panel at " + x + ", " + y + " is wrong towards " + dir);
                }
            }
        }
        helper.succeed();
    }

    /** The strip round an area covers its rim and nothing else, on every side of a block, and nothing bumps into it. */
    @GameTest(template = "empty")
    public static void stripsFollowTheEdge(GameTestHelper helper) {
        StripBlock strip = BuildingBlocks.EDGE_STRIP_LIGHT.get();
        // An L: one inner corner, five outer ones.
        for (Direction on : Direction.values()) {
            Direction[] e = StripBlock.edges(on);
            BlockPos zero = BlockPos.ZERO.relative(e[1], 8).relative(e[2], 8);
            java.util.Set<BlockPos> cells = new java.util.HashSet<>();
            for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) if (i < 3 || j < 3) cells.add(zero.relative(e[1], i).relative(e[2], j));
            Sculpt s = new Sculpt(new Volume(), 1);
            Edges.outline(s, strip, on, -20, -20, -20, 20, 20, 20, (x, y, z) -> cells.contains(new BlockPos(x, y, z)));
            // The two edges along the top, then the cell inside the bend.
            helper.assertTrue(s.v.at(zero.getX(), zero.getY(), zero.getZ()).equals(strip.along(on, e[0], e[3])), "the outer corner on " + on);
            BlockPos bend = zero.relative(e[1], 2).relative(e[2], 2), middle = zero.relative(e[1], 1).relative(e[2], 1);
            BlockState inner = s.v.at(bend.getX(), bend.getY(), bend.getZ());
            var box = inner.is(strip) ? inner.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds() : null;
            helper.assertTrue(box != null && box.getXsize() + box.getYsize() + box.getZsize() == 9 / 16.0, "the inner corner on " + on + ": " + inner);
            helper.assertTrue(s.v.isAir(middle.getX(), middle.getY(), middle.getZ()), "a strip in the middle on " + on);
        }
        helper.assertTrue(strip.defaultBlockState().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(), "a strip is in the way");
        helper.succeed();
    }

    /** Turned with a structure or a body, a strip lies where its shape says. */
    @GameTest(template = "empty")
    public static void stripsTurn(GameTestHelper helper) {
        for (BlockState state : BuildingBlocks.HAZARD_STRIP.get().getStateDefinition().getPossibleStates()) {
            var shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            var turned = Shapes.empty();
            var mirrored = Shapes.empty();
            for (var b : shape.toAabbs()) {
                turned = Shapes.or(turned, Shapes.box(1 - b.maxZ, b.minY, b.minX, 1 - b.minZ, b.maxY, b.maxX));
                mirrored = Shapes.or(mirrored, Shapes.box(1 - b.maxX, b.minY, b.minZ, 1 - b.minX, b.maxY, b.maxZ));
            }
            helper.assertTrue(same(turned, state.rotate(Rotation.CLOCKWISE_90)), state + " turns wrong");
            helper.assertTrue(same(mirrored, state.mirror(Mirror.FRONT_BACK)), state + " mirrors wrong");
        }
        helper.succeed();
    }

    private static boolean same(net.minecraft.world.phys.shapes.VoxelShape shape, BlockState state) {
        return !Shapes.joinIsNotEmpty(shape, state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), BooleanOp.NOT_SAME);
    }

    /** The drawing script numbers the shapes of a strip on its own, so the two must agree: as many pieces drawn as the shape has. */
    @GameTest(template = "empty")
    public static void everyBlockIsDrawn(GameTestHelper helper) {
        for (Block block : BuildingBlocks.all()) {
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            JsonElement json;
            try (var in = KillClaude.class.getResourceAsStream("/assets/killclaude/blockstates/" + id + ".json")) {
                json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (java.io.IOException | NullPointerException e) {
                helper.fail(id + " has no blockstate file");
                return;
            }
            helper.assertTrue(KillClaude.class.getResource("/assets/killclaude/models/item/" + id + ".json") != null, id + " has no item model");
            if (!(block instanceof StripBlock strip)) continue;
            for (Direction on : Direction.values()) {
                Direction[] edges = StripBlock.edges(on);
                for (int mask = 1; mask < 16; mask++) {
                    int bits = mask;
                    Direction[] lines = java.util.stream.IntStream.range(0, 4).filter(i -> (bits >> i & 1) != 0).mapToObj(i -> edges[i]).toArray(Direction[]::new);
                    String shape = strip.along(on, lines).getValue(StripBlock.SHAPE).toString();
                    int drawn = 0;
                    for (JsonElement part : json.getAsJsonObject().getAsJsonArray("multipart")) {
                        var when = part.getAsJsonObject().getAsJsonObject("when");
                        if (when.get("on").getAsString().equals(on.getName()) && Arrays.asList(when.get("shape").getAsString().split("\\|")).contains(shape)) drawn++;
                    }
                    // The middle of each edge, and the corners it ends in.
                    int corners = (int) java.util.stream.IntStream.range(0, 4).filter(i -> (bits >> i & 1 | bits >> (i + 1) % 4 & 1) != 0).count();
                    helper.assertTrue(drawn == lines.length + corners, id + " on " + on + " draws " + drawn + " pieces for " + Arrays.toString(lines));
                }
            }
        }
        helper.succeed();
    }
}
