package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.enemy.Enemy;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.client.Shadow;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubTrophies;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.Keepsakes;
import com.killclaude.world.hub.keepsakes.Trophies;
import com.killclaude.world.hub.keepsakes.Trophies.Trophy;
import com.killclaude.world.hub.study.client.Holo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The trophy house. Below, every achievement: earned as itself, the rest as a gray shape with what to do for it, like the storage hall.
 * Above, the bosses this player has beaten, in the order they met them. Of the others nothing is said.
 */
final class TrophyShelves {
    private TrophyShelves() {}

    private static final double SEEN_FROM = 24, READ_FROM = 7;
    private static @Nullable Shadow shadow;

    static void render(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 look, float partial) {
        if (!KeepsakesClient.near(HubTrophies.SHELVES.getFirst(), camera, SEEN_FROM)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level.isEmptyBlock(HubLayout.LAND.world(HubTrophies.SHELVES.getFirst()).below())) return;
        if (shadow == null) shadow = new Shadow();
        Unlocked deeds = MyProfile.get(Unlocked.PART);
        Bestiary met = MyProfile.get(Bestiary.PART);
        int ring = HubTrophies.RING, upper = HubTrophies.SHELVES.size() - ring;
        Card card = null;
        Vec3 over = null;
        double best = 0.5;
        // Every second place while there is room, so that they don't crowd.
        List<Integer> low = new ArrayList<>();
        for (int i = 0; i < ring; i++) if (i != HubTrophies.FIRST) low.add(i);
        for (int i = 0; i < Trophies.ALL.size(); i++) {
            Trophy trophy = Trophies.ALL.get(i);
            BlockPos place = HubTrophies.SHELVES.get(low.get(i * low.size() / Trophies.ALL.size()));
            Vec3 at = Vec3.atBottomCenterOf(HubLayout.LAND.world(place));
            boolean mine = trophy.earned(deeds);
            h.still(at.add(0, 0.42, 0));
            h.pose.mulPose(Axis.YP.rotationDegrees(-yaw(place)));
            h.pose.scale(0.7f, 0.7f, mine ? 0.7f : 0.3f);
            mc.getItemRenderer().renderStatic(trophy.looks().get(), mine ? ItemDisplayContext.FIXED : ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, h.pose, mine ? buffers : shadow, mc.level, 0);
            h.end();
            double beside = KeepsakesClient.beside(camera, look, at.add(0, 0.4, 0), READ_FROM);
            if (beside >= best) continue;
            best = beside;
            over = at.add(inwards(place).scale(0.6)).add(0, 0.95, 0);
            int done = Math.min(trophy.times(), deeds.count(trophy.deed().id()));
            card = mine ? new Card(trophy.title(), trophy.card(), trophy.hint())
                    : new Card(Component.translatable("killclaude.unlock.hidden"), trophy.hint(), trophy.times() > 1 ? Component.translatable("killclaude.unlock.progress", done, trophy.times()) : Component.empty(), false, done, trophy.times());
        }
        h.flush();
        shadow.endBatch();
        Lighting.setupLevel();
        List<Enemy<?>> beaten = met.inOrder().stream().filter(id -> met.beaten(id) > 0)
                .<Enemy<?>>flatMap(id -> Keepsakes.bosses().stream().filter(e -> e.id().getPath().equals(id))).limit(upper).toList();
        int step = beaten.size() <= upper / 2 ? 2 : 1;
        for (int i = 0; i < beaten.size(); i++) {
            Enemy<?> boss = beaten.get(i);
            BlockPos place = HubTrophies.SHELVES.get(ring + i * step), block = HubLayout.LAND.world(place);
            Vec3 at = Vec3.atBottomCenterOf(block);
            Mob figure = KeepsakesClient.FIGURES.of(boss.id().getPath(), boss);
            if (figure != null) Figures.draw(figure, at, yaw(place), Figures.fit(boss, 1, 0.95f), partial, h.pose, buffers, camera, KeepsakesClient.light(block));
            double beside = KeepsakesClient.beside(camera, look, at.add(0, 0.4, 0), READ_FROM);
            if (beside >= best) continue;
            best = beside;
            over = at.add(inwards(place).scale(0.9)).add(0, 0.95, 0);
            card = new Card(boss.get().getDescription(), Component.translatable("killclaude.trophy.boss." + boss.id().getPath()), Component.translatable("killclaude.museum.beaten", met.beaten(boss.id().getPath())));
        }
        h.flush();
        if (card != null) card.draw(h, over);
    }

    private static Vec3 inwards(BlockPos place) {
        BlockPos middle = HubTrophies.MIDDLE;
        return new Vec3(middle.getX() - place.getX(), 0, middle.getZ() - place.getZ()).normalize();
    }

    /** Towards the middle of the room. */
    private static float yaw(BlockPos place) {
        Vec3 in = inwards(place);
        return (float) Math.toDegrees(Math.atan2(-in.x, in.z));
    }
}
