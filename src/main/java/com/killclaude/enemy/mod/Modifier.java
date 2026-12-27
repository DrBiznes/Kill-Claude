package com.killclaude.enemy.mod;

import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * Something extra on an enemy (docs/ENEMIES.md §5). It has these hooks and nothing else: one that needs to know which enemy
 * it sits on is designed wrong. The same object serves every enemy that has it, so it keeps nothing about any of them.
 * All of it runs on the server.
 */
public abstract class Modifier {
    private final String id;
    private final int fromLayer;

    protected Modifier(String id, int fromLayer) {
        this.id = id;
        this.fromLayer = fromLayer;
    }

    public final String id() {
        return id;
    }

    public final int fromLayer() {
        return fromLayer;
    }

    /** Once, after it was made stronger and before it is in the world. */
    public void onSpawn(KcEnemyEntity enemy) {}

    /** Every tick of its mind, not while it appears or dies. */
    public void onTick(KcEnemyEntity enemy) {}

    /** Its telegraph is over and the attack begins. */
    public void onAttack(KcEnemyEntity enemy) {}

    /** It fired one shot. Not called for shots a modifier adds. */
    public void onShot(KcEnemyEntity enemy, EnemyProjectiles.Shot shot) {}

    /** One of its hits reached a player. {@code hit} is what they took. Burns don't count. */
    public void onHitPlayer(KcEnemyEntity enemy, Player player, DamageEvent hit) {}

    /** It was hurt and is still alive. */
    public void onHurt(KcEnemyEntity enemy, DamageSource source, float amount) {}

    public void onDeath(KcEnemyEntity enemy) {}
}
