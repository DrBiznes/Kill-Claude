package com.killclaude.client;

import com.killclaude.KcIds;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/** The sky of the run dimension: an ordinary clear day, with the clouds far below the levels (docs/ROOM_KIT.md §2d). */
final class RunSky extends DimensionSpecialEffects {
    /** Under every open map and over the foot of their cliffs, so the ground is never seen. */
    private static final float CLOUDS = 62;

    private RunSky() {
        super(CLOUDS, true, SkyType.NORMAL, false, false);
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> event.register(KcIds.id("run"), new RunSky()));
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color.multiply(brightness * 0.94 + 0.06, brightness * 0.94 + 0.06, brightness * 0.91 + 0.09);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
