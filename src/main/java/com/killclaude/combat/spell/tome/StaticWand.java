package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Static Wand: held arcs to the nearest few. */
public final class StaticWand extends TomeSpell {
    public static final int STATIC_INTERVAL = 5;
    public static final int STATIC_TARGETS = 3;
    public static final double STATIC_RANGE = 10;
    public static final double STATIC_DAMAGE = 2;
    /** Move speed while channelling, as a multiplier. */
    public static final double STATIC_MOVE = 0.6;

    private static final ResourceLocation KEY = KcIds.id("static_wand");

    StaticWand() {
        super("static_wand", Tier.RARE);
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
    public boolean channels() {
        return true;
    }

    @Override
    public double channelSpeed() {
        return STATIC_MOVE;
    }

    @Override
    public void channel(ServerPlayer p, ItemStack stack, int ticks) {
        if ((ticks - 1) % STATIC_INTERVAL != 0) return;
        staticArc(p);
        if (ticks == 1) Magic.cast(p);
    }

    @Override
    public Map<String, double[]> says() {
        return Map.of("desc", new double[] {STATIC_TARGETS, STATIC_DAMAGE * 20 / STATIC_INTERVAL}, "more", new double[] {(1 - STATIC_MOVE) * 100, STATIC_RANGE});
    }

    /** One Static Wand pulse: arcs to the nearest few enemies the player can see, roughly ahead. */
    static void staticArc(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        List<LivingEntity> targets = enemiesNear(p, eye, STATIC_RANGE).stream()
                .filter(e -> center(e).subtract(eye).normalize().dot(look) > 0.35)
                .filter(e -> level.clip(new ClipContext(eye, center(e), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS)
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p)))
                .limit(STATIC_TARGETS).toList();
        for (LivingEntity e : targets) {
            fx(level, Shape.ARC, School.SHOCK, p, HAND, center(e), 0.7, 5);
            hit(p, e, KEY, DamageEvent.Kind.RANGED, STATIC_DAMAGE, p, Vec3.ZERO, true, 0);
        }
        if (!targets.isEmpty()) KitFx.magic(p, SoundEvents.BEE_LOOP_AGGRESSIVE, 0.25f, 2.0f);
    }
}
