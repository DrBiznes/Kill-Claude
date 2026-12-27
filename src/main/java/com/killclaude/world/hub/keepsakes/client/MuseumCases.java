package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubMuseum;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.Keepsakes;
import com.killclaude.world.hub.study.client.Holo;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The museum: every enemy this player has met, in the order they met them, and a cloth over the cases that are still free. */
final class MuseumCases {
    private MuseumCases() {}

    private static final double SEEN_FROM = 30, READ_FROM = 6;
    private static final float WIDE = 1.05f, HIGH = 1.55f;

    static void render(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 look, float partial) {
        if (!KeepsakesClient.near(HubMuseum.CASES.getFirst().feet(), camera, SEEN_FROM)) return;
        Bestiary mine = MyProfile.get(Bestiary.PART);
        List<Enemy<?>> met = mine.inOrder().stream().<Enemy<?>>map(id -> Keepsakes.exhibits().stream().filter(e -> e.id().equals(KcIds.id(id))).findFirst().orElse(null))
                .filter(java.util.Objects::nonNull).toList();
        int aimed = -1;
        double best = 0.75;
        for (int i = 0; i < HubMuseum.CASES.size(); i++) {
            HubMuseum.Case place = HubMuseum.CASES.get(i);
            BlockPos block = HubLayout.LAND.world(place.feet());
            // Not over a hole in the air while the land is still being put down.
            if (Minecraft.getInstance().level.isEmptyBlock(block.below())) continue;
            Vec3 feet = Vec3.atBottomCenterOf(block);
            int light = KeepsakesClient.light(block);
            if (i >= met.size()) {
                if (i < HubMuseum.HALL) cloth(h, buffers, feet, i, light);
                continue;
            }
            Enemy<?> enemy = met.get(i);
            Mob figure = KeepsakesClient.FIGURES.of(enemy.id().getPath(), enemy);
            if (figure != null) Figures.draw(figure, feet.add(0, 0.06, 0), place.faces().toYRot(), Figures.fit(enemy, WIDE, HIGH * 0.9f), partial, h.pose, buffers, camera, light);
            double beside = KeepsakesClient.beside(camera, look, feet.add(0, 0.7, 0), READ_FROM);
            if (beside < best) {
                best = beside;
                aimed = i;
            }
        }
        buffers.endBatch();
        // After what is in them, or the glass would hide it.
        for (int i = 0; i < Math.min(met.size(), HubMuseum.CASES.size()); i++) {
            BlockPos block = HubLayout.LAND.world(HubMuseum.CASES.get(i).feet());
            KeepsakesClient.block(h, buffers, Blocks.GLASS.defaultBlockState(), Vec3.atBottomCenterOf(block), 1.12f, HIGH, KeepsakesClient.light(block));
        }
        buffers.endBatch();
        if (aimed < 0) return;
        Enemy<?> enemy = met.get(aimed);
        String id = enemy.id().getPath();
        int beaten = mine.beaten(id);
        Vec3 out = Vec3.atLowerCornerOf(HubMuseum.CASES.get(aimed).faces().getNormal());
        new Card(enemy.get().getDescription(), Component.translatable("killclaude.museum." + id),
                beaten == 0 ? Component.translatable("killclaude.museum.never") : Component.translatable("killclaude.museum.beaten", beaten))
                .draw(h, Vec3.atBottomCenterOf(HubLayout.LAND.world(HubMuseum.CASES.get(aimed).feet())).add(out.scale(0.7)).add(0, 1.15, 0));
    }

    /** How high it goes says nothing: whoever lives under it can duck. */
    private static void cloth(Holo h, MultiBufferSource buffers, Vec3 feet, int i, int light) {
        float high = i * 7 % 5 < 3 ? 1.55f : 1.05f;
        KeepsakesClient.block(h, buffers, Blocks.WHITE_WOOL.defaultBlockState(), feet, 1.02f, high, light);
        KeepsakesClient.block(h, buffers, Blocks.WHITE_CARPET.defaultBlockState(), feet, 1.14f, 1, light);
    }
}
