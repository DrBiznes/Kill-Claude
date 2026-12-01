package com.killclaude.enemy;

import com.killclaude.combat.ProjectileColor;

/** Marker for enemy projectile entities, for cleanup, the per-player cap, and (later) reflection. */
public interface KcEnemyProjectile {
    ProjectileColor color();
}
