package com.killclaude.client.sky;

import com.killclaude.rooms.content.branches.sled.GradientDescent;
import com.killclaude.rooms.content.branches.sled.SlipperySlope;
import com.killclaude.KcIds;
import com.killclaude.ending.boss.LastTown;
import com.killclaude.ending.road.LongWay;
import com.killclaude.net.KcNetwork;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Lets the {@link Scene} of the world the camera is in draw its part of each picture. All of it hangs on the level's render stages and none on
 * {@code DimensionSpecialEffects.renderClouds} or {@code renderSnowAndRain}, because Sodium and others put their own in place of those.
 */
public final class Skies {
    private Skies() {}

    private static final List<Scene> SCENES = List.of(new TerracesScene(), new SandboxScene(), new ColdScene(), new CacheScene(), new PaperScene(), new FrontierScene(),
            new VoidScene(SlipperySlope.ID, SlipperySlope.ORIGIN, new Vec3(0.09, 0.13, 0.24)), new VoidScene(GradientDescent.ID, GradientDescent.ORIGIN, new Vec3(0.13, 0.08, 0.24)),
            HomewardScene.road(LongWay.ORIGIN.north(470)), HomewardScene.town(LastTown.ORIGIN));
    private static final Scene ELSEWHERE = new OpenScene();

    public static void init(IEventBus modBus) {
        RunSky.init(modBus);
        KcNetwork.onWeather = payload -> Weather.mode = payload.mode();
        KcNetwork.onStormHold = payload -> FrontierScene.held = payload.held();
        // Another world starts with the weather as it comes.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> Weather.mode = Weather.START);
        // Before anything else that is drawn behind the world, such as the island at the end of the road.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (RenderLevelStageEvent event) -> {
            var stage = event.getStage();
            boolean behind = stage == RenderLevelStageEvent.Stage.AFTER_SKY, among = stage == RenderLevelStageEvent.Stage.AFTER_ENTITIES;
            if (!behind && !among && stage != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
            Scene scene = here();
            // Under water there is only water to see.
            if (scene == null || event.getCamera().getFluidInCamera() != FogType.NONE) return;
            Frame frame = frame(event.getCamera(), event.getModelViewMatrix(), event.getProjectionMatrix());
            if (behind) scene.behind(frame);
            else if (among) scene.among(frame);
            else scene.veil(frame);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog event) -> {
            if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) return;
            Scene scene = here();
            float[] reach = scene == null ? null : scene.reach(event.getCamera().getPosition(), event.getFarPlaneDistance());
            if (reach == null) return;
            event.setNearPlaneDistance(reach[0]);
            event.setFarPlaneDistance(reach[1]);
            event.setCanceled(true);
        });
    }

    static Frame frame(Camera camera, Matrix4f modelView, Matrix4f projection) {
        Minecraft mc = Minecraft.getInstance();
        return new Frame(mc.level, camera, camera.getPosition(), modelView, projection, time(), mc.gameRenderer.getDepthFar());
    }

    /** The world's clock, which is the same for a whole party. */
    static double time() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    static double strength(Weather weather) {
        return weather.strength(time());
    }

    static double strengthAt(Weather weather, double time) {
        return weather.strength(time);
    }

    /** Of the world the camera is in, or null outside the run dimension. */
    static @Nullable Scene here() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != KcIds.RUN) return null;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (Scene scene : SCENES) if (scene.place.contains(eye)) return scene;
        return ELSEWHERE;
    }
}
