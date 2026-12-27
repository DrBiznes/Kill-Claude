package com.killclaude.rooms.level;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.Economy;
import com.killclaude.director.LootRolls;
import com.killclaude.director.ShopPlan;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.items.Tokens;
import com.killclaude.rooms.block.LootBlock;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.run.RunEvent;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import com.killclaude.world.shop.ShopkeeperEntity;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The money side of a {@link LiveSite} (docs/LOOT.md): chests that cost Tokens, combat and mountain shrines, and
 * supply spots. Chests and supplies are per player: each opens them for themselves. Server thread only.
 */
public final class SiteLoot implements SavePart {
    public enum Size {
        SMALL(Economy.SMALL_PRICE, LootRolls.Source.SMALL_CHEST, RunEvent.Source.SMALL_CHEST, RoomBlocks.SMALL_CHEST, 0xE8EEF2),
        LARGE(Economy.LARGE_PRICE, LootRolls.Source.LARGE_CHEST, RunEvent.Source.LARGE_CHEST, RoomBlocks.LARGE_CHEST, 0x1FE0CC),
        GOLDEN(Economy.GOLDEN_PRICE, LootRolls.Source.GOLDEN_CHEST, RunEvent.Source.GOLDEN_CHEST, RoomBlocks.GOLDEN_CHEST, 0xF4C83E);

        public final int price;
        final LootRolls.Source source;
        final RunEvent.Source told;
        final Supplier<LootBlock> block;
        final int color;

        Size(int price, LootRolls.Source source, RunEvent.Source told, Supplier<LootBlock> block, int color) {
            this.price = price;
            this.source = source;
            this.told = told;
            this.block = block;
            this.color = color;
        }
    }

    /** A held button clicks again every four ticks. It should buy one meal and not five. */
    private static final int HOLD_TICKS = 7;

    /** Something in the shop and its price. The same for everyone; each player can buy it once, or a meal as often as they like. */
    public record Offer(Site.Goods goods, ItemStack stack, int price) {}

    @NotSaved("made again from the seed")
    private final LiveSite live;
    @NotSaved("made again from the seed")
    private final Map<BlockPos, Site.ChestSpot> chests = new HashMap<>();
    @NotSaved("made again from the seed")
    private final Map<BlockPos, Site.Shrine> shrines = new HashMap<>();
    @NotSaved("made again from the seed")
    private final Map<BlockPos, Site.Supply> supplies = new HashMap<>();
    @NotSaved("made again from the seed")
    private Map<Site.ChestSpot, Size> dealt = Map.of();
    @NotSaved("made again from the seed")
    private Map<BlockPos, Offer> offers = Map.of();
    @NotSaved("made again from the seed")
    private final ShopStaff staff;
    /** Null until setup, or from the save. */
    @Saved("shop")
    private ShopPlan plan;
    /** Who something was put aside for, once the party is here. */
    @Saved("shop")
    private UUID asideFor;
    // Kinds of facts here: who has opened a chest spot, bought at a shelf or emptied a supply spot, and the shrines used up.
    private static final String CHEST = "loot_chest", GOODS = "goods", SUPPLY = "supply", SHRINE = "shrine";
    /** When each player last clicked on a meal. */
    @NotSaved("a second long")
    private final Map<UUID, Integer> ordered = new HashMap<>();

    SiteLoot(LiveSite live) {
        this.live = live;
        this.staff = new ShopStaff(live);
        live.run.keep(this);
    }

