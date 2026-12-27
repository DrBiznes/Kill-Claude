package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * The one healing item everybody carries (COMBAT §2.9). It is never used up: it holds charges, a Patch gives one back, and an
 * Update makes it better for the rest of the run. Charges and version are on the stack, so whatever saves an inventory saves
 * them. Server thread only, except for reading a stack.
 */
public final class Hotfix {
    private Hotfix() {}

    public record State(int version, int charges) {
        static final State NEW = new State(1, ItemTuning.HOTFIX_CHARGES);
        static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("version").forGetter(State::version), Codec.INT.fieldOf("charges").forGetter(State::charges)).apply(i, State::new));
        static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::version, ByteBufCodecs.VAR_INT, State::charges, State::new);
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(Hotfix::onPickup);
        gameBus.addListener(Hotfix::onToss);
        // A finished branch is a fresh start, and nobody should go into the last fight empty because they were thrifty with Tokens.
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.WoolTaken || event instanceof RunEvent.FinaleBegan) run.party().forEach(Hotfix::refill);
        });
    }

    // --- What it is ---------------------------------------------------------------------------

    /** Either side. */
    public static State of(ItemStack stack) {
        return stack.getOrDefault(ItemModule.HOTFIX_STATE.get(), State.NEW);
    }

    /** One more with every second version. */
    public static int capacity(int version) {
        return ItemTuning.HOTFIX_CHARGES + (version - 1) / 2;
    }

    /** One more heart with every version. */
    public static int hearts(int version) {
        return ItemTuning.HOTFIX_HEARTS + version - 1;
    }

    /** The player's own, on the cursor too, or an empty stack. */
    static ItemStack find(Player player) {
        ItemStack carried = player.containerMenu.getCarried();
        if (carried.is(ItemModule.HOTFIX.get())) return carried;
        Inventory inv = player.getInventory();
        for (int i = 0, n = inv.getContainerSize(); i < n; i++) if (inv.getItem(i).is(ItemModule.HOTFIX.get())) return inv.getItem(i);
        return ItemStack.EMPTY;
    }

    public static int charges(Player player) {
        ItemStack stack = find(player);
        return stack.isEmpty() ? 0 : of(stack).charges();
    }

    /** How many charges it holds when full. 0 without one. */
    public static int capacity(Player player) {
        ItemStack stack = find(player);
        return stack.isEmpty() ? 0 : capacity(of(stack).version());
    }

    /** 0 without one. */
    public static int version(Player player) {
        ItemStack stack = find(player);
        return stack.isEmpty() ? 0 : of(stack).version();
    }

    /** Whether a Patch would do anything: a charge is missing, or some health. */
    public static boolean needsPatch(Player player) {
        return find(player).isEmpty() || charges(player) < capacity(player) || player.getHealth() < player.getMaxHealth();
    }

    // --- What happens to it -------------------------------------------------------------------

    static void use(ServerPlayer player, ItemStack stack) {
        State now = of(stack);
        if (now.charges() <= 0) return;
        set(stack, now.version(), now.charges() - 1);
        heal(player, now.version());
        HotfixPassives.used(player);
    }

    private static void heal(ServerPlayer player, int version) {
        Combat.api().heal(player, hearts(version) * 2);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.4, player.getZ(), 4, 0.4, 0.3, 0.4, 0);
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.4f);
    }

    /** All charges back. */
    public static void refill(ServerPlayer player) {
        ItemStack stack = find(player);
        int full = capacity(player);
        if (stack.isEmpty() || of(stack).charges() >= full) return;
        set(stack, of(stack).version(), full);
        KitFx.sound(player, SoundEvents.BREWING_STAND_BREW, 0.7f, 1.5f);
    }

    /** Takes every charge out. @return how many there were */
    static int drain(ServerPlayer player) {
        ItemStack stack = find(player);
        if (stack.isEmpty()) return 0;
        State now = of(stack);
        set(stack, now.version(), 0);
        return now.charges();
    }

    /** One Patch: a charge, or with none missing the healing itself. @return false if it had no use */
    private static boolean patch(ServerPlayer player) {
        ItemStack stack = own(player, 0);
        State now = of(stack);
        if (now.charges() < capacity(now.version())) {
            set(stack, now.version(), now.charges() + 1);
            KitFx.sound(player, SoundEvents.BREWING_STAND_BREW, 0.7f, 1.7f);
            return true;
        }
        if (player.getHealth() >= player.getMaxHealth()) return false;
        heal(player, now.version());
        return true;
    }

    /** One Update: the next version, with full charges. At the last version, only the charges. @return false if it had no use */
    private static boolean update(ServerPlayer player) {
        ItemStack stack = own(player, ItemTuning.HOTFIX_CHARGES);
        State now = of(stack);
        if (now.version() >= ItemTuning.HOTFIX_VERSIONS) {
            if (now.charges() >= capacity(now.version())) return false;
            refill(player);
            return true;
        }
        int next = now.version() + 1;
        set(stack, next, capacity(next));
        player.displayClientMessage(Component.translatable("killclaude.hotfix.updated", next, hearts(next), capacity(next)), true);
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 12, 0.5, 0.6, 0.5, 0);
        KitFx.sound(player, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.6f);
        return true;
    }

    /** Whoever has none, from a save older than this item, gets one with their first Patch or Update. */
    private static ItemStack own(ServerPlayer player, int charges) {
        ItemStack stack = find(player);
        if (!stack.isEmpty()) return stack;
        ItemStack made = new ItemStack(ItemModule.HOTFIX.get());
        set(made, 1, charges);
        player.getInventory().placeItemBackInInventory(made);
        return find(player).isEmpty() ? made : find(player);
    }

    private static void set(ItemStack stack, int version, int charges) {
        stack.set(ItemModule.HOTFIX_STATE.get(), new State(version, charges));
    }

    /**
     * Uses up the Patches and Updates that have come into the inventory, by whatever way. What is left over lies down beside the
     * player for a friend, so nobody carries a store of them.
     */
    static void takeIn(ServerPlayer player) {
        Inventory inv = player.getInventory();
        ItemStack first = ItemStack.EMPTY;
        for (int i = 0, n = inv.getContainerSize(); i < n; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(ItemModule.HOTFIX.get())) {
                if (first.isEmpty()) {
                    first = stack;
                    // Before it had charges it came in stacks, and an old save may hold one.
                    if (stack.getCount() > 1) stack.setCount(1);
                } else {
                    // Two make one, the better of each.
                    State a = of(first), b = of(stack);
                    int version = Math.max(a.version(), b.version());
                    set(first, version, Math.min(capacity(version), Math.max(a.charges(), b.charges())));
                    inv.setItem(i, ItemStack.EMPTY);
                }
                continue;
            }
            boolean update = stack.is(ItemModule.UPDATE.get());
            if (!update && !stack.is(ItemModule.PATCH.get())) continue;
            int left = stack.getCount();
            inv.setItem(i, ItemStack.EMPTY);
            while (left > 0 && (update ? update(player) : patch(player))) left--;
            if (left > 0) layDown(player, stack.copyWithCount(left));
        }
    }

    private static void layDown(ServerPlayer player, ItemStack stack) {
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.3, player.getZ(), stack, 0, 0.1, 0);
        item.setPickUpDelay(20);
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        item.addTag(Site.RUN_TAG);
        player.level().addFreshEntity(item);
    }

    private static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemStack stack = event.getItemEntity().getItem();
        Player player = event.getPlayer();
        if (!CombatZones.isCombatZone(player)) return;
        boolean refuse = stack.is(ItemModule.PATCH.get()) ? !needsPatch(player)
                : stack.is(ItemModule.UPDATE.get()) && version(player) >= ItemTuning.HOTFIX_VERSIONS && charges(player) >= capacity(player);
        if (refuse) event.setCanPickup(TriState.FALSE);
    }

    /** It can't be thrown away. */
    private static void onToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!(event.getPlayer() instanceof ServerPlayer player) || !stack.is(ItemModule.HOTFIX.get()) || !CombatZones.isCombatZone(player)) return;
        // With no room left it has to lie there; it is picked up again.
        if (!player.getInventory().add(stack)) return;
        event.setCanceled(true);
        player.inventoryMenu.sendAllDataToRemote();
    }
}
