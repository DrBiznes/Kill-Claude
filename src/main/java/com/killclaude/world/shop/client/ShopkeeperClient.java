package com.killclaude.world.shop.client;

import com.killclaude.KcIds;
import com.killclaude.client.SpeechBubble;
import com.killclaude.world.shop.Mood;
import com.killclaude.world.shop.PokePayload;
import com.killclaude.world.shop.ShopkeeperEntity;
import com.killclaude.world.shop.Shopkeepers;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Draws the shopkeepers: vanilla's player model, a skin for each stage (art/scripts/shopkeeper_skins.py), what their arms do and what they say. */
public final class ShopkeeperClient {
    private ShopkeeperClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(Shopkeepers.SHOPKEEPER.get(), Renderer::new));
        // Our weapons take the click for themselves, so hitting him needs its own word to the server. The weapon still swings.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (InputEvent.InteractionKeyMappingTriggered event) -> {
            if (event.isAttack() && Minecraft.getInstance().hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof ShopkeeperEntity keeper)
                PacketDistributor.sendToServer(new PokePayload(keeper.getId()));
        });
    }

    private static final Map<String, ResourceLocation> SKINS = new HashMap<>();

    private static final class Renderer extends HumanoidMobRenderer<ShopkeeperEntity, PlayerModel<ShopkeeperEntity>> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Body(ctx), 0.5f);
        }

        @Override
        public ResourceLocation getTextureLocation(ShopkeeperEntity entity) {
            return SKINS.computeIfAbsent(entity.skin(), name -> KcIds.id("textures/entity/shopkeeper/" + name + ".png"));
        }

        @Override
        protected void scale(ShopkeeperEntity entity, PoseStack pose, float partialTick) {
            pose.scale(0.9375f, 0.9375f, 0.9375f);
            if (entity.mood() == Mood.CHEER && Body.number(entity) < 4) pose.translate(0, -0.22 * Math.abs(Mth.sin((entity.moodFor() + partialTick) * 0.42f)), 0);
        }

        /** The bubble takes the name tag's place while he talks. */
        @Override
        protected boolean shouldShowName(ShopkeeperEntity entity) {
            return entity.says().getString().isEmpty() && super.shouldShowName(entity) && entityRenderDispatcher.distanceToSqr(entity) < 16 * 16;
        }

        @Override
        public void render(ShopkeeperEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(entity, yaw, partialTick, pose, buffers, light);
            SpeechBubble.draw(entity, entity.getBbHeight(), entity.says().getString(), SpeechBubble.Look.face(getTextureLocation(entity)), entity.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
        }
    }

    private static final class Body extends PlayerModel<ShopkeeperEntity> {
        Body(EntityRendererProvider.Context ctx) {
            super(ctx.bakeLayer(ModelLayers.PLAYER), false);
        }

        /** The stage, from 1, as the skin's name has it: the client knows nothing else of it. */
        static int number(ShopkeeperEntity entity) {
            String skin = entity.skin();
            char last = skin.isEmpty() ? '1' : skin.charAt(skin.length() - 1);
            return last >= '1' && last <= '4' ? last - '0' : 1;
        }

        @Override
        public void setupAnim(ShopkeeperEntity entity, float swing, float swingAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, swingAmount, age, headYaw, headPitch);
            int stage = number(entity);
            float t = entity.moodFor() + Mth.frac(age);
            // A machine moves in steps.
            if (stage == 3) t = Mth.floor(t / 5) * 5;
            head.zRot = body.xRot = 0;
            stand(stage);
            Mood mood = entity.mood();
            // In and out, so that no arm jumps.
            float in = stage == 3 ? 1 : Mth.clamp(Math.min(t, mood.ticks - t) / 5f, 0, 1);
            switch (mood) {
                case WAVE -> {
                    if (stage == 4) arm(true, in, -0.7f, 0, 0.9f); // one hand, for a moment
                    else arm(true, in, 0, 0, 2.55f + 0.35f * Mth.sin(t * 0.55f));
                    // The second one's other arm joins in, late.
                    if (stage == 2 && t > 12) arm(false, in, 0, 0, -1.2f - 0.4f * Mth.sin(t * 0.4f));
                }
                case CHEER -> {
                    if (stage == 4) arm(true, in, -1.45f, -0.2f, 0);
                    else {
                        arm(true, in, 0, 0, 2.6f + 0.2f * Mth.sin(t * 0.8f));
                        arm(false, in, 0, 0, stage == 3 ? -1.57f : -2.6f - 0.2f * Mth.sin(t * 0.8f));
                    }
                }
                case SHRUG -> {
                    arm(true, in, -0.7f, 0, 0.75f);
                    arm(false, in, -0.7f, 0, -0.75f);
                    head.zRot = 0.22f * in;
                }
                case POINT -> arm(true, in, -1.35f + head.xRot * 0.6f, head.yRot, 0);
                case FLINCH -> {
                    arm(true, in, -2.2f, -0.45f, 0);
                    arm(false, in, -2.2f, 0.45f, 0);
                    head.xRot += 0.35f * in;
                    head.zRot = 0.08f * Mth.sin(t * 1.8f) * in;
                }
                default -> {}
            }
            hat.copyFrom(head);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }

        /** How he stands when nothing happens: hands on the counter, and less and less like it. */
        private void stand(int stage) {
            switch (stage) {
                case 1 -> {
                    rightArm.xRot = leftArm.xRot = -0.62f;
                    rightArm.yRot = -0.12f;
                    leftArm.yRot = 0.12f;
                }
                case 2 -> {
                    rightArm.xRot = -0.62f;
                    leftArm.xRot = 0.15f;
                    head.zRot = 0.13f;
                }
                case 3 -> {
                    rightArm.xRot = leftArm.xRot = 0;
                    rightArm.zRot = 0.06f;
                    leftArm.zRot = -0.06f;
                }
                default -> { // arms crossed
                    rightArm.xRot = -0.95f;
                    leftArm.xRot = -0.85f;
                    rightArm.yRot = -0.75f;
                    leftArm.yRot = 0.75f;
                    head.zRot = -0.1f;
                }
            }
        }

        private void arm(boolean right, float in, float x, float y, float z) {
            var arm = right ? rightArm : leftArm;
            arm.xRot = Mth.lerp(in, arm.xRot, x);
            arm.yRot = Mth.lerp(in, arm.yRot, y);
            arm.zRot = Mth.lerp(in, arm.zRot, z);
        }
    }
}
