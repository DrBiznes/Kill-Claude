package com.killclaude.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The sky of the run and hub dimensions: an early morning, over a closed sea of clouds (docs/ROOM_KIT.md §2d). */
class RunSky extends DimensionSpecialEffects {
    /** Under every open map and over the foot of their cliffs, so the ground is never seen. */
    private static final float CLOUDS = 62;

    private final CloudSea sea = new CloudSea();

    private RunSky() {
        super(CLOUDS, true, SkyType.NORMAL, false, false);
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> {
            event.register(KcIds.id("run"), new Worlds());
            event.register(KcIds.id("hub"), new RunSky());
            // The same sea on a late afternoon that never ends, with half the warmth taken out of it (docs/HUB.md).
            event.register(KcIds.id("hub_before"), new RunSky() {
                @Override
                public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
                    return super.getBrightnessDependentFogColor(tired(color), brightness);
                }

                @Override
                public float[] getSunriseColor(float timeOfDay, float partialTicks) {
                    return null;
                }
            });
            event.register(KcIds.id("homestead"), new HomeSky(false));
            event.register(KcIds.id("homestead_before"), new HomeSky(true));
        });
    }

    /** Over the run: the early morning, Cold Storage's night and The Cache's green light where those worlds stand. */
    private static final class Worlds extends RunSky {
        private final NightSky night = new NightSky();
        private final SeaLight sea = new SeaLight();

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            if (sea.here()) return sea.fog();
            return night.here() ? night.fog() : super.getBrightnessDependentFogColor(color, brightness);
        }

        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTicks) {
            return night.here() || sea.here() ? null : super.getSunriseColor(timeOfDay, partialTicks);
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
            if (sea.here()) {
                sea.render(modelView, camera.getPosition(), setupFog);
                return true;
            }
            if (!night.here()) return false;
            night.render(ticks + partialTick, modelView, setupFog);
            return true;
        }

        /** No morning clouds there: a glacier closes one world off, a cavern the other. */
        @Override
        public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double camX, double camY, double camZ, Matrix4f modelView, Matrix4f projection) {
            return night.here() || sea.here() || super.renderClouds(level, ticks, partialTick, pose, camX, camY, camZ, modelView, projection);
        }

        @Override
        public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float flicker, float skyLight, int block, int sky, Vector3f colors) {
            if (night.here()) night.light(skyLight, colors);
            else if (sea.here()) sea.light(colors);
        }
    }

    private static Vec3 tired(Vec3 color) {
        double grey = (color.x + color.y + color.z) / 3;
        return color.lerp(new Vec3(grey * 0.8, grey * 0.92, grey), 0.5);
    }

    /** Over the hub's own world: the game's ordinary sky and clouds. What is on the horizon is in {@link FarLand}. */
    private static final class HomeSky extends DimensionSpecialEffects {
        private final boolean before;

        HomeSky(boolean before) {
            // The clouds clear the mountain.
            super(238, true, SkyType.NORMAL, false, false);
            this.before = before;
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return (before ? tired(color) : color).multiply(brightness * 0.94 + 0.06, brightness * 0.94 + 0.06, brightness * 0.91 + 0.09);
        }

        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTicks) {
            return before ? null : super.getSunriseColor(timeOfDay, partialTicks);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }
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
