package com.killclaude.enemy;

import com.killclaude.combat.ProjectileColor;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The only way enemy projectiles enter the world. Enforces the readable-combat rules in one place:
 * the live-projectile cap (COMBAT_AND_ITEMS §1.4), the 6-12 blocks/s speed band (§1.2) and the
 * colour language (§1.3: WHITE is a floor telegraph, never a projectile).
 */
public final class EnemyProjectiles {
    private EnemyProjectiles() {}

    public static final double MIN_SPEED = 6.0 / 20.0;
    public static final double MAX_SPEED = 12.0 / 20.0;

    private static final EntityTypeTest<Entity, Entity> ANY = EntityTypeTest.forClass(Entity.class);

    /** {@link EnemyTimings#MAX_PROJECTILES_PER_PLAYER} x non-spectator players in the level (at least one). */
    public static int cap(ServerLevel level) {
        int players = 0;
        for (var player : level.players()) {
            if (!player.isSpectator()) players++;
        }
        return EnemyTimings.MAX_PROJECTILES_PER_PLAYER * Math.max(1, players);
    }

    public static int liveCount(ServerLevel level) {
        List<? extends Entity> live = level.getEntities(ANY, e -> e instanceof KcEnemyProjectile && e.isAlive());
        return live.size();
    }

    /**
     * @param center          world position of the projectile's centre
     * @param direction       flight direction (need not be normalised)
     * @param blocksPerSecond clamped to 6-12
     * @param groundWave      BLUE-style floor-hugging wave that is dodged by jumping
     * @return the projectile, or null if the cap refused it
     */
    public static @Nullable EnemyProjectileEntity spawn(ServerLevel level, @Nullable LivingEntity owner, Vec3 center, Vec3 direction,
                                                        double blocksPerSecond, ProjectileColor color, float damage,
                                                        ResourceLocation sourceId, int lifetimeTicks, boolean groundWave) {
        if (color == ProjectileColor.WHITE) throw new IllegalArgumentException("WHITE is the floor-telegraph colour, not a projectile colour");
        if (direction.lengthSqr() < 1.0e-8) return null;
        if (liveCount(level) >= cap(level) * dense) return null;

        double speed = Mth.clamp(blocksPerSecond / 20.0, MIN_SPEED, MAX_SPEED);
        EnemyProjectileEntity projectile = new EnemyProjectileEntity(EnemyEntities.ENEMY_PROJECTILE.get(), level);
        projectile.configure(owner, center, direction.normalize().scale(speed), color, damage, sourceId, lifetimeTicks, groundWave);
        level.addFreshEntity(projectile);
        if (!again && owner instanceof KcEnemyEntity enemy && enemy.modifier() != null) {
            enemy.modifier().onShot(enemy, new Shot(center, direction, blocksPerSecond, color, damage, sourceId, lifetimeTicks, groundWave));
        }
        return projectile;
    }

    /** All there is to know about a shot, for a {@link com.killclaude.enemy.mod.Modifier} that wants more of them. */
    public record Shot(Vec3 center, Vec3 direction, double blocksPerSecond, ProjectileColor color, float damage, ResourceLocation sourceId, int lifetimeTicks, boolean groundWave) {}

    /** How much more than the cap may be in the air, while a boss's barrage fires (docs/BOSSES.md §1b). */
    private static double dense = 1;

    /** Fires these shots under a cap that is {@code scale} times the usual one. Server thread only. */
    public static void dense(double scale, Runnable shots) {
        dense = scale;
        try {
            shots.run();
        } finally {
            dense = 1;
        }
    }

    /** Set while a shot is repeated, so that no modifier hears of its own shots. */
    private static boolean again;

    /** The same shot once more, turned this far to the right. Under the same cap, and unheard by modifiers. */
    public static void again(ServerLevel level, KcEnemyEntity owner, Shot shot, float degrees) {
        again = true;
        try {
            Vec3 way = degrees == 0 ? shot.direction() : shot.direction().yRot(-degrees * Mth.DEG_TO_RAD);
            spawn(level, owner, shot.center(), way, shot.blocksPerSecond(), shot.color(), shot.damage(), shot.sourceId(), shot.lifetimeTicks(), shot.groundWave());
        } finally {
            again = false;
        }
    }

    public static @Nullable EnemyProjectileEntity spawn(ServerLevel level, @Nullable LivingEntity owner, Vec3 center, Vec3 direction,
                                                        double blocksPerSecond, ProjectileColor color, float damage,
                                                        ResourceLocation sourceId, int lifetimeTicks) {
        return spawn(level, owner, center, direction, blocksPerSecond, color, damage, sourceId, lifetimeTicks, false);
    }
}
