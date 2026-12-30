package com.killclaude.motion.client.emf;

import com.killclaude.KillClaude;
import com.killclaude.world.hub.ClaudeEntity;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.parts.EMFModelPartVanilla;

/**
 * The hub's Claudes who sit on the ground, under a pack that animates the player's body (docs/MOTION.md §4). They ride nothing, so
 * the pack stands them up after {@code HubClient} has put their legs out, and the drop that seats them buried the legs instead
 * (james, 2026-12-29: "only their top half is visible"). The legs go out once more here, after the pack.
 */
public final class EmfSitters extends EMFAnimationApi.EMFAnimationHook {
    private EmfSitters() {}

    /** Minecraft's own legs of a rider. */
    private static final float OUT = -1.4137167f, APART = (float) Math.PI / 10, ROLL = 0.07853982f;

    public static void register() {
        try {
            EMFAnimationApi.registerAnimationHook(new EmfSitters());
        } catch (Exception e) {
            KillClaude.LOGGER.error("Entity Model Features took no animation hook: who sits in the hub will stand in the ground under a player pack", e);
        }
    }

    @Override
    public void onAnimationEnd(AnimationContext context, boolean cancelled) {
        EMFEntityRenderState state = context.activeState();
        if (state == null || context.error() != null || !(state.emfEntity() instanceof ClaudeEntity claude) || !claude.sits()) return;
        Map<String, EMFModelPartVanilla> parts = context.animatingModelRoot().getAllVanillaPartsByNameEMF();
        leg(parts, "right_leg", "right_pants", 1);
        leg(parts, "left_leg", "left_pants", -1);
    }

    private static void leg(Map<String, EMFModelPartVanilla> parts, String name, String layerName, int side) {
        ModelPart leg = parts.get(name);
        if (leg == null) return;
        // From the hip as the model was made, whatever step the pack was in.
        PartPose hip = leg.getInitialPose();
        leg.setPos(hip.x, hip.y, hip.z);
        leg.setRotation(OUT, side * APART, side * ROLL);
        ModelPart layer = parts.get(layerName);
        if (layer != null) layer.copyFrom(leg);
    }
}
