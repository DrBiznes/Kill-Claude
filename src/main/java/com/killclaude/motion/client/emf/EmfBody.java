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
import org.joml.Quaternionf;
import org.joml.Vector3f;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.parts.EMFModelPartVanilla;

/**
 * Our moves on a body that a resource pack animates through Entity Model Features (docs/MOTION.md §4). The pack moves every part after
 * Player Animation Library has, so our moves are laid over it once more, starting from where the pack put the body: what a move doesn't
 * name goes on as the pack has it, and a fade goes from its pose into ours. Head, chest and arms are moved on the chest as the pack
 * has it, so they stay together when it has crouched or leant the body for a jump.
 */
public final class EmfBody extends EMFAnimationApi.EMFAnimationHook {
    private EmfBody() {}

    private record Limb(PlayerAnimBone bone, String part, String layer) {}

    private static final Limb RIGHT_ARM = new Limb(new PlayerAnimBone("right_arm"), "right_arm", "right_sleeve"), LEFT_ARM = new Limb(new PlayerAnimBone("left_arm"), "left_arm", "left_sleeve");
    private static final Limb HEAD = new Limb(new PlayerAnimBone("head"), "head", "hat"), TORSO = new Limb(new PlayerAnimBone("torso"), "body", "jacket");
    /** The chest first: the head goes where it takes the neck. */
    private static final Limb[] UPPER = {TORSO, HEAD, RIGHT_ARM, LEFT_ARM};
    private static final Limb[] LEGS = {new Limb(new PlayerAnimBone("right_leg"), "right_leg", "right_pants"), new Limb(new PlayerAnimBone("left_leg"), "left_leg", "left_pants")};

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
        ModelPart chest = parts.get(TORSO.part);
        if (chest == null) return;
        // Where the pack has the chest. Our moves turn the chest about the waist as if it stood upright, so head, chest and arms are
        // taken out of the pack's pose into that upright one, moved there, and put back: they stay on the chest the pack drew.
        turn.rotationZYX(chest.zRot, chest.yRot, chest.xRot);
        turn.conjugate(back);
        PartPose upright = chest.getInitialPose();
        float x = chest.x, y = chest.y, z = chest.z;
        neck.zero();
        for (Limb limb : UPPER) {
            ModelPart part = parts.get(limb.part);
            if (part == null) continue;
            at.set(part.x - x, part.y - y, part.z - z).rotate(back);
            facing.rotationZYX(part.zRot, part.yRot, part.xRot).premul(back).getEulerAnglesZYX(angles);
            part.setPos(upright.x + at.x, upright.y + at.y, upright.z + at.z);
            part.setRotation(angles.x, angles.y, angles.z);
            lay(moves, limb, part);
            // The head sits on the neck, which is where the chest begins: it goes along when a move leans the chest.
            if (limb == TORSO) neck.set(part.x - upright.x, part.y - upright.y, part.z - upright.z);
            else if (limb == HEAD) part.setPos(part.x + neck.x, part.y + neck.y, part.z + neck.z);
            at.set(part.x - upright.x, part.y - upright.y, part.z - upright.z).rotate(turn);
            facing.rotationZYX(part.zRot, part.yRot, part.xRot).premul(turn).getEulerAnglesZYX(angles);
            part.setPos(x + at.x, y + at.y, z + at.z);
            part.setRotation(angles.x, angles.y, angles.z);
            follow(parts, limb, part);
        }
        for (Limb limb : LEGS) {
            ModelPart part = parts.get(limb.part);
            if (part == null) continue;
            lay(moves, limb, part);
            follow(parts, limb, part);
        }
    }

    private final Quaternionf turn = new Quaternionf(), back = new Quaternionf(), facing = new Quaternionf();
    private final Vector3f at = new Vector3f(), angles = new Vector3f(), neck = new Vector3f();

    /** Our moves over this part as it stands: what a move doesn't name stays. */
    private static void lay(PlayerAnimManager moves, Limb limb, ModelPart part) {
        RenderUtil.copyVanillaPart(part, limb.bone);
        RenderUtil.translatePartToBone(part, moves.get3DTransform(limb.bone), part.getInitialPose());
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
        // The skin's outer layer of the head is "hat" in Minecraft's own model and "headwear" in a pack's.
        if (layer == null && limb == HEAD) layer = parts.get("headwear");
        if (layer != null) layer.copyFrom(part);
    }
}
