package com.killclaude.ai;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.enemy.Cast;
import com.killclaude.director.Economy;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.Tag;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.BuildTag;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteLoot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Everything he may do at this moment (docs/AI_DIRECTOR.md §4). Limits live here and in {@link Purse}: what isn't on this list
 * can't happen, whatever he answers. Reads the run and changes nothing. Server thread only.
 */
final class Moves {
    private Moves() {}

    /** Chests further away than this are not worth a note. */
    private static final double CHEST_RANGE = 48;
    /** How far short of a chest's price somebody may be and still be told about it. */
    private static final int NEARLY = 10;

    static List<Legal> find(Watcher watcher, Purse purse) {
        List<Legal> out = new ArrayList<>();
        if (watcher.run.outcome() != null || watcher.run.finaleStarted() || purse.left() <= 0) return out;
        List<ServerPlayer> party = watcher.run.party();
        boolean fight = watcher.fightAhead();
        for (Card card : purse.hand) {
            switch (card) {
                case DARE -> {
                    if (fight) for (ServerPlayer p : party) dares(out, watcher, purse, p);
                }
                case DELIVERY -> party.forEach(p -> delivery(out, watcher, p));
                case SWAP -> party.forEach(p -> swaps(out, watcher, p));
                case CHEST_NOTE -> party.forEach(p -> chest(out, watcher, p));
                case RIVAL -> {
                    if (fight) rivals(out, watcher);
                }
                case HOUSE_RULE -> {
                    if (fight) for (House house : House.values()) out.add(new Legal(card, house.id(), Legal.ALL, true, 0, house.says(watcher.run.layer())));
                }
                case LAST_BET -> {
                    if (watcher.run.mountains() == 0) {
                        out.add(new Legal(card, "harder_finale", Legal.ALL, watcher.bellReady(), 0, "The finale gets harder and its reward doubles."));
                    }
                }
            }
        }
        return out;
    }

    /** Three from this run's cast that they have met. A name comes with each. */
    private static void rivals(List<Legal> out, Watcher watcher) {
        Cast cast = Cast.of(watcher.run, new Cast.Home(watcher.run.layer(), watcher.run.world().id()), watcher.run.seed());
        List<Enemy<?>> kinds = new ArrayList<>(cast.members().stream().filter(e -> !e.has(Tag.NO_MODIFIER) && cast.hasMet(e)).toList());
        Collections.shuffle(kinds, new Random(watcher.run.seed()));
        for (Enemy<?> kind : kinds.subList(0, Math.min(3, kinds.size()))) {
            String id = kind.id().getPath();
            out.add(new Legal(Card.RIVAL, id, Legal.ALL, true, 0, "A big " + id + " called " + rivalName(watcher.run.seed(), id) + " joins the next fight and pays double."));
        }
    }

    /** The same one each time, so that he can talk about it before it comes. */
    static String rivalName(long seed, String enemy) {
        String name = StandIn.say(Act.Voice.CLAUDE, "rival", "", new Random(seed * 31 + enemy.hashCode()));
        return name == null ? enemy : name;
    }

    private static void dares(List<Legal> out, Watcher watcher, Purse purse, ServerPlayer player) {
        String who = watcher.tag(player);
        if (who == null || player.isSpectator()) return;
        int layer = watcher.run.layer();
        dare(out, purse, layer, "unhurt", who, 20, "Win the next fight without being hurt");
        dare(out, purse, layer, "hurry", who, 10, "Win the next fight within 45 seconds");
        boolean wand = player.getInventory().contains(s -> s.getItem() instanceof SpellItems.WandItem);
        // Only a bet for someone who could do otherwise.
        if (wand && WeaponLoot.carried(player) > 1) dare(out, purse, layer, "wands_only", who, 30, "Win the next fight with wands alone");
    }

    private static void dare(List<Legal> out, Purse purse, int layer, String option, String who, int first, String says) {
        int pays = Economy.pay(first, layer);
        if (purse.affords(who, pays, layer)) out.add(new Legal(Card.DARE, option, who, true, pays, says + ", for " + pays + " Tokens."));
    }

