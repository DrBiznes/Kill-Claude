package com.killclaude.rooms.chest;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.LayerSums;
import com.killclaude.director.LootOdds;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.Tokens;
import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundItems;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** All nine chests in a row, to open as often as you like. */
@PlaygroundStation
public final class ChestStation extends BasicStation {
    /** Far enough to look at them from 25 blocks away. */
    private static final int WIDTH = 30, DEPTH = 32, ROW = 28, FROM_FAR = 25;
    private static final int[] AT = {2, 5, 8, 11, 14, 17, 20, 23, 27};

    /** What the chests hold, until another button says otherwise. */
    private enum Holds { REAL, ONE, FOUR, STACK, LEGENDARY, NEW }

    private static Holds holds = Holds.REAL;
    private static boolean prices;
    /** The Greed modifier (docs/MODIFIERS.md §3): each of them opens once, for whoever is first. */
    private static boolean greed;
    /** Nobody who is there: the friend who was faster. */
    private static final UUID FRIEND = new UUID(7, 7);
    private static @Nullable Row row;
    /** Whose odds real loot has: the first layer's, until the board says otherwise. */
    private static int layer = 1;

    /** For the self-test: all chests hold exactly this. */
    public static @Nullable ItemStack sample;

    public ChestStation() {
        super("chests", "CHESTS", District.PLOTS, 12, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                go("near", "Go to them", "shut again", ROW - 3),
                go("far", "From 25 blocks", "tell them apart", ROW - FROM_FAR),
                holding("real", "Real loot", "as in a run", Holds.REAL),
                holding("one", "One item", "in each", Holds.ONE),
                holding("four", "Four items", "in each", Holds.FOUR),
                holding("stack", "A stack", "in each", Holds.STACK),
                holding("legendary", "A Legendary", "in each", Holds.LEGENDARY),
                StationButton.toggle("prices", "They cost Tokens", () -> prices ? "YES" : "NO", player -> prices = !prices),
                // Real loot is rarer early in a run (docs/TIERS.md §3b).
                StationButton.toggle("layer", "Real loot of layer", () -> String.valueOf(layer), player -> layer = layer % LootOdds.LEGENDARY_BY_LAYER.length + 1),
                StationButton.action("sums", "What a layer pays", "and costs, in chat", ChestStation::sums),
                StationButton.toggle("greed", "Greed", () -> greed ? "ON" : "OFF", player -> {
                    greed = !greed;
                    if (row != null) row.shutForAll();
                }),
                action("taken", "A friend took them", "with Greed", (player, row) -> {
                    greed = true;
                    row.shutForAll();
                    for (ChestKind kind : ChestKind.values()) row.first.put(kind, FRIEND);
                    row.chests.tellAgain();
                }),
                action("full", "Full inventory", "swap for them", (player, row) -> {
                    holds = Holds.NEW;
                    row.shutFor(player);
                    PlaygroundItems.fill(player, Passive.WEBHOOK);
                }),
                action("friend", "A friend opens", "what you see", (player, row) -> {
                    row.shutFor(player);
                    int tier = 0;
                    for (Chests.Spot spot : row.chests.all()) row.chests.asFriend(player, spot, tier++ % Tier.values().length);
                }),
                action("note", "Claude's note", "on two of them", (player, row) -> {
                    row.shutFor(player);
                    row.chests.note(ChestKind.WEAPON.id, player, Component.literal("You keep running out of arrows."), WeaponLoot.Kind.MAGIC, false);
                    row.chests.note(ChestKind.LARGE.id, player, Component.literal("I looked. It's good."), null, true);
                }));
    }

