package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Tokens;
import com.killclaude.items.RefillItem;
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

/** Runs to Tokens, bullets, food and patches, and brings a basket of them back. The things stay in the world all the time: it only moves them. */
final class FetchJob implements Job {
    /** On what it has brought once, so that a full pack doesn't send it back and forth. */
    private static final String BROUGHT = "kc_fetched";

    private final SubagentEntity pet;
    private final List<ItemEntity> load = new ArrayList<>();
    private @Nullable ItemEntity goal;
    private int wait = 20, since;

    FetchJob(SubagentEntity pet) {
        this.pet = pet;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (wait > 0) wait--;
        load.removeIf(item -> !item.isAlive() || comesByItself(item, owner));
        Vec3 basket = pet.position().add(pet.getLookAngle().multiply(-0.35, 0, -0.35)).add(0, 0.55, 0);
        load.forEach(item -> move(item, basket));
        if (goal == null && load.isEmpty()) {
            if (wait > 0 || pet.tickCount % 10 != 0) return false;
            goal = nearest(owner, SubagentTuning.FETCH_RANGE * 2);
            since = 0;
            return goal != null;
        }
        if (++since > SubagentTuning.FETCH_GIVE_UP) {
            if (goal != null) goal.addTag(BROUGHT);
            goal = null;
            if (load.isEmpty()) return false;
            handOver(owner);
            return true;
        }
        if (goal != null && !wanted(goal, owner)) goal = null;
        if (goal == null) {
            if (!load.isEmpty()) bringBack(owner);
            return true;
        }
        pet.walkTo(goal.position(), 1.1);
        if (pet.position().distanceTo(goal.position()) > 1.3) return true;
        load.add(goal);
        KitFx.sound(pet, SoundEvents.ITEM_PICKUP, 0.4f, 1.4f + load.size() * 0.1f);
        // While it is there, whatever else lies about.
        goal = load.size() < SubagentTuning.FETCH_LOAD ? nearest(owner, SubagentTuning.FETCH_ROUND) : null;
        since = 0;
        return true;
    }

    private @Nullable ItemEntity nearest(ServerPlayer owner, double from) {
        return pet.level().getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(SubagentTuning.FETCH_RANGE), i -> wanted(i, owner) && !load.contains(i) && pet.distanceTo(i) <= from)
                .stream().min(Comparator.comparingDouble(pet::distanceToSqr)).orElse(null);
    }

    private void bringBack(ServerPlayer owner) {
        pet.walkTo(owner.position(), 1.0);
        if (pet.distanceTo(owner) < 2) handOver(owner);
    }

    private void handOver(ServerPlayer owner) {
        for (ItemEntity item : load) {
            move(item, owner.position().add(0, 0.3, 0));
            item.addTag(BROUGHT);
            if (!item.getItem().is(ItemModule.TOKEN_COIN.get())) item.setNoPickUpDelay();
        }
        drop();
        wait = SubagentTuning.FETCH_EVERY;
        pet.play("give");
        pet.chirp(1.5f);
    }

    private static void move(ItemEntity item, Vec3 at) {
        item.setPos(at);
        item.setDeltaMovement(Vec3.ZERO);
        item.hasImpulse = true;
    }

    @Override
    public void drop() {
        load.clear();
        goal = null;
        since = 0;
    }

    /** Tokens near a player fly over without help. */
    private static boolean comesByItself(ItemEntity item, ServerPlayer owner) {
        return item.getItem().is(ItemModule.TOKEN_COIN.get()) && item.distanceTo(owner) < ItemTuning.COIN_MAGNET_RANGE - 0.5;
    }

    private static boolean wanted(ItemEntity item, ServerPlayer owner) {
        if (!item.isAlive() || item.getTags().contains(BROUGHT) || item.distanceTo(owner) > SubagentTuning.FETCH_RANGE) return false;
        ItemStack stack = item.getItem();
        if (stack.is(ItemModule.TOKEN_COIN.get())) return item.tickCount >= ItemTuning.COIN_FREE_TICKS && Tokens.mine(item, owner) && !comesByItself(item, owner);
        if (ItemKind.of(stack) != ItemKind.AMMO && !stack.has(DataComponents.FOOD) && !(stack.getItem() instanceof RefillItem)) return false;
        // Not what somebody threw away, what is another player's, or what is only on show.
        return item.getOwner() == null && (item.getTarget() == null || item.getTarget().equals(owner.getUUID())) && !item.hasPickUpDelay()
                && item.distanceTo(owner) > 2;
    }
}
