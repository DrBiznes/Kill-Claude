package com.killclaude.combat.gun.own.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Drawings of our guns that stay for some ticks and are no entity: a line of light between two walls, a page that unrolls, a web that snaps shut. */
public final class GunVisuals {
    private GunVisuals() {}

    /** Draws it. The pose stands on the place it was added at, not turned; {@code eye} is the camera from there. */
    @FunctionalInterface
    public interface Drawing {
        /** @param age ticks since it was added, with the part of the running one */
        void draw(PoseStack pose, MultiBufferSource buffers, Camera camera, Vec3 eye, float age);
    }

    private static final class Live {
        final Vec3 at;
        final int life;
        final Drawing drawing;
        int age;

        Live(Vec3 at, int life, Drawing drawing) {
            this.at = at;
            this.life = life;
            this.drawing = drawing;
        }
    }

    private static final int MOST = 200;
    private static final List<Live> LIVE = new ArrayList<>();
    private static ClientLevel level;

    /** @param life ticks */
    public static void add(Vec3 at, int life, Drawing drawing) {
        if (LIVE.size() >= MOST) LIVE.removeFirst();
        LIVE.add(new Live(at, life, drawing));
    }

    static void init(IEventBus gameBus) {
        gameBus.addListener((ClientTickEvent.Post event) -> tick());
        gameBus.addListener(GunVisuals::render);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            LIVE.clear();
        }
        if (!mc.isPaused()) LIVE.removeIf(live -> ++live.age >= live.life);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        for (Live live : LIVE) {
            pose.pushPose();
            pose.translate(live.at.x - eye.x, live.at.y - eye.y, live.at.z - eye.z);
            live.drawing.draw(pose, buffers, event.getCamera(), eye.subtract(live.at), live.age + partial);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
