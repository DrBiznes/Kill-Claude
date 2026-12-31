package com.killclaude.rooms.level;

import com.killclaude.director.Economy;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Passive;
import com.killclaude.meta.unlock.ItemPool;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;

/**
 * The shop that the locals of a world run (docs/LOCALS.md §4): the same kind of thing in every run, so that a build can count on it.
 * Each player may buy one thing in it. Numbers are mirrored in the doc.
 */
public enum LocalShop {
    GARDEN_SHED(Passive.PRETRAINING, 3, List.of(Passive.MEMORY_LEAK, Passive.HIGH_CONFIDENCE, Passive.STACK_TRACE), List.of(Passive.FINE_TUNE, Passive.AUTOCOMPLETE, Passive.BURN_RATE)),
    BY_THE_BUCKET(Passive.OVERFITTING, 5, List.of(Passive.LOW_LATENCY, Passive.STACK_TRACE, Passive.MEMORY_LEAK), List.of(Passive.CHAIN_OF_THOUGHT, Passive.WEBHOOK, Passive.GRADIENT_DESCENT)),
    LOST_AND_WARM(Passive.FROZEN_WEIGHTS, 5, List.of(Passive.HEADROOM, Passive.CHECKSUM_RING, Passive.ROUNDING_RING), List.of(Passive.HEARTBEAT_PENDANT, Passive.FIREWALL_BRACELET, Passive.AIR_GAP)),
    /** The Fine Print's (docs/layers/fine_print/README.md §6): for somebody who has a bit of everything. */
    FOOTNOTE(Passive.REGULARIZATION, 5, List.of(Passive.HEADROOM, Passive.HIGH_CONFIDENCE, Passive.STACK_TRACE), List.of(Passive.FINE_TUNE, Passive.GRADIENT_DESCENT, Passive.HEARTBEAT_PENDANT)),
    /** The Frontier's (docs/layers/frontier/LAND.md): for somebody who makes one shot count. */
    LINT_TRAP(Passive.QUICK_DRAW, 3, List.of(Passive.HIGH_CONFIDENCE, Passive.STACK_TRACE, Passive.LOW_LATENCY), List.of(Passive.FINE_TUNE, Passive.LUCKY_SEED, Passive.AIR_GAP));

    /** What is on each of the three shelves, from left to right. */
    public enum Shelf {
        /** A stack of one Common. The seed says which. */
        BUNDLE,
        /** The house special, which is found nowhere else. */
        SPECIAL,
        /** Two of one Uncommon. The seed says which. */
        PAIR
    }

    /** On layer 1. */
    public static final int SPECIAL_PRICE = 70, THREE_PRICE = 55, FIVE_PRICE = 95, PAIR_PRICE = 70;

    public final Passive special;
    public final int bundle;
    public final List<Passive> commons, uncommons;

    LocalShop(Passive special, int bundle, List<Passive> commons, List<Passive> uncommons) {
        this.special = special;
        this.bundle = bundle;
        this.commons = commons;
        this.uncommons = uncommons;
    }

    /** The front of its sign: {@code killclaude.sign.local.<id>}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Empty only if the host has unlocked nothing that belongs there. */
    public ItemStack stock(Shelf shelf, long seed) {
        return switch (shelf) {
            case SPECIAL -> new ItemStack(ItemModule.item(special));
            case BUNDLE -> pick(commons, bundle, seed);
            case PAIR -> pick(uncommons, 2, seed);
        };
    }

    /** The Garden Shed, on layer 1, sells these two one at a time (james, 2026-12-30). */
    public boolean single(Passive passive) {
        return this == GARDEN_SHED && (passive == Passive.MEMORY_LEAK || passive == Passive.AUTOCOMPLETE);
    }

    /** The seed's own choice, or the next one the host has unlocked. */
    private ItemStack pick(List<Passive> from, int count, long seed) {
        int first = (int) Math.floorMod(HashCommon.mix(seed), (long) from.size());
        for (int i = 0; i < from.size(); i++) {
            Passive passive = from.get((first + i) % from.size());
            if (ItemPool.allows(passive.id)) return new ItemStack(ItemModule.item(passive), single(passive) ? 1 : count);
        }
        return ItemStack.EMPTY;
    }

    public static int price(Shelf shelf, ItemStack stack, int layer) {
        // One of something costs what one costs in any shop.
        if (shelf != Shelf.SPECIAL && stack.getCount() == 1) return Economy.shopPrice(LootRolls.Kind.ITEM, ItemTiers.of(stack), layer);
        return Economy.price(switch (shelf) {
            case SPECIAL -> SPECIAL_PRICE;
            case BUNDLE -> stack.getCount() > 3 ? FIVE_PRICE : THREE_PRICE;
            case PAIR -> PAIR_PRICE;
        }, layer);
    }
}
