package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.swap.Swaps;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestStation;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The chests' board, for {@link PlaygroundSelfTest}: the real client looks, points and clicks. */
final class ChestScript {
    private ChestScript() {}

    static void chests(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("chests")).findFirst().orElseThrow();
        BlockPos above = board.plot().at(12, 6, 10);
        view(80, above.getX(), above.getY(), above.getZ(), 0, 20, true);
        then(5, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        });
        go(buttons, "far", 60);
        go(buttons, "near", 60);

        for (ChestKind kind : ChestKind.values()) {
            before(kind);
            opened(kind, 45);
            // A drop is there to take once it has landed in front (CHESTS.md §3), in the big chest once all of them have.
            point(kind, 0);
            took(kind, "a drop that landed", 10);
        }
        go(buttons, "legendary", 5);
        before(ChestKind.GOLDEN);
        opened(ChestKind.GOLDEN, 80);
        go(buttons, "four", 5);
        before(ChestKind.LARGE);
        opened(ChestKind.LARGE, 60);
        // The best, which stands out in the middle, then the outermost.
        point(ChestKind.LARGE, 3);
        took(ChestKind.LARGE, "one of four", 10);
        point(ChestKind.LARGE, 2);
        took(ChestKind.LARGE, "another", 10);
        go(buttons, "stack", 5);
        before(ChestKind.SUPPLY);
        opened(ChestKind.SUPPLY, 50);
        point(ChestKind.SUPPLY, 1);
        // Somebody else holds the button here (docs/dev/CLOUD.md): everything at once.
        go(buttons, "four", 5);
        before(ChestKind.LARGE);
        opened(ChestKind.LARGE, 50);
        point(ChestKind.LARGE, 3);
        then(60, player -> KillClaude.LOGGER.info("[selftest] chests: hold the button"));
        then(10, player -> KillClaude.LOGGER.info("[selftest] chests: after holding {}", player.getInventory().items.stream().filter(i -> !i.isEmpty()).toList()));
        go(buttons, "note", 5);
        before(ChestKind.LARGE);
        then(10, player -> {});
        before(ChestKind.WEAPON);
        then(5, player -> com.killclaude.items.Tokens.spend(player, com.killclaude.items.Tokens.balance(player)));
        go(buttons, "prices", 5);
        before(ChestKind.GOLDEN);
        opened(ChestKind.GOLDEN, 20);
        go(buttons, "prices", 5);
        go(buttons, "friend", 80);
        go(buttons, "real", 5);
    }

    /** The Greed modifier (docs/MODIFIERS.md §3): how chests look that a friend took, what a click on one says, and that our own still opens. */
    static void greed(Map<String, PlacedButton> buttons) {
        then(5, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        });
        go(buttons, "taken", 40);
        go(buttons, "far", 60);
        go(buttons, "taken", 60);
        before(ChestKind.GOLDEN);
        opened(ChestKind.GOLDEN, 50);
        then(5, player -> KillClaude.LOGGER.info("[selftest] {} greed: a taken chest gave {}", player.getInventory().isEmpty() ? "ok" : "FAIL", player.getInventory().items.stream().filter(i -> !i.isEmpty()).toList()));
        // Off and on again: all of them are shut, and the first one there has it.
        go(buttons, "greed", 5);
        go(buttons, "greed", 5);
        before(ChestKind.LARGE);
        opened(ChestKind.LARGE, 70);
        point(ChestKind.LARGE, 3);
        took(ChestKind.LARGE, "ours with Greed", 10);
        go(buttons, "greed", 5);
        go(buttons, "real", 5);
    }

    /** One item after the other: its line above the hotbar, then its card. */
    static void lines(Map<String, PlacedButton> buttons) {
        then(5, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        });
        List<ItemStack> shown = new ArrayList<>();
        for (Passive passive : List.of(Passive.MEMORY_LEAK, Passive.SEGFAULT, Passive.HEADROOM, Passive.FAILOVER_NECKLACE, Passive.BURN_RATE, Passive.LUCKY_SEED)) shown.add(new ItemStack(ItemModule.item(passive)));
        shown.add(new ItemStack(ItemModule.item(Passive.SWAP_SPACE)));
        for (WeaponLoot.Entry entry : WeaponLoot.all()) if (entry.kind() != WeaponLoot.Kind.GUN || entry.id().equals("full_stop")) shown.add(entry.stack().get());
        shown.add(new ItemStack(ItemModule.PATCH.get(), 4));
        for (ItemStack stack : shown) {
            then(1, player -> ChestStation.sample = stack);
            go(buttons, "one", 5);
            before(ChestKind.SMALL);
            then(2, player -> PlaygroundSelfTest.holdUse = true);
            then(1, player -> PlaygroundSelfTest.holdUse = false);
            then(40, player -> look(player, landed(ChestKind.SMALL, 0, 1)));
            then(24, player -> KillClaude.LOGGER.info("[selftest] item_lines: {}", stack.getHoverName().getString()));
            then(24, player -> PlaygroundSelfTest.holdSneak = true);
            then(1, player -> PlaygroundSelfTest.holdSneak = false);
        }
        then(1, player -> ChestStation.sample = null);
    }

    /** Full pack and hotbar: an item for an item, a weapon for a weapon, leaving it, and one that lies on the ground. */
    static void swap(Map<String, PlacedButton> buttons) {
        go(buttons, "near", 30);
        then(5, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
            // From the last time.
            BlockPos chest = ChestStation.where(ChestKind.LARGE);
            if (chest != null) player.serverLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(chest).inflate(16)).forEach(ItemEntity::discard);
        });
        go(buttons, "full", 5);
        before(ChestKind.LARGE);
        opened(ChestKind.LARGE, 60);
        // A click on the chest itself takes the next one.
        for (int i = 0; i < 2; i++) {
            String which = i == 0 ? "the first" : "the second";
            then(24, player -> look(player, Vec3.atBottomCenterOf(ChestStation.where(ChestKind.LARGE)).add(0, 0.4, 0)));
            click();
            then(40, player -> check(player, "the window for " + which, Swaps.current(player) != 0));
            then(40, player -> PlaygroundSelfTest.swapSlot = slot(player));
            then(1, player -> PlaygroundSelfTest.swapClick = true);
            then(24, player -> PlaygroundSelfTest.swapSlot = -1);
            then(20, player -> check(player, "it is swapped", Swaps.current(player) == 0));
        }
        then(5, player -> check(player, "both are in", player.getInventory().countItem(ItemModule.item(Passive.WEBHOOK)) == 2 && player.getInventory().items.stream().anyMatch(GunKit::isGun)));
        then(1, player -> check(player, "only the weapon that went lies there", player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8)).stream()
                .map(ItemEntity::getItem).toList().equals(player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8)).stream().map(ItemEntity::getItem).filter(GunKit::isGun).limit(1).toList())));
        // On the ground, with the pack as full as before.
        then(30, player -> {
            Vec3 at = player.position().add(0, 0.1, -2);
            ItemEntity lying = new ItemEntity(player.level(), at.x, at.y, at.z, new ItemStack(ItemModule.item(Passive.SWAP_SPACE)), 0, 0, 0);
            lying.setNoPickUpDelay();
            player.level().addFreshEntity(lying);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z - 2.5, Set.of(), 0, 0);
            look(player, at);
        });
        then(40, player -> {});
        click();
        then(40, player -> PlaygroundSelfTest.swapSlot = slot(player));
        then(1, player -> PlaygroundSelfTest.swapClick = true);
        then(20, player -> check(player, "the one on the ground is in", player.getInventory().countItem(ItemModule.item(Passive.SWAP_SPACE)) == 1));
        then(5, player -> player.getInventory().clearContent());
        go(buttons, "real", 5);
    }

    /** Until the window opens: a slow client misses short presses, and what comes out of the chest may not be up yet. */
    private static void click() {
        for (int i = 0; i < 10; i++) {
            then(3, player -> PlaygroundSelfTest.holdUse = Swaps.current(player) == 0);
            then(5, player -> PlaygroundSelfTest.holdUse = false);
        }
    }

    /** What the robot gives for it: the last thing that can go, a stack of three if there is one, for the picture. */
    static int slot(ServerPlayer player) {
        ItemStack offered = Swaps.offered(player);
        for (int least = 3; least > 0; least--) for (int i = player.getInventory().getContainerSize() - 1; i >= 0; i--) {
            if (player.getInventory().getItem(i).getCount() >= least && Swaps.replaces(player, offered, i)) return i;
        }
        return -1;
    }

    private static void check(ServerPlayer player, String what, boolean ok) {
        KillClaude.LOGGER.info("[selftest] {} swap: {}, {}", ok ? "ok" : "FAIL", what, player.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
    }

    private static void go(Map<String, PlacedButton> buttons, String id, int delay) {
        then(delay, player -> {
            KillClaude.LOGGER.info("[selftest] chests: {}", id);
            buttons.get("chests/" + id).button().action().accept(player);
        });
    }

    private static void before(ChestKind kind) {
        then(24, player -> {
            Vec3 at = Vec3.atBottomCenterOf(ChestStation.where(kind));
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z - (kind == ChestKind.BIG ? 4 : kind.top() > 1.2 ? 3.4 : 2.8), Set.of(), 0, 0);
            look(player, at.add(0, kind == ChestKind.BIG ? 1.2 : 0.4, 0));
        });
    }

    /** How many things each held when it was opened. */
    private static final Map<ChestKind, Integer> HOLDS = new EnumMap<>(ChestKind.class);

    private static void opened(ChestKind kind, int stay) {
        then(1, player -> KillClaude.LOGGER.info("[selftest] chests: click on {}", kind));
        then(2, player -> {
            PlaygroundSelfTest.closeUp = stay > 60;
            PlaygroundSelfTest.holdUse = true;
        });
        then(1, player -> PlaygroundSelfTest.holdUse = false);
        then(12, player -> {});
        then(stay, player -> {
            HOLDS.put(kind, ChestStation.left(player, kind));
            look(player, Vec3.atBottomCenterOf(ChestStation.where(kind)).add(0, 0.8, -kind.depth / 32 - 0.85));
        });
        then(1, player -> PlaygroundSelfTest.closeUp = false);
    }

    /** Where this one of so many stands once it has landed. */
    private static Vec3 landed(ChestKind kind, int slot, int all) {
        return Vec3.atBottomCenterOf(ChestStation.where(kind)).add(kind.rests(Direction.NORTH, slot, all));
    }

    /** At one of the things in it, or the last if it has fewer. */
    private static void point(ChestKind kind, int slot) {
        then(24, player -> {
            int all = Math.max(1, HOLDS.getOrDefault(kind, 1));
            look(player, landed(kind, Math.min(slot, all - 1), all));
        });
    }

    /** Clicks on what it points at. Counted in the chest, since a Patch or an Update is used up and shows in no slot. */
    private static void took(ChestKind kind, String what, int delay) {
        int[] had = {0};
        then(2, player -> {
            had[0] = ChestStation.left(player, kind);
            PlaygroundSelfTest.holdUse = true;
        });
        then(delay, player -> PlaygroundSelfTest.holdUse = false);
        then(20, player -> {
            int left = ChestStation.left(player, kind);
            KillClaude.LOGGER.info("[selftest] {} chests: {}, {} taken", left < had[0] ? "ok" : "FAIL", what, had[0] - left);
        });
    }
}
