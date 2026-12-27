package com.killclaude.client;

import com.killclaude.KcIds;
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

    /** Further than any map, and nearer than the next one. */
    private static final int AROUND = 400;

    /**
     * @param origin of the main area
     * @param sun    how far the sun has gone round: 0 is noon, 0.25 sunset, 0.75 sunrise
     * @param sky    the biome's sky colour is multiplied by this
     */
    public record Own(BlockPos origin, float sun, Vec3 sky) {}

    private static final List<Own> OWN = List.of(
            // Blazing noon under a deep blue (docs/layers/sandbox/README.md §1).
            new Own(Sandbox.ORIGIN, 0, new Vec3(0.62, 0.8, 1)));

    /** Of the world the camera is in, or null. */
    public static @Nullable Own own(ClientLevel level) {
        if (level.dimension() != KcIds.RUN) return null;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (Own own : OWN) if (Math.abs(eye.x - own.origin.getX()) < AROUND && Math.abs(eye.z - own.origin.getZ()) < AROUND) return own;
        return null;
    }
}