    private static void delivery(List<Legal> out, Watcher watcher, ServerPlayer player) {
        String who = watcher.tag(player);
        if (who == null || player.isSpectator()) return;
        List<String> needs = Watcher.needs(player);
        out.add(new Legal(Card.DELIVERY, "health", who, needs.contains("health"), 0, "Something that heals."));
        out.add(new Legal(Card.DELIVERY, "food", who, needs.contains("food"), 0, "Something to eat."));
        if (GunKit.hasGun(player)) out.add(new Legal(Card.DELIVERY, "bullets", who, needs.contains("bullets"), 0, "Bullets."));
    }

    // ---- Notes on chests -------------------------------------------------------------------------

    /** For the nearest chest this player hasn't opened and can pay, or nearly. */
    private static void chest(List<Legal> out, Watcher watcher, ServerPlayer player) {
        String who = watcher.tag(player);
        if (who == null || player.isSpectator() || watcher.run.siteOf(player) != watcher.run.hub()) return;
        Site.ChestSpot chest = chestFor(watcher, player, CHEST_RANGE, NEARLY);
        if (chest == null) return;
        String what = "the " + watcher.run.hub().loot().dealt().get(chest).name().toLowerCase(Locale.ROOT) + " chest near them";
        out.add(new Legal(Card.CHEST_NOTE, "show_" + chest.id(), who, true, 0, "They see what is in " + what + "."));
        Set<WeaponLoot.Kind> kinds = EnumSet.noneOf(WeaponLoot.Kind.class);
        for (WeaponLoot.Entry entry : WeaponLoot.all()) kinds.add(entry.kind());
        for (WeaponLoot.Kind kind : kinds) {
            String word = switch (kind) {
                case GUN -> "gun";
                case MELEE_THROWN -> "melee";
                case WAND -> "wand";
                case SUMMON -> "summon";
                case BOOK -> "book";
            };
            out.add(new Legal(Card.CHEST_NOTE, word + "_" + chest.id(), who, true, 0, "If " + what + " holds a weapon, it is more likely a " + word + " one."));
        }
    }

    static Site.@org.jetbrains.annotations.Nullable ChestSpot chestFor(Watcher watcher, ServerPlayer player, double range, int shortBy) {
        SiteLoot loot = watcher.run.hub().loot();
        int tokens = com.killclaude.items.Tokens.balance(player);
        return loot.dealt().entrySet().stream()
                .filter(e -> !loot.opened(e.getKey(), player) && Economy.chestPrice(e.getValue(), watcher.run.layer()) <= tokens + shortBy && distance(watcher, player, e.getKey()) <= range)
                .map(Map.Entry::getKey).min(Comparator.comparingDouble(c -> distance(watcher, player, c))).orElse(null);
    }

    private static double distance(Watcher watcher, ServerPlayer player, Site.ChestSpot chest) {
        return Math.sqrt(player.distanceToSqr(watcher.run.hub().site.world(net.minecraft.world.phys.Vec3.atCenterOf(chest.pos()))));
    }

    // ---- Trades ----------------------------------------------------------------------------------

