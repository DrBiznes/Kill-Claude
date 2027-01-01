package com.killclaude.world.locals.client;

import com.killclaude.KcIds;
import com.killclaude.client.SpeechBubble;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import com.killclaude.world.locals.LocalEntity;
import com.killclaude.world.locals.Locals;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Draws the locals: a model for each people, a paint for each of them, and only what they hold. */
public final class LocalClient {
    private LocalClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(Locals.LOCAL.get(), Renderer::new));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LocalClient::onClick);
    }

    /** Our weapons take the right click for themselves, and in a run everybody has one in hand. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null || !(game.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LocalEntity local)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        game.gameMode.interact(game.player, local, InteractionHand.MAIN_HAND);
    }

    private static final class Model extends GeoModel<LocalEntity> {
        private static final ResourceLocation[] SHAPES = new ResourceLocation[Folk.values().length], MOVES = new ResourceLocation[SHAPES.length];
        private static final ResourceLocation LINT = KcIds.id("textures/entity/drifter_4.png");
        private static final ResourceLocation[][] PAINTS = new ResourceLocation[SHAPES.length][Folk.PAINTS];

        static {
            for (Folk folk : Folk.values()) {
                int i = folk.ordinal();
                SHAPES[i] = KcIds.id("geo/entity/" + folk.id() + ".geo.json");
                MOVES[i] = KcIds.id("animations/entity/" + folk.id() + ".animation.json");
                for (int paint = 1; paint <= Folk.PAINTS; paint++) PAINTS[i][paint - 1] = KcIds.id("textures/entity/" + folk.id() + "_" + paint + ".png");
            }
        }

        @Override
        public ResourceLocation getModelResource(LocalEntity local) {
            return SHAPES[local.folk().ordinal()];
        }

        @Override
        public ResourceLocation getTextureResource(LocalEntity local) {
            // The gang are made of lint.
            if (local.folk() == Folk.DRIFTER && local.dress() >= 4) return LINT;
            return PAINTS[local.folk().ordinal()][(local.paint() - 1) % Folk.PAINTS];
        }

        @Override
        public ResourceLocation getAnimationResource(LocalEntity local) {
            return MOVES[local.folk().ordinal()];
        }
    }

    private static final class Renderer extends GeoEntityRenderer<LocalEntity> {
        Renderer(EntityRendererProvider.Context context) {
            super(context, new Model());
            shadowRadius = 0.4f;
        }

        /** Cut out, so that a people can have holes in it. */
        @Override
        public RenderType getRenderType(LocalEntity local, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
            return RenderType.entityCutoutNoCull(texture);
        }

        @Override
        public void preRender(PoseStack pose, LocalEntity local, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
                boolean isReRender, float partialTick, int light, int overlay, int colour) {
            super.preRender(pose, local, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
            // The model is shared, so every bone is set for every one of them.
            for (Act act : Act.values()) {
                boolean hidden = act != local.act() || local.mood() != LocalEntity.Mood.USUAL;
                if (!act.holds.isEmpty()) for (String held : act.holds.split(",")) model.getBone(held).ifPresent(bone -> bone.setHidden(hidden));
            }
            model.getBone("apron").ifPresent(bone -> bone.setHidden(!local.keeper()));
            // A Dog-Ear reads what it is made of. A Drifter needs the book.
            model.getBone("hold_book").ifPresent(bone -> bone.setHidden(local.act() != Act.READ || local.mood() != LocalEntity.Mood.USUAL));
            if (local.folk() == Folk.DRIFTER) for (int hat = 0; hat < Folk.HATS.size(); hat++) {
                boolean worn = hat == local.dress();
                model.getBone("hat_" + Folk.HATS.get(hat)).ifPresent(bone -> bone.setHidden(!worn));
            }
        }

        /** The bubble takes the name tag's place while they talk, and nobody calls out while they hide. */
        @Override
        public boolean shouldShowName(LocalEntity local) {
            return !local.talking() && !SpeechBubble.hidesName(local) && local.mood() != LocalEntity.Mood.HIDING && super.shouldShowName(local) && entityRenderDispatcher.distanceToSqr(local) < 10 * 10;
        }

        @Override
        public void render(LocalEntity local, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(local, yaw, partialTick, pose, buffers, light);
            SpeechBubble.draw(local, 1.35, local.says().getString(), SpeechBubble.Look.LOCAL, local.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
        }
    }
}
