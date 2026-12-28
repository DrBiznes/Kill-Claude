package com.killclaude.world.hub.people.client;

import com.killclaude.KillClaude;
import com.killclaude.world.hub.people.ResidentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * What tells the hub's people apart from afar: a hat, goggles, a pencil behind the ear. Each is a few boxes on the head, all with
 * one cloth texture (art/scripts/hub_people_art.py) that takes the box's color. In the first hub they are put on crooked.
 */
final class Hats extends RenderLayer<ResidentEntity, PlayerModel<ResidentEntity>> {
    private static final ResourceLocation CLOTH = ResourceLocation.fromNamespaceAndPath(KillClaude.MODID, "textures/entity/claude/hat_cloth.png");
    private static final int STRAW = 0xE0BE72, GOLD = 0xD4A452, NAVY = 0x3A4E80, WHITE = 0xF2F0EA, YELLOW = 0xE8BA40, INK = 0x3A2C28, PENCIL = 0xE8B030;

    /** In the head's own space, sixteenths of a block: the chin is at y 0, the top of the head at -8, the face at z -4. */
    private record Box(float x, float y, float z, float w, float h, float d, int color) {}

    private static final Map<String, List<Box>> LOOKS = Map.ofEntries(
            Map.entry("postmaster", List.of(new Box(-4, -5.4f, -7, 8, 1, 3, NAVY), new Box(-1, -7.4f, -5, 2, 2, 1, GOLD))),
            // A cap with a wing on each side: he is the only one of them who flies.
            Map.entry("mailman", List.of(new Box(-4.5f, -9.6f, -4.5f, 9, 3, 9, 0xD97757), new Box(-4, -7.4f, -7.4f, 8, 1, 3, INK), new Box(-1, -9, -5, 2, 2, 1, WHITE),
                    new Box(-5.6f, -10.4f, -1, 1, 3, 5, WHITE), new Box(4.6f, -10.4f, -1, 1, 3, 5, WHITE))),
            Map.entry("greeter", List.of(new Box(-5, -9.6f, -5, 10, 2, 10, WHITE), new Box(-4, -6.4f, -7, 8, 1, 3, 0x405874), new Box(-1, -8.8f, -5.6f, 2, 2, 1, 0xD97757))),
            Map.entry("scorekeeper", List.of(new Box(-4, -6.4f, -7.5f, 8, 1, 4, 0x546842), new Box(4.1f, -5, -5, 1, 1, 7, PENCIL))),
            Map.entry("haiku45", List.of(new Box(-1.6f, -6.8f, 4.2f, 1, 4, 1, 0xD65C4C), new Box(0.6f, -6.8f, 4.2f, 1, 6, 1, 0xD65C4C))),
            Map.entry("sonnet5", List.of(new Box(-5.4f, -9.4f, -4.6f, 10, 2, 10, 0x30685C), new Box(3.2f, -14, 0, 1, 6, 2, WHITE))),
            Map.entry("rancher", List.of(new Box(-7, -5.6f, -7, 14, 1, 14, STRAW), new Box(-4.6f, -9.4f, -4.6f, 9.2f, 4, 9.2f, STRAW))),
            Map.entry("lighthouse_keeper", List.of(new Box(-5.4f, -6.4f, -6, 10.8f, 1, 14, YELLOW), new Box(-4.6f, -9.4f, -4.6f, 9.2f, 3, 9.2f, YELLOW))),
            Map.entry("baker", List.of(new Box(-4.4f, -9.6f, -4.4f, 8.8f, 3, 8.8f, WHITE), new Box(-5.2f, -13.4f, -5.2f, 10.4f, 4, 10.4f, WHITE))),
            Map.entry("gardener", List.of(new Box(-7, -7.6f, -7, 14, 1, 14, STRAW), new Box(-4.5f, -10.4f, -4.5f, 9, 3, 9, STRAW), new Box(2, -10, -5.4f, 2, 2, 1, 0xD0483C))),
            Map.entry("stargazer", List.of(new Box(-6, -8.4f, -6, 12, 1, 12, 0x3C3A78), new Box(-4, -12.2f, -4, 8, 4, 8, 0x3C3A78), new Box(-2.5f, -15.2f, -2, 5, 3, 5, 0x3C3A78), new Box(-1, -18, 0.4f, 2, 3, 2, 0x3C3A78), new Box(-1, -11.4f, -4.6f, 2, 2, 1, 0xF4DC78))),
            Map.entry("fisher", List.of(new Box(-5.6f, -6.6f, -5.6f, 11.2f, 1, 11.2f, 0x7C8258), new Box(-4.5f, -9.4f, -4.5f, 9, 3, 9, 0x7C8258), new Box(2, -8.8f, -5.2f, 1, 2, 1, GOLD))),
            Map.entry("librarian", List.of(new Box(-2, -10.6f, 1, 4, 3, 4, INK), new Box(-4, -9.8f, 2.6f, 8, 1, 1, PENCIL))),
            Map.entry("curator", List.of(new Box(-3, -2.8f, -5, 6, 1, 1, INK), new Box(-4, -3.6f, -5, 1, 1, 1, INK), new Box(3, -3.6f, -5, 1, 1, 1, INK))),
            Map.entry("tinkerer", List.of(new Box(-4.3f, -7.4f, -4.3f, 8.6f, 1, 8.6f, 0x5C4033), new Box(-3.2f, -8, -5.4f, 2.6f, 2.4f, 1.2f, 0x8CD0D8), new Box(0.6f, -8, -5.4f, 2.6f, 2.4f, 1.2f, 0x8CD0D8))),
            Map.entry("storekeeper", List.of(new Box(4.1f, -5, -5, 1, 1, 7, PENCIL), new Box(-4.4f, -8.8f, -4.4f, 8.8f, 2, 8.8f, 0x486858))),
            Map.entry("sonnet_35", List.of(new Box(-4.4f, -9.4f, -4.4f, 8.8f, 2.4f, 8.8f, 0x9A9A9A), new Box(-4.4f, -11.2f, -4.4f, 2, 2, 8.8f, 0x9A9A9A), new Box(2.4f, -11.2f, -4.4f, 2, 2, 8.8f, 0x9A9A9A), new Box(-1, -11.2f, -4.4f, 2, 2, 2, 0x9A9A9A))),
            Map.entry("claudius", List.of(new Box(-6, -8.6f, -6, 12, 1, 12, 0x2E3038), new Box(-4, -14.4f, -4, 8, 6, 8, 0x2E3038), new Box(-4.2f, -10, -4.2f, 8.4f, 1.4f, 8.4f, 0xD97757))));

