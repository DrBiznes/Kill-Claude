package com.killclaude.rooms.level;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.Economy;
import com.killclaude.director.ShopPlan;
import com.killclaude.net.LocatorPayload;
import com.killclaude.physics.SableBridge;
import com.killclaude.run.Locator;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.items.PackRules;
import com.killclaude.items.Tokens;
import com.killclaude.items.swap.Swaps;
import com.killclaude.rooms.block.LootBlock;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestModule;
import com.killclaude.rooms.chest.ChestPartBlock;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.rooms.shrine.ShrineKind;
import com.killclaude.rooms.shrine.ShrineModule;
import com.killclaude.rooms.shrine.ShrinePart;
import com.killclaude.run.RunEvent;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import com.killclaude.world.shop.ShopkeeperEntity;
import com.killclaude.world.shop.Vendor;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The money side of a {@link LiveSite} (docs/LOOT.md): chests, combat and mountain shrines,
 * the shop and Token stashes. What is in the chests is kept by {@link Chests}. Server thread only.
 */
public final class SiteLoot implements SavePart {
    /** Over the roof of the gong and the flag of the mountain, in blocks. */
    private static final double SHRINE_SIGN = 3.35;
    /** Ticks into their animations at which the gong is hit and the summit breaks through (art/scripts/shrine_models.py). */
    private static final int GONG = 11, SUMMIT = 18;
    /** A held button clicks again every four ticks. It should buy one meal and not five. */
    private static final int HOLD_TICKS = 7;

    /** Something in the shop and its price. The same for everyone; each player can buy it once, or a meal as often as they like. */
    public record Offer(Site.Goods goods, ItemStack stack, int price) {}

    @NotSaved("made again from the seed")
    private final LiveSite live;
    @NotSaved("made again from the seed")
    private final Chests chests;
    @NotSaved("made again from the seed")
    private final Map<BlockPos, Site.Shrine> shrines = new HashMap<>();
    @NotSaved("made again from the seed")
    private final Map<BlockPos, Site.Supply> stashes = new HashMap<>();
    @NotSaved("made again from the seed")
    private Map<Site.ChestSpot, ChestKind> dealt = Map.of();
    @NotSaved("made again from the seed")
    private Map<BlockPos, Offer> offers = Map.of();
    @NotSaved("made again from the seed")
    private final ShopStaff staff;
    @NotSaved("made again from the seed")
    private final LocalStaff locals;
    /** Null until setup, or from the save. */
    @Saved("shop")
    private ShopPlan plan;
    /** Who something was put aside for, once the party is here. */
    @Saved("shop")
    private UUID asideFor;
    // Kinds of facts here: who has opened a chest spot, bought at a shelf or emptied a supply spot, and the shrines used up.
    static final String CHEST = "loot_chest", SUPPLY = "supply";
    private static final String GOODS = "goods", SHRINE = "shrine";
    /** When each player last clicked on a meal. */
    @NotSaved("a second long")
    private final Map<UUID, Integer> ordered = new HashMap<>();

    SiteLoot(LiveSite live) {
        this.live = live;
        this.staff = new ShopStaff(live);
        this.locals = new LocalStaff(live);
        this.chests = new Chests(live.site.id, new RunChests(live));
        live.run.keep(this);
        live.run.keep(chests);
    }

    /** What the shop sells if nobody but the seed has a say. */
    public static Map<BlockPos, Offer> stock(Site site, long seed, int layer) {
        return stock(site, seed, ShopPlan.bySeed(site, seed), layer);
    }

    /** What the shop sells this run, at grade 2: better odds than the layer's small chests. */
    public static Map<BlockPos, Offer> stock(Site site, long seed, ShopPlan plan, int layer) {
        Map<BlockPos, Offer> out = new LinkedHashMap<>();
        for (Site.Goods goods : site.goods) {
            if (goods.meal() != null) {
                out.put(goods.pos(), new Offer(goods, goods.meal().stack(), Economy.mealPrice(goods.meal(), layer)));
                continue;
            }
            if (goods.shelf() != null) {
                ItemStack stack = java.util.Objects.requireNonNull(site.localShop).stock(goods.shelf(), seed ^ (site.id + goods.id()).hashCode() * 31L);
                if (!stack.isEmpty()) out.put(goods.pos(), new Offer(goods, stack, LocalShop.price(goods.shelf(), stack, layer)));
                continue;
            }
            // Nobody in particular: the shelves must not depend on what one player carries.
            // At this layer's odds, whichever layer the run is in while it asks.
            List<ItemStack> shelves = out.values().stream().map(Offer::stack).toList();
            ItemStack stack = com.killclaude.director.LootOdds.onLayer(layer, () -> plan.stock(goods.kind(), 2, seed ^ (site.id + goods.id()).hashCode() * 31L, shelves));
            if (stack.isEmpty()) continue;
            int price = Economy.shopPrice(goods.kind(), ItemTiers.of(stack), layer);
            out.put(goods.pos(), new Offer(goods, stack, price));
        }
        return out;
    }