    /**
     * Which spots hold a chest this run, and how big it is. The open spots nearest the combat shrine always hold small
     * ones, so its pay can be spent right there; the best chest goes to a hidden spot.
     */
    public static Map<Site.ChestSpot, Size> deal(Site site, long seed) {
        List<Site.ChestSpot> rest = new ArrayList<>(site.chestSpots);
        // Mixed, because neighbouring seeds shuffle almost alike and some spots would never come up.
        java.util.Collections.shuffle(rest, new Random(HashCommon.mix(seed ^ site.id.hashCode() ^ 0xC4E57L)));
        int count = (int) Math.ceil(rest.size() * Economy.SPOTS_FILLED);
        Map<Site.ChestSpot, Size> out = new LinkedHashMap<>();
        site.shrines.stream().filter(s -> s.kind() == Site.ShrineKind.COMBAT).findFirst().ifPresent(shrine -> rest.stream()
                .filter(c -> c.reach() == Site.Reach.PLAIN).sorted(Comparator.comparingDouble(c -> c.pos().distSqr(shrine.pos())))
                .limit(Economy.STARTERS).toList().forEach(c -> {
                    out.put(c, Size.SMALL);
                    rest.remove(c);
                }));
        rest.stream().filter(c -> c.reach() == Site.Reach.HIDDEN).findFirst().ifPresent(c -> {
            out.put(c, Size.GOLDEN);
            rest.remove(c);
        });
        List<Site.ChestSpot> more = new ArrayList<>(rest.subList(0, Math.max(0, Math.min(rest.size(), count - out.size()))));
        // Hardest first. The sort keeps the shuffled order among equals.
        more.sort(Comparator.comparing(Site.ChestSpot::reach).reversed());
        int large = (int) Math.round(count * Economy.LARGE_SHARE);
        for (Site.ChestSpot spot : more) out.put(spot, large-- > 0 ? Size.LARGE : Size.SMALL);
        return out;
    }

    /** What the shop sells if nobody but the seed has a say. */
    public static Map<BlockPos, Offer> stock(Site site, long seed) {
        return stock(site, seed, ShopPlan.bySeed(site, seed));
    }

    /** What the shop sells this run, at grade 2: better odds than the layer's small chests. */
    public static Map<BlockPos, Offer> stock(Site site, long seed, ShopPlan plan) {
        Map<BlockPos, Offer> out = new LinkedHashMap<>();
        for (Site.Goods goods : site.goods) {
            if (goods.meal() != null) {
                out.put(goods.pos(), new Offer(goods, goods.meal().stack(), goods.meal().price));
                continue;
            }
            // Nobody in particular: the shelves must not depend on what one player carries.
            ItemStack stack = plan.stock(goods.kind(), 2, seed ^ (site.id + goods.id()).hashCode() * 31L);
            if (stack.isEmpty()) continue;
            int price = Economy.shopPrice(goods.kind(), ItemTiers.of(stack));
            out.put(goods.pos(), new Offer(goods, stack, price));
        }
        return out;
    }

    public Map<BlockPos, Offer> offers() {
        return offers;
    }

    /** The chests in play this run. */
    public Map<Site.ChestSpot, Size> dealt() {
        return dealt;
    }

    /** Whether this player has opened this chest. */
    public boolean opened(Site.ChestSpot chest, ServerPlayer player) {
        return live.facts().has(CHEST, chest.id(), player);
    }

    void setup() {
        dealt = deal(live.site, live.run.seed());
        dealt.forEach((spot, size) -> {
            place(spot.pos(), size.block.get(), spot.facing());
            chests.put(spot.pos(), spot);
            sign(spot.pos(), Component.translatable("killclaude.loot.price", size.price), size.color);
        });
        for (Site.Shrine shrine : live.site.shrines) {
            boolean combat = shrine.kind() == Site.ShrineKind.COMBAT;
            place(shrine.pos(), combat ? RoomBlocks.COMBAT_SHRINE.get() : RoomBlocks.MOUNTAIN_SHRINE.get(), shrine.facing());
            shrines.put(shrine.pos(), shrine);
            sign(shrine.pos(), Component.translatable(combat ? "killclaude.loot.combat" : "killclaude.loot.mountain"), combat ? 0xFF6A5C : 0x7FC8FF);
            if (live.facts().has(SHRINE, shrine.id())) use(shrine.pos());
        }
        for (Site.Supply supply : live.site.supplies) {
            place(supply.pos(), supply.kind() == Site.SupplyKind.MONEY ? RoomBlocks.TOKEN_STASH.get() : RoomBlocks.SUPPLY_CRATE.get(), supply.facing());
            supplies.put(supply.pos(), supply);
            if (supply.kind() == Site.SupplyKind.MONEY && live.facts().has(SUPPLY, supply.id())) use(supply.pos());
        }
        if (plan == null) plan = ShopPlan.of(live.site, live.run.seed());
        offers = stock(live.site, live.run.seed(), plan);
        offers.forEach((pos, offer) -> {
            place(pos, RoomBlocks.SHOP_SPOT.get(), Direction.NORTH);
            live.show(signId(pos), offer.stack(), Vec3.atCenterOf(pos));
            price(pos, offer, null);
        });
    }

