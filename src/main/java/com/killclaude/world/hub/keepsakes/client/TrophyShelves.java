package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.client.Shadow;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubTrophies;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The trophy house. Below, every achievement: earned as itself, the rest as a gray shape with what to do for it, like the storage hall.
 * The beaten bosses that stood above have moved to the museum's gallery ({@link BossGallery}).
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
        int ring = HubTrophies.RING;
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