    public Map<BlockPos, Offer> offers() {
        return offers;
    }

    /** How many chests and shrines a Site Map shows at once: the nearest. */
    private static final int FINDS = 6;

    /**
     * For the locator bar and the maps (HUD_AND_UI §2a): every shop here as one mark that only the maps show, and for whoever carries a
     * Site Map the nearest chests they haven't opened and shrines nobody has used.
     */
    public List<LocatorPayload.Entry> marks(ServerPlayer player, boolean finds) {
        List<LocatorPayload.Entry> out = new ArrayList<>();
        // One mark for a shop, however many shelves it has.
        List<BlockPos> shops = new ArrayList<>();
        for (BlockPos shelf : offers.keySet()) if (shops.stream().noneMatch(shop -> shop.closerThan(shelf, 16))) shops.add(shelf);
        for (BlockPos shop : shops) out.add(mark(Locator.Kind.SHOP, LocatorPayload.FLAG_MAP_ONLY, shop, "killclaude.goal.shop"));
        if (!finds) return out;
        List<LocatorPayload.Entry> found = new ArrayList<>();
        for (Site.ChestSpot chest : dealt.keySet()) if (!opened(chest, player)) found.add(mark(Locator.Kind.CHEST, LocatorPayload.FLAG_FIND, chest.pos(), "killclaude.goal.find.chest"));
        for (Site.Shrine shrine : live.site.shrines) if (!live.facts().has(SHRINE, shrine.id())) found.add(mark(Locator.Kind.SHRINE, LocatorPayload.FLAG_FIND, shrine.pos(), "killclaude.goal.find.shrine"));
        Vec3 from = player.position();
        found.sort(java.util.Comparator.comparingDouble(e -> from.distanceToSqr(e.x(), e.y(), e.z())));
        out.addAll(found.subList(0, Math.min(FINDS, found.size())));
        return out;
    }

    private LocatorPayload.Entry mark(Locator.Kind kind, int flags, BlockPos local, String name) {
        Vec3 at = Vec3.atCenterOf(live.site.world(local));
        return new LocatorPayload.Entry(kind.ordinal(), flags, at.x, at.y, at.z, null, Component.translatable(name), 0xFFFFFF);
    }

    /** The chests in play this run. */
    public Map<Site.ChestSpot, ChestKind> dealt() {
        return dealt;
    }

    /** Whether this player has opened this chest. */
    public boolean opened(Site.ChestSpot chest, ServerPlayer player) {
        return live.facts().has(CHEST, chest.id(), player);
    }

    /** What this player has left lying in a chest they opened. */
    public List<ItemStack> left(Site.ChestSpot chest, ServerPlayer player) {
        Chests.Spot spot = chests.spot(chest.id());
        return spot == null ? List.of() : chests.left(spot, player.getUUID());
    }

    /** All the chests here that hold something of its own for every player: the ones for Tokens, the supplies and the big one. */
    public Chests chests() {
        return chests;
    }

    /** What the big chest has for this player, waiting in it from now on. */
    public void big(ServerPlayer player, List<ItemStack> loot) {
        chests.give(player, java.util.Objects.requireNonNull(chests.spot(RunChests.BIG)), loot);
    }

    /**
     * The run's big chest stands here from now on, for a level that brings it later ({@link Site#bigChestComes}) or moves it. The block
     * is the level's to place, and what was in it stays in it.
     *
     * @param pos in the world, or in the grid of the physics body it stands on
     */
    public void bigChestAt(BlockPos pos, Direction facing) {
        chests.move(new Chests.Spot(RunChests.BIG, ChestKind.BIG, pos.immutable(), facing, false));
    }

