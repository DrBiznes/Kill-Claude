package com.killclaude.motion.client.emf;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.zigythebird.playeranim.animation.PlayerAnimManager;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.parts.EMFModelPartVanilla;

/**
 * Our moves on a body that a resource pack animates through Entity Model Features (docs/MOTION.md §4). The pack moves every part after
 * Player Animation Library has, so our moves are laid over it once more, starting from where the pack put the body: what a move doesn't
 * name goes on as the pack has it, and a fade goes from its pose into ours.
 */
public final class EmfBody extends EMFAnimationApi.EMFAnimationHook {
    private EmfBody() {}

    private record Limb(PlayerAnimBone bone, String part, String layer) {}

    private static final Limb RIGHT_ARM = new Limb(new PlayerAnimBone("right_arm"), "right_arm", "right_sleeve"), LEFT_ARM = new Limb(new PlayerAnimBone("left_arm"), "left_arm", "left_sleeve");
    private static final Limb[] LIMBS = {new Limb(new PlayerAnimBone("head"), "head", "headwear"), new Limb(new PlayerAnimBone("torso"), "body", "jacket"), RIGHT_ARM, LEFT_ARM,
            new Limb(new PlayerAnimBone("right_leg"), "right_leg", "right_pants"), new Limb(new PlayerAnimBone("left_leg"), "left_leg", "left_pants")};

    /** How a gun is held: Iron's Arms has set it before the pack animates. */
    private PartPose aimRight, aimLeft;

    public static void register() {
        try {
            EMFAnimationApi.registerAnimationHook(new EmfBody());
        } catch (Exception e) {
            KillClaude.LOGGER.error("Entity Model Features took no animation hook: our moves won't show under a player pack", e);
        }
    }

    private static AbstractClientPlayer player(EMFAnimationApi.EMFAnimationHook.AnimationContext context) {
        EMFEntityRenderState state = context.activeState();
        return state != null && !state.isFirstPersonHand() && state.emfEntity() instanceof AbstractClientPlayer player ? player : null;
    }

    @Override
    public boolean onAnimationStart(AnimationContext context, boolean cancelled) {
        AbstractClientPlayer player = player(context);
        aimRight = aimLeft = null;
        if (player != null && GunKit.isGun(player.getMainHandItem())) {
            Map<String, EMFModelPartVanilla> parts = context.animatingModelRoot().getAllVanillaPartsByNameEMF();
            if (parts.get(RIGHT_ARM.part) != null) aimRight = parts.get(RIGHT_ARM.part).storePose();
            if (parts.get(LEFT_ARM.part) != null) aimLeft = parts.get(LEFT_ARM.part).storePose();
        }
        return true;
    }

    @Override
    public void onAnimationEnd(AnimationContext context, boolean cancelled) {
        AbstractClientPlayer player = player(context);
        if (player == null || context.error() != null) return;
        Map<String, EMFModelPartVanilla> parts = context.animatingModelRoot().getAllVanillaPartsByNameEMF();
        aim(parts, RIGHT_ARM, aimRight);
        aim(parts, LEFT_ARM, aimLeft);
        PlayerAnimManager moves = PlayerAnimationAccess.getPlayerAnimManager(player);
        if (!moves.isActive()) return;
        for (Limb limb : LIMBS) {
            ModelPart part = parts.get(limb.part);
            if (part == null) continue;
            RenderUtil.copyVanillaPart(part, limb.bone);
            RenderUtil.translatePartToBone(part, moves.get3DTransform(limb.bone), part.getInitialPose());
            follow(parts, limb, part);
        }
    }

    /** The shoulder stays where the pack has it, so the arm goes with the chest. */
    private static void aim(Map<String, EMFModelPartVanilla> parts, Limb arm, PartPose pose) {
        if (pose == null) return;
        ModelPart part = parts.get(arm.part);
        part.setRotation(pose.xRot, pose.yRot, pose.zRot);
        follow(parts, arm, part);
    }

    private static void follow(Map<String, EMFModelPartVanilla> parts, Limb limb, ModelPart part) {
        ModelPart layer = parts.get(limb.layer);
        if (layer != null) layer.copyFrom(part);
    }
}
