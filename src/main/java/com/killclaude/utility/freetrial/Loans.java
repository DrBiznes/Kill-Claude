package com.killclaude.utility.freetrial;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.reply.ReplyAllItem;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitWeaponItem;
import com.killclaude.items.PackRules;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.sudo.TimerPayload;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * The weapons a Free Trial lends (docs/UTILITIES.md). A lent stack carries a mark, and the mark carries the Free Trials that were in
 * its slot. <b>A marked stack is only real while its trial runs here</b>: wherever one turns up otherwise, in an inventory, on a
 * cursor, in the world, out of a save after a crash, it turns back into those Free Trials. So no way out of a run can keep one.
 * Server thread only.
 */
public final class Loans {
    private Loans() {}

    public static final int TICKS = 200;

    /** @param id of the trial that is running; {@code returns} how many Free Trials come back to the slot */
    public record Loan(UUID id, int returns) {
        static final Codec<Loan> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Loan::id), Codec.INT.fieldOf("returns").forGetter(Loan::returns)).apply(i, Loan::new));
    }

    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Loan>> MARK = COMPONENTS.registerComponentType("free_trial_loan",
            b -> b.persistent(Loan.CODEC).networkSynchronized(StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, Loan::id, ByteBufCodecs.VAR_INT, Loan::returns, Loan::new)));

    private record Trial(UUID id, int ends) {}

    private static final Map<UUID, Trial> LIVE = new HashMap<>();

    public static boolean isLoan(ItemStack stack) {
        return !stack.isEmpty() && stack.has(MARK.get());
    }

    /** Ticks left of this player's trial, 0 without one. */
    public static int left(ServerPlayer player) {
        Trial trial = LIVE.get(player.getUUID());
        return trial == null ? 0 : Math.max(0, trial.ends() - player.server.getTickCount());
    }

    // ---- Lending ----------------------------------------------------------------------------------

    /** Every weapon it can lend: the Legendaries held in the hand that are no gun and are not thrown away. */
    public static List<WeaponLoot.Entry> pool() {
        return WeaponLoot.all().stream().filter(e -> {
            if (e.tier() != Tier.LEGENDARY) return false;
            var item = e.stack().get().getItem();
            return item instanceof MeleeItem || item instanceof SpellItems.WandItem || item instanceof ReplyAllItem || item instanceof KitWeaponItem;
        }).toList();
    }

    /** One the run may give and they don't carry, if there is such a one. */
    private static WeaponLoot.Entry pick(ServerPlayer player, RandomSource random) {
        List<WeaponLoot.Entry> pool = pool();
        List<WeaponLoot.Entry> allowed = pool.stream().filter(e -> ItemPool.allows(e.id())).toList();
        if (!allowed.isEmpty()) pool = allowed;
        List<WeaponLoot.Entry> fresh = pool.stream().filter(e -> !player.getInventory().items.stream().anyMatch(s -> WeaponLoot.idOf(s).equals(e.id()))).toList();
        if (!fresh.isEmpty()) pool = fresh;
        return pool.get(random.nextInt(pool.size()));
    }

    /** Puts a lent weapon where the Free Trial was held. {@code returns} Free Trials come back to it. */
    static void lend(ServerPlayer player, int returns) {
        WeaponLoot.Entry entry = pick(player, player.getRandom());
        ItemStack weapon = WeaponVersions.found(entry.stack().get());
        UUID id = UUID.randomUUID();
        weapon.set(MARK.get(), new Loan(id, returns));
        weapon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        weapon.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("killclaude.free_trial.lore").withStyle(ChatFormatting.LIGHT_PURPLE))));
        player.getCooldowns().removeCooldown(weapon.getItem());
        LIVE.put(player.getUUID(), new Trial(id, player.server.getTickCount() + TICKS));
        player.getInventory().setItem(player.getInventory().selected, weapon);
        player.inventoryMenu.broadcastChanges();

        TimerPayload.send(player, TimerPayload.TRIAL, TICKS, TICKS);
        TimerPayload.title(player, weapon.getHoverName().copy().withColor(Tier.LEGENDARY.color),
                Component.translatable("killclaude.free_trial.sub", TICKS / 20));
        KitFx.sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2f, 1.0f);
        KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.7f, 1.4f);
        KitFx.particles(player.serverLevel(), ParticleTypes.END_ROD, player.position().add(0, 1.2, 0), 30, 0.3, 0.15);
    }

    // ---- Taking back ------------------------------------------------------------------------------

    /** The Free Trials a lent stack turns back into, which may be none. */
    private static ItemStack returned(ItemStack lent) {
        Loan loan = lent.get(MARK.get());
        return loan == null || loan.returns() <= 0 ? ItemStack.EMPTY : new ItemStack(UtilityModule.FREE_TRIAL.get(), loan.returns());
    }

    /** Ends this player's trial, if one runs, and takes back every lent stack they have. */
    public static void revoke(ServerPlayer player) {
        boolean ran = LIVE.remove(player.getUUID()) != null;
        sweep(player);
        if (!ran) return;
        TimerPayload.send(player, TimerPayload.TRIAL, 0, TICKS);
        player.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.2f, 0.8f);
        player.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(Component.translatable("killclaude.free_trial.over").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /**
     * Turns every lent stack that is not the running trial's one back into its Free Trials.
     *
     * @return whether the running one is still with them
     */
    private static boolean sweep(ServerPlayer player) {
        Trial trial = LIVE.get(player.getUUID());
        UUID live = trial == null ? null : trial.id();
        boolean found = false, changed = false;
        Inventory inventory = player.getInventory();
        for (int i = 0, n = inventory.getContainerSize(); i < n; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!isLoan(stack)) continue;
            if (!found && is(stack, live)) found = true;
            else {
                // A second copy of the running one gives nothing back.
                inventory.setItem(i, is(stack, live) ? ItemStack.EMPTY : returned(stack));
                changed = true;
            }
        }
        // Into a chest's slot or the like: that is the end of it there.
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container == inventory || !isLoan(slot.getItem())) continue;
            ItemStack back = returned(slot.getItem());
            slot.set(ItemStack.EMPTY);
            if (!back.isEmpty()) PackRules.give(player, back);
            changed = true;
        }
        ItemStack carried = player.containerMenu.getCarried();
        if (isLoan(carried)) {
            if (!found && is(carried, live)) found = true;
            else {
                ItemStack back = returned(carried);
                player.containerMenu.setCarried(ItemStack.EMPTY);
                if (!back.isEmpty()) PackRules.give(player, back);
                changed = true;
            }
        }
        if (changed) player.inventoryMenu.broadcastChanges();
        return found;
    }

    private static boolean is(ItemStack stack, @Nullable UUID id) {
        Loan loan = stack.get(MARK.get());
        return loan != null && loan.id().equals(id);
    }

    /** A saved inventory ({@code Inventory.save}) with every lent stack in it turned back. A run's save holds no loan. */
    public static ListTag unlent(ListTag saved, HolderLookup.Provider registries) {
        ListTag out = new ListTag();
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag tag = saved.getCompound(i);
            ItemStack stack = ItemStack.parse(registries, tag).orElse(ItemStack.EMPTY);
            if (!isLoan(stack)) {
                out.add(tag);
                continue;
            }
            ItemStack back = returned(stack);
            if (back.isEmpty()) continue;
            CompoundTag slot = new CompoundTag();
            slot.putByte("Slot", tag.getByte("Slot"));
            out.add(back.save(registries, slot));
        }
        return out;
    }

    private static void tick(ServerPlayer player) {
        Trial trial = LIVE.get(player.getUUID());
        if (trial == null) {
            sweep(player);
            return;
        }
        if (player.server.getTickCount() >= trial.ends() || !player.isAlive() || player.isSpectator()) revoke(player);
        // Gone some way nothing else caught, such as an emptied inventory.
        else if (!sweep(player)) revoke(player);
    }

    // ---- Every way out ----------------------------------------------------------------------------

    static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) tick(player);
        });
        // Before anything that drops, packs or saves what they carry.
        bus.addListener(EventPriority.HIGHEST, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) revoke(player);
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) revoke(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) sweep(player);
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) revoke(player);
        });
        bus.addListener(EventPriority.HIGHEST, (ServerStoppingEvent event) -> revokeAll(event.getServer()));
        bus.addListener((ServerStoppedEvent event) -> LIVE.clear());
        RunEvents.listen((run, event) -> {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (event instanceof RunEvent.Over && server != null) revokeAll(server);
        });
        // Thrown down: it goes straight back into the hand.
        bus.addListener(EventPriority.HIGHEST, (ItemTossEvent event) -> {
            ItemStack stack = event.getEntity().getItem();
            if (!isLoan(stack) || !(event.getPlayer() instanceof ServerPlayer player)) return;
            event.setCanceled(true);
            Trial trial = LIVE.get(player.getUUID());
            if (trial == null || !is(stack, trial.id())) {
                ItemStack back = returned(stack);
                if (!back.isEmpty()) PackRules.give(player, back);
                return;
            }
            Inventory inventory = player.getInventory();
            if (inventory.getSelected().isEmpty()) inventory.setItem(inventory.selected, stack);
            else if (!inventory.add(stack)) revoke(player);
            player.inventoryMenu.sendAllDataToRemote();
        });
        // Any other way into the world.
        bus.addListener(EventPriority.HIGHEST, (EntityJoinLevelEvent event) -> {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item) || !isLoan(item.getItem())) return;
            ItemStack back = returned(item.getItem());
            if (back.isEmpty()) event.setCanceled(true);
            else item.setItem(back);
        });
    }

    private static void revokeAll(MinecraftServer server) {
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) revoke(player);
    }
}
