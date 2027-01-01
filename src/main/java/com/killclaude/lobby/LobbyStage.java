package com.killclaude.lobby;

import com.killclaude.rooms.content.hub.HubLayout;
import net.minecraft.world.phys.Vec3;

/**
 * Where the party waits: on the landing, in a row along x with the pier, the boat and the sea behind them, facing the hub
 * and a camera that stands north of them. Shared with the client, which films it. Where that is, the hub's
 * {@link HubLayout} says.
 */
public final class LobbyStage {
    private LobbyStage() {}

    private static final Vec3 ROW = HubLayout.LAND.world(HubLayout.LAND.row());
    /** How far north of the row the camera stands, and how far over their feet: four fit with their plates, and the harbour, its beacons and the horizon show over their heads. */
    public static final double CAMERA_BACK = 9, CAMERA_UP = 2;
    public static final Vec3 CAMERA = ROW.add(0, CAMERA_UP, -CAMERA_BACK);
    /** Where whoever watches stands while the screen is up: out of the picture. */
    public static final Vec3 BEHIND = ROW.add(0, 0, -CAMERA_BACK - 2);
    /** South. */
    public static final float CAMERA_YAW = 0;
    /** Vertical, whatever the player's own setting. */
    public static final double CAMERA_FOV = 38;
    /** The lowest window the game has, in the screen's own pixels, and how many of them the plates and the dock take under the party's feet. */
    public static final int SMALLEST = 240, UNDER_FEET = 98;

    /**
     * How far down the camera looks in a window that high, so that the party's feet stand just over what is drawn under
     * them: in a small window in the middle, in a big one nearly three quarters down, with more sky over their heads.
     */
    public static float pitch(int screenHeight) {
        double feet = Math.min(screenHeight - UNDER_FEET, screenHeight * 0.72), half = screenHeight / 2.0;
        return (float) Math.toDegrees(Math.atan(CAMERA_UP / CAMERA_BACK) - Math.atan((feet - half) / half * Math.tan(Math.toRadians(CAMERA_FOV / 2))));
    }

    /** Towards the camera and the hub, while waiting and when they go: nobody has to turn round. */
    public static final float WAIT_YAW = 180, GO_YAW = 180;
    /** As many places as a party has players, two blocks apart: each is the middle of a block, marked on the planks. */
    public static final int PLACES = 4;
    public static final double SPACING = 2;
    /** For whoever plays alone: the middle of the row. */
    public static final int ALONE = -1;

    /**
     * Where a place is. They count from the left of the picture, which is the east; a party fills them from the middle
     * ({@link #order}), and nobody moves when somebody comes or goes.
     */
    public static Vec3 spot(int place) {
        return place == ALONE ? ROW : ROW.add(((PLACES - 1) / 2.0 - place) * SPACING, 0, 0);
    }

    /** The {@code n}th place to be taken: the two in the middle first. */
    public static int order(int n) {
        return new int[] {1, 2, 0, 3}[n];
    }
}
