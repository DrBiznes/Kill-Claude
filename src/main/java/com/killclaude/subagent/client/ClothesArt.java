package com.killclaude.subagent.client;

import com.killclaude.ranch.sewing.look.ClothesPart;
import com.killclaude.ranch.sewing.look.Wardrobe;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/** Draws the clothes, which are a few blocks squeezed small ({@link Wardrobe}): Minecraft's own textures need no model. */
final class ClothesArt {
    private ClothesArt() {}

    /** @param age ticks, for what moves */
    static void worn(PoseStack pose, MultiBufferSource buffers, Clothes piece, ClothesTier tier, @Nullable DyeColor dye, float age, int light) {
        draw(pose, buffers, Wardrobe.worn(piece, tier), dye, age, light);
    }

    /** As in a cupboard: a scarf hangs on its hook. */
    static void hung(PoseStack pose, MultiBufferSource buffers, Clothes piece, ClothesTier tier, @Nullable DyeColor dye, float age, int light) {
        draw(pose, buffers, Wardrobe.hung(piece, tier), dye, age, light);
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
