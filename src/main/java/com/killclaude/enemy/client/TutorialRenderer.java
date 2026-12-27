package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.enemy.boss.TutorialEntity.Lesson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The Tutorial: the handle and the coupling show only in the lesson that uses them, and its lamps go out one by one. */
public class TutorialRenderer extends BossRenderer<TutorialEntity> {
    private static final float SCREEN_SCALE = 0.075f;
    private static final int SCREEN = 0xFF17201F, SCREEN_EDGE = 0xFFE8DFCB, SCREEN_TEXT = 0xFF7DF0D0;

    public TutorialRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, TutorialEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        boolean whole = animatable.piecesLost() < 3;
        hide(model, "handle", !whole || animatable.lesson() != Lesson.SIGHT);
        hide(model, "coupling", !whole || animatable.lesson() != Lesson.COUPLING);
        for (int i = 1; i <= 3; i++) hide(model, "lamp_" + i, !whole || i <= animatable.lampsOut());
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    /** What its screen says, big enough to read from anywhere on the floor. */
    @Override
    public void render(TutorialEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        TutorialEntity.Order says = boss.says();
        if (says == null && !boss.saysNothing()) return;
        Font font = getFont();
        Component text = says == null ? Component.literal("   ") : Component.translatable("killclaude.boss.tutorial.order." + says.name().toLowerCase(Locale.ROOT));
        int half = font.width(text) / 2 + 5;
        pose.pushPose();
        // Before its belly from wherever you look, so it is never off the screen while you look at it. A blank one is over its head: its body is what counts then.
        Vec3 to = entityRenderDispatcher.camera.getPosition().subtract(boss.getPosition(partialTick)).multiply(1, 0, 1).normalize().scale(says == null ? 0 : 2.6);
        pose.translate(to.x, says == null ? 6.5 : 2.6, to.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(SCREEN_SCALE, -SCREEN_SCALE, SCREEN_SCALE);
        VertexConsumer box = buffers.getBuffer(RenderType.textBackground());
        rect(box, pose, half + 1.5f, 8.5f, 0, SCREEN_EDGE);
        rect(box, pose, half, 7, 0.1f, SCREEN);
        pose.translate(0, 0, 0.3f);
        font.drawInBatch(text, -font.width(text) / 2f, -3.5f, SCREEN_TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void rect(VertexConsumer box, PoseStack pose, float w, float h, float z, int colour) {
        for (float[] p : new float[][] {{-w, -h}, {-w, h}, {w, h}, {w, -h}}) box.addVertex(pose.last(), p[0], p[1], z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
    }

    private static void hide(BakedGeoModel model, String bone, boolean hidden) {
        model.getBone(bone).ifPresent(b -> b.setHidden(hidden));
    }
}
