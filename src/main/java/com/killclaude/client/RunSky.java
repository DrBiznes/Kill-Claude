package com.killclaude.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;

/** The sky of the run dimension: an early morning, over a closed sea of clouds (docs/ROOM_KIT.md §2d). */
final class RunSky extends DimensionSpecialEffects {
    /** Under every open map and over the foot of their cliffs, so the ground is never seen. */
    private static final float CLOUDS = 62;

    private final CloudSea sea = new CloudSea();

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
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double camX, double camY, double camZ, Matrix4f modelView, Matrix4f projection) {
        sea.render(CLOUDS, ticks + partialTick, pose, camX, camY, camZ, modelView, projection, level.getCloudColor(partialTick));
        return true;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