    /** What everyone here already had looks used: for a party that has just come back. */
    public void partyIsBack() {
        dealt.keySet().forEach(spot -> finishIfAllHad(CHEST, spot.id(), spot.pos()));
        supplies.values().stream().filter(supply -> supply.kind() != Site.SupplyKind.MONEY).forEach(supply -> finishIfAllHad(SUPPLY, supply.id(), supply.pos()));
        offers.values().stream().filter(offer -> offer.goods().meal() == null).forEach(offer -> finishIfAllHad(GOODS, offer.goods().id(), offer.goods().pos()));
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
        sign(pos, text, 0xFFD98A);
    }

    /** Once a second while somebody is in the main area. */
    void tick() {
        live.chests().look();
        if (asideFor == null) putAside();
        staff.tick(plan, asideFor);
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
        staff.end();
    }

    /** What was settled before the layer began. A saved run has to keep it. */
    public ShopPlan plan() {
        return plan;
    }

    /** Whoever is behind a counter right now. */
    public List<ShopkeeperEntity> staff() {
        return staff.all();
    }

    private void place(BlockPos pos, LootBlock block, Direction facing) {
        live.set(pos, block.defaultBlockState().setValue(LootBlock.FACING, facing));
    }

    private void sign(BlockPos pos, Component text, int color) {
        live.label(signId(pos), text, color, Vec3.atBottomCenterOf(pos).add(0, 1.35, 0));
    }

    private static String signId(BlockPos pos) {
        return "loot_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
    }

    /** @return true if the click was on something of ours */
    boolean use(ServerPlayer player, BlockPos local) {
        Site.ChestSpot chest = chests.get(local);
        Site.Shrine shrine = shrines.get(local);
        Site.Supply supply = supplies.get(local);
        Offer offer = offers.get(local);
        if (chest == null && shrine == null && supply == null && offer == null) return false;
        if (player.isSpectator()) return true;
        if (chest != null) open(player, chest);
        else if (shrine != null) pray(player, shrine);
        else if (supply != null) take(player, supply);
        else buy(player, offer);
        return true;
    }

