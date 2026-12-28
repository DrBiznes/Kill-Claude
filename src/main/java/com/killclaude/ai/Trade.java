package com.killclaude.ai;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A swap (docs/AI_DIRECTOR.md §4): one or two things for another. Written as {@code a_for_b} or {@code a_and_b_for_c}, by the ids of the things. */
record Trade(List<String> give, String get) {
    private static final String FOR = "_for_", AND = "_and_";

    String option() {
        return String.join(AND, give) + FOR + get;
    }

    static Trade of(String option) {
        int at = option.indexOf(FOR);
        return new Trade(List.of(option.substring(0, at).split(AND)), option.substring(at + FOR.length()));
    }

    /** Whether an id could be misread. */
    static boolean unclear(String id) {
        return ("_" + id + "_").contains(FOR) || ("_" + id + "_").contains(AND);
    }

    /** What a stack is called in a trade, or null if it can't be in one. What only a local's shop sells stays with whoever bought it. */
    static @Nullable String id(ItemStack stack) {
        if (stack.getItem() instanceof PassiveItem item) return item.passive().shopOnly() ? null : item.passive().id;
        if (!WeaponLoot.isWeapon(stack) || GunKit.isStarter(stack)) return null;
        String build = com.killclaude.combat.gun.GunBuilds.buildId(stack);
        return build != null ? build : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private static @Nullable ItemStack make(String id) {
        for (Passive passive : Passive.values()) if (passive.id.equals(id)) return new ItemStack(ItemModule.item(passive));
        return WeaponLoot.all().stream().filter(e -> e.id().equals(id)).findFirst().map(e -> WeaponVersions.found(e.stack().get())).orElse(null);
    }

    private static Component name(String id) {
        ItemStack stack = make(id);
        return stack == null ? Component.literal(id) : stack.getHoverName();
    }

    Component text() {
        Component first = name(give.getFirst());
        return give.size() == 1 ? Component.translatable("killclaude.director.note.swap", first, name(get))
                : Component.translatable("killclaude.director.note.swap_two", first, name(give.get(1)), name(get));
    }

    ItemStack picture() {
        ItemStack stack = make(get);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /**
     * Takes and gives, or does nothing at all.
     *
     * @return whether it happened: they may have used or dropped something since it was offered
     */
    boolean make(ServerPlayer player) {
        ItemStack get = make(this.get);
        if (get == null) return false;
        var bag = player.getInventory();
        int[] take = new int[bag.getContainerSize()];
        List<Integer> slots = new ArrayList<>();
        boolean weapon = false;
        for (String id : give) {
            int found = -1;
            for (int i = 0; i < take.length && found < 0; i++) {
                ItemStack stack = bag.getItem(i);
                if (stack.getCount() > take[i] && id.equals(id(stack))) found = i;
            }
            if (found < 0) return false;
            take[found]++;
            slots.add(found);
            weapon |= WeaponLoot.isWeapon(bag.getItem(found));
        }
        // Never the only weapon.
        if (weapon && WeaponLoot.carried(player) < 2) return false;
        for (int slot : slots) bag.getItem(slot).shrink(1);
        int free = slots.getFirst();
        // Into the place the old one had, so that a weapon stays where the hand expects it.
        if (bag.getItem(free).isEmpty()) bag.setItem(free, get.copy());
        else give(player, get);
        if (GunKit.isGun(get)) WeaponLoot.ammoFor(get).forEach(stack -> give(player, stack));
        player.containerMenu.broadcastChanges();
        return true;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        ItemStack rest = stack.copy();
        if (player.getInventory().add(rest) && rest.isEmpty()) return;
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), rest);
        item.setTarget(player.getUUID());
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        item.addTag(Site.RUN_TAG);
        player.level().addFreshEntity(item);
    }
}
