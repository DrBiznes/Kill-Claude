package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.STEPS;
import static com.killclaude.dev.PlaygroundSelfTest.Step;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.items.swap.Swaps;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The shopkeepers at their counters, and the two on The Terraces, for {@link PlaygroundSelfTest}. */
final class ShopScripts {
    private ShopScripts() {}

    static com.killclaude.world.shop.ShopkeeperEntity keeper(ServerPlayer player) {
        return player.serverLevel().getEntities(com.killclaude.world.shop.Shopkeepers.SHOPKEEPER.get(), e -> true).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
    }

    /** Fails if he is not in this mood with something to say. */
    static void keeperIs(int delay, com.killclaude.world.shop.Mood mood, String when) {
        then(delay, player -> {
            var keeper = keeper(player);
            boolean ok = keeper != null && keeper.mood() == mood && !keeper.says().getString().isEmpty();
            KillClaude.LOGGER.info("[selftest] {} shopkeeper {}: {} \"{}\"", ok ? "ok" : "FAIL", when, keeper == null ? "nobody" : keeper.mood(), keeper == null ? "" : keeper.says().getString());
        });
    }

    static void shopkeepers(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("shopkeepers")).findFirst().orElseThrow();
        // Wakes the plot, high enough up that nobody waves yet.
        BlockPos above = board.plot().at(14, 6, -4);
        view(60, above.getX(), above.getY(), above.getZ(), 0, 35, true);
        BlockPos all = board.plot().at(14, 1, -2);
        view(70, all.getX(), all.getY(), all.getZ(), 0, 4, true);
        for (int n = 1; n <= 4; n++) {
            press(buttons, "shopkeepers/layer" + n, 12);
            // Close up, for the pictures.
            then(20, player -> {
                Vec3 post = keeper(player).position();
                player.teleportTo(player.serverLevel(), post.x, post.y, post.z - 2.4, Set.of(), 0, 0);
                look(player, post.add(0, 1.5, 0));
            });
            press(buttons, "shopkeepers/layer" + n, 1);
            then(110, player -> KillClaude.LOGGER.info("[selftest] {} shopkeeper greets: \"{}\"", keeper(player).says().getString().isEmpty() ? "FAIL" : "ok", keeper(player).says().getString()));
            then(24, player -> look(player, Vec3.atCenterOf(BlockPos.containing(keeper(player).position())).add(-2, 1, -1)));
            keeperIs(45, com.killclaude.world.shop.Mood.POINT, n + " names it");
            then(1, player -> look(player, keeper(player).getEyePosition()));
            then(12, player -> keeper(player).bought());
            keeperIs(45, com.killclaude.world.shop.Mood.CHEER, n + " sells");
            then(12, player -> keeper(player).tooPoor(7));
            keeperIs(45, com.killclaude.world.shop.Mood.SHRUG, n + " shrugs");
            then(10, player -> keeper(player).skipAttackInteraction(player));
            keeperIs(45, com.killclaude.world.shop.Mood.FLINCH, n + " is hit");
            then(10, player -> player.interactOn(keeper(player), net.minecraft.world.InteractionHand.MAIN_HAND));
            then(50, player -> KillClaude.LOGGER.info("[selftest] {} shopkeeper talks: \"{}\"", keeper(player).says().getString().isEmpty() ? "FAIL" : "ok", keeper(player).says().getString()));
        }
    }

    /** Buys one of everything in the shop of a real run, then goes to the food stand. */
    static void shop(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("shopkeepers/shop").buttonPos();
        view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "shopkeepers/shop", 5);
        // Until the layer stands: up to a minute and a half on a slow machine.
        for (int i = 0; i < 90; i++) then(0, player -> {
            if (player.level().dimension() != KcIds.RUN) STEPS.addFirst(new Step(20, p -> {}));
        });
        then(60, player -> {});
        then(5, player -> {
            Vec3 at = keeper(player).position().add(-6, 0, 0);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), -90, 0);
            com.killclaude.items.Tokens.add(player, 200);
        });
        keeperIs(150, com.killclaude.world.shop.Mood.WAVE, "in a run greets");
        var run = new Object() {
            com.killclaude.rooms.level.SiteLoot loot() {
                return com.killclaude.run.RunManager.current().hub().loot();
            }
        };
        // The third is for the swap.
        for (int i = 0; i < 2; i++) {
            int shelf = i;
            then(60, player -> {
                BlockPos pos = run.loot().offers().entrySet().stream().filter(e -> e.getValue().goods().meal() == null).toList().get(shelf).getKey();
                Vec3 at = com.killclaude.run.RunManager.current().hub().site.world(Vec3.atBottomCenterOf(pos));
                player.teleportTo(player.serverLevel(), at.x - 2.6, at.y - 1, at.z, Set.of(), -90, 0);
                look(player, at.add(0, 0.5, 0));
            });
            then(110, player -> KillClaude.LOGGER.info("[selftest] {} shopkeeper at {} looks at shelf {}: \"{}\"", keeper(player).says().getString().isEmpty() ? "FAIL" : "ok",
                    keeper(player).position(), shelf, keeper(player).says().getString()));
            // For the pictures: the line of what is on the shelf, and then the whole card.
            then(24, player -> PlaygroundSelfTest.holdSneak = true);
            then(24, player -> PlaygroundSelfTest.holdSneak = false);
            then(8, player -> {
                BlockPos pos = run.loot().offers().entrySet().stream().filter(e -> e.getValue().goods().meal() == null).toList().get(shelf).getKey();
                com.killclaude.run.RunManager.current().hub().use(player, com.killclaude.run.RunManager.current().hub().site.world(pos));
            });
            keeperIs(100, com.killclaude.world.shop.Mood.CHEER, "sells shelf " + shelf);
        }
        swapAtShelf(() -> run.loot());
        then(12, player -> {
            var stand = com.killclaude.run.RunManager.current().hub().site.clerks.stream().filter(c -> c.trade() == com.killclaude.rooms.level.Site.Trade.FOOD).findFirst().orElseThrow();
            Vec3 at = com.killclaude.run.RunManager.current().hub().site.world(Vec3.atBottomCenterOf(stand.pos().relative(stand.faces(), 5)));
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), stand.faces().getOpposite().toYRot(), 0);
        });
        then(8, player -> {});
        keeperIs(80, com.killclaude.world.shop.Mood.WAVE, "at the food stand greets");
        then(5, player -> {
            var level = player.serverLevel();
            com.killclaude.run.RunManager.quit();
            then(60, p -> {});
            then(5, p -> KillClaude.LOGGER.info("[selftest] {} shopkeepers left after the run: {}", level.getEntities(com.killclaude.world.shop.Shopkeepers.SHOPKEEPER.get(), e -> true).isEmpty() ? "ok" : "FAIL",
                    level.getEntities(com.killclaude.world.shop.Shopkeepers.SHOPKEEPER.get(), e -> true).size()));
        });
    }

    /** With a full pack and a full hotbar: nothing is paid until they have picked, and then it is in their hands and not on the counter. */
    private static void swapAtShelf(java.util.function.Supplier<com.killclaude.rooms.level.SiteLoot> loot) {
        ItemStack[] wanted = {ItemStack.EMPTY};
        int[] before = {0, 0};
        then(30, player -> {
            // The seed may have sold them all by now, so whoever stands there has bought nothing yet.
            var hub = com.killclaude.run.RunManager.current().hub();
            var left = loot.get().offers().entrySet().stream().filter(e -> e.getValue().goods().meal() == null && !loot.get().had(e.getValue(), player)).findFirst();
            KillClaude.LOGGER.info("[selftest] swap at a shelf: {}", left.map(e -> e.getValue().stack().toString()).orElse("nothing left to buy"));
            if (left.isEmpty()) return;
            var offer = loot.get().mine(player, left.get().getValue());
            wanted[0] = offer.stack();
            Vec3 at = hub.site.world(Vec3.atBottomCenterOf(left.get().getKey()));
            player.teleportTo(player.serverLevel(), at.x - 2.6, at.y - 1, at.z, Set.of(), -90, 0);
            look(player, at.add(0, 0.5, 0));
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (ItemStack.isSameItem(player.getInventory().getItem(i), offer.stack())) player.getInventory().setItem(i, ItemStack.EMPTY);
            com.killclaude.playground.PlaygroundItems.fill(player, offer.stack().getItem() instanceof com.killclaude.items.PassiveItem p ? p.passive() : null);
            com.killclaude.items.Tokens.add(player, 200);
            before[0] = com.killclaude.items.Tokens.balance(player);
            before[1] = offer.price();
            hub.use(player, hub.site.world(left.get().getKey()));
        });
        then(30, player -> {
            if (wanted[0].isEmpty()) return;
            boolean ok = Swaps.current(player) != 0 && com.killclaude.items.Tokens.balance(player) == before[0];
            KillClaude.LOGGER.info("[selftest] {} swap at a shelf: asked, {} of {} Tokens", ok ? "ok" : "FAIL", com.killclaude.items.Tokens.balance(player), before[0]);
            PlaygroundSelfTest.swapSlot = ChestScript.slot(player);
        });
        then(12, player -> PlaygroundSelfTest.swapClick = true);
        then(10, player -> {
            PlaygroundSelfTest.swapSlot = -1;
            if (wanted[0].isEmpty()) return;
            int now = com.killclaude.items.Tokens.balance(player);
            boolean ok = now == before[0] - before[1] && player.getInventory().countItem(wanted[0].getItem()) >= wanted[0].getCount() && Swaps.current(player) == 0;
            KillClaude.LOGGER.info("[selftest] {} swap at a shelf: bought {} for {}", ok ? "ok" : "FAIL", wanted[0], before[0] - now);
        });
    }
}
