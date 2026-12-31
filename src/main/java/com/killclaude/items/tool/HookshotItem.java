package com.killclaude.items.tool;

import com.killclaude.KcIds;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * The Hookshot (COMBAT §2.7). Hold RMB: fire, reel in and hang on. Let go, or jump, to fly off. A press
 * that has caught nothing yet stays live: it fires as soon as something to hold comes under the crosshair.
 * What it brought and still holds ({@link HookCargo}) is thrown by the next press of either button.
 */
public final class HookshotItem extends ActionItem {
    /** Blocks a hook bites into. The block itself is {@code killclaude:grapple_anchor}. */
    public static final TagKey<Block> ANCHORS = TagKey.create(Registries.BLOCK, KcIds.id("grapple_anchors"));

    /** Players whose current press has had its catch. The next one needs a new press. */
    private final Set<UUID> spent = new HashSet<>();
    private static final java.util.Map<UUID, HookCargo> CARGO = new java.util.HashMap<>();

    public HookshotItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.TOOL;
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        HookCargo cargo = CARGO.get(player.getUUID());
        // One that got lost on the way must never keep the Hookshot from firing.
        if (cargo != null && !cargo.carriedBy(player)) {
            cargo.setDown(player);
            CARGO.remove(player.getUUID());
            cargo = null;
        }
        if (cargo != null) {
            this.spent.add(player.getUUID());
            cargo.toss(player);
            return;
        }
        if (!secondary) return;
        this.spent.remove(player.getUUID());
        // A hook on its way back is no reason to wait: that is how you go from anchor to anchor.
        HookEntity old = HookEntity.live(player);
        if (ready(player) && (old == null || old.mode() == HookEntity.Mode.RETURNING)) fire(player, aim(player));
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (secondaryTicks <= 0 || this.spent.contains(player.getUUID()) || !ready(player) || HookEntity.live(player) != null) return;
        HookAim.Target target = aim(player);
        if (target != null) fire(player, target);
    }

    private static @Nullable HookAim.Target aim(ServerPlayer player) {
        return HookAim.find(player, HookAim.anchorsNear(player.level(), player.getEyePosition(), HookMotion.RANGE + 1));
    }

    private static void fire(ServerPlayer player, @Nullable HookAim.Target target) {
        HookEntity.fire(player, target);
        KitFx.sound(player, SoundEvents.CROSSBOW_SHOOT, 0.7f, 1.5f);
    }

    @Override
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
        if (secondary) HookEntity.letGo(player);
    }

    @Override
    public void deselected(ServerPlayer player) {
        HookCargo cargo = CARGO.get(player.getUUID());
        if (cargo != null) cargo.setDown(player);
        HookEntity.letGo(player);
        this.spent.remove(player.getUUID());
    }

    /** From now on this player's line holds that, until {@link #unload}. */
    public static void load(ServerPlayer player, HookCargo cargo) {
        CARGO.put(player.getUUID(), cargo);
    }

    public static void unload(ServerPlayer player, HookCargo cargo) {
        CARGO.remove(player.getUUID(), cargo);
    }

    /** This player's line holds something. */
    public static boolean loaded(ServerPlayer player) {
        return CARGO.containsKey(player.getUUID());
    }

    static void clearCargo() {
        CARGO.clear();
    }

    /** The hook took hold of something. */
    void caught(ServerPlayer player) {
        this.spent.add(player.getUUID());
    }

    /** The hook is back with nothing. */
    void missed(ServerPlayer player) {
        rechargeCooldown(player, HookMotion.MISS_COOLDOWN_TICKS);
    }
}
