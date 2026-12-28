package com.killclaude.enemy.client;

import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.GhostwriterEntity;
import com.killclaude.enemy.boss.GhostwriterEntity.Attack;
import com.killclaude.enemy.boss.GhostwriterEntity.Letter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Ghostwriter, and what is in the air round it: its ink roller on the way across, and the letters while a page turns. */
public class GhostwriterRenderer extends BossRenderer<GhostwriterEntity> {
    private static final int INK = 0x16141F, AXLE = 0x8A6B3F, TYPE = 0x1B1A1E, FACE = 0xF1E6C8;
    private static final Component CUE = Component.translatable("killclaude.boss.ghostwriter.cue");

    public GhostwriterRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** What it does happens all over the court, also behind one's back. */
    @Override
    public boolean shouldRender(GhostwriterEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 72 * 72 || super.shouldRender(boss, frustum, x, y, z));
    }

    @Override
    public void render(GhostwriterEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        Vec3 here = boss.getPosition(partialTick);
        float time = boss.tickCount + partialTick, ticks = boss.clientTelegraphTicks(partialTick);
        if (boss.getEnemyState() == EnemyState.ATTACK && boss.attack() == Attack.ROLLER) roller(boss, ticks, here, time, pose, buffers.getBuffer(KcRenderTypes.SOLID));
        if (boss.getEnemyState() == EnemyState.ATTACK && boss.attack() == Attack.PAGE) flight(boss, ticks, here, pose, buffers.getBuffer(KcRenderTypes.SOLID));
        if (boss.onCourse()) {
            // Teal, as everything that can be done now: a letter is going to land on it.
            float beat = 0.5f + 0.5f * Mth.sin(time * 0.35f);
            Cues.ring(0, (float) (boss.middle().y - here.y) + 0.04f, 0, 2.6f, 3.2f, 0, 150 + (int) (90 * beat), pose, buffers);
        }
        if (boss.cue()) Cues.words(CUE, boss.onCourse(), time, boss.getBbHeight() + 1.5, pose, buffers, entityRenderDispatcher, getFont());
    }

    /** A black roller as wide as the half page is there, on a wooden axle. */
    private static void roller(GhostwriterEntity boss, float ticks, Vec3 here, float time, PoseStack pose, VertexConsumer out) {
        double at = boss.rollerAt(ticks), r = boss.radius();
        if (Math.abs(at) >= r) return;
        float wide = (float) Math.sqrt(r * r - at * at);
        Vec3 from = boss.middle().add(boss.along().scale(at)).subtract(here), across = boss.across().scale(boss.rollSide());
        boolean alongX = Math.abs(across.x) > 0.5;
        float a0 = 0.3f, a1 = wide, wobble = 0.03f * Mth.sin(time * 2);
        float x0 = (float) (from.x + (alongX ? across.x * a0 : -0.45)), x1 = (float) (from.x + (alongX ? across.x * a1 : 0.45));
        float z0 = (float) (from.z + (alongX ? -0.45 : across.z * a0)), z1 = (float) (from.z + (alongX ? 0.45 : across.z * a1));
        float y = (float) from.y;
        KcRenderTypes.box(out, pose.last(), Math.min(x0, x1), y + 0.05f + wobble, Math.min(z0, z1), Math.max(x0, x1), y + 0.9f + wobble, Math.max(z0, z1), INK, 255);
        // Its axle shows at the outer end.
        float ex = (float) (from.x + across.x * (a1 + 0.4)), ez = (float) (from.z + across.z * (a1 + 0.4));
        KcRenderTypes.box(out, pose.last(), Math.min(alongX ? x1 : x0 + 0.3f, alongX ? ex : x1 - 0.3f), y + 0.35f, Math.min(alongX ? z0 + 0.3f : z1, alongX ? z1 - 0.3f : ez),
                Math.max(alongX ? x1 : x0 + 0.3f, alongX ? ex : x1 - 0.3f), y + 0.6f, Math.max(alongX ? z0 + 0.3f : z1, alongX ? z1 - 0.3f : ez), AXLE, 255);
    }

    /** Each letter goes over the crease in an arc, as if it lay on a leaf. */
    private static void flight(GhostwriterEntity boss, float ticks, Vec3 here, PoseStack pose, VertexConsumer out) {
        float share = Mth.clamp(ticks / GhostwriterEntity.FLIGHT, 0, 1);
        if (share >= 1) return;
        float size = GhostwriterEntity.SIZE, high = GhostwriterEntity.HIGH;
        for (Letter to : boss.squares()) {
            Vec3 end = boss.corner(to).subtract(boss.middle()), start = boss.mirrored(end.add(size / 2.0, 0, size / 2.0)).subtract(size / 2.0, 0, size / 2.0);
            double far = Math.abs(boss.overX() ? end.x + size / 2.0 : end.z + size / 2.0);
            double turn = Math.PI * share, mix = (1 - Math.cos(turn)) / 2;
            Vec3 at = boss.middle().add(start.lerp(end, mix)).add(0, Math.min(far, GhostwriterEntity.ARC) * Math.sin(turn), 0).subtract(here);
            float x = (float) at.x, y = (float) at.y, z = (float) at.z;
            KcRenderTypes.box(out, pose.last(), x, y, z, x + size, y + high - 0.1f, z + size, TYPE, 255);
            KcRenderTypes.box(out, pose.last(), x + 0.5f, y + high - 0.1f, z + 0.5f, x + size - 0.5f, y + high, z + size - 0.5f, FACE, 255);
        }
    }
}