    private void open(ServerPlayer player, Site.ChestSpot chest) {
        Size size = dealt.get(chest);
        if (opened(chest, player)) {
            refuse(player, Component.translatable("killclaude.loot.opened"));
            return;
        }
        if (!Tokens.spend(player, size.price)) {
            refuse(player, Component.translatable("killclaude.loot.poor", size.price, Tokens.balance(player)));
            return;
        }
        live.facts().mark(CHEST, chest.id(), player);
        // A golden chest is already better than the promise.
        boolean first = live.run.firstChest(player) && size != Size.GOLDEN;
        List<ItemStack> loot = LootRolls.roll(player, first ? LootRolls.Source.FIRST_CHEST : size.source, 1, seed(chest.id(), player));
        loot.forEach(stack -> toss(player, chest.pos(), stack));
        live.run.countChest(loot);
        live.run.tellGot(player, size.told, chest.id(), size.price, loot);
        Vec3 at = live.site.world(Vec3.atCenterOf(chest.pos()));
        live.level.sendParticles(size == Size.GOLDEN ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.END_ROD, at.x, at.y + 0.5, at.z, 12 + 12 * size.ordinal(), 0.3, 0.3, 0.3, 0.08);
        live.sound(chest.pos(), SoundEvents.ENDER_CHEST_OPEN, 0.8f, 1.2f - 0.2f * size.ordinal());
        finishIfAllHad(CHEST, chest.id(), chest.pos());
    }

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
        ShopkeeperEntity keeper = staff.of(offer.goods());
        if (live.facts().has(GOODS, offer.goods().id(), player)) {
            refuse(player, Component.translatable("killclaude.loot.bought"));
            if (keeper != null) keeper.alreadyHad();
            return;
        }
        if (!Tokens.spend(player, offer.price())) {
            refuse(player, Component.translatable("killclaude.loot.poor", offer.price(), Tokens.balance(player)));
            if (keeper != null) keeper.tooPoor(offer.price() - Tokens.balance(player));
            return;
        }
        if (keeper != null) keeper.bought();
        toss(player, pos, offer.stack());
        List<ItemStack> ammo = !meal && GunKit.isGun(offer.stack()) ? WeaponLoot.ammoFor(offer.stack()) : List.of();
        live.run.tellGot(player, meal ? RunEvent.Source.MEAL : RunEvent.Source.SHOP, offer.goods().id(), offer.price(), Stream.concat(Stream.of(offer.stack()), ammo.stream()).toList());
        if (meal) {
            live.sound(pos, SoundEvents.ITEM_PICKUP, 0.7f, 0.9f);
            return;
        }
        live.facts().mark(GOODS, offer.goods().id(), player);
        ammo.forEach(stack -> toss(player, pos, stack));
        live.sound(pos, SoundEvents.VILLAGER_YES, 0.7f, 1.4f);
        finishIfAllHad(GOODS, offer.goods().id(), pos);
    }

    /** Out of the chest and at the player it is for. Nobody else can pick it up, and it does not despawn. */
    private void toss(ServerPlayer player, BlockPos from, ItemStack stack) {
        Vec3 at = live.site.world(Vec3.atBottomCenterOf(from)).add(0, 1.0, 0);
        Vec3 way = player.position().subtract(at).multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(0.09 + live.level.random.nextDouble() * 0.06);
        ItemEntity item = new ItemEntity(live.level, at.x, at.y, at.z, stack.copy(), way.x, 0.3, way.z);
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
            return;
        }
        if (live.fighting()) {
            refuse(player, Component.translatable("killclaude.loot.busy"));
            return;
        }
        live.sound(shrine.pos(), SoundEvents.RAID_HORN.value(), 8f, 1.2f);
        Site.Fight fight = new Site.Fight("shrine_" + shrine.id(), new AABB(shrine.pos()), List.of(), List.of(), shrine.spawns(), Economy.COMBAT_BUDGET, Economy.COMBAT_WAVES,
                false, null, site -> site.run.pay(RunEvent.Pay.SHRINE, Economy.COMBAT_PAY, Component.translatable("killclaude.loot.combat")));
        // Begins first: that saves the run as it was before.
        live.begin(fight, live.playersHere());
        live.facts().mark(SHRINE, shrine.id());
        use(shrine.pos());
    }

    private void take(ServerPlayer player, Site.Supply supply) {
        if (supply.kind() == Site.SupplyKind.MONEY) {
            if (!live.facts().mark(SUPPLY, supply.id())) return;
            use(supply.pos());
            live.run.pay(RunEvent.Pay.STASH, Economy.STASH_PAY, Component.translatable("killclaude.loot.stash"));
            return;
        }
        if (!live.facts().mark(SUPPLY, supply.id(), player)) {
            refuse(player, Component.translatable("killclaude.loot.opened"));
            return;
        }
        long seed = seed(supply.id(), player);
        List<ItemStack> given = new ArrayList<>();
        boolean gun = player.getInventory().items.stream().anyMatch(GunKit::isGun);
        for (LootRolls.Kind kind : gun ? List.of(LootRolls.Kind.HEALING, LootRolls.Kind.AMMO) : List.of(LootRolls.Kind.HEALING, LootRolls.Kind.FOOD)) {
            ItemStack stack = LootRolls.one(player, kind, 1, seed);
            if (stack.isEmpty()) continue;
            toss(player, supply.pos(), stack);
            given.add(stack);
        }
        live.run.tellGot(player, RunEvent.Source.SUPPLY, supply.id(), 0, given);
        live.sound(supply.pos(), SoundEvents.BARREL_OPEN, 0.8f, 1.2f);
        finishIfAllHad(SUPPLY, supply.id(), supply.pos());
    }

    private long seed(String id, ServerPlayer player) {
        return live.run.seed() ^ (live.site.id + id).hashCode() * 31L ^ player.getUUID().getLeastSignificantBits();
    }

    private void finishIfAllHad(String kind, String id, BlockPos pos) {
        if (live.run.party().stream().allMatch(p -> live.facts().has(kind, id, p))) use(pos);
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