    /** Up to three: a weapon for another, an item for another, two items for a better one. The same as long as they carry the same. */
    private static void swaps(List<Legal> out, Watcher watcher, ServerPlayer player) {
        String who = watcher.tag(player);
        if (who == null || player.isSpectator()) return;
        List<WeaponLoot.Entry> weapons = new ArrayList<>();
        Set<Passive> passives = new LinkedHashSet<>();
        List<Passive> copies = new ArrayList<>();
        Set<BuildTag> likes = new HashSet<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof PassiveItem item) {
                passives.add(item.passive());
                for (int n = 0; n < stack.getCount(); n++) copies.add(item.passive());
            } else if (WeaponLoot.isWeapon(stack)) {
                likes.addAll(BuildTag.of(stack));
                if (!GunKit.isStarter(stack)) entry(stack).ifPresent(weapons::add);
            }
        }
        Collections.sort(copies);
        // The same offer every time he looks, until what they carry changes.
        String carried = weapons.stream().map(WeaponLoot.Entry::id).sorted().collect(Collectors.joining()) + copies.stream().map(p -> p.id).collect(Collectors.joining());
        Random random = new Random(watcher.run.seed() ^ player.getUUID().getLeastSignificantBits() ^ carried.hashCode() * 31L);

        // Never the only weapon, and nothing over Uncommon while there is no count of rare trades.
        List<WeaponLoot.Entry> give = weapons.stream().filter(e -> cheap(e.tier())).toList();
        if (!give.isEmpty() && WeaponLoot.carried(player) > 1) {
            WeaponLoot.Entry from = give.get(random.nextInt(give.size()));
            List<WeaponLoot.Entry> to = WeaponLoot.all().stream().filter(e -> ItemPool.allows(e.id()) && e.tier() == from.tier() && weapons.stream().noneMatch(w -> w.id().equals(e.id()))).toList();
            if (!to.isEmpty()) {
                WeaponLoot.Entry get = to.get(random.nextInt(to.size()));
                out.add(new Legal(Card.SWAP, new Trade(List.of(from.id()), get.id()).option(), who, true, 0, "Their " + from.stack().get().getHoverName().getString() + " for "
                        + get.stack().get().getHoverName().getString() + ", both " + word(from.tier()) + "."));
            }
        }
        List<Passive> single = passives.stream().filter(p -> cheap(p.tier)).toList();
        if (!single.isEmpty()) {
            Passive from = single.get(random.nextInt(single.size()));
            Passive get = better(from.tier, passives, likes, random);
            if (get != null) out.add(new Legal(Card.SWAP, new Trade(List.of(from.id), get.id).option(), who, true, 0, "One " + name(from) + " for " + name(get) + ", both " + word(from.tier) + "."));
        }
        List<Passive> two = copies.stream().filter(p -> p.tier == Tier.COMMON).toList();
        if (two.size() >= 2) {
            int first = random.nextInt(two.size()), second = (first + 1 + random.nextInt(two.size() - 1)) % two.size();
            Passive a = two.get(Math.min(first, second)), b = two.get(Math.max(first, second));
            Passive get = better(Tier.UNCOMMON, passives, likes, random);
            if (get != null) {
                out.add(new Legal(Card.SWAP, new Trade(List.of(a.id, b.id), get.id).option(), who, true, 0,
                        name(a) + " and " + name(b) + ", both common, for " + name(get) + ", uncommon."));
            }
        }
    }

    private static boolean cheap(Tier tier) {
        return tier == Tier.COMMON || tier == Tier.UNCOMMON;
    }

    private static java.util.Optional<WeaponLoot.Entry> entry(ItemStack stack) {
        String id = Trade.id(stack);
        return WeaponLoot.all().stream().filter(e -> e.id().equals(id)).findFirst();
    }

    /** Something of this tier they don't have yet, and that suits their weapons if there is any. */
    private static @org.jetbrains.annotations.Nullable Passive better(Tier tier, Set<Passive> has, Set<BuildTag> likes, Random random) {
        List<Passive> fits = new ArrayList<>(List.of(Passive.values()));
        fits.removeIf(p -> p.tier != tier || p.shopOnly() || has.contains(p) || !ItemPool.allows(p.id));
        List<Passive> suits = fits.stream().filter(p -> !Collections.disjoint(p.tags, likes)).toList();
        List<Passive> from = suits.isEmpty() ? fits : suits;
        return from.isEmpty() ? null : from.get(random.nextInt(from.size()));
    }

    private static String name(Passive passive) {
        return ItemModule.item(passive).getDescription().getString();
    }

    private static String word(Tier tier) {
        return tier.name().toLowerCase(Locale.ROOT);
    }
}
