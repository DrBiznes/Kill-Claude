package com.killclaude.client.sky;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

/** The hub by night (docs/HUB.md §5b): the lighthouse's beam goes round over the island. It comes on as the sun goes down and fades with the morning. */
final class HubNight {
    private HubNight() {}

    private static final double BEAM = 230;

    static void draw(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != KcIds.HOMESTEAD && level.dimension() != KcIds.HOMESTEAD_BEFORE || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        // The game's own measure of daylight: 1 by day, 0.2 in the dead of night.
        double bright = Mth.clamp((0.8 - level.getSkyDarken(event.getPartialTick().getGameTimeDeltaPartialTick(false))) / 0.4, 0, 1);
        if (bright <= 0) return;
        Matrix4fStack own = RenderSystem.getModelViewStack();
        own.pushMatrix();
        own.identity();
        RenderSystem.applyModelViewMatrix();
        try {
            Beam.draw(Skies.frame(event.getCamera(), event.getModelViewMatrix(), event.getProjectionMatrix()), HubLighthouse.LAMP, BEAM, bright);
        } finally {
            own.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }
}
