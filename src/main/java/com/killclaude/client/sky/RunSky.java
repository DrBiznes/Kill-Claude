package com.killclaude.client.sky;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What the game asks a dimension about its sky, for the run and for the hub. The run's answers come from the {@link Scene} of the world the
 * camera is in; its clouds and weather are not drawn from here, see {@link Skies}.
 */
class RunSky extends DimensionSpecialEffects {
    private RunSky() {
        // No height for clouds: neither the game nor Sodium draws its own.
        super(Float.NaN, true, SkyType.NORMAL, false, false);
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> {
            event.register(KcIds.id("run"), new RunSky());
            event.register(KcIds.id("homestead"), new HomeSky(false));
            event.register(KcIds.id("homestead_before"), new HomeSky(true));
        });
    }

    private static Vec3 tired(Vec3 color) {
        double grey = (color.x + color.y + color.z) / 3;
        return color.lerp(new Vec3(grey * 0.8, grey * 0.92, grey), 0.5);
    }

    /** Over the hub's own world: the game's ordinary sky and clouds. What is on the horizon is in {@link com.killclaude.client.FarLand}. */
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

    private static Vec3 eye() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        Scene scene = Skies.here();
        Vec3 own = scene == null ? null : scene.haze(eye());
        return own != null ? own : color.multiply(brightness * 0.94 + 0.06, brightness * 0.94 + 0.06, brightness * 0.91 + 0.09);
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        Scene scene = Skies.here();
        return scene == null || scene.sunrise() ? super.getSunriseColor(timeOfDay, partialTicks) : null;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        Scene scene = Skies.here();
        return scene != null && scene.sky(Skies.frame(camera, modelView, projection), setupFog);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double camX, double camY, double camZ, Matrix4f modelView, Matrix4f projection) {
        return true;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float flicker, float skyLight, int block, int sky, Vector3f colors) {
        Scene scene = Skies.here();
        if (SonarDark.here()) SonarDark.light(block, colors);
        else if (scene != null) scene.light(eye(), skyLight, block, colors);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
