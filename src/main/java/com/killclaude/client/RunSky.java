package com.killclaude.client;

import com.killclaude.KcIds;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/** The skies of the run and hub dimensions. The run's is an ordinary clear day, with the clouds far below the levels (docs/ROOM_KIT.md §2d). */
class RunSky extends DimensionSpecialEffects {
    /** Under every open map and over the foot of their cliffs, so the ground is never seen. */
    private static final float CLOUDS = 62;

    private static final float HUB_BEFORE_CLOUDS = 112;

    private RunSky(float clouds) {
        super(clouds, true, SkyType.NORMAL, false, false);
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> {
            event.register(KcIds.id("run"), new RunSky(CLOUDS));
            event.register(KcIds.id("hub"), new RunSky(CLOUDS - 20));
            // The weather is at the wrong height here, just over the treetops, and the air is a little green.
            event.register(KcIds.id("hub_before"), new RunSky(HUB_BEFORE_CLOUDS) {
                @Override
                public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
                    return super.getBrightnessDependentFogColor(color, brightness).multiply(0.82, 0.9, 0.72);
                }
            });
        });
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
