package com.killclaude.enemy.mod;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.status.Statuses;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.PatchEntity;
import com.killclaude.enemy.ProjectilePatterns;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The five modifiers from layer 2 on (docs/ENEMIES.md §5). One object serves every enemy that has it, so what it has to
 * remember about one is written on that enemy.
 */
final class LayerTwoModifiers {
    private LayerTwoModifiers() {}

    private static final int FROM = 2;

    static void addAll() {
        Modifiers.add(new Ignited());
        Modifiers.add(new Shocking());
        Modifiers.add(new Frozen());
        Modifiers.add(new Echoing());
        Modifiers.add(new Verbose());
    }

    /** What this modifier wrote on this enemy. */
    private static CompoundTag notes(KcEnemyEntity enemy) {
        CompoundTag all = enemy.getPersistentData();
        if (!all.contains("KcModifierNotes")) all.put("KcModifierNotes", new CompoundTag());
        return all.getCompound("KcModifierNotes");
    }

    /** Leaves embers where it goes, and its hits burn. */
    private static final class Ignited extends Modifier {
        private static final int EVERY = 8;
        private static final double STEP = 1.1;

        Ignited() {
            super("ignited", FROM);
        }

        @Override
        public void onTick(KcEnemyEntity enemy) {
            if (enemy.tickCount % EVERY != 0) return;
            CompoundTag notes = notes(enemy);
            Vec3 last = new Vec3(notes.getDouble("X"), notes.getDouble("Y"), notes.getDouble("Z"));
            if (notes.contains("X") && last.distanceTo(enemy.position()) < STEP) return;
            // Embers lie behind it, where it was, never under someone it has just reached.
            if (notes.contains("X") && last.distanceTo(enemy.position()) < 6) PatchEntity.place(PatchEntity.Kind.EMBER, enemy, last);
            notes.putDouble("X", enemy.getX());
            notes.putDouble("Y", enemy.getY());
            notes.putDouble("Z", enemy.getZ());
        }

        @Override
        public void onHitPlayer(KcEnemyEntity enemy, Player player, DamageEvent hit) {
            Statuses.burn(enemy, player, PatchEntity.EMBER, PatchEntity.BURN, PatchEntity.BURN_SECONDS);
        }
    }

    /** Hit it, and the floor round it goes off a moment later. */
    private static final class Shocking extends Modifier {
        private static final int EVERY = 60;

        Shocking() {
            super("shocking", FROM);
        }

        @Override
        public void onHurt(KcEnemyEntity enemy, DamageSource source, float amount) {
            CompoundTag notes = notes(enemy);
            if (enemy.tickCount < notes.getInt("Ready")) return;
            notes.putInt("Ready", enemy.tickCount + EVERY);
            PatchEntity.place(PatchEntity.Kind.SHOCK, enemy, enemy.position(), PatchEntity.Kind.SHOCK.radius + enemy.getBbWidth() * 0.5f);
        }
    }

    /** Its hits slow you, and so does its end. Never a full stop. */
    private static final class Frozen extends Modifier {
        private static final double SLOW = 0.3;
        private static final int SLOW_TICKS = 40;

        Frozen() {
            super("frozen", FROM);
        }

        @Override
        public void onHitPlayer(KcEnemyEntity enemy, Player player, DamageEvent hit) {
            Statuses.slow(player, SLOW, SLOW_TICKS);
        }

        @Override
        public void onDeath(KcEnemyEntity enemy) {
            PatchEntity.place(PatchEntity.Kind.FROST, enemy, enemy.position());
        }
    }

    /** Whatever it does happens there a second time. */
    private static final class Echoing extends Modifier {
        private static final int LATER = PatchEntity.Kind.ECHO.warning;

        Echoing() {
            super("echoing", FROM);
        }

        @Override
        public void onAttack(KcEnemyEntity enemy) {
            Vec3 at = enemy.position().add(KcEnemyEntity.dirOfYaw(enemy.getYRot()).scale(0.6));
            PatchEntity echo = PatchEntity.place(PatchEntity.Kind.ECHO, enemy, at, PatchEntity.Kind.ECHO.radius + enemy.getBbWidth() * 0.5f);
            if (echo != null) echo.showGhost(enemy);
        }

        @Override
        public void onShot(KcEnemyEntity enemy, EnemyProjectiles.Shot shot) {
            DelayedHits.later(LATER, () -> {
                if (enemy.isAlive() && !enemy.isRemoved() && enemy.level() instanceof ServerLevel level) EnemyProjectiles.again(level, enemy, shot, 0);
            });
        }
    }

    /** Half as many shots again. If it has none, it finds something to say anyway. */
    private static final class Verbose extends Modifier {
        private static final float BESIDE = 13;
        private static final int RING = 6;
        private static final double RING_SPEED = 6;
        private static final float RING_DAMAGE = 1.6f;

        Verbose() {
            super("verbose", FROM);
        }

        @Override
        public void onAttack(KcEnemyEntity enemy) {
            notes(enemy).putBoolean("Silent", true);
        }

        @Override
        public void onShot(KcEnemyEntity enemy, EnemyProjectiles.Shot shot) {
            CompoundTag notes = notes(enemy);
            notes.putBoolean("Silent", false);
            int fired = notes.getInt("Fired") + 1;
            notes.putInt("Fired", fired);
            // Beside every second shot, on one side and then on the other.
            if (fired % 2 == 0 && enemy.level() instanceof ServerLevel level) EnemyProjectiles.again(level, enemy, shot, fired % 4 == 0 ? BESIDE : -BESIDE);
        }

        /** The attack is over and it hasn't fired. */
        @Override
        public void onTick(KcEnemyEntity enemy) {
            CompoundTag notes = notes(enemy);
            if (!notes.getBoolean("Silent") || enemy.getEnemyState() == EnemyState.ATTACK || !(enemy.level() instanceof ServerLevel level)) return;
            notes.putBoolean("Silent", false);
            Vec3 from = enemy.position().add(0, Math.min(1, enemy.getBbHeight() * 0.5), 0);
            for (Vec3 way : ProjectilePatterns.ring(RING, enemy.getYRot())) {
                EnemyProjectiles.again(level, enemy, new EnemyProjectiles.Shot(from, way, RING_SPEED, ProjectileColor.ORANGE, RING_DAMAGE, KcIds.id("verbose_ring"), 50, false), 0);
            }
            level.playSound(null, enemy.blockPosition(), SoundEvents.VILLAGER_AMBIENT, enemy.getSoundSource(), 0.7f, 1.7f);
        }
    }
}
