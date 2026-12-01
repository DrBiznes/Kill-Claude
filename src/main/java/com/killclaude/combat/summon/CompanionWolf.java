package com.killclaude.combat.summon;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The first companion (COMBAT §2.3b, docs/m1b/arsenal.md §4b): a summoned wolf. Vanilla wolf look,
 * our own AI: it follows its owner and bites the whip-tagged enemy, else the nearest enemy near its
 * owner. Bites go through the damage pipeline with the owner as attacker. Never saved; it removes
 * itself as soon as its owner dies, leaves, changes dimension or is out of a combat zone, so every
 * exit route clears it.
 */
public class CompanionWolf extends Wolf implements PlayerAlly {
    private @Nullable UUID ownerId;
    private @Nullable LivingEntity focus;
    private int biteCooldown;

    public CompanionWolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    void bind(ServerPlayer owner) {
        this.ownerId = owner.getUUID();
        setTame(true, false);
        setOwnerUUID(owner.getUUID());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(SummonTuning.WOLF_HEALTH);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SummonTuning.WOLF_SPEED);
        setHealth(SummonTuning.WOLF_HEALTH);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new HuntGoal());
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.3, 5.0f, 2.0f));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        // No target goals: the hunt goal picks targets itself.
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer owner = owner();
        if (owner == null || !owner.isAlive() || owner.level() != level() || !CombatZones.isCombatZone(owner)) {
            SummonModule.dismiss(this, false);
            return;
        }
        if (biteCooldown > 0) biteCooldown--;
    }

    public @Nullable ServerPlayer owner() {
        if (ownerId == null || !(level() instanceof ServerLevel server)) return null;
        return server.getServer().getPlayerList().getPlayer(ownerId);
    }

    public @Nullable UUID ownerId() {
        return ownerId;
    }

    public @Nullable LivingEntity focus() {
        return focus;
    }

    /** Teal collar: the player colour. */
    @Override
    public DyeColor getCollarColor() {
        return DyeColor.CYAN;
    }

    /** No petting, feeding, sitting or dyeing: it's a summon, not a pet. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return false;
    }

    @Override
    public @Nullable Wolf getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public void die(DamageSource source) {
        // No "Wolf was slain" chat line to the owner: it's a summon.
        setOwnerUUID(null);
        super.die(source);
        if (level() instanceof ServerLevel server) KitFx.particles(server, KitFx.TEAL, position().add(0, 0.5, 0), 12, 0.3, 0.05);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Picks and bites targets. While it has one, it's angry (the vanilla angry face). */
    private final class HuntGoal extends Goal {
        private int retarget;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--retarget > 0 && focus != null && valid(focus)) return true;
            retarget = 10;
            focus = pick();
            return focus != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            focus = null;
            setRemainingPersistentAngerTime(0);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = focus;
            ServerPlayer owner = owner();
            if (target == null || owner == null) return;
            setRemainingPersistentAngerTime(20);
            getLookControl().setLookAt(target, 30f, 30f);
            double reach = getBbWidth() / 2 + target.getBbWidth() / 2 + SummonTuning.WOLF_REACH;
            double dist = position().distanceTo(target.position());
            if (dist > reach) {
                getNavigation().moveTo(target, SummonTuning.WOLF_CHASE_SPEED);
                return;
            }
            getNavigation().stop();
            if (biteCooldown > 0) return;
            biteCooldown = SummonTuning.WOLF_BITE_INTERVAL;
            boolean tagged = SummonModule.isTagged(owner, target);
            double dmg = SummonTuning.WOLF_BITE_DAMAGE * (tagged ? 1 + SummonTuning.TAG_COMPANION_BONUS : 1);
            Vec3 push = target.position().subtract(position()).normalize().scale(0.2).add(0, 0.08, 0);
            Combat.api().damage(DamageEvent.of(owner, target, SummonModule.WOLF_WHISTLE.getId(), DamageEvent.Kind.MELEE, dmg)
                    .direct(CompanionWolf.this).knockback(push).hitStop(1));
            swing(InteractionHand.MAIN_HAND);
            ServerLevel server = (ServerLevel) level();
            KitFx.sound(server, target.position(), SoundEvents.FOX_BITE, 0.9f, tagged ? 1.3f : 1.0f);
            KitFx.particles(server, tagged ? KitFx.TEAL : KitFx.TEAL_SMALL, target.getBoundingBox().getCenter(), tagged ? 8 : 4, 0.2, 0.04);
        }

        /** The whip-tagged enemy if any, else the enemy nearest this wolf within reach of its owner. */
        private @Nullable LivingEntity pick() {
            ServerPlayer owner = owner();
            if (owner == null) return null;
            LivingEntity tagged = SummonModule.tagged(owner);
            if (tagged != null && valid(tagged)) return tagged;
            LivingEntity best = null;
            double bestD = Double.MAX_VALUE;
            double r = SummonTuning.WOLF_LEASH;
            for (Entity e : level().getEntities(CompanionWolf.this, new AABB(owner.blockPosition()).inflate(r), e -> valid(e))) {
                double d = distanceToSqr(e);
                if (d < bestD) {
                    bestD = d;
                    best = (LivingEntity) e;
                }
            }
            return best;
        }

        private boolean valid(Entity e) {
            ServerPlayer owner = owner();
            return owner != null && KitTargeting.isValidTarget(owner, e) && e.distanceTo(owner) <= SummonTuning.WOLF_LEASH;
        }
    }

    /** Puts a fresh wolf beside its owner. */
    static CompanionWolf summon(ServerPlayer owner) {
        CompanionWolf wolf = new CompanionWolf(SummonModule.COMPANION_WOLF.get(), owner.level());
        Vec3 side = owner.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) Math.toRadians(owner.getRandom().nextBoolean() ? 60 : -60));
        BlockPos at = BlockPos.containing(owner.position().add(side.scale(1.5)));
        if (!owner.level().getBlockState(at).isAir()) at = owner.blockPosition();
        wolf.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, owner.getYRot(), 0);
        wolf.bind(owner);
        owner.level().addFreshEntity(wolf);
        return wolf;
    }
}
