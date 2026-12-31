package com.killclaude.world.miniature.client;

import com.killclaude.KcIds;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.world.miniature.ShownWorld;
import com.killclaude.world.miniature.client.WorldTableRenderer.Piece;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

/**
 * The next world on the Keeper's pedestal (docs/CAMERA.md §4d), the workshop's own model of it: finished if the player at this computer
 * has beaten that world, so two of a party may see different ones. A world without a model is under the workshop's sheet.
 */
public final class ShownWorldRenderer extends EntityRenderer<ShownWorld> {
    private static final ResourceLocation PEDESTAL = KcIds.id("world_pedestal");
    /** In ticks, by the Keeper's {@code unpack}: they set the pedestal down, and then present the model on it. */
    private static final int PEDESTAL_FROM = 7, PEDESTAL_UP = 17, MODEL_FROM = 16, MODEL_UP = 34;

    /** Each with a clock of its own. */
    private static final class Pieces {
        final Piece pedestal = new Piece(), world = new Piece();
    }

    private final Map<ShownWorld, Pieces> pieces = new WeakHashMap<>();
    private final Map<ResourceLocation, GeoObjectRenderer<Piece>> models = new HashMap<>();

    private ShownWorldRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ShownWorld.TYPE.get(), ShownWorldRenderer::new));
    }

    @Override
    public void render(ShownWorld shown, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Pieces now = pieces.computeIfAbsent(shown, s -> new Pieces());
        float age = shown.tickCount + partial, up = grown((age - PEDESTAL_FROM) / (PEDESTAL_UP - PEDESTAL_FROM)), out = grown((age - MODEL_FROM) / (MODEL_UP - MODEL_FROM));
        if (up > 0 && there("geo", PEDESTAL, ".geo.json")) {
            now.pedestal.plays = there("animations", PEDESTAL, ".animation.json") ? WorldTableRenderer.IDLE : null;
            pose.pushPose();
            pose.mulPose(shown.pedestal());
            pose.scale(up, up, up);
            draw(PEDESTAL, now.pedestal, pose, buffers, light, partial);
            pose.popPose();
        }
        if (out > 0) {
            ResourceLocation model = KcIds.id("world_" + shown.world());
            boolean made = !shown.world().isEmpty() && there("geo", model, ".geo.json");
            now.world.plays = !made || MyProfile.get(Worlds.PART).hasBeaten(shown.world()) ? WorldTableRenderer.IDLE : WorldTableRenderer.UNFINISHED;
            pose.pushPose();
            pose.mulPose(shown.onPedestal(out));
            draw(made ? model : WorldTableRenderer.SHEET, now.world, pose, buffers, light, partial);
            pose.popPose();
        }
        super.render(shown, yaw, partial, pose, buffers, light);
    }

    /** From nothing at 0 to all of it at 1, a little too far and back. */
    private static float grown(float t) {
        if (t <= 0 || t >= 1) return t <= 0 ? 0 : 1;
        float back = t - 1;
        return 1 + 2.2f * back * back * back + 1.2f * back * back;
    }

    private void draw(ResourceLocation model, Piece piece, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        pose.pushPose();
        // The library puts an object in the middle of a block, a little above its floor.
        pose.translate(-0.5, -0.51, -0.5);
        models.computeIfAbsent(model, WorldTableRenderer::model).render(pose, piece, buffers, null, null, light, partial);
        pose.popPose();
    }

    /** Asked every frame, and answered by a map lookup. */
    private static boolean there(String folder, ResourceLocation model, String end) {
        return Minecraft.getInstance().getResourceManager().getResource(model.withPath(path -> folder + "/block/" + path + end)).isPresent();
    }

    @Override
    public ResourceLocation getTextureLocation(ShownWorld shown) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
