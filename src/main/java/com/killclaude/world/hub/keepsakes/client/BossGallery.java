package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.enemy.Enemy;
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
import net.minecraft.world.phys.Vec3;

/**
 * The museum's gallery: the bosses this player has beaten, each back to its happy self, in the order they met them. Of the others nothing
 * is said, and a free place shows nothing. While less than half are there, they keep a place free between them.
 */
final class BossGallery {
    private BossGallery() {}

    private static final double SEEN_FROM = 40, READ_FROM = 6;
    private static final float WIDE = 0.95f, HIGH = 1.9f;

    /** The beaten ones, in the order of meeting, as many as there are places. */
    static List<Enemy<?>> beaten(Bestiary met) {
        return met.inOrder().stream().filter(id -> met.beaten(id) > 0)
                .<Enemy<?>>flatMap(id -> Keepsakes.bosses().stream().filter(e -> e.id().getPath().equals(id))).limit(HubMuseum.GALLERY.size()).toList();
    }

    /** The place of the {@code i}th of {@code many}. */
    static HubMuseum.Case place(int i, int many) {
        return HubMuseum.GALLERY.get(many <= HubMuseum.GALLERY.size() / 2 ? i * 2 : i);
    }

    static void render(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 look, float partial) {
        if (!KeepsakesClient.near(HubMuseum.GALLERY.getFirst().feet(), camera, SEEN_FROM)) return;
        Bestiary met = MyProfile.get(Bestiary.PART);
        List<Enemy<?>> beaten = beaten(met);
        int aimed = -1;
        double best = 0.75;
        for (int i = 0; i < beaten.size(); i++) {
            Enemy<?> boss = beaten.get(i);
            HubMuseum.Case place = place(i, beaten.size());
            BlockPos block = HubLayout.LAND.world(place.feet());
            if (Minecraft.getInstance().level.isEmptyBlock(block.below())) continue;
            Vec3 feet = Vec3.atBottomCenterOf(block);
            // Another one than the screen's, which turns its head.
            Mob figure = KeepsakesClient.FIGURES.of(boss.id().getPath(), boss);
            if (figure != null) Figures.draw(figure, feet, place.faces().toYRot(), Figures.fit(boss, WIDE, HIGH), partial, h.pose, buffers, camera, KeepsakesClient.light(block));
            double beside = KeepsakesClient.beside(camera, look, feet.add(0, 0.9, 0), READ_FROM);
            if (beside < best) {
                best = beside;
                aimed = i;
            }
        }
        h.flush();
        if (aimed < 0) return;
        Enemy<?> boss = beaten.get(aimed);
        HubMuseum.Case place = place(aimed, beaten.size());
        String id = boss.id().getPath();
        new Card(boss.get().getDescription(), Component.translatable("killclaude.trophy.boss." + id), Component.translatable("killclaude.museum.beaten", met.beaten(id)))
                .draw(h, Vec3.atBottomCenterOf(HubLayout.LAND.world(place.feet())).add(Vec3.atLowerCornerOf(place.faces().getNormal()).scale(0.8)).add(0, 1.3, 0));
    }
}
