package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.RefillItem;
import com.killclaude.items.Tokens;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Black Hole (docs/SUBAGENTS.md §2): at the crosshair it curls up into a ball that drags in enemies, loose things and pickups, then
 * spits it all out, and the pickups land at its owner's feet with bullets on top. Never items or weapons, nothing a player threw away, and
 * bosses don't budge.
 */
final class BlackHole implements Ability {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_black_hole");
    private static final int WAIT = 900, WIND_UP = 10, TICKS = 80, BULLETS = 12;
    private static final double AIM = 24, PULL = 8, SPIT = 5, DAMAGE = 30;

    private int ticks, lasts;
    private double pull;
    private Sheet has = Sheet.NONE;
    private Vec3 middle = Vec3.ZERO;
    private final List<ItemEntity> caught = new ArrayList<>();
    /** Whom only a bigger hole reaches. A gap that a plain one would have kept them out of doesn't get them either. */
    private final Set<Integer> outer = new HashSet<>();
    private @Nullable PropEntity ball;

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        this.has = has;
        pull = PULL * has.times(Boost.SIZE);
        lasts = Math.round(TICKS * has.times(Boost.LINGER));
        ServerLevel level = owner.serverLevel();
        Vec3 eye = owner.getEyePosition();
        BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 hit = SableBridge.toWorld(level, wall.getLocation());
        // Off the floor or wall it was aimed at, so that there is room round it.
        middle = wall.getType() == HitResult.Type.MISS ? hit : hit.add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.9));
        // Aimed where there is nothing for it: it goes to the enemy by the crosshair, or the nearest.
        if (Targets.near(owner, middle, pull).isEmpty()) {
            var enemy = Targets.aimedOrNear(owner, AIM);
            if (enemy != null) middle = enemy.getBoundingBox().getCenter().add(0, 0.6, 0);
        }
        caught.clear();
        outer.clear();
        if (Targets.near(owner, middle, pull).isEmpty() && pickups(owner).isEmpty()
                && SableBridge.bodies(level).stream().noneMatch(body -> !body.pinned() && body.position().distanceTo(middle) < pull)) return false;
        ticks = -WIND_UP;
        pet.play("black_hole");
        KitFx.sound(pet, SoundEvents.BEACON_ACTIVATE, 0.8f, 1.8f);
        return true;
    }

    private List<ItemEntity> pickups(ServerPlayer owner) {
        return owner.level().getEntitiesOfClass(ItemEntity.class, new AABB(middle, middle).inflate(pull), item -> wanted(item, owner));
    }

    private boolean wanted(ItemEntity item, ServerPlayer owner) {
        if (!item.isAlive() || item.position().distanceTo(middle) > pull) return false;
        ItemStack stack = item.getItem();
        if (stack.is(ItemModule.TOKEN_COIN.get())) return Tokens.mine(item, owner);
        if (ItemKind.of(stack) != ItemKind.AMMO && !stack.has(DataComponents.FOOD) && !(stack.getItem() instanceof RefillItem)) return false;
        // Not what somebody threw away, what is another player's, or what is only on show.
        return item.getOwner() == null && (item.getTarget() == null || item.getTarget().equals(owner.getUUID())) && !item.hasPickUpDelay();
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        pet.errand(middle);
        if (ticks < 0) {
            ticks++;
            return true;
        }
        if (ticks == 0) {
            pet.setInvisible(true);
            ball = PropEntity.spawn(SubagentProps.BLACK_HOLE.get(), owner, middle.add(0, -0.6 * has.times(Boost.SIZE), 0), lasts + 2, Shape.lookOf(pet));
            ball.big(has.times(Boost.SIZE));
            for (LivingEntity enemy : Targets.near(owner, middle, pull)) outer.add(enemy.getId());
            for (LivingEntity enemy : Targets.near(owner, middle, PULL)) outer.remove(enemy.getId());
            KitFx.sound(level, middle, SoundEvents.PORTAL_TRIGGER, 0.35f, 1.6f);
        }
        pull(owner);
        dust(level);
        if (++ticks < lasts) return true;
        spit(pet, owner);
        drop();
        pet.setInvisible(false);
        pet.errand(null);
        return false;
    }

    private void pull(ServerPlayer owner) {
        for (LivingEntity enemy : Targets.near(owner, middle, pull)) {
            if (enemy instanceof BossEntity) continue;
            Vec3 to = middle.subtract(enemy.getBoundingBox().getCenter());
            double far = to.length();
            Vec3 way = to.scale(Math.min(0.35, far * 0.2) / Math.max(far, 1.0e-3));
            if (outer.contains(enemy.getId()) && edge(enemy, way)) continue;
            enemy.setDeltaMovement(way.x, Math.max(way.y * 0.6, enemy.getDeltaMovement().y), way.z);
            enemy.hurtMarked = true;
        }
        Push.draw(owner.serverLevel(), middle, pull, 5, owner);
        for (ItemEntity item : pickups(owner)) if (!caught.contains(item)) caught.add(item);
        for (ItemEntity item : caught) {
            if (!item.isAlive()) continue;
            Vec3 to = middle.subtract(item.position());
            double far = to.length();
            item.setDeltaMovement(to.scale(Math.min(0.5, far * 0.3) / Math.max(far, 1.0e-3)));
            item.hasImpulse = true;
        }
    }

    /** Whether this one stands, and where it would be pulled next there is no floor. */
    private static boolean edge(LivingEntity enemy, Vec3 way) {
        Vec3 flat = way.multiply(1, 0, 1);
        if (!enemy.onGround() || flat.lengthSqr() < 1.0e-4) return false;
        AABB next = enemy.getBoundingBox().move(flat.add(flat.normalize().scale(0.5)));
        return enemy.level().noCollision(enemy, next.expandTowards(0, -3, 0));
    }

    /** Dust spiralling in. */
    private void dust(ServerLevel level) {
        for (int i = 0; i < 4; i++) {
            double a = ticks * 0.4 + i * Math.PI / 2, r = (3.0 - (ticks + i * 5) % 20 * 0.13) * has.times(Boost.SIZE);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, middle.x + Math.cos(a) * r, middle.y + Math.sin(a * 0.7) * 0.6, middle.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.SMOKE, middle.x - Math.cos(a) * r, middle.y, middle.z - Math.sin(a) * r, 1, 0.1, 0.1, 0.1, 0);
        }
    }

    private void spit(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        for (LivingEntity enemy : Targets.near(owner, middle, SPIT)) {
            Vec3 push = enemy.getBoundingBox().getCenter().subtract(middle).multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.4, 0);
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, DAMAGE * has.times(Boost.PUNCH), 1, push);
        }
        Push.blast(level, middle, SPIT, 8, owner);
        for (ItemEntity item : caught) {
            if (!item.isAlive()) continue;
            item.setPos(owner.position().add(0, 0.3, 0));
            item.setDeltaMovement(Vec3.ZERO);
            item.hasImpulse = true;
            if (!item.getItem().is(ItemModule.TOKEN_COIN.get())) item.setNoPickUpDelay();
        }
        caught.clear();
        for (ItemStack bullets : GunKit.bullets(BULLETS)) owner.getInventory().placeItemBackInInventory(bullets);
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16;
            level.sendParticles(ParticleTypes.END_ROD, middle.x, middle.y, middle.z, 0, Math.cos(a), 0, Math.sin(a), 0.4);
        }
        KitFx.sound(level, middle, SoundEvents.LLAMA_SPIT, 1.2f, 0.7f);
    }

    @Override
    public void drop() {
        if (ball != null) ball.discard();
        ball = null;
        caught.clear();
    }
}