    /** Where the big chest is in the world right now, or null if this level has none or it isn't to be seen yet. */
    public @Nullable Vec3 bigChest() {
        Chests.Spot big = chests.spot(RunChests.BIG);
        return big == null ? null : SableBridge.toWorld(live.level, Vec3.atCenterOf(big.pos()));
    }

    void setup() {
        dealt = ChestDeal.deal(live.site, live.run.seed(), live.run.luckThen());
        dealt.forEach((spot, kind) -> chest(spot.id(), kind, spot.pos(), spot.facing(), spot.reach() != Site.Reach.HIDDEN));
        BlockPos big = live.site.bigChest;
        if (big != null && !live.site.bigChestComes) {
            BlockState authored = live.site.authored(big);
            Direction facing = authored.hasProperty(ChestBlock.FACING) ? authored.getValue(ChestBlock.FACING) : Direction.NORTH;
            chest(RunChests.BIG, ChestKind.BIG, big, facing, false);
        }
        for (Site.Shrine shrine : live.site.shrines) {
            boolean combat = shrine.kind() == Site.ShrineKind.COMBAT;
            place(shrine.pos(), combat ? RoomBlocks.COMBAT_SHRINE.get() : RoomBlocks.MOUNTAIN_SHRINE.get(), shrine.facing());
            ShrineModule.PART.get().around(combat ? ShrineKind.COMBAT : ShrineKind.MOUNTAIN, shrine.facing(), shrine.pos(), at -> live.level.getBlockState(live.site.world(at)).isAir(), live::set);
            shrines.put(shrine.pos(), shrine);
            // With what it costs, as everything else that is used here says its price: nothing.
            sign(shrine.pos(), Component.translatable(combat ? "killclaude.loot.combat" : "killclaude.loot.mountain").append("\n")
                    .append(Component.translatable(combat ? "killclaude.loot.combat.free" : "killclaude.loot.mountain.free").withStyle(s -> s.withColor(0xC9BFAE))), combat ? 0xFF6A5C : 0x7FC8FF, SHRINE_SIGN);
            if (live.facts().has(SHRINE, shrine.id())) use(shrine.pos());
        }
        for (Site.Supply supply : live.site.supplies) {
            if (supply.kind() == Site.SupplyKind.SUPPLY) {
                chest(RunChests.SUPPLY + supply.id(), ChestKind.SUPPLY, supply.pos(), supply.facing(), false);
                continue;
            }
            place(supply.pos(), RoomBlocks.TOKEN_STASH.get(), supply.facing());
            stashes.put(supply.pos(), supply);
            if (live.facts().has(SUPPLY, supply.id())) use(supply.pos());
        }
        if (plan == null) plan = ShopPlan.of(live.site, live.run.seed());
        offers = stock(live.site, live.run.seed(), plan, live.run.layer());
        offers.forEach((pos, offer) -> {
            place(pos, RoomBlocks.SHOP_SPOT.get(), Direction.NORTH);
            live.show(signId(pos), offer.stack(), Vec3.atCenterOf(pos));
            price(pos, offer, null);
        });
    }

    /** What everyone here already had looks used: for a party that has just come back. */
    public void partyIsBack() {
        offers.values().stream().filter(offer -> offer.goods().meal() == null).forEach(this::finishIfAllHad);
    }

    @Override
    public String id() {
        return "shop." + live.site.id;
    }

