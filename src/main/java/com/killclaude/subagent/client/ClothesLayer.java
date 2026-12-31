package com.killclaude.subagent.client;

import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesCut;
import com.killclaude.subagent.Dressed;
import com.killclaude.subagent.ForkEntity;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The hat, the scarf and what is on the back, on the pet or on what it has turned into, wherever the animation has the bone they sit on. */
final class ClothesLayer<T extends Entity & GeoAnimatable & Dressed> extends GeoRenderLayer<T> {
    /** Where a piece sits, in the model's pixels, and how much bigger it is than on the pet. */
    record Spot(double y, double z, float wide, float high, float deep) {
        static Spot at(double y, double z, float size) {
            return new Spot(y, z, size, size, size);
        }

        /** A scarf round something other than the pet's body: at this height, so far to each side, from its front to its back. */
        static Spot collar(double y, double halfWide, double front, double back, float high) {
            // The scarf as it is drawn: 5 to each side, 7 deep about z 0.5, its middle 3.95 up.
            float deep = (float) ((back - front) / 7);
            return new Spot(y - 3.95 * high, (front + back) / 2 - 0.5 * deep, (float) (halfWide / 5), high, deep);
        }
    }

    /** Which bone it all moves with, and a spot for each piece; null where nothing fits. */
    record Fit(String bone, @Nullable Spot hat, @Nullable Spot scarf, @Nullable Spot back) {}

    private final Function<T, Fit> fit;
    /** Where the body is in this frame. Drawn only after the model, which is still busy with its own buffer. */
    private @Nullable PoseStack.Pose body;

    ClothesLayer(GeoRenderer<T> renderer, Function<T, Fit> fit) {
        super(renderer);
        this.fit = fit;
    }

    /** On the pet itself: round whatever its kind carries. */
    static Fit pet(SubagentEntity pet) {
        // A Fork's copy has no satchel of little ones, so its hat comes down onto the headset.
        double top = pet instanceof ForkEntity ? 12 : top(pet.kind());
        return new Fit("body", Spot.at(top, 0.5, 1), Spot.at(0, 0, 1), Spot.at(0, behind(pet.kind()), 1));
    }

    @Override
    public void renderForBone(PoseStack pose, T pet, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (bone.getName().equals(fit.apply(pet).bone())) body = pose.last().copy();
    }

    @Override
    public void render(PoseStack pose, T pet, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        Clothes hat = pet.hat(), scarf = pet.scarf(), back = pet.back();
        boolean wrapped = pet instanceof SubagentEntity one && one.wrapped();
        if (body == null || wrapped || pet.isInvisible() || hat == null && scarf == null && back == null) return;
        Fit on = fit.apply(pet);
        PoseStack own = new PoseStack();
        own.last().pose().set(body.pose());
        own.last().normal().set(body.normal());
        if (scarf != null && on.scarf() != null) {
            at(own, on.scarf());
            worn(own, buffers, pet, scarf, partialTick, light);
            own.popPose();
        }
        if (back != null && on.back() != null) {
            at(own, on.back());
            worn(own, buffers, pet, back, partialTick, light);
            own.popPose();
        }
        if (hat != null && on.hat() != null) {
            at(own, on.hat());
            worn(own, buffers, pet, hat, partialTick, light);
            own.popPose();
        }
    }

    private static void worn(PoseStack pose, MultiBufferSource buffers, Entity pet, Clothes piece, float partialTick, int light) {
        ClothesCut cut = ((Dressed) pet).cut();
        ClothesArt.worn(pose, buffers, piece, cut.tier(piece.slot()), cut.dye(piece.slot()), pet instanceof SubagentEntity one && one.mode() == SubagentEntity.Mode.FLY, pet.tickCount + partialTick, light);
    }

    private static void at(PoseStack pose, Spot spot) {
        pose.pushPose();
        pose.translate(0, spot.y() / 16, spot.z() / 16);
        pose.scale(spot.wide(), spot.high(), spot.deep());
    }

    /** How far back its back is, with whatever its kind carries there. */
    private static double behind(SubagentKind kind) {
        return switch (kind) {
            case ROCKET -> 9.5;
            case SAWBLADE -> 7;
            default -> 4.4;
        };
    }

    /** On top of whatever its kind has on its head. The Storm takes its own hat off. */
    static double top(SubagentKind kind) {
        return switch (kind) {
            case STORM -> 10;
            case SAWBLADE -> 12;
            case ROCKET, DRAGON -> 13;
            case DELIVERY, PARRY, SEARCH -> 14;
            case FORK -> 16;
            case BLACK_HOLE -> 18;
            case SPROUT -> 27;
        };
    }
}
