package com.killclaude.stats;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.items.ItemModule;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What counts as a supply: rounds, things that heal, food and Tokens. Everything else is a weapon or an item. */
final class Supplies {
    private Supplies() {}

    static final String BULLETS = "bullets", HEALING = "healing", FOOD = "food", TOKENS = "tokens";
    /** By id, since these change with the healing rework. Golden Apples heal more than they feed. */
    private static final Set<String> HEALS = Set.of("hotfix", "patch", "golden_apple");

    static @Nullable String kind(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (GunKit.isBullet(stack)) return BULLETS;
        if (stack.is(ItemModule.TOKEN_COIN.get())) return TOKENS;
        if (HEALS.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())) return HEALING;
        return stack.has(DataComponents.FOOD) ? FOOD : null;
    }

    /** For a thing a run has told of, which is only an id. */
    static @Nullable String kind(String id) {
        if (HEALS.contains(id)) return HEALING;
        if (id.equals("bullet")) return BULLETS;
        if (id.equals("token_coin")) return TOKENS;
        ResourceLocation at = ResourceLocation.tryBuild(ResourceLocation.DEFAULT_NAMESPACE, id);
        return at == null ? null : BuiltInRegistries.ITEM.getOptional(at).filter(item -> item.components().has(DataComponents.FOOD)).map(item -> FOOD).orElse(null);
    }

    /** How many of a kind somebody carries. For bullets with the loaded ones. */
    static int carried(Player player, String kind) {
        if (kind.equals(BULLETS)) return GunKit.rounds(player);
        int sum = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (kind.equals(kind(stack))) sum += stack.getCount();
        }
        return sum;
    }
}
