package com.killclaude.combat.gun;

import com.killclaude.KillClaude;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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

    /** A gun that never uses ammo (class starting weapon, COMBAT §2.1). */
    public static ItemStack starterGun(ResourceLocation id) {
        ItemStack stack = gun(id);
        if (!stack.isEmpty()) stack.set(GunModule.STARTER.get(), Unit.INSTANCE);
        return stack;
    }

    public static boolean isStarter(ItemStack stack) {
        return !stack.isEmpty() && stack.has(GunModule.STARTER.get());
    }

    public static boolean isGun(ItemStack stack) {
        return !stack.isEmpty() && ArtificeBridge.isGun(stack);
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

    public static ItemStack randomCommonModifier(RandomSource random) {
        List<ResourceLocation> pool = GunTuning.COMMON_MODIFIERS;
        return stack(pool.get(random.nextInt(pool.size())), 1);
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
