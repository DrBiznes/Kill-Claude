package com.killclaude.lobby;

import com.killclaude.rooms.content.hub.HubLayout;
import net.minecraft.world.phys.Vec3;

/**
 * Where the party waits: at the hub's way in, in a row along x, facing a camera to the south that has the hub behind
 * them. Shared with the client, which films it. Where that is, the hub's {@link HubLayout} says.
 */
public final class LobbyStage {
    private LobbyStage() {}

    private static final Vec3 ROW = HubLayout.LAND.world(HubLayout.LAND.row());
    /** Far enough back that four fit with their cards. */
    public static final Vec3 CAMERA = ROW.add(0, 0.9, 9);
    /** North, a little down: the party stands in the upper half, over the buttons. */
    public static final float CAMERA_YAW = 180, CAMERA_PITCH = 5;
    /** Vertical, whatever the player's own setting. */
    public static final double CAMERA_FOV = 35;

    /** Towards the camera while waiting, into the hub once it starts. */
    public static final float WAIT_YAW = 0, GO_YAW = 180;
    private static final double SPACING = 2.3;

    /** Where the {@code index}th of {@code count} players stands. The row is always centred, so a lone host is in the middle. */
    public static Vec3 spot(int index, int count) {
        return ROW.add((index - (count - 1) / 2.0) * SPACING, 0, 0);
    }
}
