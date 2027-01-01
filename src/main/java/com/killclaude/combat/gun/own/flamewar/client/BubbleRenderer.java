package com.killclaude.combat.gun.own.flamewar.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.flamewar.BubbleShot;
import com.killclaude.combat.gun.own.flamewar.FlameWar;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A burning speech bubble that faces whoever looks and wobbles with indignation. It swells as it leaves the horn. */
final class BubbleRenderer extends ShotRenderer<BubbleShot> {
    private static final ResourceLocation BUBBLE = GunDraw.texture(FlameWar.GUN, "bubble"), CAPITALS = GunDraw.texture(FlameWar.GUN, "capitals");

    BubbleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(BubbleShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        ResourceLocation texture = shot.big() ? CAPITALS : BUBBLE;
        int frames = GunDraw.frames(texture);
        // The small ones say one thing each, the big one burns.
        int frame = shot.big() ? (int) (age / 2) % frames : Math.floorMod(shot.getId(), frames);
        // Close to the eye it would be a wall: it grows as it gets away.
        float away = Mth.clamp((float) (shot.getPosition(partial).distanceTo(entityRenderDispatcher.camera.getPosition()) - 1) / 4, 0, 1);
        float size = (shot.big() ? 2.2f : 1.3f) * away;
        GunDraw.billboard(pose, GunDraw.solid(buffers, texture), entityRenderDispatcher.camera, size, 12 * Mth.sin(age * 1.9f + shot.getId()), 0xFFFFFFFF, frame, frames);
    }
}
