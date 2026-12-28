package com.killclaude.motion.client;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * On foot the chest goes where the player looks and only the legs go where they walk. Minecraft turns the whole body to the
 * side instead, which shows from over the shoulder.
 */
final class Footwork implements IAnimation {
    private static final float QUICK = 0.4f;
    /** The hips' width: how far a leg moves when they turn. */
    private static final float HIP = 1.9f;

    private final AbstractClientPlayer player;
    private float before, now, partialTick;

    Footwork(AbstractClientPlayer player) {
        this.player = player;
    }

    @Override
    public void tick(AnimationData data) {
        before = now;
        float to = 0;
        double x = player.getX() - player.xo, z = player.getZ() - player.zo;
        boolean walks = x * x + z * z > 1e-4 && !player.isPassenger() && !player.isSwimming() && !player.isFallFlying() && !player.isSleeping();
        if (walks) {
            to = Mth.wrapDegrees((float) Math.toDegrees(Mth.atan2(-x, z)) - player.yHeadRot);
            // Backwards the legs swing the other way round, so they turn at most to the side.
            if (Math.abs(to) > 95) to = Mth.wrapDegrees(to + 180);
            player.yBodyRot = Mth.rotLerp(QUICK, player.yBodyRotO, player.yHeadRot);
        }
        now += (to - now) * QUICK;
    }

    @Override
    public void setupAnim(AnimationData data) {
        partialTick = data.getPartialTick();
    }

    @Override
    public boolean isActive() {
        return Math.abs(now) > 0.5f || Math.abs(before) > 0.5f;
    }

    @Override
    public @NotNull PlayerAnimBone get3DTransform(@NotNull PlayerAnimBone bone) {
        float side = bone.getName().equals("right_leg") ? -1 : bone.getName().equals("left_leg") ? 1 : 0;
        if (side == 0) return bone;
        float turn = Mth.lerp(partialTick, before, now) * Mth.DEG_TO_RAD;
        bone.setRotY(bone.getRotY() + turn);
        bone.setPosX(bone.getPosX() + side * HIP * (Mth.cos(turn) - 1));
        bone.setPosZ(bone.getPosZ() - side * HIP * Mth.sin(turn));
        return bone;
    }
}
