package com.killclaude.items;

import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellItems.WandItem;
import com.killclaude.combat.spell.Spells;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemServer.State;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Ensemble (docs/m2b/items.md): the guns and wands on your hotbar float behind you, and when you attack with whatever
 * you hold, they fire along at what you aim at. Each keeps the pace it would have in your hand, reloads included, so one
 * adds exactly its share of its own damage however fast you attack. They use no ammo. Everyone sees them.
 */
public final class Ensemble {
    private Ensemble() {}

    /** Which weapons float behind a player, left to right, for the clients. Not saved: it follows the hotbar. */
    private static Supplier<AttachmentType<List<ItemStack>>> floating;

    static void register(DeferredRegister<AttachmentType<?>> attachments) {
        floating = attachments.register("ensemble", () -> AttachmentType.builder(() -> List.<ItemStack>of())
                .sync(ItemStack.LIST_STREAM_CODEC).build());
    }

    /** Either side. */
    public static List<ItemStack> of(Player player) {
        return player.getExistingData(floating).orElse(List.of());
    }

    /**
     * Where a weapon floats, from the player's feet: x to their right, y up, z behind them, in blocks.
     *
     * @param i its place in {@link #of}
     */
    public static Vec3 spot(int i, int count) {
        double across = i - (count - 1) / 2.0;
        return new Vec3(across * 0.55, 2.25 - Math.abs(across) * 0.16, 0.55);
    }

    static boolean plays(ItemStack stack) {
        return GunKit.isGun(stack) || stack.getItem() instanceof WandItem;
    }

    /** Whether there would ever be two weapons to play together. */
    static boolean useful(ServerPlayer player) {
        int weapons = 0, along = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (plays(stack)) along++;
            if (com.killclaude.combat.loot.WeaponLoot.isWeapon(stack)) weapons++;
        }
        return along > 0 && Math.max(weapons, along) > 1;
    }

    /** Hotbar slots that play along, everything but the one in hand. */
    private static List<Integer> slots(ServerPlayer player) {
        Inventory inv = player.getInventory();
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < Inventory.getSelectionSize(); i++) if (i != inv.selected && plays(inv.getItem(i))) out.add(i);
        return out;
    }

    /** Every tick: what floats follows the hotbar. */
    static void tick(ServerPlayer player, int copies) {
        List<ItemStack> before = of(player);
        if (copies == 0) {
            if (!before.isEmpty()) player.removeData(floating);
            return;
        }
        List<Integer> slots = slots(player);
        boolean same = slots.size() == before.size();
        for (int i = 0; same && i < before.size(); i++) same = sameWeapon(before.get(i), player.getInventory().getItem(slots.get(i)));
        if (!same) player.setData(floating, slots.stream().map(i -> player.getInventory().getItem(i).copy()).toList());
    }

    static void clear(ServerPlayer player) {
        player.removeData(floating);
    }

    /** Ammo and recharge change all the time and don't show. */
    private static boolean sameWeapon(ItemStack a, ItemStack b) {
        return ItemStack.isSameItem(a, b) && Objects.equals(GunBuilds.buildId(a), GunBuilds.buildId(b));
    }

    /** The player shot, cast, swung or threw. */
    static void attacked(TriggerContext ctx) {
        if (ctx.procDepth() > 0 || !(ctx.owner() instanceof ServerPlayer player)) return;
        State s = ItemServer.state(player);
        int copies = s == null ? 0 : s.counts[Passive.ENSEMBLE.ordinal()];
        if (copies == 0) return;
        double share = ItemTuning.ENSEMBLE_SHARE * Passive.ENSEMBLE.strength(copies);
        List<Integer> slots = slots(player);
        double now = ItemServer.now(player);
        Vec3 aim = null;
        for (int i = 0; i < slots.size(); i++) {
            int slot = slots.get(i);
            if (now < s.alongReadyAt[slot]) continue;
            if (aim == null) aim = Spells.aim(player, ItemTuning.ENSEMBLE_RANGE);
            ItemStack stack = player.getInventory().getItem(slot);
            Vec3 from = from(player, spot(i, slots.size()));
            int pace = stack.getItem() instanceof WandItem wand ? Spells.along(player, wand.wand(), share, from, aim)
                    : GunKit.fireAlong(player, stack, share, from, aim);
            if (pace <= 0) continue;
            s.alongReadyAt[slot] = now + pace;
            // Each place has its own note of one chord, so a full hotbar sounds like an orchestra.
            KitFx.sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.35f, CHORD[slot]);
            KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, from, 3, 0.08, 0);
        }
        if (aim != null) PassiveTriggers.show(player, Passive.ENSEMBLE);
    }

    /** C major over two octaves, by hotbar slot. */
    private static final float[] CHORD = {0.53f, 0.67f, 0.79f, 0.94f, 1.06f, 1.33f, 1.59f, 1.68f, 2f};

    /** The spot in the world, or the eye if a wall or ceiling is in between. */
    private static Vec3 from(ServerPlayer player, Vec3 spot) {
        double yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 behind = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 at = player.position().add(right.scale(spot.x)).add(0, spot.y, 0).add(behind.scale(spot.z));
        Vec3 eye = player.getEyePosition();
        boolean open = player.level().clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
        return open ? at : eye;
    }
}
