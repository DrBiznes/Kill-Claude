package com.killclaude.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.hub.Homestead;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The hub's border, which nobody sees (docs/HUB.md §5a): past the rocks off the coast a current takes you home, stronger the
 * further out you are, in the water and over it. Players move themselves, so it lives on the client; the server fetches back whoever still gets through.
 */
final class HomeCurrent {
    private HomeCurrent() {}

    static void init(IEventBus bus) {
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof LocalPlayer player) tick(player);
        });
    }

    private static void tick(LocalPlayer player) {
        var where = player.level().dimension();
        if (where != KcIds.HOMESTEAD && where != KcIds.HOMESTEAD_BEFORE || player.isSpectator()) return;
        double out = Homestead.out(player.getX(), player.getZ());
        if (out <= 0) return;
        Vec3 back = Homestead.back(player.getX(), player.getZ()), moving = player.getDeltaMovement();
        moving = moving.add(back.scale(0.02 + 0.07 * Math.min(1, out / Homestead.CURRENT)));
        // The end of it: whatever carried you this far carries you no further.
        double away = -moving.dot(back);
        if (out > Homestead.CURRENT && away > -0.35) moving = moving.add(back.scale(away + 0.35));
        player.setDeltaMovement(moving);
    }
}
