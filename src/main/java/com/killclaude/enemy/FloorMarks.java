package com.killclaude.enemy;

import java.util.List;
import net.minecraft.world.phys.Vec3;

/** An enemy whose warnings on the floor are more than one shape, or lie on a floor that isn't level. Asked on the client, every frame. */
public interface FloorMarks {
    /**
     * @param at       where it starts, on the floor
     * @param half     half the width of a line in blocks, or half the angle of a fan in degrees
     * @param progress 0 to 1, full when it hits
     * @param slopeZ   how much the floor rises for each block south
     */
    record Mark(boolean fan, Vec3 at, float yaw, float length, float half, float progress, boolean flash, float slopeZ) {
        public static Mark line(Vec3 at, float yaw, float length, float half, float progress, boolean flash, float slopeZ) {
            return new Mark(false, at, yaw, length, half, progress, flash, slopeZ);
        }

        public static Mark fan(Vec3 at, float yaw, float length, float half, float progress, boolean flash) {
            return new Mark(true, at, yaw, length, half, progress, flash, 0);
        }

        public static Mark disc(Vec3 at, float radius, float progress, boolean flash, float slopeZ) {
            return new Mark(true, at, 0, radius, 180, progress, flash, slopeZ);
        }
    }

    List<Mark> floorMarks(float partialTick);

    /** Over the last five ticks a mark blinks, two ticks on and one off, as every telegraph does. */
    static boolean flashes(float left) {
        return left > 0 && left <= 5 && (int) left % 3 != 0;
    }
}
