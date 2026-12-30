package com.killclaude.subagent;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.RefillItem;
import com.killclaude.items.Tokens;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Fetch's ability: it flies through the room, takes along every Token, bullet, bite and patch that lies there, and comes back with them
 * and a few bullets of its own. The things stay in the world all the time: it only moves them. Never items or weapons, and nothing a
 * player threw away.
 */
final class FetchSweep implements Ability {
    private final List<ItemEntity> load = new ArrayList<>(), left = new ArrayList<>();
    private @Nullable ItemEntity goal;
    private int ticks;

    @Override
    public int waitTicks() {
        return SubagentTuning.FETCH_WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        load.clear();
        left.clear();
        left.addAll(pet.level().getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(SubagentTuning.FETCH_RANGE), item -> wanted(item, owner)));
        // With nothing lying about it still brings its bullets, if there is a fight to need them in.
        if (left.isEmpty() && !Fights.on(owner)) return false;
        ticks = 0;
        goal = null;
        pet.chirp(1.5f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        load.removeIf(item -> !item.isAlive());
        Vec3 basket = pet.position().add(0, 0.2, 0);
        load.forEach(item -> move(item, basket));
        if (++ticks > SubagentTuning.FETCH_TICKS) left.clear();
        if (goal == null || !goal.isAlive()) {
            left.removeIf(item -> !item.isAlive());
            goal = left.stream().min(Comparator.comparingDouble(pet::distanceToSqr)).orElse(null);
        }
        if (goal != null) {
            pet.errand(goal.position().add(0, 0.3, 0));
            if (pet.position().distanceTo(goal.position()) > 1.5) return true;
            left.remove(goal);
            load.add(goal);
            goal = null;
            KitFx.sound(pet, SoundEvents.ITEM_PICKUP, 0.4f, 1.2f + Math.min(load.size(), 8) * 0.08f);
            return true;
        }
        pet.errand(owner.position().add(0, 1.1, 0));
        if (pet.distanceTo(owner) > 2.5 && ticks < SubagentTuning.FETCH_TICKS + 60) return true;
        handOver(pet, owner);
        return false;
    }

    private void handOver(SubagentEntity pet, ServerPlayer owner) {
        for (ItemEntity item : load) {
            move(item, owner.position().add(0, 0.3, 0));
            if (!item.getItem().is(ItemModule.TOKEN_COIN.get())) item.setNoPickUpDelay();
        }
        for (ItemStack bullets : GunKit.bullets(SubagentTuning.FETCH_BULLETS)) owner.getInventory().placeItemBackInInventory(bullets);
        load.clear();
        pet.errand(null);
        pet.play("give");
        pet.chirp(1.7f);
    }

    private static void move(ItemEntity item, Vec3 at) {
        item.setPos(at);
        item.setDeltaMovement(Vec3.ZERO);
        item.hasImpulse = true;
    }

    @Override
    public void drop() {
        load.clear();
        left.clear();
        goal = null;
    }

    private static boolean wanted(ItemEntity item, ServerPlayer owner) {
        if (!item.isAlive() || item.distanceTo(owner) > SubagentTuning.FETCH_RANGE) return false;
        ItemStack stack = item.getItem();
        if (stack.is(ItemModule.TOKEN_COIN.get())) return Tokens.mine(item, owner);
        if (ItemKind.of(stack) != ItemKind.AMMO && !stack.has(DataComponents.FOOD) && !(stack.getItem() instanceof RefillItem)) return false;
        // Not what somebody threw away, what is another player's, or what is only on show.
        return item.getOwner() == null && (item.getTarget() == null || item.getTarget().equals(owner.getUUID())) && !item.hasPickUpDelay();
    }
}