    private record Piece(ModelPart part, int color) {}

    private static final Map<String, List<Piece>> MADE = new HashMap<>();

    Hats(RenderLayerParent<ResidentEntity, PlayerModel<ResidentEntity>> parent) {
        super(parent);
    }

    /** How far it reaches over the head, in blocks, so that a name stays clear of it. */
    static double height(ResidentEntity entity) {
        return Math.max(0, LOOKS.getOrDefault(id(entity), List.of()).stream().mapToDouble(b -> -8 - b.y()).max().orElse(0)) / 16;
    }

    private static String id(ResidentEntity entity) {
        return entity.skin().replace("_off", "");
    }

    private static List<Piece> make(List<Box> boxes) {
        return boxes.stream().map(b -> {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d()), PartPose.ZERO);
            return new Piece(LayerDefinition.create(mesh, 64, 32).bakeRoot(), 0xFF000000 | b.color());
        }).toList();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, ResidentEntity entity, float swing, float swingAmount, float partialTick, float age, float headYaw, float headPitch) {
        String id = id(entity);
        List<Box> look = LOOKS.get(id);
        if (look == null || entity.isInvisible()) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        if (entity.skin().endsWith("_off") && !id.equals("curator")) pose.mulPose(Axis.ZP.rotation(0.12f));
        VertexConsumer cloth = buffers.getBuffer(RenderType.entityCutoutNoCull(CLOTH));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        for (Piece piece : MADE.computeIfAbsent(id, k -> make(look))) piece.part().render(pose, cloth, light, overlay, piece.color());
        pose.popPose();
    }
}
