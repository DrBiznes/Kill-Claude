package com.killclaude.world.hub;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.PackRules;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRange;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The training ground (docs/HUB.md §2): click a weapon on the rack to borrow it, click its place again to put it back, or
 * walk away and it goes back by itself. What is borrowed is marked on the item, so nothing has to be remembered about anybody.
 * It also counts what you do to the dummies.
 */
public final class TrainingGround {
    private TrainingGround() {}

    private static final String MARK = "kc_borrowed";
    /** On ammunition that came with a gun. */
    private static final int AMMO = -1;
    private static final int ROUNDS = 64;
    /** A pause this long ends a count. */
    private static final int PAUSE = 40;

    private record Tally(double damage, int hits, int first, int last) {}

    private static final Map<UUID, Tally> TALLIES = new HashMap<>();

    static void init(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, TrainingGround::onUseBlock);
        bus.addListener((ItemTossEvent event) -> {
            // Thrown on the ground, it is back on the wall.
            if (mark(event.getEntity().getItem()) != null) event.setCanceled(true);
        });
        bus.addListener(TrainingGround::onDamage);
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer().getTickCount(), event.getServer().getPlayerList().getPlayers()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TALLIES.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> TALLIES.clear());
    }

    /** What hangs here: the weapons the host has unlocked. */
    public static List<Supplier<ItemStack>> weapons(MinecraftServer server) {
        Set<String> locked = ItemPool.lockedFor(server);
        List<Supplier<ItemStack>> out = new ArrayList<>();
        out.add(() -> GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER));
        for (WeaponLoot.Entry entry : WeaponLoot.all()) if (!locked.contains(entry.id())) out.add(entry.stack());
        return out.size() > HubRange.RACKS.size() ? out.subList(0, HubRange.RACKS.size()) : out;
    }

    private static Vec3 middle() {
        return HubLayout.LAND.world(HubRange.MIDDLE);
    }

    private static boolean here(ServerPlayer player) {
        return Hub.isHub(player.level()) && player.position().subtract(middle()).horizontalDistance() < HubRange.REACH;
    }

    /** Hangs up what is not hanging. Called now and then while somebody is on the land. */
    static void stock(ServerLevel level) {
        Vec3 wall = HubLayout.LAND.world(Vec3.atCenterOf(HubRange.RACKS.getFirst()));
        if (HubRange.RACKS.stream().anyMatch(p -> !level.isPositionEntityTicking(HubLayout.LAND.world(p)))) return;
        List<Supplier<ItemStack>> weapons = weapons(level.getServer());
        var hanging = level.getEntities(EntityTypeTest.forClass(Display.ItemDisplay.class), AABB.ofSize(wall, 8, 8, 60), e -> e.getType() == HubShows.RACKED.get());
        if (hanging.size() == weapons.size()) return;
        hanging.forEach(net.minecraft.world.entity.Entity::discard);
        for (int i = 0; i < weapons.size(); i++) HubShows.hang(level, HubLayout.LAND.world(Vec3.atCenterOf(HubRange.RACKS.get(i))).add(0.57, 0, 0), weapons.get(i).get());
    }

    // ---- Borrowing -----------------------------------------------------------------------------

    private static @org.jetbrains.annotations.Nullable Integer mark(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.contains(MARK) ? null : data.copyTag().getInt(MARK);
    }

    private static ItemStack marked(ItemStack stack, int mark) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(MARK, mark);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (HubLayout.of(event.getLevel()) != HubLayout.LAND) return;
        int rack = HubRange.RACKS.indexOf(event.getPos().subtract(HubLayout.LAND.origin()));
        if (event.getLevel().getServer() == null || rack < 0 || rack >= weapons(event.getLevel().getServer()).size()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) use(player, rack);
    }

    /** Takes what hangs there, or puts it back. */
    public static void use(ServerPlayer player, int rack) {
        ItemStack weapon = weapons(player.server).get(rack).get();
        Component name = weapon.getHoverName();
        if (remove(player, rack)) {
            if (!holds(player, true)) remove(player, AMMO);
            player.displayClientMessage(Component.translatable("killclaude.hub.training.back", name), true);
            sound(player, 0.8f);
            return;
        }
        Inventory inv = player.getInventory();
        int slot = PackRules.freeSlot(inv, weapon);
        if (slot < 0) return;
        boolean gun = GunKit.isGun(weapon);
        inv.setItem(slot, marked(weapon, rack));
        if (gun && !holds(player, false)) for (ItemStack rounds : GunKit.bullets(ROUNDS)) inv.add(marked(rounds, AMMO));
        if (Inventory.isHotbarSlot(slot)) {
            inv.selected = slot;
            player.connection.send(new ClientboundSetCarriedItemPacket(slot));
        }
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("killclaude.hub.training.take", name), true);
        sound(player, 1.2f);
    }

    /** @param gun whether a borrowed gun is meant, or borrowed ammunition */
    private static boolean holds(ServerPlayer player, boolean gun) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            Integer mark = mark(inv.getItem(i));
            if (mark != null && (gun ? mark != AMMO && GunKit.isGun(inv.getItem(i)) : mark == AMMO)) return true;
        }
        return false;
    }

    private static boolean remove(ServerPlayer player, int mark) {
        Inventory inv = player.getInventory();
        boolean any = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            Integer m = mark(inv.getItem(i));
            if (m == null || m != mark) continue;
            inv.setItem(i, ItemStack.EMPTY);
            any = true;
        }
        return any;
    }

    /** Everything borrowed goes back on the rack. @return whether there was anything */
    public static boolean giveBack(ServerPlayer player) {
        Inventory inv = player.getInventory();
        boolean any = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (mark(inv.getItem(i)) == null) continue;
            inv.setItem(i, ItemStack.EMPTY);
            any = true;
        }
        if (mark(player.containerMenu.getCarried()) != null) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            any = true;
        }
        if (any) player.inventoryMenu.broadcastChanges();
        return any;
    }

    private static void sound(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 0.8f, pitch);
    }

    // ---- Keeping score --------------------------------------------------------------------------

    private static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof PracticeDummy) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        int now = player.server.getTickCount();
        Tally old = TALLIES.getOrDefault(player.getUUID(), new Tally(0, 0, now, now));
        TALLIES.put(player.getUUID(), new Tally(old.damage() + event.getNewDamage(), old.hits() + 1, old.first(), now));
    }

    private static void tick(int now, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            Tally tally = TALLIES.get(player.getUUID());
            if (tally != null && now - tally.last() > PAUSE) {
                TALLIES.remove(player.getUUID());
                double seconds = Math.max(1, (tally.last() - tally.first()) / 20.0);
                player.displayClientMessage(Component.translatable("killclaude.hub.training.score", tally.hits(), Math.round(tally.damage()), String.format(Locale.ROOT, "%.0f", tally.damage() / seconds)), true);
            }
            if (now % 10 != 0 || here(player) || !Hub.isHub(player.level()) || !giveBack(player)) continue;
            player.displayClientMessage(Component.translatable("killclaude.hub.training.left"), true);
            sound(player, 0.8f);
        }
    }

    /** For the robot: where to stand to reach a rack, in the world. */
    public static Vec3 before(int rack) {
        BlockPos p = HubRange.RACKS.get(rack);
        return HubLayout.LAND.world(new Vec3(p.getX() + 2.5, HubRange.MIDDLE.y, p.getZ() + 0.5));
    }
}