    /**
     * Every world a run crosses, alone: what it pays, what its chests and shops cost, and where that misses a target (docs/LOOT.md,
     * "The sums"). Worked out beside the game, because it builds every level, and said in the chat when it is done.
     */
    private static void sums(ServerPlayer player) {
        var server = player.server;
        var id = player.getUUID();
        var level = player.serverLevel();
        player.sendSystemMessage(Component.literal("Adding up every layer. It takes a moment."));
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            List<String> out = new ArrayList<>();
            for (int number = 1; number <= Layers.ROUTE.size(); number++) {
                for (String world : Layers.ROUTE.get(number - 1)) {
                    LayerSums sums = LayerSums.of(level, Layers.get(world), number, 1);
                    out.addAll(sums.lines());
                    sums.problems().forEach(problem -> out.add("  WRONG: " + problem));
                }
            }
            return out;
        }).whenComplete((lines, failed) -> server.execute(() -> {
            ServerPlayer here = server.getPlayerList().getPlayer(id);
            if (here == null) return;
            if (failed != null) here.sendSystemMessage(Component.literal("The sums failed: " + failed));
            else lines.forEach(line -> here.sendSystemMessage(Component.literal(line)));
        }));
    }

    private interface Press {
        void on(ServerPlayer player, Row row);
    }

    /** Every button leads there, because the board is too far away to see anything. */
    private StationButton action(String id, String label, String sub, Press press) {
        return StationButton.action(id, label, sub, inFront(ROW - 3, press));
    }

    private StationButton holding(String id, String label, String sub, Holds what) {
        return action(id, label, sub, (player, row) -> {
            holds = what;
            row.shutFor(player);
        });
    }

    private StationButton go(String id, String label, String sub, int z) {
        return StationButton.action(id, label, sub, inFront(z, (player, row) -> row.shutFor(player)));
    }

    private Consumer<ServerPlayer> inFront(int z, Press press) {
        return player -> {
            Plot plot = PlaygroundBuilder.plot(this);
            if (plot == null) return;
            plot.put(player, WIDTH / 2.0, 0, z + 0.5, 0);
            press.on(player, row(player.serverLevel(), plot));
        };
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 6, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) for (int z = ROW - 2; z < DEPTH; z++) level.setBlockAndUpdate(plot.at(x, -1, z), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        for (ChestKind kind : ChestKind.values()) {
            BlockPos at = plot.at(AT[kind.ordinal()], 0, ROW);
            level.setBlockAndUpdate(at, ChestModule.block(kind).defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
            ChestModule.PART.get().around(kind, Direction.NORTH).forEach((by, part) -> level.setBlockAndUpdate(at.offset(by), part));
        }
    }

    @Override
    public void keep(ServerLevel level, Plot plot) {
        row(level, plot);
    }

    /** How many things this one still holds for this player. For the robot. */
    public static int left(ServerPlayer player, ChestKind kind) {
        if (row != null) for (Chests.Spot spot : row.chests.all()) if (spot.kind() == kind) return row.chests.left(spot, player.getUUID()).size();
        return 0;
    }

    /** Where this one stands, or null before the plot is there. For the robot. */
    public static @Nullable BlockPos where(ChestKind kind) {
        return row == null ? null : row.plot.at(AT[kind.ordinal()], 0, ROW);
    }

    private static Row row(ServerLevel level, Plot plot) {
        if (row != null && row.level == level && row.plot.equals(plot)) return row;
        if (row != null) row.chests.end();
        row = new Row(level, plot);
        return row;
    }

    private static final class Row implements Chests.Host {
        final ServerLevel level;
        final Plot plot;
        final Chests chests = new Chests("playground", this);
        private final Map<ChestKind, Set<UUID>> had = new EnumMap<>(ChestKind.class);

        Row(ServerLevel level, Plot plot) {
            this.level = level;
            this.plot = plot;
            for (ChestKind kind : ChestKind.values()) {
                had.put(kind, new HashSet<>());
                chests.add(new Chests.Spot(kind.id, kind, plot.at(AT[kind.ordinal()], 0, ROW), Direction.NORTH, kind.source != null && kind != ChestKind.BIG));
            }
        }

        /** Who opened each first, for Greed. */
        final Map<ChestKind, UUID> first = new EnumMap<>(ChestKind.class);

        void shutFor(ServerPlayer player) {
            // What one of them took is gone for all, so all of them get it back.
            if (greed) {
                shutForAll();
                return;
            }
            had.values().forEach(who -> who.remove(player.getUUID()));
            chests.forget(player);
        }

        void shutForAll() {
            had.values().forEach(Set::clear);
            first.clear();
            level.players().forEach(chests::forget);
        }

        @Override
        public boolean forOne(Chests.Spot spot) {
            return greed && spot.kind() != ChestKind.SUPPLY && spot.kind() != ChestKind.BIG;
        }

        @Override
        public @Nullable UUID first(Chests.Spot spot) {
            return first.get(spot.kind());
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public List<ServerPlayer> party() {
            return level.players();
        }

        @Override
        public boolean here(ServerPlayer player) {
            return player.level() == level;
        }

        @Override
        public boolean had(Chests.Spot spot, UUID player) {
            return had.get(spot.kind()).contains(player);
        }

        @Override
        public void setHad(Chests.Spot spot, ServerPlayer player) {
            had.get(spot.kind()).add(player.getUUID());
            first.putIfAbsent(spot.kind(), player.getUUID());
        }

        @Override
        public int price(Chests.Spot spot) {
            return spot.kind().price;
        }

        @Override
        public @Nullable Component pay(ServerPlayer player, Chests.Spot spot) {
            int price = price(spot);
            return !prices || Tokens.spend(player, price) ? null : Component.translatable("killclaude.loot.poor", price, Tokens.balance(player));
        }

        @Override
        public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.@Nullable Kind lean) {
            if (sample != null) return List.of(sample.copy());
            RandomSource random = player.getRandom();
            List<ItemStack> golden = LootRolls.roll(player, LootRolls.Source.GOLDEN_CHEST, 3, random.nextLong());
            return switch (holds) {
                case REAL -> spot.kind().source == null ? List.of(LootRolls.one(player, LootRolls.Kind.HEALING, 1, random.nextLong()), LootRolls.one(player, LootRolls.Kind.AMMO, 1, random.nextLong()))
                        : LootOdds.onLayer(layer, () -> LootRolls.roll(player, spot.kind().source, 1, random.nextLong(), false, lean));
                case ONE -> List.of(golden.get(0));
                case FOUR -> golden;
                case STACK -> List.of(new ItemStack(Items.ARROW, 48), golden.get(1));
                // Nothing the full pack has, so there is no room for either.
                case NEW -> List.of(new ItemStack(ItemModule.item(Passive.WEBHOOK), 2), GunKit.gun(GunTuning.MUSKET));
                case LEGENDARY -> List.of(golden.get(1), legendary(player, random));
            };
        }

        private static ItemStack legendary(ServerPlayer player, RandomSource random) {
            for (int i = 0; i < 500; i++) {
                for (ItemStack stack : LootRolls.roll(player, LootRolls.Source.GOLDEN_CHEST, 3, random.nextLong())) if (ItemTiers.of(stack) == Tier.LEGENDARY) return stack;
            }
            return new ItemStack(Items.NETHER_STAR);
        }
    }
}
