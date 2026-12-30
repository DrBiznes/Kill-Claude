package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * What a player's numbers would be if what is in one slot went and something else came: the items' own numbers on a copy of
 * their sheet, so nothing of theirs changes. Server thread only.
 */
public final class StatPreview {
    private static final ResourceLocation RELOAD = ResourceLocation.fromNamespaceAndPath("irons_artifice", "reload_speed_multiplier");

    /**
     * As the inventory shows them: multipliers where 1 is normal, except the shares {@code crit} and {@code guard}.
     *
     * @param health max health in half hearts
     */
    public record Numbers(float damage, float rate, float crit, float critDamage, float reload, float guard, float speed, float health, float luck) {}

    private final ServerPlayer player;
    private final int[] counts = new int[Passive.values().length];

    public StatPreview(ServerPlayer player) {
        this.player = player;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) count(counts, inventory.getItem(i), 1);
    }

    /** What they have, worked out the same way as what they would have. */
    public Numbers now() {
        return numbers(counts, 0);
    }

    /**
     * @param slot   whose stack goes, all of it
     * @param gained what comes instead
     * @param price  what it costs them on top, in Tokens
     */
    public Numbers after(int slot, ItemStack gained, int price) {
        int[] then = counts.clone();
        count(then, player.getInventory().getItem(slot), -1);
        count(then, gained, 1);
        return numbers(then, price);
    }

    /** Iron's Arms starts this one from the gun, so on the player only the modifiers say anything. */
    public static float reload(ServerPlayer player) {
        return 1 + BuiltInRegistries.ATTRIBUTE.getHolder(RELOAD).map(player::getAttribute)
                .map(a -> (float) a.getModifiers().stream().mapToDouble(AttributeModifier::amount).sum()).orElse(0f);
    }

    private static void count(int[] counts, ItemStack stack, int sign) {
        if (stack.getItem() instanceof PassiveItem item) counts[item.passive().ordinal()] += sign * stack.getCount();
    }

    private Numbers numbers(int[] then, int price) {
        StatSheet live = Combat.api().stats(player), sheet = live.copy();
        for (Passive passive : Passive.values()) {
            int k = passive.ordinal();
            if (then[k] != counts[k]) passive.preview(sheet, then[k]);
        }
        // Last, because they look at all the rest.
        Specials.Facts facts = facts(then, player.getMaxHealth() + sheet.get(Stat.MAX_HEALTH) - live.get(Stat.MAX_HEALTH), Tokens.balance(player) - price);
        for (Passive passive : Passive.values()) {
            int count = then[passive.ordinal()];
            if (count > 0 && passive != Passive.QUICK_DRAW && (passive.shopOnly() || passive == Passive.SWAP_SPACE)) Specials.put(sheet, passive, passive.strength(count), facts);
        }
        int lazy = Passive.LAZY_LOADING.ordinal();
        float reload = reload(player) + (float) ((Passive.LAZY_LOADING.strength(then[lazy]) - Passive.LAZY_LOADING.strength(counts[lazy])) * ItemTuning.LAZY_LOADING_SPEED);
        return new Numbers((float) sheet.get(Stat.DAMAGE), (float) sheet.get(Stat.ATTACK_SPEED), (float) Luck.chance(sheet.get(Stat.CRIT_CHANCE), sheet.get(Stat.LUCK)),
                (float) sheet.get(Stat.CRIT_MULTIPLIER), reload, (float) sheet.get(Stat.DAMAGE_REDUCTION), (float) sheet.get(Stat.MOVE_SPEED), (float) sheet.get(Stat.MAX_HEALTH),
                (float) sheet.get(Stat.LUCK));
    }

    private static Specials.Facts facts(int[] counts, double maxHealth, int tokens) {
        int different = 0, biggest = 0;
        for (Passive passive : Passive.values()) {
            int count = counts[passive.ordinal()];
            if (count > 0) different++;
            if (!passive.shopOnly()) biggest = Math.max(biggest, count);
        }
        int most = biggest, kinds = different;
        Run run = RunManager.current();
        int branches = run == null ? 0 : run.branchesDone();
        return new Specials.Facts() {
            @Override
            public int branches() {
                return branches;
            }

            @Override
            public int biggest() {
                return most;
            }

            @Override
            public double maxHealth() {
                return maxHealth;
            }

            @Override
            public int different() {
                return kinds;
            }

            @Override
            public int tokens() {
                return tokens;
            }
        };
    }
}
