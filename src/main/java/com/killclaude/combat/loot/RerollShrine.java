package com.killclaude.combat.loot;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.director.Economy;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.run.save.SavePart;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Reroll Shrine (COMBAT §2.2a): use it with a gun and it takes the gun, shows others for three
 * seconds where everyone can see, and hands back a random one. All state is in memory: the run
 * calls {@link #newLayer} when a layer starts and saves {@link #uses}. If the player is gone when it finishes, the gun drops at
 * the shrine, inside the run, so nothing leaves with them.
 */
public final class RerollShrine {
    private RerollShrine() {}

    /** Takes {@code price} from the player, or returns false if they can't pay. */
    @FunctionalInterface
    public interface Wallet {
        boolean pay(ServerPlayer player, int price);
    }

    /** Free until the items module, which owns Tokens, installs the real one. */
    private static Wallet wallet;
    private static int layer = 1;
    /** Of the run, so that leaving and coming back rolls nothing new. Null outside of one. */
    private static @Nullable Long seed;
    private static final Map<UUID, Integer> USES = new HashMap<>();
    private static final Set<GlobalPos> BUSY = new HashSet<>();

    public static void setWallet(Wallet newWallet) {
        wallet = newWallet;
    }

    /** Prices start over, and rolls use this layer's odds. */
    public static void newLayer(int number, @Nullable Long runSeed) {
        layer = Math.max(1, number);
        seed = runSeed;
        USES.clear();
    }

    static void clear() {
        newLayer(1, null);
        BUSY.clear();
    }

    /** While a gun is on show it is in nobody's pack, so a run can't be saved. */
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
            }
        };
    }

    private static RandomSource random(ServerPlayer player) {
        if (seed == null) return player.getRandom();
        return RandomSource.create(HashCommon.mix(seed ^ player.getUUID().getLeastSignificantBits() ^ USES.getOrDefault(player.getUUID(), 0) * 0x9E3779B97F4A7C15L));
    }

    /** What this player's next reroll costs. */
    public static int price(Player player) {
        return Economy.price(Economy.REROLL_PRICE + Economy.REROLL_STEP * USES.getOrDefault(player.getUUID(), 0), layer);
    }

    /** @return true if the shrine took the gun in the player's main hand */
    public static boolean offer(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        ItemStack held = player.getMainHandItem();
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        String refusal = BUSY.contains(key) ? "busy" : held.isEmpty() || !WeaponLoot.canReroll(held)
                ? com.killclaude.combat.gun.GunKit.isStarter(held) ? "starter" : "no_gun" : null;
        if (refusal != null) return refuse(player, Component.translatable("killclaude.shrine." + refusal));
        int price = price(player);
        if (wallet != null && !wallet.pay(player, price)) return refuse(player, Component.translatable("killclaude.shrine.price", price));

        GunBuild result = WeaponLoot.reroll(held, layer, random(player));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        USES.merge(player.getUUID(), 1, Integer::sum);
        BUSY.add(key);

        Vec3 at = Vec3.atBottomCenterOf(pos.above()).add(0, 0.35, 0);
        ItemEntity shown = new ItemEntity(level, at.x, at.y, at.z, held.copy(), 0, 0, 0);
        shown.setNoGravity(true);
        shown.setNeverPickUp();
        shown.setInvulnerable(true);
        // If the server stops mid-roll, the copy on show removes itself when the level is next loaded.
        shown.lifespan = LootTuning.REROLL_TICKS + 20;
        level.addFreshEntity(shown);
        KitFx.sound(level, at, SoundEvents.ENCHANTMENT_TABLE_USE, 1.0f, 0.8f);

        List<GunBuild> all = GunBuilds.pool().stream().filter(build -> ItemPool.allows(build.id())).toList();
        int steps = LootTuning.REROLL_TICKS / LootTuning.REROLL_CYCLE_TICKS;
        DelayedHits.repeat(LootTuning.REROLL_CYCLE_TICKS, steps, i -> {
            if (i < steps - 1) {
                shown.setItem(GunBuilds.create(all.get(level.random.nextInt(all.size()))));
                KitFx.sound(level, at, SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 0.8f + i / (float) steps);
                return true;
            }
            shown.discard();
            BUSY.remove(key);
            finish(player, level, at, GunBuilds.create(result));
            return false;
        });
        return true;
    }

    private static void finish(ServerPlayer player, ServerLevel level, Vec3 at, ItemStack gun) {
        KitFx.particles(level, KitFx.TEAL_BIG, at, 24, 0.4, 0.08);
        KitFx.sound(level, at, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.2f);
        boolean here = player.isAlive() && !player.isRemoved() && player.level() == level;
        if (!here) {
            ItemEntity drop = new ItemEntity(level, at.x, at.y, at.z, gun, 0, 0, 0);
            level.addFreshEntity(drop);
            return;
        }
        player.displayClientMessage(Component.translatable("killclaude.shrine.result", gun.getHoverName().copy().withStyle(gun.getRarity().getStyleModifier())), true);
        if (player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, gun);
        else player.getInventory().placeItemBackInInventory(gun);
    }

    private static boolean refuse(ServerPlayer player, Component why) {
        KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
        player.displayClientMessage(why, true);
        return false;
    }

    /** The block. Any item in hand is answered, so using a gun on it never falls through to the gun. */
    public static class ShrineBlock extends Block {
        public ShrineBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            if (player instanceof ServerPlayer serverPlayer) offer(serverPlayer, pos);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
