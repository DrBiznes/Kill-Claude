package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.holdList;
import static com.killclaude.dev.PlaygroundSelfTest.holdUse;
import static com.killclaude.dev.PlaygroundSelfTest.openInventory;
import static com.killclaude.dev.PlaygroundSelfTest.openLayout;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.Yards;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The items console, the HUD, and the weapon loot console with the shrine, for {@link PlaygroundSelfTest}. */
final class ItemScripts {
    private ItemScripts() {}

    /** Items console, then a real ride along the Hookshot range: the client holds RMB and moves itself. */
    static void items(Map<String, PlacedButton> buttons) {
        view(30, 25.0, Playground.STAND_Y, -50.0, 180, 0, false);
        press(buttons, "player/clear_inv", 10);
        press(buttons, "items/reset", 5); // Tokens left in the saved world by an earlier run
        for (String id : new String[] {"common", "uncommon", "rare", "legendary", "many", "healing", "patch", "update", "container", "pieces", "tokens"}) {
            press(buttons, "items/" + id, 10);
            // One of everything is more than a pack holds, and what comes next would lie on the ground.
            if (id.equals("many")) press(buttons, "player/clear_inv", 10);
        }
        press(buttons, "rolls/chest", 10);
        press(buttons, "hookshot/take", 10);
        then(10, player -> {
            int tokens = com.killclaude.items.Tokens.balance(player);
            check("items: 25 Tokens and a combined container", tokens == 25
                    && player.getInventory().countItem(com.killclaude.items.ItemModule.HEART_CONTAINER.get()) == 2, "tokens " + tokens);
            int slot = player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.HOOKSHOT.get()));
            player.getInventory().setItem(slot, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.HOOKSHOT.get()));
            player.getInventory().selected = 0;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
        });
        net.minecraft.core.BlockPos start = Yards.HOOK_START;
        then(20, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
        });
        Vec3 anchor = Vec3.atCenterOf(Yards.HOOK_ANCHORS.get(0));
        then(15, player -> player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, anchor));
        then(30, player -> holdUse = true);
        then(3, player -> {
            double left = com.killclaude.items.tool.HookMotion.chest(player).distanceTo(anchor);
            check("hookshot reels the real client to the first anchor", left < 2.5, String.format("%.2f blocks left", left));
        });
        then(30, player -> holdUse = false);
        press(buttons, "items/reset", 10);
        then(5, player -> check("items reset", com.killclaude.items.Tokens.balance(player) == 0
                && player.getInventory().countItem(com.killclaude.items.ItemModule.HOOKSHOT.get()) == 0, "leftovers"));
        press(buttons, "player/clear_inv", 10);
        press(buttons, "player/heal", 5);
    }

    /** The inventory with everything sorted by kind, the slots for ammo, and a full pack. */
    static void pack(Map<String, PlacedButton> buttons) {
        view(30, 0.0, Playground.STAND_Y, -46.0, 0, 5, false);
        press(buttons, "items/sorted", 10);
        then(5, player -> openInventory = 1);
        then(40, player -> openInventory = 3);
        then(40, player -> openInventory = 2);
        then(40, player -> openInventory = 4);
        then(40, player -> openInventory = 5);
        then(40, player -> openInventory = 0);
        press(buttons, "hud/pause", 40);
        then(5, player -> openInventory = 6);
        press(buttons, "hud/party", 40);
        then(5, player -> openInventory = 6);
        press(buttons, "hud/clear", 5);
        // Swap Space, and its row filled.
        then(40, player -> {
            openInventory = 1;
            for (var passive : new com.killclaude.items.Passive[] {com.killclaude.items.Passive.SWAP_SPACE, com.killclaude.items.Passive.ROUNDING_RING, com.killclaude.items.Passive.GRACE_PERIOD, com.killclaude.items.Passive.CIRCUIT_BREAKER}) {
                player.getInventory().add(new ItemStack(com.killclaude.items.ItemModule.item(passive)));
            }
        });
        then(40, player -> check("Swap Space opens a row and passives go there", !player.getInventory().getItem(com.killclaude.items.PackRules.ROW_FROM).isEmpty(), "empty"));
        then(40, player -> openInventory = 0);
        press(buttons, "player/clear_inv", 10);
        press(buttons, "sets/wand", 10);
        press(buttons, "items/full", 60);
        then(5, player -> check("full pack: the pendant stays on the ground", player.getInventory().countItem(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.HEARTBEAT_PENDANT)) == 0, "picked up"));
        press(buttons, "items/reset", 40);
        then(5, player -> check("with room it is picked up, to the pack", player.getInventory().countItem(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.HEARTBEAT_PENDANT)) == 1
                && !player.getInventory().getItem(0).isEmpty(), "still on the ground"));
        press(buttons, "player/clear_inv", 10);
    }

    static void chat(Map<String, PlacedButton> buttons) {
        view(30, 0.0, Playground.STAND_Y, -46.0, 0, 25, false);
        press(buttons, "player/fight", 5);
        press(buttons, "hud/chat", 50);
        then(5, player -> PlaygroundSelfTest.openChat = 1);
        then(50, player -> PlaygroundSelfTest.openChat = 2);
        then(40, player -> PlaygroundSelfTest.openChat = 3);
        then(10, player -> PlaygroundSelfTest.openChat = 4);
        then(40, player -> PlaygroundSelfTest.openChat = 5);
        then(50, player -> PlaygroundSelfTest.openChat = 6);
        then(20, player -> {});
    }

    static void hud(Map<String, PlacedButton> buttons) {
        view(30, 0.0, Playground.STAND_Y, -46.0, 0, 25, false);
        press(buttons, "player/fight", 5);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "sets/blade", 10);
        for (String id : new String[] {"common", "common", "uncommon", "healing", "tokens"}) press(buttons, "items/" + id, 5);
        press(buttons, "moves/all", 5);
        press(buttons, "hud/clear", 5);
        press(buttons, "hud/difficulty", 40);
        for (String id : new String[] {"guardian", "chest", "exit"}) press(buttons, "locator/" + id, 5);
        view(40, 0.0, Playground.STAND_Y, -46.0, 0, 5, false);
        view(40, 0.0, Playground.STAND_Y, -46.0, -90, 5, false);
        view(5, 0.0, Playground.STAND_Y, -46.0, 0, 25, false);
        press(buttons, "locator/clear", 5);
        view(5, 0.0, Playground.STAND_Y, -46.0, 0, 5, false);
        press(buttons, "hud/text", 40);
        press(buttons, "hud/clear", 5);
        view(5, 0.0, Playground.STAND_Y, -46.0, 0, 25, false);
        press(buttons, "hud/party", 5);
        press(buttons, "hud/boss", 5);
        press(buttons, "hud/wave", 60);
        press(buttons, "hud/procs", 60);
        press(buttons, "hud/flood", 50);
        press(buttons, "hud/down", 40);
        for (int i = 0; i < 8; i++) press(buttons, "hud/difficulty", 25);
        press(buttons, "hud/clock", 40);
        press(buttons, "hud/boss", 5);
        then(60, player -> holdList = true);
        then(5, player -> holdList = false);
        then(60, player -> openInventory = 1);
        then(40, player -> openInventory = 2);
        then(10, player -> openInventory = 0);
        then(10, player -> {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200));
            com.killclaude.items.Tokens.add(player, 7);
            net.minecraft.world.phys.Vec3 at = player.position().add(0, 1, 9);
            for (int i = 0; i < 7; i++) {
                var coin = new net.minecraft.world.entity.item.ItemEntity(player.level(), at.x - 3 + i, at.y, at.z,
                        new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.TOKEN_COIN.get()), 0, 0, 0);
                coin.setNeverPickUp();
                player.level().addFreshEntity(coin);
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("killclaude.finale.sure"), true);
        });
        then(60, player -> {});
        press(buttons, "hud/clear", 10);
        // What Claude offers, being down, and the end of a run. Clear takes the banner away before its page would open.
        press(buttons, "hud/difficulty", 5);
        press(buttons, "hud/offer", 60);
        press(buttons, "hud/ghost", 60);
        press(buttons, "hud/ghost", 10);
        press(buttons, "hud/lost", 60);
        press(buttons, "hud/clear", 10);
        // Titles: a layer passed, and one of Minecraft's own with a line too long for the screen.
        press(buttons, "hud/passed", 50);
        press(buttons, "hud/title", 50);
        // The layout: open, move and size the party's box, put it back.
        press(buttons, "hud/party", 5);
        press(buttons, "hud/difficulty", 5);
        then(40, player -> openLayout = 1);
        then(40, player -> openLayout = 2);
        then(20, player -> openLayout = 3);
        press(buttons, "hud/clear", 10);
        press(buttons, "items/reset", 5);
        press(buttons, "moves/none", 5);
        press(buttons, "player/clear_inv", 5);
    }

    /**
     * The weapon loot console and the weapon shrine beside it, then Token Stream in the player's hand:
     * held, firing, reloading, and seen from the front.
     */
    static void weapons(Map<String, PlacedButton> buttons) {
        double y = Playground.STAND_Y;
        press(buttons, "player/clear_inv", 5);
        view(60, 37.0, y, -50.0, 180, 0, false);
        for (String id : new String[] {"tier1", "tier2", "tier3"}) press(buttons, "rolls/" + id, 20);
        // On the third layer, so that there is something to update.
        press(buttons, "weapon_shrine/layer3", 5);
        press(buttons, "weapon_shrine/blade", 60);
        then(50, player -> com.killclaude.combat.loot.WeaponLootModule.UPDATE_PLATE.get().click(player, Yards.SHRINE_UPDATE));
        then(30, player -> {
            ItemStack now = player.getMainHandItem();
            if (com.killclaude.combat.loot.WeaponVersions.of(now) == 3) KillClaude.LOGGER.info("[selftest] PASS update: {}", now.getHoverName().getString());
            else KillClaude.LOGGER.error("[selftest] FAIL update: the hand holds {}", now);
        });
        press(buttons, "weapon_shrine/layer1", 30);
        ItemStack[] offered = {null};
        // The loot above is random; the gamble wants a weapon.
        then(5, player -> player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path")));
        then(30, player -> {
            offered[0] = player.getMainHandItem().copy();
            com.killclaude.combat.loot.WeaponLootModule.GAMBLE_PLATE.get().click(player, Yards.SHRINE_GAMBLE);
        });
        then(60, player -> {
            if (player.getMainHandItem().isEmpty()) KillClaude.LOGGER.info("[selftest] PASS shrine: it took {}", offered[0].getHoverName().getString());
            else KillClaude.LOGGER.error("[selftest] FAIL shrine: the gun is still in hand");
        });
        then(40, player -> {
            ItemStack now = player.getMainHandItem();
            if (com.killclaude.combat.loot.WeaponLoot.isWeapon(now) && !ItemStack.isSameItemSameComponents(now, offered[0])) {
                KillClaude.LOGGER.info("[selftest] PASS shrine: it gave back {}", now.getHoverName().getString());
            } else KillClaude.LOGGER.error("[selftest] FAIL shrine: the hand holds {}", now);
        });
        press(buttons, "player/clear_inv", 5);
        view(20, Playground.SPAWN.x, y, Playground.SPAWN.z, 0, 0, false);
        then(60, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("token_stream"));
            GunKit.bullets(64).forEach(player.getInventory()::add);
        });
        for (int i = 0; i < 20; i++) then(2, player -> ArtificeBridge.fireForTest(player, player.getLookAngle()));
        then(40, ArtificeBridge::reloadForTest);
        then(30, player -> frontCamera = true);
        for (int i = 0; i < 10; i++) then(2, player -> ArtificeBridge.fireForTest(player, player.getLookAngle()));
        then(30, player -> {});
        then(5, player -> frontCamera = false);
        // The others with a modifier of ours: each held, then a moment after a shot, then from the front.
        for (GunBuilds.GunBuild build : GunBuilds.all()) {
            if (build.id().equals("token_stream") || build.modifiers().stream().noneMatch(id -> id.getNamespace().equals(KillClaude.MODID))) continue;
            then(5, player -> player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(build)));
            then(30, player -> KillClaude.LOGGER.info("[selftest] holding {}", build.id()));
            then(3, player -> ArtificeBridge.fireForTest(player, player.getLookAngle()));
            then(30, player -> frontCamera = true);
            then(20, player -> {});
            then(5, player -> frontCamera = false);
        }
    }
}
