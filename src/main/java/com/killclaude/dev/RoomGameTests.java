package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.RoomLibrary;
import com.killclaude.rooms.RoomStamper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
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
}
