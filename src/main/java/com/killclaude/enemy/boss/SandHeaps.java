package com.killclaude.enemy.boss;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Sand that a boss of The Sand Works has thrown: a circle on the floor, and then a heap comes down in it. */
final class SandHeaps {
    static final double RADIUS = 2.3;
    private static final int FLIGHT = 26;
    private static final float DAMAGE = 5f;
    private static final DustParticleOptions CIRCLE = new DustParticleOptions(new Vector3f(1f, 0.95f, 0.85f), 1.2f);

    private record Heap(Vec3 at, int lands) {}

    private final BossEntity boss;
    private final ResourceLocation cause;
    private final List<Heap> heaps = new ArrayList<>();

    SandHeaps(BossEntity boss, ResourceLocation cause) {
        this.boss = boss;
        this.cause = cause;
    }

    /** Comes down in {@code later} ticks more than the first of a throw. */
    void drop(Vec3 at, int later) {
        heaps.add(new Heap(at, boss.tickCount + FLIGHT + later));
    }

    void clear() {
        heaps.clear();
    }

    void tick(ServerLevel server) {
        if (heaps.isEmpty()) return;
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (Heap heap : List.copyOf(heaps)) {
            int left = heap.lands - boss.tickCount;
            Vec3 at = heap.at;
            if (left % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10;
                    server.sendParticles(CIRCLE, at.x + Math.cos(a) * RADIUS, at.y + 0.12, at.z + Math.sin(a) * RADIUS, 1, 0, 0, 0, 0);
                }
            }
            if (left < 12) server.sendParticles(sand, at.x, at.y + left * 0.8, at.z, 8, 0.6, 0.2, 0.6, 0.01);
            if (left > 0) continue;
            heaps.remove(heap);
            server.sendParticles(sand, at.x, at.y + 0.3, at.z, 60, 1.1, 0.2, 1.1, 0.12);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, boss.getSoundSource(), 1.6f, 0.6f);
            for (Player player : server.players()) {
                Vec3 to = player.position().subtract(at);
                if (!boss.canHit(player) || Math.hypot(to.x, to.z) > RADIUS || to.y > 2.5 || to.y < -1) continue;
                Vec3 out = to.multiply(1, 0, 1);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.4);
                Combat.api().damage(DamageEvent.of(boss, player, cause, DamageEvent.Kind.AREA, DAMAGE).knockback(out.add(0, 0.35, 0)));
            }
        }
    }
}
