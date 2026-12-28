package com.killclaude.enemy;

import com.killclaude.combat.ProjectileColor;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** An enemy projectile entity, for cleanup, the per-player cap, and sending it back. */
public interface KcEnemyProjectile {
    ProjectileColor color();

    /** Who fired it, or null if they are gone or nobody did. */
    @Nullable LivingEntity owner();
}
