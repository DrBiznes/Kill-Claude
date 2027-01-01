package com.killclaude.combat.spell.tome;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.TomeSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Bubble Sort: slow bubbles; Big O. */
public final class BubbleSort extends TomeSpell {
    // Bubble Sort (Uncommon): slow bubbles that burst on whatever they touch
    public static final int BUBBLE_COOLDOWN = 8;
    public static final double BUBBLE_DAMAGE = 9;
    public static final double BUBBLE_SPEED = 0.6;
    public static final int BUBBLE_LIFE = 45;
    public static final double BUBBLE_RADIUS = 2.2;
    // Its big spell, Big O: one huge bubble that takes light enemies along and bursts where you aimed
    public static final int BIGO_RECHARGE = 240;
    public static final int BIGO_LIFE = 70;
    public static final double BIGO_SPEED = 0.35;
    public static final double BIGO_SIZE = 1.8;
    public static final double BIGO_REACH = 3.5;
    public static final double BIGO_RADIUS = 5;
    public static final double BIGO_DAMAGE = 50;

    private static final ResourceLocation KEY = KcIds.id("bubble_sort");

    BubbleSort() {
        super("bubble_sort", Tier.UNCOMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String about() {
        return "slow bubbles that burst on whatever they touch, and one huge bubble that carries light enemies off and bursts";
    }

    @Override
    public int cooldown() {
        return BUBBLE_COOLDOWN;
    }

    @Override
    public void attack(ServerPlayer p, ItemStack stack) {
        bubble(p);
    }

    @Override
    public int recharge() {
        return BIGO_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        bigO(p);
    }

    @Override
    public double perSecond() {
        return perSecond(BUBBLE_DAMAGE, BUBBLE_COOLDOWN, BIGO_DAMAGE, BIGO_RECHARGE);
    }

    @Override
    public double share() {
        return TierPower.AREA;
    }

    @Override
    public Demo demo() {
        return new Demo(30, 20, 40);
    }

    /** Bubble Sort: one slow bubble. */
    static void bubble(ServerPlayer p) {
        // Not all the same way: a stream of them spreads a little, as bubbles do.
        Vec3 way = p.getLookAngle().add((p.getRandom().nextDouble() - 0.5) * 0.08, (p.getRandom().nextDouble() - 0.5) * 0.08, (p.getRandom().nextDouble() - 0.5) * 0.08);
        SpellBoltEntity.fire(p, BUBBLE_BOLT, way, BUBBLE_SPEED, BUBBLE_LIFE);
        KitFx.sound(p, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.9f, 0.8f + p.getRandom().nextFloat() * 0.6f);
    }

    /** A bubble bursts: everyone near is hurt, the one it touched no more than the others. */
    static void bubblePops(ServerPlayer owner, Vec3 at) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.HIT, School.FROST, owner, at, new Vec3(0, -1, 0), 1.3, 0);
        fx(level, Shape.RING, School.FROST, owner, at, Vec3.ZERO, BUBBLE_RADIUS * 0.7, 0);
        KitFx.sound(level, at, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.5f, 0.6f);
        KitFx.sound(level, at, SoundEvents.PLAYER_SPLASH, 0.4f, 1.6f);
        for (LivingEntity e : enemiesNear(owner, at, BUBBLE_RADIUS)) {
            hit(owner, e, KEY, DamageEvent.Kind.AREA, BUBBLE_DAMAGE, owner, away(at, e, 0.15, 0.12), false, 0);
        }
    }

    /** Big O: a bubble as big as a room drifts to where you aimed, takes light enemies along, and bursts there. */
    static void bigO(ServerPlayer p) {
        Vec3 look = p.getLookAngle(), from = beside(p, p.getEyePosition(), look.scale(2.6));
        int life = (int) Math.clamp(aim(p, SpellTuning.AIM_RANGE).distanceTo(from) / BIGO_SPEED, 6, BIGO_LIFE);
        fx(p.serverLevel(), Shape.CAST, School.FROST, p, p.position(), Vec3.ZERO, 1.3, 14);
        SpellBoltEntity bubble = SpellBoltEntity.fire(p, BIG_BUBBLE_BOLT, look, BIGO_SPEED, life);
        bubble.setPos(from);
        KitFx.sound(p, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1.5f, 0.6f);
        KitFx.sound(p, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6f, 0.6f);
    }

    /** Whoever the big bubble meets on its way is drawn inside and goes with it. */
    static void bubblePasses(ServerPlayer p, Vec3 at) {
        for (LivingEntity e : enemiesNear(p, at, BIGO_REACH)) {
            if (heavy(e)) {
                slow(e, 20);
                continue;
            }
            Vec3 in = at.subtract(center(e));
            e.setDeltaMovement(in.scale(Math.min(1, 0.45 / Math.max(0.1, in.length()))).scale(Math.min(1, in.length())));
            e.fallDistance = 0;
            e.hurtMarked = true;
        }
    }

    static void bubbleBursts(ServerPlayer p, Vec3 at) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.BLAST, School.FROST, p, at, Vec3.ZERO, BIGO_RADIUS, 0);
        fx(level, Shape.RING, School.FROST, p, floorUnder(level, p, at).add(0, 0.1, 0), Vec3.ZERO, BIGO_RADIUS * 1.5, 0);
        KitFx.sound(level, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.5f, 0.5f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 1.5f);
        Push.blast(level, at, BIGO_RADIUS, LooseHits.METEOR, p);
        for (LivingEntity e : enemiesNear(p, at, BIGO_RADIUS)) {
            if (!clear(level, p, at, center(e))) continue;
            e.fallDistance = 0;
            areaHit(p, e, KEY, BIGO_DAMAGE, away(at, e, 0.9, 0.6), 4, 0.6);
        }
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(BUBBLE_BOLT, BIG_BUBBLE_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType BUBBLE_BOLT = new BoltType("bubble") {
        @Override
        public double damage(SpellBoltEntity bolt) {
            return BUBBLE_DAMAGE;
        }

        @Override
        public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
            bubblePops(owner, center(target));
        }

        @Override
        public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
            bubblePops(owner, at);
        }

        @Override
        public void expired(ServerPlayer owner, SpellBoltEntity bolt) {
            bubblePops(owner, bolt.position());
        }
    };

    public static final BoltType BIG_BUBBLE_BOLT = new BoltType("big_bubble") {
        @Override
        public boolean passes() {
            return true;
        }

        @Override
        public void passing(ServerPlayer owner, Vec3 at, int age) {
            bubblePasses(owner, at);
        }

        @Override
        public void burst(ServerPlayer owner, Vec3 at) {
            bubbleBursts(owner, at);
        }
    };
}
