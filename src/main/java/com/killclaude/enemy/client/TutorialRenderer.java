package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.TutorialEntity;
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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The Tutorial: its screen, and the lights on its head, which are what you hit: big, orange-white and beating until they are out. */
public class TutorialRenderer extends BossRenderer<TutorialEntity> {
    private static final float SCREEN_SCALE = 0.075f;
    private static final int SCREEN = 0xFF17201F, SCREEN_EDGE = 0xFFE8DFCB, SCREEN_TEXT = 0xFF7DF0D0;

    public TutorialRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
        addRenderLayer(new Lights(this));
    }

    private static final Component CUE = Component.translatable("killclaude.boss.tutorial.cue.lights");
    private static final int HOT = 0xFFF3D6, ORANGE = 0xFF8A1E;

    /** Whether there is a light to hit just now. */
    private static boolean burns(TutorialEntity boss) {
        return boss.piecesLost() < 3 && boss.lampsOut() < TutorialEntity.LAMPS && switch (boss.getEnemyState()) {
            case MOVE, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /**
     * Round each lamp that still burns: a white-hot middle, an orange glow that beats, and a thin beam straight up, so that it is
     * seen from the floor and from behind (james: "a more better glowing hit point"). In the lamp's own place, so it goes where the head goes.
     */
    private static final class Lights extends GeoRenderLayer<TutorialEntity> {
        Lights(TutorialRenderer renderer) {
            super(renderer);
        }

        @Override
        public void renderForBone(PoseStack pose, TutorialEntity boss, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
            String name = bone.getName();
            if (!name.startsWith("lamp_") || bone.getCubes().isEmpty() || !burns(boss)) return;
            int number = name.charAt(name.length() - 1) - '0';
            if (number <= boss.lampsOut()) return;
            float x = 0, y = 0, z = 0;
            int count = 0;
            for (GeoQuad quad : bone.getCubes().getFirst().quads()) {
                if (quad == null) continue;
                for (GeoVertex vertex : quad.vertices()) {
                    x += vertex.position().x();
                    y += vertex.position().y();
                    z += vertex.position().z();
                    count++;
                }
            }
            if (count == 0) return;
            x /= count;
            y /= count;
            z /= count;
            float beat = 0.5f + 0.5f * Mth.sin((boss.tickCount + partialTick) * 0.45f + number * 2.1f);
            VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
            cube(glow, pose, x, y, z, 0.36f, HOT, 255);
            cube(glow, pose, x, y, z, 0.5f + 0.1f * beat, ORANGE, 110 + (int) (60 * beat));
            cube(glow, pose, x, y, z, 0.78f + 0.16f * beat, ORANGE, 38);
            KcRenderTypes.box(glow, pose.last(), x - 0.07f, y, z - 0.07f, x + 0.07f, y + 3.2f, z + 0.07f, HOT, 60 + (int) (40 * beat));
        }

        private static void cube(VertexConsumer out, PoseStack pose, float x, float y, float z, float half, int rgb, int alpha) {
            KcRenderTypes.box(out, pose.last(), x - half, y - half, z - half, x + half, y + half, z + half, rgb, alpha);
        }
    }

    @Override
    public void preRender(PoseStack poseStack, TutorialEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        boolean whole = animatable.piecesLost() < 3;
        // From when it repeated the branches' lessons. Nothing uses them.
        hide(model, "handle", true);
        hide(model, "coupling", true);
        for (int i = 1; i <= 3; i++) hide(model, "lamp_" + i, !whole || i <= animatable.lampsOut());
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    /** What its screen says, big enough to read from anywhere on the floor. */
    @Override
    public void render(TutorialEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        TutorialEntity.Order says = boss.says();
        if (burns(boss)) Cues.words(CUE, true, boss.tickCount + partialTick, says == null && boss.saysNothing() ? 8.6 : 7.4, pose, buffers, entityRenderDispatcher, getFont());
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
