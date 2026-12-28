package com.killclaude.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Draws {@link FarMesh}es with the game's cloud shader, fading into the haze. {@link #behind} is for what no chunk is ever behind;
 * {@link #among} is for what the real blocks stand in.
 */
final class Backdrop {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private final Frame frame;
    private final float scale, fogStart, fogEnd;
    private final boolean behind;

    private Backdrop(Frame frame, float scale, boolean behind) {
        this.frame = frame;
        this.scale = scale;
        this.behind = behind;
        FogRenderer.levelFogColor();
        fogStart = RenderSystem.getShaderFogStart();
        fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderTexture(0, WHITE);
        RenderSystem.setShader(GameRenderer::getRendertypeCloudsShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /**
     * Right after the sky. Its parts hide each other, and the real world hides them all.
     *
     * @param reach the furthest corner of anything in it. Nothing past the far plane is drawn, so all is brought closer and made smaller, which looks the same
     */
    static Backdrop behind(Frame frame, float reach) {
        return new Backdrop(frame, Math.min(1, frame.far() * 0.95f / reach), true);
    }

    /** Between the real blocks, at its true size. */
    static Backdrop among(Frame frame) {
        return new Backdrop(frame, 1, false);
    }

    /** Where the haze begins and where it has taken everything, in blocks. */
    Backdrop haze(float from, float to) {
        RenderSystem.setShaderFogStart(from * scale);
        RenderSystem.setShaderFogEnd(to * scale);
        return this;
    }

    Backdrop tint(double red, double green, double blue, double alpha) {
        RenderSystem.setShaderColor((float) red, (float) green, (float) blue, (float) alpha);
        return this;
    }

    /** @param x where its (0, 0, 0) stands in the world */
    Backdrop draw(VertexBuffer mesh, double x, double y, double z) {
        PoseStack pose = frame.pose();
        pose.scale(scale, scale, scale);
        pose.translate(x - frame.eye().x, y - frame.eye().y, z - frame.eye().z);
        ShaderInstance shader = RenderSystem.getShader();
        mesh.bind();
        if (shader != null) mesh.drawWithShader(pose.last().pose(), frame.projection(), shader);
        VertexBuffer.unbind();
        return this;
    }

    void done() {
        if (behind) RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }
}
