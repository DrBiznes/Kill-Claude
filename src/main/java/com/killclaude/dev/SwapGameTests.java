package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.items.ItemServer;
import com.killclaude.items.StatPreview;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.items.ItemModule;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.swap.Swaps;
import com.killclaude.items.trade.TradeInEntity;
import com.killclaude.items.trade.TradeIn;
import com.killclaude.items.trade.TradeInModule;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestUsePayload;
import com.killclaude.rooms.chest.Chests;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** Items stay with whoever found them, and a full pack swaps (docs/COMBAT_AND_ITEMS.md §2.2c). Nothing may be lost, doubled or shared on the way. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SwapGameTests {
    private SwapGameTests() {}

    private static final String BATCH = "swap";
    private static final Passive NEW = Passive.WEBHOOK, OTHER = Passive.SEGFAULT;

    /** Thrown out, an item comes back. What had to fall is for its owner alone. That a weapon falls is for the playground's robot: in the arena nothing does. */
    @GameTest(template = "empty", batch = BATCH)
    public static void itemsArePersonal(GameTestHelper helper) {
        with(helper, new BlockPos(40, 124, -10), (ann, base) -> {
            Inventory inv = ann.getInventory();
            inv.add(item(NEW, 3));
            ann.drop(inv.removeItem(slot(ann, NEW), 2), true);
            check(helper, has(ann, NEW) == 3 && lying(ann).isEmpty(), "a thrown item did not come back: " + inv.items);

            fill(ann);
            PackRules.give(ann, item(OTHER, 1));
            ServerPlayer ben = TestKit.fakePlayer(ann.serverLevel());
            try {
                ben.teleportTo(ann.serverLevel(), ann.getX(), ann.getY(), ann.getZ(), Set.of(), 0, 0);
                ben.setGameMode(GameType.ADVENTURE);
                ben.getInventory().clearContent();
                ItemEntity lost = lying(ann).getFirst();
                lost.setNoPickUpDelay();
                lost.playerTouch(ben);
                Swaps.fromGround(ben, lost);
                check(helper, has(ben, OTHER) == 0 && lost.isAlive(), "a friend took what is not theirs");
                // Thrown down in a run from before the rule.
                ItemEntity old = new ItemEntity(ann.serverLevel(), ann.getX(), ann.getY(), ann.getZ(), item(Passive.RETRY, 1));
                old.setThrower(ann);
                old.setNoPickUpDelay();
                ann.serverLevel().addFreshEntity(old);
                old.playerTouch(ben);
                check(helper, has(ben, Passive.RETRY) == 0, "a friend took an item somebody threw down");

                Swaps.fromGround(ann, lost);
                check(helper, Swaps.current(ann) != 0 && lost.isAlive() && has(ann, OTHER) == 0, "no offer for what lies there");
                check(helper, choose(ann, 9) && !lost.isAlive() && has(ann, OTHER) == 1, "it was not swapped from the ground");
            } finally {
                TestKit.leave(ben);
            }
        });
    }

    /** One for one, only when they have picked, never for something that changed meanwhile, and what is left waits. */
    @GameTest(template = "empty", batch = BATCH)
    public static void chestSwaps(GameTestHelper helper) {
        with(helper, new BlockPos(40, 130, -10), (ann, base) -> {
            One one = new One(ann, base.offset(0, 1, 2), List.of(item(NEW, 2), item(OTHER, 1), GunKit.gun(GunTuning.MUSKET), new ItemStack(Items.ARROW)));
            try {
                fill(ann);
                one.chests.use(ann, one.spot);
                int things = things(ann);
                one.chests.take(ann, one.spot, ChestUsePayload.ALL);
                check(helper, Swaps.current(ann) != 0 && one.left() == 5 && things(ann) == things, "asking took or gave something");
                int id = Swaps.current(ann);
                Item seen = ann.getInventory().getItem(9).getItem();
                check(helper, !Swaps.choose(ann, id + 1, 9, seen) && !Swaps.choose(ann, id, 9, Items.STICK) && !Swaps.choose(ann, id, PackRules.AMMO_FROM, Items.AIR) && things(ann) == things,
                        "a wrong answer changed something");
                Swaps.leave(ann);
                check(helper, !Swaps.choose(ann, id, 9, seen) && one.left() == 5 && things(ann) == things, "it went on after they left it");

                // Everything: one question after the other until the chest is empty, but for what nobody is asked about.
                one.chests.take(ann, one.spot, ChestUsePayload.ALL);
                for (int asked = 0; Swaps.current(ann) != 0; asked++) {
                    check(helper, asked < 3, "asked more often than there are things");
                    boolean weapon = WeaponLoot.isWeapon(Swaps.offered(ann));
                    check(helper, !choose(ann, weapon ? 9 : 2), "an item for a weapon");
                    check(helper, choose(ann, weapon ? 2 : 9 + asked), "could not swap for " + Swaps.offered(ann));
                }
                check(helper, has(ann, NEW) == 2 && has(ann, OTHER) == 1 && GunKit.isGun(ann.getInventory().getItem(2)) && one.left() == 1, "in the chest " + one.left() + ", in the pack " + ann.getInventory().items);
                check(helper, lying(ann).isEmpty(), "an item lies there: " + lying(ann));
            } finally {
                one.chests.end();
            }
        });
    }

    /** Walked away, or the chest is gone: the offer is over and nothing is destroyed for it. */
    @GameTest(template = "empty", batch = BATCH)
    public static void offersEnd(GameTestHelper helper) {
        with(helper, new BlockPos(40, 136, -10), (ann, base) -> {
            One one = new One(ann, base.offset(0, 1, 2), List.of(item(NEW, 1)));
            fill(ann);
            one.chests.use(ann, one.spot);
            one.chests.take(ann, one.spot, 0);
            int things = things(ann);
            check(helper, Swaps.current(ann) != 0, "no offer");
            ann.teleportTo(ann.serverLevel(), base.getX() + 0.5, base.getY() + 1, base.getZ() + 14.5, Set.of(), 0, 0);
            check(helper, !choose(ann, 9) && Swaps.current(ann) == 0 && things(ann) == things && one.left() == 1, "swapped from far away");
            ann.teleportTo(ann.serverLevel(), base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0, 0);
            one.chests.take(ann, one.spot, 0);
            one.chests.end();
            check(helper, !choose(ann, 9) && things(ann) == things, "swapped with a chest that is gone");
            // Whoever can't hand it over after all.
            Swaps.offer(ann, item(NEW, 1), 0, () -> true, old -> false);
            check(helper, !choose(ann, 9) && things(ann) == things, "something was destroyed for nothing");
        });
    }

    /** Destroying: the whole stack, only items, only what the player saw, and not Swap Space with a row in use. */
    @GameTest(template = "empty", batch = BATCH)
    public static void destroys(GameTestHelper helper) {
        with(helper, new BlockPos(40, 142, -10), (ann, base) -> {
            fill(ann);
            Inventory inv = ann.getInventory();
            check(helper, !Swaps.destroy(ann, 0, inv.getItem(0).getItem()) && !Swaps.destroy(ann, 9, Items.STICK) && !Swaps.destroy(ann, -1, Items.AIR) && !Swaps.destroy(ann, 99, Items.AIR), "destroyed what it must not");
            inv.setItem(9, item(NEW, 3));
            check(helper, Swaps.destroy(ann, 9, inv.getItem(9).getItem()) && inv.getItem(9).isEmpty() && lying(ann).isEmpty(), "a stack was not destroyed");
            inv.setItem(9, item(Passive.SWAP_SPACE, 1));
            inv.add(item(OTHER, 1));
            check(helper, !inv.getItem(PackRules.ROW_FROM).isEmpty(), "the row is not in use");
            check(helper, !Swaps.destroy(ann, 9, inv.getItem(9).getItem()) && !Swaps.replaces(ann, item(NEW, 1), 9), "Swap Space went with a row full of items");
            check(helper, Swaps.replaces(ann, item(NEW, 1), PackRules.ROW_FROM), "what is in the row can't go");
            check(helper, Swaps.destroy(ann, PackRules.ROW_FROM, inv.getItem(PackRules.ROW_FROM).getItem()) && Swaps.destroy(ann, 9, inv.getItem(9).getItem()), "with its row empty Swap Space must go");
        });
    }

    /** The machine takes what it asked for, and the new kind takes the place of something else. */
    @GameTest(template = "empty", batch = BATCH)
    public static void tradeInSwaps(GameTestHelper helper) {
        with(helper, new BlockPos(40, 148, -10), (ann, base) -> {
            BlockPos at = base.offset(0, 1, 2);
            ServerLevel level = ann.serverLevel();
            level.setBlock(at, TradeInModule.BLOCK.get().defaultBlockState(), 3);
            try {
                TradeInEntity machine = (TradeInEntity) level.getBlockEntity(at);
                machine.show(NEW);
                fill(ann);
                // Of its tier only this one, twice.
                for (int i = 9; i < 33; i++) if (ann.getInventory().getItem(i).getItem() instanceof com.killclaude.items.PassiveItem p && p.passive().tier == NEW.tier) ann.getInventory().setItem(i, new ItemStack(Items.STICK));
                ann.getInventory().setItem(9, item(Passive.FINE_TUNE, 2));
                int other = java.util.stream.IntStream.range(10, 33).filter(i -> Swaps.replaces(ann, item(NEW, 1), i)).findFirst().orElseThrow();
                TradeIn.use(ann, machine, false);
                check(helper, !TradeIn.use(ann, machine, false) && Swaps.current(ann) != 0 && has(ann, NEW) == 0 && has(ann, Passive.FINE_TUNE) == 2, "no question before the trade");
                check(helper, choose(ann, other) && has(ann, NEW) == 1 && has(ann, Passive.FINE_TUNE) == 1, "not one for one: " + ann.getInventory().items);
            } finally {
                level.removeBlock(at, false);
            }
        });
    }

    /** What the swap window says your numbers will be is what they are once you have swapped, and asking changes nothing. */
    @GameTest(template = "empty", batch = BATCH)
    public static void swapStatsComeTrue(GameTestHelper helper) {
        with(helper, new BlockPos(40, 156, -10), (ann, base) -> {
            Passive[] carried = {Passive.HEADROOM, Passive.LOW_LATENCY, Passive.LAZY_LOADING, Passive.REGULARIZATION, Passive.OVERFITTING, Passive.FROZEN_WEIGHTS,
                    Passive.HIGH_CONFIDENCE, Passive.CHECKSUM_RING, Passive.LUCKY_SEED, Passive.TURBO_BUTTON, Passive.CRITICAL_PATH, Passive.FINE_TUNE};
            for (Passive gained : new Passive[] {Passive.HEADROOM, Passive.SHORTCUT, NEW}) {
                for (int gone = 0; gone < carried.length; gone++) {
                    Inventory inv = ann.getInventory();
                    inv.clearContent();
                    for (int i = 0; i < carried.length; i++) inv.setItem(9 + i, item(carried[i], 1 + i % 3));
                    settle(ann);
                    StatPreview preview = new StatPreview(ann);
                    StatPreview.Numbers now = preview.now(), said = preview.after(9 + gone, item(gained, 2), 0);
                    check(helper, close(now, sheet(ann)), "now is not what they have: " + now + " / " + sheet(ann));
                    inv.setItem(9 + gone, item(gained, 2));
                    if (gained == Passive.HEADROOM && carried[gone] == Passive.HEADROOM) continue;
                    settle(ann);
                    check(helper, close(said, sheet(ann)), "gave " + carried[gone] + " for " + gained + ": said " + said + ", is " + sheet(ann));
                }
            }
        });
    }

    /** As after some ticks: the pack counted, max health passed on, and what looks at both worked out again. */
    private static void settle(ServerPlayer player) {
        for (int i = 0; i < 2; i++) {
            player.tickCount = 10;
            ItemServer.tick(player);
            Combat.api().syncMaxHealth(player);
        }
    }

    private static StatPreview.Numbers sheet(ServerPlayer player) {
        var s = Combat.api().stats(player);
        return new StatPreview.Numbers((float) s.get(Stat.DAMAGE), (float) s.get(Stat.ATTACK_SPEED), (float) Luck.chance(s.get(Stat.CRIT_CHANCE), s.get(Stat.LUCK)),
                (float) s.get(Stat.CRIT_MULTIPLIER), StatPreview.reload(player), (float) s.get(Stat.DAMAGE_REDUCTION), (float) s.get(Stat.MOVE_SPEED), (float) s.get(Stat.MAX_HEALTH),
                (float) s.get(Stat.LUCK));
    }

    private static boolean close(StatPreview.Numbers a, StatPreview.Numbers b) {
        float[] x = {a.damage(), a.rate(), a.crit(), a.critDamage(), a.reload(), a.guard(), a.speed(), a.health(), a.luck()};
        float[] y = {b.damage(), b.rate(), b.crit(), b.critDamage(), b.reload(), b.guard(), b.speed(), b.health(), b.luck()};
        for (int i = 0; i < x.length; i++) if (Math.abs(x[i] - y[i]) > 1e-3f) return false;
        return true;
    }

    // --- helpers --------------------------------------------------------------------------------

    /** One free chest with this in it, for one player. */
    private static final class One implements Chests.Host {
        final ServerPlayer player;
        final List<ItemStack> loot;
        final Set<UUID> had = new HashSet<>();
        final Chests chests = new Chests("swap_test", this);
        final Chests.Spot spot;

        One(ServerPlayer player, BlockPos at, List<ItemStack> loot) {
            this.player = player;
            this.loot = loot;
            spot = new Chests.Spot("one", ChestKind.SMALL, at, Direction.NORTH, true);
            chests.add(spot);
        }

        int left() {
            return chests.left(spot, player.getUUID()).stream().mapToInt(ItemStack::getCount).sum();
        }

        @Override
        public ServerLevel level() {
            return player.serverLevel();
        }

        @Override
        public List<ServerPlayer> party() {
            return List.of(player);
        }

        @Override
        public boolean here(ServerPlayer player) {
            return true;
        }

        @Override
        public boolean had(Chests.Spot spot, UUID player) {
            return had.contains(player);
        }

        @Override
        public void setHad(Chests.Spot spot, ServerPlayer player) {
            had.add(player.getUUID());
        }

        @Override
        public int price(Chests.Spot spot) {
            return 0;
        }

        @Override
        public @Nullable Component pay(ServerPlayer player, Chests.Spot spot) {
            return null;
        }

        @Override
        public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.@Nullable Kind lean) {
            return loot;
        }
    }

    private static ItemStack item(Passive passive, int count) {
        return new ItemStack(ItemModule.item(passive), count);
    }

    /** The pack full of different items, the hotbar of blades, the ammo slots of bullets. */
    private static void fill(ServerPlayer player) {
        Inventory inv = player.getInventory();
        inv.clearContent();
        for (int i = 0; i < 9; i++) inv.setItem(i, new ItemStack(KitRegistry.BLADE.get()));
        int slot = 9;
        for (Passive passive : Passive.values()) if (slot < PackRules.AMMO_FROM && passive != NEW && passive != OTHER && passive != Passive.SWAP_SPACE && passive != Passive.RETRY && passive != Passive.FINE_TUNE) inv.setItem(slot++, item(passive, 2));
        for (int i = PackRules.AMMO_FROM; i < Inventory.INVENTORY_SIZE; i++) inv.setItem(i, GunKit.bullets(64).getFirst().copyWithCount(64));
    }

    private static boolean choose(ServerPlayer player, int slot) {
        return Swaps.choose(player, Swaps.current(player), slot, player.getInventory().getItem(slot).getItem());
    }

    private static int slot(ServerPlayer player, Passive passive) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(ItemModule.item(passive))) return i;
        return -1;
    }

    private static int has(ServerPlayer player, Passive passive) {
        return player.getInventory().countItem(ItemModule.item(passive));
    }

    private static int things(ServerPlayer player) {
        int n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) n += player.getInventory().getItem(i).getCount();
        return n;
    }

    private static List<ItemEntity> lying(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(5), ItemEntity::isAlive);
    }

    private static void with(GameTestHelper helper, BlockPos at, BiConsumer<ServerPlayer, BlockPos> test) {
        ServerLevel level = TestKit.arena(helper);
        BlockPos base = TestKit.floor(helper, at);
        ServerPlayer player = TestKit.fakePlayer(level);
        try {
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0, 0);
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
            test.accept(player, base);
        } finally {
            lying(player).forEach(ItemEntity::discard);
            TestKit.leave(player);
        }
        helper.succeed();
    }
}
