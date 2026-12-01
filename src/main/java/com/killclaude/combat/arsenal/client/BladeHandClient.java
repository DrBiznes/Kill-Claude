package com.killclaude.combat.arsenal.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.weapon.KitRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The Blade in first person (docs/m1b/arsenal.md §6). Each combo hit has its own hand motion, so the
 * combo reads without a HUD: hit 1 slashes across one way, hit 2 back the other way, hit 3 twirls the
 * blade round as the player spins. The step comes from {@link ClientCombatState#comboStep}, which the
 * Blade's input client sets from the server's swing cooldowns.
 */
final class BladeHandClient {
    private BladeHandClient() {}

    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equipProcess, float swingProcess) {
                transform(pose, arm, equipProcess, swingProcess);
                return true;
            }
        }, KitRegistry.BLADE.get());
    }

    private static void transform(PoseStack pose, HumanoidArm arm, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        // Vanilla's resting hand position, with the equip dip.
        pose.translate(side * 0.56f, -0.52f + equip * -0.6f, -0.72f);
        if (swing <= 0f) return;

        float out = Mth.sin(swing * Mth.PI); // 0 → 1 → 0 over the swing
        int step = Mth.clamp(ClientCombatState.comboStep, 1, 3);
        switch (step) {
            case 1 -> {
                // Across from the outside in, cutting down.
                float sweep = Mth.sin(swing * Mth.TWO_PI);
                pose.translate(-side * 0.35f * out, 0.12f * (1 - swing) - 0.1f * swing, -0.15f * out);
                pose.mulPose(Axis.YP.rotationDegrees(side * 55f * sweep));
                pose.mulPose(Axis.ZP.rotationDegrees(side * -35f * out));
                pose.mulPose(Axis.XP.rotationDegrees(-30f * out));
            }
            case 2 -> {
                // Back the other way, cutting up.
                float sweep = Mth.sin(swing * Mth.TWO_PI);
                pose.translate(side * 0.2f * out, -0.1f * (1 - swing) + 0.12f * swing, -0.15f * out);
                pose.mulPose(Axis.YP.rotationDegrees(side * -55f * sweep));
                pose.mulPose(Axis.ZP.rotationDegrees(side * 40f * out));
                pose.mulPose(Axis.XP.rotationDegrees(-20f * out));
            }
            default -> {
                // The spin: a full twirl of the blade, held low and wide.
                float turn = swing * swing * (3 - 2 * swing); // smoothstep
                pose.translate(-side * 0.25f * out, -0.08f * out, -0.2f * out);
                pose.mulPose(Axis.YP.rotationDegrees(side * 360f * turn));
                pose.mulPose(Axis.ZP.rotationDegrees(side * -60f * out));
            }
        }
    }
}
