package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Enemies as figures: real ones in no world, that only breathe. */
final class Figures {
    private final Map<String, Mob> figures = new HashMap<>();
    private @Nullable ClientLevel level;

    /** One of its own for every {@code key}. */
    @Nullable Mob of(String key, Enemy<?> enemy) {
        ClientLevel now = Minecraft.getInstance().level;
        if (now != level) {
            figures.clear();
            level = now;
        }
        if (now == null) return null;
        return figures.computeIfAbsent(key, k -> {
            Mob mob = enemy.get().create(now);
            // A beaten boss is itself again.
            if (mob instanceof KcEnemyEntity ours) ours.pose(enemy.isBoss() ? EnemyState.FREED : EnemyState.IDLE);
            return mob;
        });
    }

    void tick() {
        if (Minecraft.getInstance().level != level) figures.clear();
        figures.values().forEach(mob -> mob.tickCount++);
    }

    /** How much smaller it has to be to fit. Small ones grow a little, or nobody would see them. */
    static float fit(Enemy<?> enemy, float wide, float high) {
        var size = enemy.get().getDimensions();
        return Math.min(1.25f, Math.min(wide / size.width(), high / size.height()));
    }

    /** Feet at {@code at}, looking along {@code yaw}. */
    static void draw(Mob mob, Vec3 at, float yaw, float scale, float partialTick, PoseStack pose, MultiBufferSource buffers, Vec3 camera, int light) {
        mob.setPos(at);
        mob.xo = mob.xOld = at.x;
        mob.yo = mob.yOld = at.y;
        mob.zo = mob.zOld = at.z;
        mob.setYRot(yaw);
        mob.yRotO = mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = yaw;
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.scale(scale, scale, scale);
        // Their shadow would lie on the hall's floor, at full size.
        dispatcher.setRenderShadow(false);
        dispatcher.render(mob, 0, 0, 0, yaw, partialTick, pose, buffers, light);
        dispatcher.setRenderShadow(true);
        pose.popPose();
    }
}
