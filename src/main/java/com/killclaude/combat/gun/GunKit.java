package com.killclaude.combat.gun;

import com.killclaude.KillClaude;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Gun stacks for kits, classes and dev commands. Works only in item ids and stacks, so callers never
 * touch Iron's Arms types. A missing id (Iron's Arms renamed something) logs and yields an empty stack.
 */
public final class GunKit {
    private GunKit() {}

    /** A gun as it comes out of the registry: Iron's Arms guns start with a full magazine. */
    public static ItemStack gun(ResourceLocation id) {
        return stack(id, 1);
    }

    /** A set's starting gun (COMBAT §2.1). It uses ammo like any other. */
    public static ItemStack starterGun(ResourceLocation id) {
        return starter(gun(id));
    }

    /** Marks a set's weapon: the shrine won't gamble it, and nobody trades for it. */
    public static ItemStack starter(ItemStack stack) {
        if (!stack.isEmpty()) stack.set(GunModule.STARTER.get(), Unit.INSTANCE);
        return stack;
    }

    /** The gun in someone's main hand, or null. */
    static @Nullable ItemStack heldGun(LivingEntity shooter) {
        return isGun(shooter.getMainHandItem()) ? shooter.getMainHandItem() : null;
    }

    public static boolean isStarter(ItemStack stack) {
        return !stack.isEmpty() && stack.has(GunModule.STARTER.get());
    }

    public static boolean isGun(ItemStack stack) {
        return !stack.isEmpty() && ArtificeBridge.isGun(stack);
    }

    public static boolean isBullet(ItemStack stack) {
        return !stack.isEmpty() && stack.is(item(GunTuning.BULLET));
    }

    /** An item of Iron's Arms' modifier screen, theirs or ours. */
    public static boolean isModifier(ItemStack stack) {
        return !stack.isEmpty() && ArtificeBridge.isModifier(stack);
    }

    /** Every round this player could still fire: bullets carried, and what is loaded in each gun. */
    public static int rounds(Player player) {
        int rounds = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isBullet(stack)) rounds += stack.getCount();
            else if (isGun(stack)) rounds += Math.max(0, ArtificeBridge.magazineCount(stack));
        }
        return rounds;
    }

    /** Rounds in this gun's magazine; -1 for anything that isn't a gun. */
    public static int loaded(ItemStack stack) {
        return ArtificeBridge.magazineCount(stack);
    }

    public static boolean hasGun(Player player) {
        return player.getInventory().contains(GunKit::isGun);
    }

    /** Rounds a full magazine holds; 0 for anything that isn't a gun. */
    public static int magazineCapacity(ItemStack stack) {
        return ArtificeBridge.magazineCapacity(stack);
    }

    /** A full magazine, for nothing. */
    public static void fill(ItemStack gun) {
        ArtificeBridge.fill(gun);
    }

    /** Iron's Arms bullet items, split into full stacks. */
    public static List<ItemStack> bullets(int count) {
        List<ItemStack> out = new ArrayList<>();
        Item bullet = item(GunTuning.BULLET);
        if (bullet == null) return out;
        int max = bullet.getDefaultMaxStackSize();
        while (count > 0) {
            int n = Math.min(count, max);
            out.add(new ItemStack(bullet, n));
            count -= n;
        }
        return out;
    }

    /** All seven Iron's Arms guns (COMBAT §2.2), full magazines, normal ammo rules. */
    public static List<ItemStack> artificeArsenal() {
        List<ItemStack> out = new ArrayList<>();
        for (ResourceLocation id : GunTuning.ARTIFICE_GUNS) {
            ItemStack stack = gun(id);
            if (!stack.isEmpty()) out.add(stack);
        }
        return out;
    }

    /** Every modifier item Iron's Arms registers (for dev commands). */
    public static List<ItemStack> allArtificeModifiers() {
        List<ItemStack> out = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (id.getNamespace().equals(ArtificeBridge.MODID) && id.getPath().endsWith("_modifier")) out.add(stack(id, 1));
        }
        out.sort((a, b) -> BuiltInRegistries.ITEM.getKey(a.getItem()).compareTo(BuiltInRegistries.ITEM.getKey(b.getItem())));
        return out;
    }

    private static ItemStack stack(ResourceLocation id, int count) {
        Item item = item(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private static Item item(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) KillClaude.LOGGER.warn("Gun item {} is not registered (Iron's Arms missing or renamed?)", id);
        return item;
    }
}
