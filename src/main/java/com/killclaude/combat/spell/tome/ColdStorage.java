package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Book of Cold Storage: enemy shots freeze and shatter. */
public final class ColdStorage extends TomeSpell {
    public static final double COLD_STORAGE_RANGE = 24;
    public static final int COLD_STORAGE_TICKS = 40;

    private static final ResourceLocation KEY = KcIds.id("book_of_cold_storage");
    private static final int RECHARGE = 400;

    ColdStorage() {
        super("book_of_cold_storage", Tier.RARE);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    /** Benched: it exists by id, but nothing gives it (docs/MAGIC.md §2). */
    @Override
    public boolean pooled() {
        return false;
    }

    /** No basic attack until it is reworked. */
    @Override
    public boolean hasAttack() {
        return false;
    }

    @Override
    public int recharge() {
        return RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        coldStorage(p);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("more", new double[] {COLD_STORAGE_TICKS / 20.0, COLD_STORAGE_RANGE});
    }

    static void coldStorage(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Entity> held = enemyProjectiles(level, p.position(), COLD_STORAGE_RANGE);
        for (Entity e : held) {
            Combat.api().hitStop(e, COLD_STORAGE_TICKS + 2);
            level.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY(), e.getZ(), 3, 0.1, 0.1, 0.1, 0.01);
        }
        KitFx.sound(p, SoundEvents.PLAYER_HURT_FREEZE, 1.0f, 0.6f);
        DelayedHits.later(COLD_STORAGE_TICKS, () -> {
            for (Entity e : held) {
                if (!e.isAlive()) continue;
                level.sendParticles(ParticleTypes.ITEM_SNOWBALL, e.getX(), e.getY(), e.getZ(), 4, 0.1, 0.1, 0.1, 0.05);
                e.discard();
            }
            KitFx.sound(level, p.position(), SoundEvents.GLASS_BREAK, 1.0f, 1.2f);
        });
    }
}
