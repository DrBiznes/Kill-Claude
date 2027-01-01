package com.killclaude.items.trade;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.swap.Swaps;
import com.killclaude.meta.unlock.ItemPool;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The trade-in machine (docs/COMBAT_AND_ITEMS.md §2.2b): it shows one passive, and makes a copy of it from any other item of the
 * same tier that works by being carried. Passives can't be held, so the machine picks one of yours and says which before it takes
 * it: the first use asks, the next one trades, sneaking and using it offers another.
 */
public final class TradeIn {
    private TradeIn() {}

    /** How long an offer stands. After that a use asks again. */
    static final int OFFER_TICKS = 200;
    private static final int PATIENCE = 6;
    private static final double SWAP_REACH = 9;
    /**
     * How often it shows a Common, an Uncommon, a Rare and a Legendary on each layer of a run, layer 1 first; later layers use the
     * last row (docs/TIERS.md §3c). The deeper, the better, as in Risk of Rain 2. A Legendary is traded for another Legendary.
     */
    private static final int[][] TIER_WEIGHTS = {{75, 22, 3, 0}, {35, 48, 15, 2}, {10, 47, 35, 8}};

    /** What a player was asked for last. */
    private record Offer(GlobalPos machine, Passive shown, Passive give, int until) {}

    private static final Map<UUID, Offer> OFFERS = new HashMap<>();

    private static final Map<UUID, Integer> CLICKS = new HashMap<>();

    static void clear() {
        CLICKS.clear();
        OFFERS.clear();
    }

    /** What a machine may show: passives the run can give. No moves, which are the big chest's, and no Swap Space, which works once. */
    public static List<Passive> pool(Tier tier) {
        return Arrays.stream(Passive.values()).filter(p -> p.tier == tier && p.move() == null && p != Passive.SWAP_SPACE && !p.shopOnly() && ItemPool.allows(p.id)).toList();
    }

    /** Something for a machine on this layer of a run to show, from 1. */
    public static Passive roll(RandomSource random, int layer) {
        int[] weights = TIER_WEIGHTS[Math.clamp(layer, 1, TIER_WEIGHTS.length) - 1];
        int at = random.nextInt(Arrays.stream(weights).sum()), tier = 0;
        while (at >= weights[tier]) at -= weights[tier++];
        List<Passive> pool = pool(Tier.values()[tier]);
        // A tier with nothing unlocked gives the one below. Commons most of all are never locked.
        while (pool.isEmpty() && tier > 0) pool = pool(Tier.values()[--tier]);
        return pool.get(random.nextInt(pool.size()));
    }

    /** What this player could give for {@code shown}, what they would miss least first: the fewest copies, and moves last. Never Swap Space, whose row would close. */
    public static List<Passive> candidates(ServerPlayer player, Passive shown) {
        return Arrays.stream(Passive.values()).filter(p -> p != shown && p != Passive.SWAP_SPACE && !p.shopOnly() && p.tier == shown.tier && count(player, p) > 0)
                .sorted(Comparator.comparing((Passive p) -> p.move() != null).thenComparing(p -> count(player, p))).toList();
    }

    /** The use button. Clicks in quick succession count once, so that a double click doesn't answer the question it asked. */
    static void click(ServerPlayer player, TradeInEntity machine) {
        int now = player.server.getTickCount();
        Integer last = CLICKS.get(player.getUUID());
        if (last != null && now - last < PATIENCE) return;
        CLICKS.put(player.getUUID(), now);
        use(player, machine, player.isShiftKeyDown());
    }

