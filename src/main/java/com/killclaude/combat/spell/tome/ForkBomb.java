package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Book of Fork Bomb: one blast, then two, four, eight. */
public final class ForkBomb extends TomeSpell {
    public static final int FORK_BOMB_WINDUP = 10;
    public static final int FORK_BOMB_STAGES = 4; // 1, 2, 4, 8
    public static final int FORK_BOMB_STAGE_DELAY = 6;
    public static final double FORK_BOMB_DAMAGE = 4;
    public static final double FORK_BOMB_RADIUS = 2;
    public static final double FORK_BOMB_SPREAD = 1.6;

    private static final ResourceLocation KEY = KcIds.id("book_of_fork_bomb");
    private static final int RECHARGE = 160;

    ForkBomb() {
        super("book_of_fork_bomb", Tier.UNCOMMON);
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
        windUp(p, FORK_BOMB_WINDUP, () -> forkBombLaunch(p));
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {2, 4, 8, FORK_BOMB_DAMAGE});
    }

    static void forkBombLaunch(ServerPlayer p) {
        SpellBoltEntity.fire(p, FORK_BOLT, p.getLookAngle(), SpellTuning.BOLT_SPEED * 0.7, 30);
        KitFx.sound(p, SoundEvents.EVOKER_CAST_SPELL, 0.8f, 1.6f);
    }

    /** 1, then 2, then 4, then 8 small explosions spreading out from {@code at}. */
    static void forkBomb(ServerPlayer owner, Vec3 at) {
        forkStage(owner, List.of(at), 0);
    }

    private static void forkStage(ServerPlayer owner, List<Vec3> points, int stage) {
        if (!owner.isAlive()) return;
        ServerLevel level = owner.serverLevel();
        List<Vec3> next = new ArrayList<>();
        for (Vec3 c : points) {
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            KitFx.particles(level, KitFx.TEAL, c, 6, 0.4, 0.05);
            for (LivingEntity e : enemiesNear(owner, c, FORK_BOMB_RADIUS)) {
                hit(owner, e, KEY, DamageEvent.Kind.AREA, FORK_BOMB_DAMAGE,
                        owner, e.position().subtract(c).normalize().scale(0.2).add(0, 0.15, 0), false, 0);
            }
            for (int i = 0; i < 2; i++) {
                double a = owner.getRandom().nextDouble() * Math.PI * 2;
                Vec3 off = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(FORK_BOMB_SPREAD * (stage + 1) * 0.6);
                next.add(c.add(off));
            }
        }
        KitFx.sound(level, points.get(0), SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.6f + stage * 0.1f);
        if (stage + 1 < FORK_BOMB_STAGES) {
            DelayedHits.later(FORK_BOMB_STAGE_DELAY, () -> forkStage(owner, next, stage + 1));
        }
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(FORK_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType FORK_BOLT = new BoltType("fork") {
        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            forkBomb(owner, center(target));
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            forkBomb(owner, at);
        }

        @Override
        public void expired(ServerPlayer owner, SpellBoltEntity bolt) {
            forkBomb(owner, bolt.position());
        }
    };
}
