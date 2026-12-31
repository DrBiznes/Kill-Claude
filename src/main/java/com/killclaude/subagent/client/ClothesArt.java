package com.killclaude.subagent.client;

import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.sewing.look.ClothesPart;
import com.killclaude.ranch.sewing.look.Wardrobe;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/** Draws the clothes, which are a few blocks squeezed small ({@link Wardrobe}): Minecraft's own textures need no model. */
final class ClothesArt {
    private ClothesArt() {}

    /** Those that are models: at rest, and while their wearer flies. */
    private static final Map<Clothes, RanchModel> RESTING = new EnumMap<>(Clothes.class), FLYING = new EnumMap<>(Clothes.class);

    /** @param age ticks, for what moves */
    static void worn(PoseStack pose, MultiBufferSource buffers, Clothes piece, ClothesTier tier, @Nullable DyeColor dye, boolean flies, float age, int light) {
        if (!model(pose, buffers, piece, tier, dye, flies, light)) draw(pose, buffers, Wardrobe.worn(piece, tier), dye, age, light);
    }

    /** As in a cupboard: a scarf hangs on its hook. */
    static void hung(PoseStack pose, MultiBufferSource buffers, Clothes piece, ClothesTier tier, @Nullable DyeColor dye, float age, int light) {
        if (!model(pose, buffers, piece, tier, dye, false, light)) draw(pose, buffers, Wardrobe.hung(piece, tier), dye, age, light);
    }

    /** @return whether it is one */
    private static boolean model(PoseStack pose, MultiBufferSource buffers, Clothes piece, ClothesTier tier, @Nullable DyeColor dye, boolean flies, int light) {
        Wardrobe.Model model = Wardrobe.model(piece);
        if (model == null) return false;
        // A hat has nothing it does in flight.
        boolean beats = flies && piece.slot() == Clothes.Slot.BACK;
        int colour = dye == null ? model.colour() : dye.getTextureDiffuseColor();
        (beats ? FLYING : RESTING).computeIfAbsent(piece, p -> new RanchModel(model.name()).blend(2).loop(beats ? "fly" : "idle"))
                .hide(bone -> !bone.equals(tier.id()) && Stream.of(ClothesTier.values()).anyMatch(other -> bone.equals(other.id())))
                .tint(bone -> bone.startsWith("dye_") ? colour : 0).draw(pose, buffers, light, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        return true;
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, List<ClothesPart> parts, @Nullable DyeColor dye, float age, int light) {
        for (ClothesPart part : parts) {
            pose.pushPose();
            pose.mulPose(new Matrix4f().scaling(1 / 16f).mul(part.place(age)));
            RanchToys.box(pose, buffers, part.block(dye), 1, 1, 1, part.glows() ? LightTexture.FULL_BRIGHT : light);
            pose.popPose();
        }
    }
}
