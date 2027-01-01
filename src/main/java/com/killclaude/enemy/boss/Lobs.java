package com.killclaude.enemy.boss;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Sandbags a boss lobs: a circle on the floor shows where each will land, and nothing outside it is hurt. */
final class Lobs {
    /** From the throw to the ground: time to see the circle and leave it. */
    private static final int FLIGHT = 28;
    static final double RADIUS = 2.3;
    /** An attack to walk away from is orange. */
    private static final DustParticleOptions CIRCLE = new DustParticleOptions(new Vector3f(1f, 0.45f, 0.1f), 1.3f);
    private static final BlockParticleOption SAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());

    private record Bag(Vec3 at, int lands) {}

    private final BossEntity boss;
    private final ResourceLocation id;
    private final float damage;
    private final List<Bag> bags = new ArrayList<>();
    private final Random random = new Random();

    Lobs(BossEntity boss, ResourceLocation id, float damage) {
        this.boss = boss;
        this.id = id;
        this.damage = damage;
    }

    /** One at the feet of everybody it can see, and {@code more} beside each. None lands outside the circle round {@code centre}. */
    void throwAt(List<ServerPlayer> players, int more, Vec3 centre, double radius) {
        throwAt(players, more, centre, radius, player -> centre.y);
    }

    /** The same in a room with more than one floor: {@code floor} says how high the one is that a player stands on. */
    void throwAt(List<ServerPlayer> players, int more, Vec3 centre, double radius, ToDoubleFunction<ServerPlayer> floor) {
        int n = 0;
        for (ServerPlayer player : players) {
            for (int i = 0; i <= more; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 3.5 + random.nextDouble() * 2.5;
                Vec3 at = player.position().add(Math.cos(a) * r, 0, Math.sin(a) * r).subtract(centre);
                double keep = Math.min(1, radius / Math.max(Math.hypot(at.x, at.z), 0.01));
                bags.add(new Bag(new Vec3(centre.x + at.x * keep, floor.applyAsDouble(player), centre.z + at.z * keep), boss.tickCount + FLIGHT + 3 * n++));
            }
        }
        boss.playSound(SoundEvents.CROSSBOW_SHOOT, 2f, 0.6f);
    }

    void clear() {
        bags.clear();
    }

    void tick(ServerLevel level) {
        for (Bag bag : List.copyOf(bags)) {
            int left = bag.lands - boss.tickCount;
            Vec3 at = bag.at;
            if (left % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10;
                    level.sendParticles(CIRCLE, at.x + Math.cos(a) * RADIUS, at.y + 0.12, at.z + Math.sin(a) * RADIUS, 1, 0, 0, 0, 0);
                }
            }
            if (left < 14) level.sendParticles(SAND, at.x, at.y + left * 0.8, at.z, 6, 0.3, 0.3, 0.3, 0);
            if (left > 0) continue;
            bags.remove(bag);
            level.sendParticles(SAND, at.x, at.y + 0.3, at.z, 50, 0.9, 0.2, 0.9, 0.1);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 1.6f, 0.6f);
            for (ServerPlayer player : level.players()) {
                Vec3 to = player.position().subtract(at);
                if (!boss.canHit(player) || Math.hypot(to.x, to.z) > RADIUS || to.y > 2.5 || to.y < -1) continue;
                Vec3 out = new Vec3(to.x, 0, to.z);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.4);
                Combat.api().damage(DamageEvent.of(boss, player, id, DamageEvent.Kind.AREA, damage).knockback(out.add(0, 0.35, 0)));
            }
        }
    }
}