    /** @return true if something was traded */
    public static boolean use(ServerPlayer player, TradeInEntity machine, boolean another) {
        Passive shown = machine.shown();
        if (shown == null) return false;
        GlobalPos at = GlobalPos.of(player.level().dimension(), machine.getBlockPos().immutable());
        List<Passive> mine = candidates(player, shown);
        if (mine.isEmpty()) {
            OFFERS.remove(player.getUUID());
            return refuse(player, Component.translatable("killclaude.trade_in.nothing", shown.tier.label()));
        }
        Offer offer = OFFERS.get(player.getUUID());
        int now = player.server.getTickCount();
        boolean asked = offer != null && offer.machine.equals(at) && offer.shown == shown && now < offer.until && mine.contains(offer.give);
        if (!asked || another) {
            ask(player, at, shown, asked ? mine.get((mine.indexOf(offer.give) + 1) % mine.size()) : mine.getFirst(), "killclaude.trade_in.ask");
            KitFx.sound(player, SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.4f);
            return false;
        }
        if (!swap(player, offer.give, shown)) {
            // No slot for a new kind of item. The machine's own price stays: one of what it asked for.
            ItemStack made = new ItemStack(ItemModule.item(shown));
            if (!Swaps.needed(player, made)) return refuse(player, PackRules.full(made));
            Swaps.offer(player, made, 0, () -> !machine.isRemoved() && machine.shown() == shown && player.getEyePosition().distanceToSqr(Vec3.atCenterOf(machine.getBlockPos())) < SWAP_REACH * SWAP_REACH, old -> {
                // Whoever lets go of the very stack it wanted has paid with that.
                if (old.is(ItemModule.item(offer.give))) player.getInventory().add(made.copy());
                else if (!swap(player, offer.give, shown)) return false;
                traded(player, machine, at, shown, offer.give);
                return true;
            });
            return false;
        }
        traded(player, machine, at, shown, offer.give);
        return true;
    }

    private static void traded(ServerPlayer player, TradeInEntity machine, GlobalPos at, Passive shown, Passive give) {
        machine.press();
        Vec3 over = Vec3.atBottomCenterOf(machine.getBlockPos().above()).add(0, 0.3, 0);
        KitFx.particles(player.serverLevel(), KitFx.TEAL, over, 14, 0.25, 0.05);
        KitFx.sound(player.serverLevel(), over, SoundEvents.UI_STONECUTTER_TAKE_RESULT, 1, 0.9f);
        KitFx.sound(player.serverLevel(), over, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.3f);

        List<Passive> left = candidates(player, shown);
        if (left.isEmpty()) {
            OFFERS.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("killclaude.trade_in.last", name(shown), count(player, shown)), true);
        } else {
            ask(player, at, shown, left.contains(give) ? give : left.getFirst(), "killclaude.trade_in.done");
        }
    }

    private static void ask(ServerPlayer player, GlobalPos at, Passive shown, Passive give, String key) {
        OFFERS.put(player.getUUID(), new Offer(at, shown, give, player.server.getTickCount() + OFFER_TICKS));
        player.displayClientMessage(Component.translatable(key, name(shown), count(player, shown), name(give), count(player, give),
                Component.keybind("key.use"), Component.keybind("key.sneak")), true);
    }

    /** One for one, or nothing at all if the new one has no room. */
    private static boolean swap(ServerPlayer player, Passive give, Passive get) {
        Inventory inventory = player.getInventory();
        int slot = slotOf(inventory, give);
        if (slot < 0) return false;
        ItemStack taken = inventory.removeItem(slot, 1), made = new ItemStack(ItemModule.item(get));
        if (!PackRules.hasRoom(inventory, made)) {
            if (inventory.getItem(slot).isEmpty()) inventory.setItem(slot, taken);
            else inventory.getItem(slot).grow(1);
            return false;
        }
        inventory.add(made);
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    private static int slotOf(Inventory inventory, Passive passive) {
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(ItemModule.item(passive))) return i;
        return -1;
    }

    private static int count(ServerPlayer player, Passive passive) {
        return player.getInventory().countItem(ItemModule.item(passive));
    }

    private static Component name(Passive passive) {
        return new ItemStack(ItemModule.item(passive)).getHoverName().copy().withColor(passive.tier.color);
    }

    private static boolean refuse(ServerPlayer player, Component why) {
        KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
        player.displayClientMessage(why, true);
        return false;
    }
}
