package com.killclaude.combat.spell.staff;

import static com.killclaude.combat.spell.Magic.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.spell.BoltType;
import com.killclaude.combat.spell.Magic;
import com.killclaude.combat.spell.SpellBoltEntity;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.StaffSpell;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Extended Thinking: a drawn arrow of light; Conclusion. */
public final class ExtendedThinking extends StaffSpell {
    // Extended Thinking (Common): hold to draw an arrow of light, let go to loose it
    /** Ticks to a full draw. A full one goes through everyone. */
    public static final int THINK_FULL = 30;
    public static final int THINK_COOLDOWN = 6;
    public static final double THINK_LEAST = 7;
    public static final double THINK_DAMAGE = 46;
    public static final double THINK_SPEED = 2.6;
    public static final double THINK_HALF_WIDTH = 0.5;
    // Its big spell, Conclusion: three full arrows at once, without the wait
    public static final int CONCLUSION_RECHARGE = 200;
    public static final double CONCLUSION_DAMAGE = 27;
    public static final double CONCLUSION_FAN = 12;

    private static final ResourceLocation KEY = KcIds.id("extended_thinking");

    ExtendedThinking() {
        super("extended_thinking", Tier.COMMON);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY);
    }

    @Override
    public String about() {
        return "hold to draw an arrow of light that hits harder the longer it is held, and three full arrows at once";
    }

    @Override
    public int cooldown() {
        return THINK_COOLDOWN;
    }

    @Override
    public String move() {
        return "thrust";
    }

    @Override
    public boolean charges() {
        return true;
    }

    @Override
    public void charging(ServerPlayer p, int held) {
        thinking(p, held);
    }

    @Override
    public void loose(ServerPlayer p, ItemStack stack, int held) {
        shoot(p, held);
    }

    @Override
    public int recharge() {
        return CONCLUSION_RECHARGE;
    }

    @Override
    public void big(ServerPlayer p, ItemStack stack) {
        conclusion(p);
    }

    /** One whole arrow after the other, and one of the three of its big spell. */
    @Override
    public double perSecond() {
        return perSecond(THINK_DAMAGE, THINK_FULL + THINK_COOLDOWN, CONCLUSION_DAMAGE, CONCLUSION_RECHARGE);
    }

    @Override
    public Demo demo() {
        return new Demo(32, 12, 28);
    }

    /** Extended Thinking, while the button is held: the arrow gathers, and a chime says when it is whole. */
    static void thinking(ServerPlayer p, int held) {
        if (held > THINK_FULL + 1) return;
        float part = Math.min(1, held / (float) THINK_FULL);
        if (held % 8 == 1) {
            fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 0.6 + 0.9 * part, 9);
            KitFx.magic(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, 0.8f + part);
        }
        if (held == THINK_FULL) {
            fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), 0.7, 0);
            KitFx.magic(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
        }
    }

    /** Extended Thinking, let go: the arrow does more the longer it was held, and a whole one goes through everyone. */
    static void shoot(ServerPlayer p, int held) {
        double part = Math.min(1, held / (double) THINK_FULL);
        arrow(p, p.getLookAngle(), part >= 1, Mth.lerp(part, THINK_LEAST, THINK_DAMAGE));
        KitFx.magic(p, SoundEvents.TRIDENT_THROW.value(), 0.6f + 0.6f * (float) part, 1.8f - 0.9f * (float) part);
        if (part >= 1) KitFx.magic(p, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 1.6f);
    }

    private static void arrow(ServerPlayer p, Vec3 way, boolean great, double damage) {
        SpellBoltEntity.fire(p, great ? GREAT_ARROW_BOLT : ARROW_BOLT, way, THINK_SPEED, SpellTuning.WAND_BOLT_LIFE).power(damage);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, way, great ? 0.6 : 0.25, 0);
    }

    /** Conclusion: three whole arrows at once. */
    static void conclusion(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (int i = -1; i <= 1; i++) arrow(p, look.yRot((float) Math.toRadians(i * CONCLUSION_FAN)), true, CONCLUSION_DAMAGE);
        fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.5, 10);
        KitFx.magic(p, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.9f, 1.3f);
        KitFx.magic(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
    }

    @Override
    public List<BoltType> bolts() {
        return List.of(ARROW_BOLT, GREAT_ARROW_BOLT);
    }

    // --- bolts ----------------------------------------------------------------------------------

    public static final BoltType ARROW_BOLT = arrowBolt("arrow", false);
    public static final BoltType GREAT_ARROW_BOLT = arrowBolt("great_arrow", true);

    private static BoltType arrowBolt(String id, boolean great) {
        return new BoltType(id) {
            @Override
            public double damage(SpellBoltEntity bolt) {
                return bolt.power();
            }

            @Override
            public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
                ServerLevel level = owner.serverLevel();
                Magic.hit(owner, target, KEY, DamageEvent.Kind.RANGED, bolt.power(), bolt, push(bolt).scale(great ? 3 : 1), true, great ? 4 : 1);
                fx(level, Shape.HIT, School.LIGHT, owner, center(target), bolt.getDeltaMovement().normalize(), great ? 1.3 : 0.6, 0);
                KitFx.magic(level, bolt.position(), SoundEvents.TRIDENT_HIT, great ? 1.0f : 0.5f, great ? 0.8f : 1.5f);
            }

            @Override
            public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
                fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), great ? 1.2 : 0.5, 0);
            }

            @Override
            public double through() {
                return great ? THINK_HALF_WIDTH : 0;
            }
        };
    }
}
