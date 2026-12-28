package com.killclaude.camera;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A place that is seen from the side, as a stage from its stalls (docs/CAMERA.md §3b). World coordinates.
 *
 * @param box   whoever stands in it gets this view
 * @param eye   where the camera is when it looks at the middle of the box
 * @param looks the way it looks, level. It slides sideways to follow a player where the box is wider than the picture
 * @param fov   degrees, up and down
 */
public record SideZone(AABB box, Vec3 eye, Direction looks, float fov) {}
