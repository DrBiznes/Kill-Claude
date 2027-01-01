package com.killclaude.combat.loot;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.director.Economy;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.block.ClickBlock;
import com.killclaude.rooms.shrine.ShrineBlock;
import com.killclaude.rooms.shrine.ShrineBlockEntity;
import com.killclaude.rooms.shrine.ShrineKind;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.save.SavePart;
import com.killclaude.world.hub.HubShows;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * The weapon shrine (docs/COMBAT_AND_ITEMS.md §2.2a), one on every layer: a box with a machine on either side. Update brings the weapon in your hand up to
 * this layer's version, gamble takes it, shows others where everyone can see, and hands back a random one. The run calls {@link #newLayer}
 * when a layer starts and saves {@link #uses}; the rest is in memory. If the player is gone when it finishes, the weapon drops at the shrine,
 * inside the run, so nothing leaves with them.
 */
public final class WeaponShrine {
    private WeaponShrine() {}

    /** Takes {@code price} from the player, or returns false if they can't pay. */
    @FunctionalInterface
    public interface Wallet {
        boolean pay(ServerPlayer player, int price);
    }

    /** Free until the items module, which owns Tokens, installs the real one. */
    private static Wallet wallet;
    /** What they have, for the line that says they can't pay. */
    private static java.util.function.ToIntFunction<ServerPlayer> purse = player -> 0;
    private static int layer = 1;
    /** What each further gamble on a layer adds to its price. A run may set another ({@link #setStep}). */
    private static int step = Economy.REROLL_STEP;
    /** Of the run, so that leaving and coming back rolls nothing new. Null outside of one. */
    private static @Nullable Long seed;
    /** In blocks above the ground: the weapon on show over the open box, and the one on the anvil. And how far down in the box it starts, and when it leaves it. */
    private static final double OVER_BOX = 2.15, ON_ANVIL = 1.2, IN_BOX = 1.1;
    private static final int LID = 5;
    private static final Map<UUID, Integer> USES = new HashMap<>();
    private static final Set<GlobalPos> BUSY = new HashSet<>();

    public static void setWallet(Wallet newWallet, java.util.function.ToIntFunction<ServerPlayer> has) {
        wallet = newWallet;
        purse = has;
    }

    /** Prices start over, and rolls use this layer's odds. */
    public static void newLayer(int number, @Nullable Long runSeed) {
        layer = Math.max(1, number);
        seed = runSeed;
        step = Economy.REROLL_STEP;
        USES.clear();
        syncAll();
    }

    public static int step() {
        return step;
    }

    /** What each further gamble adds, on layer 1. Until the next {@link #newLayer}. */
    public static void setStep(int tokens) {
        if (step == tokens) return;
        step = tokens;
        syncAll();
    }

    static void clear() {
        newLayer(1, null);
        BUSY.clear();
    }

    /** While a weapon is on show it is in nobody's pack, so a run can't be saved. */
    public static boolean busy() {
        return !BUSY.isEmpty();
    }

    /** How often each player has used it, for a saved run. */
    public static SavePart uses() {
        return new SavePart() {
            @Override
            public String id() {
                return "reroll";
            }

            @Override
            public CompoundTag save(HolderLookup.Provider registries) {
                CompoundTag tag = new CompoundTag();
                USES.forEach((id, times) -> tag.putInt(id.toString(), times));
                return tag;
            }

            @Override
            public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
                Map<UUID, Integer> read = new HashMap<>();
                for (String id : tag.getAllKeys()) read.put(UUID.fromString(id), tag.getInt(id));
                USES.clear();
                USES.putAll(read);
                syncAll();
            }
        };
    }

    private static RandomSource random(ServerPlayer player) {
        if (seed == null) return player.getRandom();
        return RandomSource.create(HashCommon.mix(seed ^ player.getUUID().getLeastSignificantBits() ^ USES.getOrDefault(player.getUUID(), 0) * 0x9E3779B97F4A7C15L));
    }

    /** The layer the run is in: the version of what is found, and what everything here costs. */
    public static int layer() {
        return layer;
    }

    private static void sync(ServerPlayer player) {
        KcNetwork.sendToPlayer(player, new ShrinePayload(layer, USES.getOrDefault(player.getUUID(), 0), step));
    }

    private static void syncAll() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.isSameThread()) server.getPlayerList().getPlayers().forEach(WeaponShrine::sync);
    }

    static void init(IEventBus gameBus) {
        gameBus.addListener((ServerStoppedEvent event) -> clear());
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) sync(player);
        });
        // Outside of a run everything is as on the first layer. Into the next layer it is the same run.
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Over over && over.outcome() != Run.Outcome.NEXT) newLayer(1, null);
        });
    }

    // --- Prices, for both sides ---------------------------------------------------------------------------

    /** What this player's next gamble costs. */
    public static int price(Player player) {
        return gamblePrice(layer, USES.getOrDefault(player.getUUID(), 0), step);
    }

    public static int gamblePrice(int layer, int uses, int step) {
        return Economy.gamblePrice(layer, uses, step);
    }

    /** What it costs to bring a weapon of this version up to the layer's. */
    public static int updatePrice(int layer, int version) {
        return Economy.price(Economy.UPDATE_PRICE * Math.max(0, WeaponVersions.ofLayer(layer) - version), layer);
    }

    /** The key of why this can't be brought up to date, or null if it can. */
    public static @Nullable String noUpdate(ItemStack held, int layer) {
        if (com.killclaude.utility.freetrial.Loans.isLoan(held)) return "killclaude.free_trial.shrine";
        if (!WeaponLoot.isWeapon(held)) return "killclaude.shrine.no_weapon";
        return WeaponVersions.of(held) >= WeaponVersions.ofLayer(layer) ? "killclaude.shrine.newest" : null;
    }

    /** The key of why this can't be gambled, or null if it can. */
    public static @Nullable String noGamble(ItemStack held) {
        if (com.killclaude.utility.freetrial.Loans.isLoan(held)) return "killclaude.free_trial.shrine";
        if (GunKit.isStarter(held)) return "killclaude.shrine.starter";
        return WeaponLoot.canReroll(held) ? null : "killclaude.shrine.no_weapon";
    }

    // --- Using it ---------------------------------------------------------------------------------------

    /** The same weapon at this layer's version. @return true if the shrine took the one in the player's main hand */
    public static boolean update(ServerPlayer player, BlockPos pos) {
        ItemStack held = player.getMainHandItem();
        String no = noUpdate(held, layer);
        if (!ready(player, pos, no, no == null ? updatePrice(layer, WeaponVersions.of(held)) : 0)) return false;
        ItemStack better = WeaponVersions.set(held.copy(), WeaponVersions.ofLayer(layer));
        ServerLevel level = player.serverLevel();
        GlobalPos key = take(player, pos);
        BlockPos hammer = machine(level, pos, true);
        // Flat on the anvil, under the hammer.
        Vec3 at = hammer == null ? over(pos) : Vec3.atBottomCenterOf(hammer).add(0, ON_ANVIL, 0).relative(ShrineBlock.facing(level.getBlockState(hammer)), 0.25);
        Display.ItemDisplay shown = HubShows.show(level, at, facing(level, pos).toYRot(), hammer == null ? 0 : 90, 0.8f, held.copy());
        play(level, hammer, ShrineBlockEntity.STRIKE);
        int every = LootTuning.UPDATE_TICKS / LootTuning.UPDATE_BLOWS;
        DelayedHits.repeat(every, LootTuning.UPDATE_BLOWS, i -> {
            boolean last = i == LootTuning.UPDATE_BLOWS - 1;
            KitFx.particles(level, ParticleTypes.ELECTRIC_SPARK, at.add(0, 0.2, 0), 14, 0.12, 0.35);
            KitFx.sound(level, at, last ? SoundEvents.SMITHING_TABLE_USE : SoundEvents.ANVIL_PLACE, last ? 1 : 0.45f, last ? 1 : 1.3f + 0.15f * i);
            if (!last) return true;
            shown.discard();
            BUSY.remove(key);
            finish(player, level, at, better, "killclaude.shrine.updated");
            return false;
        });
        return true;
    }

    /** Another weapon, of the same tier or one higher. @return true if the shrine took the one in the player's main hand */
    public static boolean gamble(ServerPlayer player, BlockPos pos) {
        ItemStack held = player.getMainHandItem();
        String no = noGamble(held);
        if (!ready(player, pos, no, no == null ? price(player) : 0)) return false;
        WeaponLoot.Entry result = WeaponLoot.reroll(player, held, layer, random(player));
        ItemStack won = WeaponVersions.found(result.stack().get());
        boolean bullets = GunKit.isGun(won) && !GunKit.isGun(held);
        ServerLevel level = player.serverLevel();
        ItemStack given = held.copy();
        GlobalPos key = take(player, pos);
        USES.merge(player.getUUID(), 1, Integer::sum);
        sync(player);

        Vec3 at = over(pos).relative(facing(level, pos), 0.4);
        Display.ItemDisplay shown = HubShows.show(level, at.add(0, -IN_BOX, 0), facing(level, pos).toYRot(), 0, 1.1f, given);
        open(level, pos, true);
        play(level, machine(level, pos, false), ShrineBlockEntity.PULL);
        KitFx.sound(level, at, SoundEvents.ENDER_CHEST_OPEN, 1, 0.8f);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 20, 0.3, 0.1);
        List<WeaponLoot.Entry> all = WeaponLoot.all().stream().filter(e -> WeaponLoot.GAMBLED.contains(e.kind()) && ItemPool.allows(e.id())).toList();
        ParticleOptions light = new DustParticleOptions(Vec3.fromRGB24(result.tier().color).toVector3f(), 1.4f);
        int flicker = LootTuning.GAMBLE_TICKS - LootTuning.GAMBLE_LIGHT - LootTuning.GAMBLE_SHOWN;
        int[] next = {1, 0};
        DelayedHits.repeat(1, LootTuning.GAMBLE_TICKS, i -> {
            int tick = i + 1;
            // Out of the box once its lid is up.
            if (tick == LID) HubShows.glide(shown, at);
            if (tick < flicker) {
                if (tick >= next[0]) {
                    // Slower and slower: from two ticks a weapon to nine.
                    next[0] = tick + 2 + 7 * tick * tick / (flicker * flicker);
                    shown.getSlot(0).set(all.get(level.random.nextInt(all.size())).stack().get());
                    KitFx.sound(level, at, SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 0.7f + 0.9f * tick / flicker);
                }
                return true;
            }
            // The light says how good it is a moment before anyone sees what it is.
            for (int up = 0; up < 6; up++) KitFx.particles(level, light, at.add(0, up * 0.45 - 0.9, 0), 1, 0.12, 0);
            if (tick == flicker) KitFx.sound(level, at, SoundEvents.BEACON_POWER_SELECT, 0.8f, 0.8f + 0.25f * result.tier().ordinal());
            if (tick == flicker + LootTuning.GAMBLE_LIGHT) {
                shown.getSlot(0).set(won.copy());
                KitFx.sound(level, at, SoundEvents.FIREWORK_ROCKET_BLAST, 0.7f, 1.2f);
                KitFx.particles(level, light, at, 16, 0.45, 0.1);
            }
            if (tick < LootTuning.GAMBLE_TICKS) return true;
            shown.discard();
            open(level, pos, false);
            KitFx.sound(level, at, SoundEvents.ENDER_CHEST_CLOSE, 0.8f, 1);
            BUSY.remove(key);
            finish(player, level, at, won, "killclaude.shrine.result");
            // They came without a gun, so they may have nothing to feed one with.
            if (bullets) WeaponLoot.ammoFor(won).forEach(stack -> hand(player, level, at, stack));
            return false;
        });
        return true;
    }

    /** Whether it can start, and if so it has been paid. Says why not. */
    private static boolean ready(ServerPlayer player, BlockPos pos, @Nullable String no, int price) {
        if (BUSY.contains(GlobalPos.of(player.level().dimension(), pos))) return refuse(player, Component.translatable("killclaude.shrine.busy"));
        if (no != null) return refuse(player, Component.translatable(no));
        if (wallet != null && !wallet.pay(player, price)) return refuse(player, Component.translatable("killclaude.loot.poor", price, purse.applyAsInt(player)));
        return true;
    }

    private static GlobalPos take(ServerPlayer player, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        GlobalPos key = GlobalPos.of(player.level().dimension(), pos.immutable());
        BUSY.add(key);
        return key;
    }

    private static Vec3 over(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0, OVER_BOX, 0);
    }

    private static Direction facing(ServerLevel level, BlockPos box) {
        BlockState state = level.getBlockState(box);
        return state.getBlock() instanceof ShrineBlock ? ShrineBlock.facing(state) : Direction.NORTH;
    }

    /** The hammer or the reels that go with this box, if they stand there. */
    private static @Nullable BlockPos machine(ServerLevel level, BlockPos box, boolean update) {
        return BlockPos.findClosestMatch(box, ShrinePlate.ASIDE, 1, at -> level.getBlockState(at).getBlock() instanceof ShrinePlate plate && plate.update == update).orElse(null);
    }

    private static void play(ServerLevel level, @Nullable BlockPos machine, String animation) {
        if (machine != null && level.getBlockEntity(machine) instanceof ShrineBlockEntity moving) moving.triggerAnim(ShrineBlockEntity.MOVES, animation);
    }

    private static void open(ServerLevel level, BlockPos pos, boolean open) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BoxBlock) level.setBlock(pos, state.setValue(BoxBlock.OPEN, open), Block.UPDATE_CLIENTS);
    }

    private static void finish(ServerPlayer player, ServerLevel level, Vec3 at, ItemStack weapon, String says) {
        KitFx.particles(level, KitFx.TEAL_BIG, at, 24, 0.4, 0.08);
        KitFx.sound(level, at, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.2f);
        if (here(player, level)) player.displayClientMessage(Component.translatable(says, weapon.getHoverName().copy().withStyle(weapon.getRarity().getStyleModifier())), true);
        hand(player, level, at, weapon);
    }

    private static boolean here(ServerPlayer player, ServerLevel level) {
        return player.isAlive() && !player.isRemoved() && player.level() == level;
    }

    /** Into the hand if it is empty, else the pack. Someone who is gone finds it at the shrine. */
    private static void hand(ServerPlayer player, ServerLevel level, Vec3 at, ItemStack stack) {
        if (!here(player, level)) level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0, 0));
        else if (player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        else player.getInventory().placeItemBackInInventory(stack);
    }

    private static boolean refuse(ServerPlayer player, Component why) {
        KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
        player.displayClientMessage(why, true);
        return false;
    }

    /** The box in the middle, with a machine on either side ({@link ShrinePlate}). Using the box itself gambles. */
    public static final class BoxBlock extends ClickBlock implements ShrineBlock {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
        private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final Map<Direction, VoxelShape> SHAPES = ShrineBlock.shapes(ShrineKind.BOX);

        BoxBlock(Properties properties) {
            super(properties, true);
            registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(OPEN, FACING);
        }

        @Override
        public ShrineKind shrine() {
            return ShrineKind.BOX;
        }

        @Override
        public boolean on(BlockState state) {
            return state.getValue(OPEN);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new ShrineBlockEntity(pos, state);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING));
        }

        @Override
        public boolean takesHits() {
            return false;
        }

        @Override
        public boolean click(ServerPlayer player, BlockPos pos) {
            gamble(player, pos);
            return true;
        }
    }
}
