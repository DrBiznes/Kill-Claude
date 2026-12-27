package com.killclaude.client.fx;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.onboarding.Terraces;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Mist where the falls of The Terraces land. Each client makes its own, so it costs the server nothing. */
public final class Spray {
    private Spray() {}

    private static final double SEEN = 60;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != KcIds.RUN) return;
        Vec3 origin = Vec3.atLowerCornerOf(Terraces.ORIGIN);
        for (int i = 0; i < Terraces.SPRAY.size(); i++) {
            Vec3 at = origin.add(Terraces.SPRAY.get(i)), size = Terraces.SPRAY_SIZE.get(i);
            if (mc.player.position().distanceToSqr(at) > SEEN * SEEN) continue;
            RandomSource random = level.random;
            double x = at.x + (random.nextDouble() - 0.5) * size.x * 2, z = at.z + (random.nextDouble() - 0.5) * size.z * 2;
            level.addParticle(ParticleTypes.CLOUD, x, at.y + random.nextDouble() * size.y * 0.4, z, (random.nextDouble() - 0.5) * 0.06, 0.02 + random.nextDouble() * 0.03, random.nextDouble() * 0.06);
            for (int k = 0; k < 2; k++) level.addParticle(ParticleTypes.SPLASH, x + random.nextDouble() - 0.5, at.y, z + random.nextDouble() - 0.5, 0, 0.1, 0);
        }
    }
}
