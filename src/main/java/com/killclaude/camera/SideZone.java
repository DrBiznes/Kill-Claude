package com.killclaude.camera;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A place that is seen from the side, as a stage from its stalls (docs/CAMERA.md §3b). In the world's coordinates when it is sent to a
 * player, in a level's own when it is given to {@code Site.sides}.
 *
 * @param box   whoever stands in it gets this view. What the mouse points at is looked for inside it
 * @param eye   where the camera is when it looks at the middle of the box
 * @param looks the way it looks, level. It slides sideways to follow a player where the box is wider than the picture
 * @param fov   degrees, up and down
 */
public record SideZone(AABB box, Vec3 eye, Direction looks, float fov) {
    /**
     * The usual one: the camera in front of the middle of the box, far enough off that the picture is as high as asked.
     *
     * @param box     where you walk: its side away from the camera is the wall the picture is on
     * @param floor   the height feet stand at on its floor
     * @param looks   the way the camera looks: north, east, south or west
     * @param back    how far the camera stands from that wall
     * @param floorAt how far up the picture the floor lies, 0 to 1. About 0.2 keeps it clear of the hotbar
     */
    public static SideZone stage(AABB box, double floor, Direction looks, double back, float fov, double floorAt) {
        Vec3 into = Vec3.atLowerCornerOf(looks.getNormal()), middle = box.getCenter();
        // The wall: the face of the box the camera looks at from inside.
        double wall = into.x != 0 ? (into.x > 0 ? box.maxX : box.minX) : (into.z > 0 ? box.maxZ : box.minZ);
        double high = 2 * back * Math.tan(Math.toRadians(fov / 2));
        Vec3 foot = into.x != 0 ? new Vec3(wall, 0, middle.z) : new Vec3(middle.x, 0, wall);
        return new SideZone(box, foot.subtract(into.scale(back)).add(0, floor + high * (0.5 - floorAt), 0), looks, fov);
    }

    /** The same place, moved. */
    public SideZone move(double x, double y, double z) {
        return new SideZone(box.move(x, y, z), eye.add(x, y, z), looks, fov);
    }
}