    /** The plan and whom something is put aside for. What was bought is in the facts. */
    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Theme", plan.theme().name().toLowerCase(Locale.ROOT));
        if (plan.aside() != null) tag.putString("Aside", plan.aside());
        // Whom it really went to counts, also if the party is another one next time.
        UUID whose = asideFor != null ? asideFor : plan.asideFor();
        if (whose != null) tag.putUUID("AsideFor", whose);
        ListTag lines = new ListTag();
        plan.lines().forEach(line -> lines.add(StringTag.valueOf(line)));
        tag.put("Lines", lines);
        return tag;
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        ShopPlan.Theme theme = ShopPlan.Theme.valueOf(tag.getString("Theme").toUpperCase(Locale.ROOT));
        List<String> lines = new ArrayList<>();
        for (Tag line : tag.getList("Lines", Tag.TAG_STRING)) lines.add(line.getAsString());
        plan = new ShopPlan(theme, tag.contains("Aside") ? tag.getString("Aside") : null, tag.hasUUID("AsideFor") ? tag.getUUID("AsideFor") : null, lines);
    }

    /** @param whose the player it was put aside for, or null */
    private void price(BlockPos pos, Offer offer, Component whose) {
        int count = offer.stack().getCount();
        Tier tier = ItemTiers.of(offer.stack());
        // The label has one colour, so the name brings its own.
        Component name = count == 1 ? tier == null ? offer.stack().getHoverName() : offer.stack().getHoverName().copy().withColor(tier.color) : Component.translatable("killclaude.loot.several", offer.stack().getHoverName(), count);
        var text = Component.empty().append(name).append("\n").append(Component.translatable("killclaude.loot.price", offer.price()));
        if (whose != null) text.append("\n").append(Component.translatable("killclaude.loot.aside", whose));
        // On every stand, so that it is read before the first is bought (james, 2026-12-29).
        if (gift(offer.goods()) && Economy.shopMost(gifts()) < gifts()) text.append("\n").append(Component.translatable("killclaude.loot.shop.most", Economy.shopMost(gifts()), gifts()).withStyle(s -> s.withColor(0xC9BFAE)));
        sign(pos, text, 0xFFD98A);
    }

    /** Once a second while somebody is in the main area. */
    void tick() {
        live.chests().look();
        if (asideFor == null) putAside();
        staff.tick(plan, asideFor);
        locals.tick();
    }

    /** Waits for the party, because the seed's choice is one of them. */
    private void putAside() {
        List<ServerPlayer> party = live.run.party();
        if (party.isEmpty()) return;
        ServerPlayer whose = party.stream().filter(p -> p.getUUID().equals(plan.asideFor())).findFirst()
                .orElseGet(() -> party.get((int) Math.floorMod(HashCommon.mix(live.run.seed()), (long) party.size())));
        asideFor = whose.getUUID();
        offers.forEach((pos, offer) -> {
            if (!offer.goods().id().equals(plan.aside())) return;
            live.hide(signId(pos));
            live.show(signId(pos), offer.stack(), Vec3.atCenterOf(pos));
            price(pos, offer, whose.getDisplayName());
        });
    }

    void end() {
        chests.end();
        staff.end();
        locals.end();
    }

    /** What was settled before the layer began. A saved run has to keep it. */
    public ShopPlan plan() {
        return plan;
    }

    /** Whoever is behind a counter right now. */
    public List<ShopkeeperEntity> staff() {
        return staff.all();
    }

    /** The people who live here. */
    public LocalStaff locals() {
        return locals;
    }

    /** Whether this player can't buy this any more: they have it, or as many from that shop as it sells to one player. */
    public boolean had(Offer offer, ServerPlayer player) {
        if (offer.goods().meal() != null) return false;
        if (offer.goods().shelf() != null) return live.site.goods.stream().anyMatch(g -> g.shelf() != null && live.facts().has(GOODS, g.id(), player));
        return live.facts().has(GOODS, offer.goods().id(), player) || bought(player) >= Economy.shopMost(gifts());
    }

    /** The stands of the shop that the seed fills: no helping of food, no shelf of the locals. */
    private static boolean gift(Site.Goods goods) {
        return goods.meal() == null && goods.shelf() == null;
    }

    private int gifts() {
        return (int) offers.values().stream().filter(o -> gift(o.goods())).count();
    }

    /** How many of the seed's things this player has bought here. */
    private int bought(ServerPlayer player) {
        return (int) offers.values().stream().filter(o -> gift(o.goods()) && live.facts().has(GOODS, o.goods().id(), player)).count();
    }

    private void chest(String id, ChestKind kind, BlockPos pos, Direction facing, boolean shines) {
        live.set(pos, ChestModule.block(kind).defaultBlockState().setValue(ChestBlock.FACING, facing));
        ChestModule.PART.get().around(kind, facing).forEach((by, part) -> {
            // Where the level has something of its own, that stays.
            if (live.level.getBlockState(live.site.world(pos.offset(by))).isAir()) live.set(pos.offset(by), part);
        });
        chests.add(new Chests.Spot(id, kind, live.site.world(pos), facing, shines));
    }

    private void place(BlockPos pos, LootBlock block, Direction facing) {
        live.set(pos, block.defaultBlockState().setValue(LootBlock.FACING, facing));
    }

    private void sign(BlockPos pos, Component text, int color) {
        sign(pos, text, color, 1.35);
    }

    private void sign(BlockPos pos, Component text, int color, double up) {
        live.label(signId(pos), text, color, Vec3.atBottomCenterOf(pos).add(0, up, 0));
    }

    private static String signId(BlockPos pos) {
        return "loot_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
    }

    /** Goods and stashes. Chests and shrines are blocks of ours that see to their clicks themselves. */
    Set<BlockPos> clickable() {
        Set<BlockPos> out = new HashSet<>(stashes.keySet());
        out.addAll(offers.keySet());
        return out;
    }

    /** @return true if the click was on something of ours */
    boolean use(ServerPlayer player, BlockPos local) {
        BlockPos world = live.site.world(local);
        BlockState clicked = live.level.getBlockState(world);
        Chests.Spot chest = chests.at(clicked.is(ChestModule.PART) ? ChestPartBlock.chest(clicked, world) : world);
        Site.Shrine shrine = shrines.get(clicked.is(ShrineModule.PART) ? ShrinePart.middle(clicked, local) : local);
        Site.Supply supply = stashes.get(local);
        Offer offer = offers.get(local);
        if (chest == null && shrine == null && supply == null && offer == null) return false;
        if (player.isSpectator()) return true;
        if (chest != null) chests.use(player, chest);
        else if (shrine != null) pray(player, shrine);
        else if (supply != null) take(player, supply);
        else buy(player, offer);
        return true;
    }

    /** From further away than this a swap at a shelf is off. */
    private static final double SWAP_REACH = 9;

    private void buy(ServerPlayer player, Offer offer) {
        BlockPos pos = offer.goods().pos();
        boolean meal = offer.goods().meal() != null;
        if (meal) {
            int now = live.level.getServer().getTickCount();
            Integer last = ordered.put(player.getUUID(), now);
            if (last != null && now - last < HOLD_TICKS) return;
        }
        if (meal && !offer.goods().meal().useful(player)) {
            refuse(player, Component.translatable("killclaude.hotfix.full"));
            return;
        }
        boolean theirs = offer.goods().shelf() != null;
        Vendor keeper = theirs ? locals.keeper() : staff.of(offer.goods());
        if (had(offer, player)) {
            boolean thisOne = live.facts().has(GOODS, offer.goods().id(), player);
            refuse(player, theirs ? Component.translatable("killclaude.local.one") : thisOne ? Component.translatable("killclaude.loot.bought")
                    : Component.translatable("killclaude.loot.shop.done", Economy.shopMost(gifts()), gifts()));
            if (keeper != null) keeper.alreadyHad();
            return;
        }
        // With no room for it they first say what it replaces, and pay then.
        if (!meal && Tokens.balance(player) >= offer.price() && Swaps.needed(player, offer.stack())) {
            Swaps.offer(player, offer.stack(), offer.price(), () -> !had(offer, player) && live.run.siteOf(player) == live
                    && player.getEyePosition().distanceToSqr(Vec3.atCenterOf(live.site.world(pos))) < SWAP_REACH * SWAP_REACH, old -> sell(player, offer, keeper, true));
            return;
        }
        sell(player, offer, keeper, false);
    }

    /** @param straight into the pack, because a slot was just made for it, and not in an arc @return false if they can't pay */
    private boolean sell(ServerPlayer player, Offer offer, @Nullable Vendor keeper, boolean straight) {
        BlockPos pos = offer.goods().pos();
        boolean meal = offer.goods().meal() != null;
        if (!Tokens.spend(player, offer.price())) {
            refuse(player, Component.translatable("killclaude.loot.poor", offer.price(), Tokens.balance(player)));
            if (keeper != null) keeper.tooPoor(offer.price() - Tokens.balance(player));
            return false;
        }
        if (keeper != null) keeper.bought();
        if (straight) PackRules.give(player, offer.stack());
        else toss(player, pos, offer.stack());
        List<ItemStack> ammo = !meal && GunKit.isGun(offer.stack()) ? WeaponLoot.ammoFor(offer.stack()) : List.of();
        live.run.tellGot(player, meal ? RunEvent.Source.MEAL : RunEvent.Source.SHOP, offer.goods().id(), offer.price(), Stream.concat(Stream.of(offer.stack()), ammo.stream()).toList());
        if (meal) {
            live.sound(pos, SoundEvents.ITEM_PICKUP, 0.7f, 0.9f);
            return true;
        }
        live.facts().mark(GOODS, offer.goods().id(), player);
        ammo.forEach(stack -> toss(player, pos, stack));
        live.sound(pos, SoundEvents.VILLAGER_YES, 0.7f, 1.4f);
        finishIfAllHad(offer);
        return true;
    }

    /** Out of the chest and at the player it is for. Nobody else can pick it up, and it does not despawn. */
    private void toss(ServerPlayer player, BlockPos from, ItemStack stack) {
        Vec3 at = live.site.world(Vec3.atBottomCenterOf(from)).add(0, 1.0, 0);
        Vec3 way = player.position().subtract(at).multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(0.09 + live.level.random.nextDouble() * 0.06);
        // A low hop: a higher one ends at the awning, and what they bought falls back on the counter.
        ItemEntity item = new ItemEntity(live.level, at.x, at.y, at.z, stack.copy(), way.x, 0.2, way.z);
        item.setTarget(player.getUUID());
        item.setPickUpDelay(18);
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        item.addTag(Site.RUN_TAG);
        live.level.addFreshEntity(item);
    }

    private void pray(ServerPlayer player, Site.Shrine shrine) {
        if (live.facts().has(SHRINE, shrine.id())) {
            refuse(player, Component.translatable("killclaude.loot.used"));
            return;
        }
        if (shrine.kind() == Site.ShrineKind.MOUNTAIN) {
            if (!live.run.raiseMountain()) {
                refuse(player, Component.translatable("killclaude.loot.too_late"));
                return;
            }
            live.facts().mark(SHRINE, shrine.id());
            use(shrine.pos());
            live.sound(shrine.pos(), SoundEvents.BELL_RESONATE, 1.5f, 0.6f);
            // The new summit breaks through the old one.
            DelayedHits.repeat(SUMMIT, 1, i -> {
                live.sound(shrine.pos(), SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.8f, 0.6f);
                live.sound(shrine.pos(), SoundEvents.DEEPSLATE_BREAK, 2f, 0.5f);
                return false;
            });
            return;
        }
        if (live.fighting()) {
            refuse(player, Component.translatable("killclaude.loot.busy"));
            return;
        }
        live.sound(shrine.pos(), SoundEvents.RAID_HORN.value(), 8f, 1.2f);
        // When the mallet meets the gong.
        DelayedHits.repeat(GONG, 1, i -> {
            live.sound(shrine.pos(), SoundEvents.BELL_BLOCK, 3f, 0.5f);
            live.sound(shrine.pos(), SoundEvents.BELL_RESONATE, 1.5f, 0.5f);
            return false;
        });
        Site.Fight fight = new Site.Fight("shrine_" + shrine.id(), new AABB(shrine.pos()), List.of(), List.of(), shrine.spawns(), Economy.COMBAT_BUDGET, Economy.COMBAT_WAVES,
                false, null, site -> {
                    // Only now: whoever leaves the run before it is won can pray again.
                    site.facts().mark(SHRINE, shrine.id());
                    site.run.pay(RunEvent.Pay.SHRINE, Economy.pay(Economy.COMBAT_PAY, site.run.layer()), Component.translatable("killclaude.loot.combat"));
                });
        live.begin(fight, live.playersHere());
        use(shrine.pos());
    }

    private void take(ServerPlayer player, Site.Supply supply) {
        if (!live.facts().mark(SUPPLY, supply.id())) return;
        use(supply.pos());
        live.run.pay(RunEvent.Pay.STASH, Economy.pay(Economy.STASH_PAY, live.run.layer()), Component.translatable("killclaude.loot.stash"));
    }

    private void finishIfAllHad(Offer offer) {
        if (!live.run.party().stream().allMatch(p -> had(offer, p))) return;
        // With the last one a player may buy, every other stand is done for them as well.
        if (offer.goods().shelf() == null) offers.values().stream().filter(o -> gift(o.goods()) && live.run.party().stream().allMatch(p -> had(o, p))).forEach(o -> use(o.goods().pos()));
        else offers.values().stream().filter(o -> o.goods().shelf() != null).forEach(o -> use(o.goods().pos()));
    }

    /** Shows that there is nothing left here. */
    private void use(BlockPos pos) {
        live.set(pos, live.level.getBlockState(live.site.world(pos)).setValue(LootBlock.USED, true));
        live.hide(signId(pos));
    }

    private void refuse(ServerPlayer player, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.RED), true);
        player.playNotifySound(SoundEvents.DISPENSER_FAIL, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.4f);
    }
}
