package com.killclaude.combat.spell.wand;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.WandSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Echo Wand: a hit that repeats. */
public final class EchoWand extends WandSpell {
    public static final int ECHO_COOLDOWN = 30;
    public static final double ECHO_DAMAGE = 7;
    public static final int ECHO_DELAY = 20;

    private static final ResourceLocation KEY = KcIds.id("echo_wand");

    EchoWand() {
        super("echo_wand", Tier.UNCOMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID);
    }

    /** Benched: it exists by id, but nothing gives it (docs/MAGIC.md §2). */
    @Override
    public boolean pooled() {
        return false;
    }

    @Override
    public int cooldown() {
        return ECHO_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        echo(p);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {ECHO_DAMAGE, ECHO_DELAY / 20.0});
    }

    static void echo(ServerPlayer p) {
        SpellBoltEntity.fire(p, ECHO_BOLT, p.getLookAngle(), SpellTuning.BOLT_SPEED * 0.8, SpellTuning.BOLT_LIFE);
        KitFx.magic(p, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 1.4f);
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(ECHO_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType ECHO_BOLT = new BoltType("echo") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return ECHO_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            ServerLevel level = owner.serverLevel();
            Vec3 push = push(bolt), at = bolt.position();
            Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, ECHO_DAMAGE, bolt, push, true, 2);
            KitFx.magic(level, center(target), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 1.2f);
            DelayedHits.later(ECHO_DELAY, () -> {
                if (!target.isAlive() || !owner.isAlive() || target.level() != owner.level()) return;
                KitFx.particles(level, KitFx.TEAL_BIG, center(target), 12, 0.3, 0.05);
                KitFx.magic(level, center(target), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f);
                Magic.hit(owner, target, KEY, DamageEvent.Kind.AREA, ECHO_DAMAGE, owner, Vec3.ZERO, true, 2);
            });
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            fx(owner.serverLevel(), Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
        }
    };
}
