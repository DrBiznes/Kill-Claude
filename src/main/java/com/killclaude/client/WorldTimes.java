package com.killclaude.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.boss.LastTown;
import com.killclaude.rooms.content.parked.ending.road.LongWay;
import com.killclaude.rooms.content.fine_print.FinePrint;
import com.killclaude.rooms.content.sandbox.Sandbox;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Which time of day it is in each world of the run dimension. One that isn't in the list has the dimension's own early morning. */
public final class WorldTimes {
    private WorldTimes() {}

    /** Further than any main area, and nearer than the next one. */
    private static final int AROUND = 400;

    /**
     * @param middle of the main area
     * @param along  how far it reaches north and south of there
     * @param sun    how far the sun has gone round: 0 is noon, 0.25 sunset, 0.75 sunrise
     * @param sky    the biome's sky colour is multiplied by this
     */
    public record Own(BlockPos middle, int along, float sun, Vec3 sky) {}

    private static final List<Own> OWN = List.of(
            // Blazing noon under a deep blue (docs/layers/sandbox/README.md §1).
            new Own(Sandbox.ORIGIN, AROUND, 0, new Vec3(0.62, 0.8, 1)),
            // A lamp from one side and long shadows: early evening in a room (docs/layers/fine_print/README.md §1).
            new Own(FinePrint.ORIGIN, AROUND, 0.19f, new Vec3(1, 0.93, 0.88)),
            // The last hour of light, all the way home (docs/FINALE.md §1).
            new Own(LongWay.ORIGIN.north(470), 530, 0.23f, new Vec3(1, 0.93, 0.95)),
            new Own(LastTown.ORIGIN, AROUND, 0.23f, new Vec3(1, 0.93, 0.95)));

    /** Of the world the camera is in, or null. */
    public static @Nullable Own own(ClientLevel level) {
        if (level.dimension() != KcIds.RUN) return null;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (Own own : OWN) if (Math.abs(eye.x - own.middle.getX()) < AROUND && Math.abs(eye.z - own.middle.getZ()) < own.along) return own;
        return null;
    }
}
