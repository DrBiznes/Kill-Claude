package com.killclaude.rooms.level;

import net.neoforged.neoforge.registries.DeferredItem;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.ScrollItem;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.LootTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.Economy;
import com.killclaude.director.LootRolls;
import com.killclaude.items.PackRules;
import com.killclaude.items.Tokens;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunModifier;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What a run has to do with the chests of one of its levels: who is in it, what they pay, what they find. */
record RunChests(LiveSite live) implements Chests.Host {
    /** The big chest's id, and what stands before a supply spot's, which may share its name with a chest spot. */
    static final String BIG = "big_chest", SUPPLY = "supply.";

    @Override
    public ServerLevel level() {
        return live.level;
    }

    @Override
    public List<ServerPlayer> party() {
        return live.run.party();
    }

    @Override
    public boolean here(ServerPlayer player) {
        return live.run.siteOf(player) == live;
    }

    private static String fact(Chests.Spot spot) {
        return spot.kind() == ChestKind.SUPPLY ? SiteLoot.SUPPLY : SiteLoot.CHEST;
    }

    /** As the level calls it. */
    private static String name(Chests.Spot spot) {
        return spot.kind() == ChestKind.SUPPLY ? spot.id().substring(SUPPLY.length()) : spot.id();
    }

    @Override
    public boolean had(Chests.Spot spot, UUID player) {
        return live.facts().players(fact(spot), name(spot)).contains(player);
    }

    @Override
    public void setHad(Chests.Spot spot, ServerPlayer player) {
        live.facts().mark(fact(spot), name(spot), player);
    }

    /** Greed: what is bought is for one of them. What a branch hands out to keep them going, and the party's prize for the first wool, are still for all. */
    @Override
    public boolean forOne(Chests.Spot spot) {
        return live.run.has(RunModifier.GREED) && spot.kind() != ChestKind.SUPPLY && spot.kind() != ChestKind.BIG;
    }

    @Override
    public @Nullable UUID first(Chests.Spot spot) {
        // In the order they were noted in, and saved in.
        return live.facts().players(fact(spot), name(spot)).stream().findFirst().orElse(null);
    }

    @Override
    public int price(Chests.Spot spot) {
        return Economy.chestPrice(spot.kind(), live.run.layer());
    }

    @Override
    public @Nullable Component pay(ServerPlayer player, Chests.Spot spot) {
        if (spot.kind() == ChestKind.BIG) return live.run.woolsPlaced() == 0 ? Component.translatable("killclaude.big_chest.locked") : null;
        int price = price(spot);
        return Tokens.spend(player, price) ? null : Component.translatable("killclaude.loot.poor", price, Tokens.balance(player));
    }

    @Override
    public boolean openForAll(ServerPlayer player, Chests.Spot spot) {
        return spot.kind() == ChestKind.BIG && live.run.openBigChest();
    }

    private static ItemStack scroll(RandomSource random) {
        List<DeferredItem<ScrollItem>> scrolls = List.of(SpellModule.SCROLL_OF_INTERRUPT, SpellModule.SCROLL_OF_UNDO,
                SpellModule.SCROLL_OF_FIREWALL, SpellModule.SCROLL_OF_METEOR_SHOWER);
        return new ItemStack(scrolls.get(random.nextInt(scrolls.size())).get());
    }

    @Override
    public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.@Nullable Kind lean) {
        long seed = live.run.seed() ^ (live.site.id + name(spot)).hashCode() * 31L ^ player.getUUID().getLeastSignificantBits();
        if (spot.kind() == ChestKind.SUPPLY) {
            boolean gun = player.getInventory().items.stream().anyMatch(GunKit::isGun);
            List<ItemStack> out = new ArrayList<>(List.of(LootRolls.one(player, gun ? LootRolls.Kind.AMMO : LootRolls.Kind.FOOD, 1, seed), LootRolls.one(player, LootRolls.Kind.HEALING, 1, seed)));
            // Something to throw or read out, which no chest for Tokens holds any more, and now and then one more scroll (james, 2026-12-30).
            out.add(LootRolls.one(player, LootRolls.Kind.CONSUMABLE, 1, seed));
            RandomSource random = RandomSource.create(HashCommon.mix(seed ^ 0xB00CL));
            if (random.nextInt(100) < LootTuning.SUPPLY_SCROLL) out.add(scroll(random));
            out.removeIf(ItemStack::isEmpty);
            return out;
        }
        return LootRolls.roll(player, spot.kind().source, 1, seed, false, lean);
    }

    @Override
    public void opened(ServerPlayer player, Chests.Spot spot, List<ItemStack> loot) {
        // Nothing is found before they have chosen.
        if (spot.kind().chooseOne()) return;
        if (spot.kind() != ChestKind.SUPPLY) live.run.countChest(loot);
        live.run.tellGot(player, told(spot.kind()), name(spot), price(spot), loot);
    }

    @Override
    public void took(ServerPlayer player, Chests.Spot spot, ItemStack stack) {
        if (!spot.kind().chooseOne()) return;
        List<ItemStack> loot = new ArrayList<>(List.of(stack));
        // A gun you can't feed is no find, and as a thing of its own it would be a choice nobody makes.
        if (GunKit.isGun(stack)) {
            List<ItemStack> ammo = WeaponLoot.ammoFor(stack);
            ammo.forEach(one -> loot.add(one.copy()));
            ammo.forEach(one -> PackRules.give(player, one));
        }
        live.run.countChest(loot);
        live.run.tellGot(player, told(spot.kind()), "", 0, loot);
    }

    private static RunEvent.Source told(ChestKind kind) {
        return switch (kind) {
            case SMALL -> RunEvent.Source.SMALL_CHEST;
            case WEAPON -> RunEvent.Source.WEAPON_CHEST;
            case MEDICAL -> RunEvent.Source.MEDICAL_CHEST;
            case LARGE -> RunEvent.Source.LARGE_CHEST;
            case GOLDEN -> RunEvent.Source.GOLDEN_CHEST;
            case SUPPLY -> RunEvent.Source.SUPPLY;
            case BIG -> RunEvent.Source.BIG_CHEST;
        };
    }
}
