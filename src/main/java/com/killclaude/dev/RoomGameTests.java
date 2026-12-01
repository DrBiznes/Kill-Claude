package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.RoomLibrary;
import com.killclaude.rooms.RoomStamper;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Baked rooms as the game sees them: metadata is readable and the structure stamps where the metadata says. */
@GameTestHolder(KillClaude.MODID)
public final class RoomGameTests {
    private RoomGameTests() {}

    /** Well away from the other tests' builds. */
    private static final BlockPos ROOM_ORIGIN = new BlockPos(300, 120, 300);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void roomSpecimenStamps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RoomLibrary.Room room = RoomLibrary.load(level.getServer(), "dev/specimen").orElse(null);
        if (room == null) {
            helper.fail("No metadata for dev/specimen: run gradlew roomBake");
            return;
        }
        if (!RoomLibrary.ids(level.getServer()).contains("dev/specimen")) helper.fail("dev/specimen is not in the room list");
        RoomLibrary.Skin skin = room.skins().get("onboarding");
        RoomLibrary.Socket in = room.sockets().get("in");
        if (skin == null || in == null) {
            helper.fail("dev/specimen has no onboarding skin or no 'in' socket");
            return;
        }
        RoomStamper.Placed placed = RoomStamper.stamp(level, skin, ROOM_ORIGIN);
        if (placed == null) {
            helper.fail("Structure " + skin.structure() + " is missing");
            return;
        }
        BlockPos mouth = placed.toWorld(in.pos());
        if (!level.getBlockState(mouth).isAir() || !level.getBlockState(mouth.above(3)).isAir()) helper.fail("The 'in' socket is not open at " + mouth);
        if (level.getBlockState(mouth.below()).isAir()) helper.fail("The 'in' socket has no floor at " + mouth.below());
        // Local (0, 0, 0) is the first standing block of the main zone: air over a floor.
        if (!level.getBlockState(ROOM_ORIGIN).isAir() || level.getBlockState(ROOM_ORIGIN.below()).isAir()) {
            helper.fail("The room's origin is not air over a floor: the structure is offset");
        }
        helper.succeed();
    }

    /**
     * The collision rule as the game sees it (ROOM_KIT §5): two skins of one room, stamped side by
     * side, collide the same wherever a player can get to. The bake checks this on its canvas; this
     * checks it after the game has joined stairs, panes and the like. The deep specimen is the room
     * with the most in it: every bay, every prop, floor litter and automatic dressing.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void roomSkinsCollideAlike(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RoomLibrary.Room room = RoomLibrary.load(level.getServer(), "dev/specimen_deep").orElse(null);
        if (room == null || room.skins().size() < 2) {
            helper.fail("dev/specimen_deep needs two baked skins: run gradlew roomBake");
            return;
        }
        var skins = room.skins().values().iterator();
        RoomLibrary.Skin first = skins.next(), second = skins.next();
        RoomStamper.Placed a = RoomStamper.stamp(level, first, ROOM_ORIGIN.offset(0, 0, 100));
        RoomStamper.Placed b = RoomStamper.stamp(level, second, ROOM_ORIGIN.offset(100, 0, 100));
        if (a == null || b == null) {
            helper.fail("A structure of dev/specimen_deep is missing");
            return;
        }
        BlockPos shift = b.origin().subtract(a.origin());

        // Flood the open space of the first skin from its play volume, through anything that is not a full cube.
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        for (BlockPos local : BlockPos.betweenClosed(room.playMin(), room.playMax())) {
            BlockPos at = a.toWorld(local);
            if (!Shapes.joinIsNotEmpty(Shapes.block(), level.getBlockState(at).getCollisionShape(level, at), BooleanOp.NOT_SAME)) continue;
            if (seen.add(at.asLong())) queue.enqueue(at.asLong());
        }
        int compared = 0;
        while (!queue.isEmpty()) {
            BlockPos at = BlockPos.of(queue.dequeueLong());
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                VoxelShape inA = level.getBlockState(next).getCollisionShape(level, next);
                VoxelShape inB = level.getBlockState(next.offset(shift)).getCollisionShape(level, next.offset(shift));
                compared++;
                if (Shapes.joinIsNotEmpty(inA, inB, BooleanOp.NOT_SAME)) {
                    helper.fail("The skins collide differently at room-local " + next.subtract(a.origin()) + ": "
                            + level.getBlockState(next) + " against " + level.getBlockState(next.offset(shift)));
                    return;
                }
                boolean open = Shapes.joinIsNotEmpty(Shapes.block(), inA, BooleanOp.NOT_SAME);
                if (open && a.box().isInside(next) && seen.add(next.asLong())) queue.enqueue(next.asLong());
            }
        }
        if (compared < 10_000) helper.fail("Only " + compared + " blocks were compared: the flood did not get into the room");
        else helper.succeed();
    }
}
