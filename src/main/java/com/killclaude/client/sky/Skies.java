package com.killclaude.client.sky;

import com.killclaude.rooms.content.cold_storage.hidden.sled.GradientDescent;
import com.killclaude.rooms.content.cold_storage.hidden.sled.SlipperySlope;
import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.boss.LastTown;
import com.killclaude.rooms.content.parked.ending.road.LongWay;
import com.killclaude.net.KcNetwork;
import java.util.List;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Lets the {@link Scene} of the world the camera is in draw its part of each picture. All of it hangs on the level's render stages and none on
 * {@code DimensionSpecialEffects.renderClouds}, because Sodium and others put their own in place of that.
 *
 * <p>What falls from the sky is not ours: each world says how hard the game's own weather comes down ({@link Scene#rain}), and the game and Particle Rain
 * draw it. In our dimensions that is all the game's weather does. It never comes from the save's own sky, and never changes the light or the haze.
 */
public final class Skies {
    private Skies() {}

    private static final List<Scene> SCENES = List.of(new TerracesScene(), new SandboxScene(), new ColdScene(), new DeepScene(), new PaperScene(), new FrontierScene(),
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
            // From the entities on, the game has the camera's turn in its own matrix already. Ours bring it along, so without this it would be in twice:
            // storm, beam and dust would swing round with every look.
            Matrix4fStack own = RenderSystem.getModelViewStack();
            own.pushMatrix();
            own.identity();
            RenderSystem.applyModelViewMatrix();
            try {
                if (behind) scene.behind(frame);
                else if (among) scene.among(frame);
                else scene.veil(frame);
            } finally {
                own.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (RenderLevelStageEvent event) -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) HubNight.draw(event);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> weather());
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

    /** How the light, the sky's colour and the haze see the weather in a level of ours: there is none. We colour those ourselves. */
    public static float seen(Level level, float real) {
        return KcIds.ours(level) ? 0 : real;
    }

    /** Every tick: the game's weather is what the world the camera is in has, and clear everywhere else of ours. */
    private static void weather() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !KcIds.ours(level)) return;
        Scene scene = here();
        float rain = scene == null ? 0 : scene.rain(), thunder = scene == null ? 0 : scene.thunder();
        level.setRainLevel(rain);
        level.setThunderLevel(thunder);
        level.getLevelData().setRaining(rain > 0);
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
