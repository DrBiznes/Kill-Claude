package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.stats.Stats;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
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
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * The one healing item everybody carries (COMBAT §2.9). It is never used up: it holds charges, a Patch gives one back, and an
 * Update makes it better for the rest of the run. Charges and version are on the stack, so whatever saves an inventory saves
 * them. Server thread only, except for reading a stack.
 */
public final class Hotfix {
    private Hotfix() {}

    /** @param extra how many more it holds than its version says, from a meal at the ranch */
    public record State(int version, int charges, int extra) {
        static final State NEW = new State(1, ItemTuning.HOTFIX_CHARGES, 0);
        static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("version").forGetter(State::version), Codec.INT.fieldOf("charges").forGetter(State::charges),
                Codec.INT.optionalFieldOf("extra", 0).forGetter(State::extra)).apply(i, State::new));
        static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::version, ByteBufCodecs.VAR_INT, State::charges,
                ByteBufCodecs.VAR_INT, State::extra, State::new);

        /** How many charges it holds when full. */
        public int capacity() {
            return Hotfix.capacity(version) + extra;
        }
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(Hotfix::onPickup);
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
        return stack.isEmpty() ? 0 : of(stack).capacity();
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
        Stats.chargesUsed(player, 1);
        heal(player, now.version());
        HotfixPassives.used(player);
    }

    /** Friends see it round your head. You see it at your feet, where it doesn't cover what you are fighting. */
    private static void show(ServerPlayer player, ParticleOptions particle, int count) {
        KitFx.particlesExcept(player.serverLevel(), player, particle, player.position().add(0, 1.4, 0), count, 0.4, 0);
        player.serverLevel().sendParticles(player, KitFx.TEAL_SMALL, false, player.getX(), player.getY() + 0.1, player.getZ(), 16, 0.7, 0.05, 0.7, 0);
    }

    private static void heal(ServerPlayer player, int version) {
        Combat.api().heal(player, hearts(version) * 2, "hotfix");
        show(player, ParticleTypes.HEART, 4);
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.4f);
    }

    /** All charges back. */
    public static void refill(ServerPlayer player) {
        ItemStack stack = find(player);
        int full = capacity(player);
        if (stack.isEmpty() || of(stack).charges() >= full) return;
        Stats.chargesFound(player, full - of(stack).charges(), "refill");
        set(stack, of(stack).version(), full);
        KitFx.sound(player, SoundEvents.BREWING_STAND_BREW, 0.7f, 1.5f);
    }

    /** Takes every charge out. @return how many there were */
    public static int drain(ServerPlayer player) {
        ItemStack stack = find(player);
        if (stack.isEmpty()) return 0;
        State now = of(stack);
        set(stack, now.version(), 0);
        Stats.chargesUsed(player, now.charges());
        return now.charges();
    }

    /** One Patch: a charge, or with none missing the healing itself. @return false if it had no use */
    private static boolean patch(ServerPlayer player) {
        ItemStack stack = own(player, 0);
        State now = of(stack);
        if (now.charges() < now.capacity()) {
            set(stack, now.version(), now.charges() + 1);
            KitFx.sound(player, SoundEvents.BREWING_STAND_BREW, 0.7f, 1.7f);
            return true;
        }
        if (player.getHealth() >= player.getMaxHealth()) return false;
        Stats.chargesUsed(player, 1);
        heal(player, now.version());
        return true;
    }

    /** One Update: the next version, with full charges. At the last version, only the charges. @return false if it had no use */
    private static boolean update(ServerPlayer player) {
        ItemStack stack = own(player, ItemTuning.HOTFIX_CHARGES);
        State now = of(stack);
        if (now.version() >= ItemTuning.HOTFIX_VERSIONS) {
            if (now.charges() >= now.capacity()) return false;
            refill(player);
            return true;
        }
        int next = now.version() + 1, full = capacity(next) + now.extra();
        set(stack, next, full);
        Stats.chargesFound(player, full - now.charges(), "update");
        player.displayClientMessage(Component.translatable("killclaude.hotfix.updated", next, hearts(next), full), true);
        show(player, ParticleTypes.HAPPY_VILLAGER, 12);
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
        stack.set(ItemModule.HOTFIX_STATE.get(), new State(version, charges, of(stack).extra()));
    }

    /** It holds this many more from now on, and what is new comes full. With fewer, what no longer fits is gone. */
    public static void extra(ServerPlayer player, int extra) {
        ItemStack stack = find(player);
        if (stack.isEmpty() || of(stack).extra() == extra) return;
        State now = of(stack), next = new State(now.version(), now.charges(), extra);
        stack.set(ItemModule.HOTFIX_STATE.get(), new State(now.version(), Math.min(next.capacity(), now.charges() + Math.max(0, extra - now.extra())), extra));
    }

    /**
     * Uses up the Patches and Updates that came into the inventory some other way than from the ground, such as out of a chest. What is left over lies down beside the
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
                    set(first, version, Math.min(capacity(version) + a.extra(), Math.max(a.charges(), b.charges())));
                    inv.setItem(i, ItemStack.EMPTY);
                }
                continue;
            }
            if (!(stack.getItem() instanceof RefillItem)) continue;
            inv.setItem(i, ItemStack.EMPTY);
            int left = spend(player, stack);
            if (left > 0) layDown(player, stack.copyWithCount(left));
        }
    }

    /** @return how many are left over */
    private static int spend(ServerPlayer player, ItemStack refills) {
        boolean update = refills.is(ItemModule.UPDATE.get());
        int left = refills.getCount();
        while (left > 0 && (update ? update(player) : patch(player))) left--;
        return left;
    }

    private static void layDown(ServerPlayer player, ItemStack stack) {
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.3, player.getZ(), stack, 0, 0.1, 0);
        item.setPickUpDelay(20);
        item.setUnlimitedLifetime();
        // Anyone may take it, and the save of a run knows whose it was.
        item.setThrower(player);
        item.setGlowingTag(true);
        item.addTag(Site.RUN_TAG);
        player.level().addFreshEntity(item);
    }

    /** Straight from the ground, so that a full pack is no obstacle. What this player can't use stays there for a friend. */
    private static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity item = event.getItemEntity();
        if (!(item.getItem().getItem() instanceof RefillItem) || !(event.getPlayer() instanceof ServerPlayer player) || !CombatZones.isCombatZone(player)) return;
        event.setCanPickup(TriState.FALSE);
        if (item.hasPickUpDelay() || item.getTarget() != null && !item.getTarget().equals(player.getUUID())) return;
        int had = item.getItem().getCount(), left = spend(player, item.getItem());
        if (left == had) return;
        player.take(item, had - left);
        Stats.pickedUp(player, item, had - left);
        if (left == 0) item.discard();
        else item.setItem(item.getItem().copyWithCount(left));
    }
}
