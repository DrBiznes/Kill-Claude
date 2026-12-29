package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.holdUse;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The Hotfix in a real client's hand: held with the real use key until empty, then Patches, an Update and its passives, for {@link PlaygroundSelfTest}. */
final class HotfixScript {
    private HotfixScript() {}

    static void healing(Map<String, PlacedButton> buttons) {
        view(30, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 0, false);
        press(buttons, "items/reset", 5);
        press(buttons, "player/clear_inv", 10);
        press(buttons, "items/healing", 5);
        then(20, player -> {
            player.setGameMode(GameType.ADVENTURE);
            inHand(player);
        });
        for (int left = 2; left >= 0; left--) {
            int charges = left;
            press(buttons, "items/hurt", 5);
            // Longer than one drink, and let go before a second one.
            then(27, player -> holdUse = true);
            then(20, player -> holdUse = false);
            then(5, player -> check("hotfix: " + charges + " charges after a use", Hotfix.charges(player) == charges && player.getHealth() >= 8,
                    Hotfix.charges(player) + " charges, health " + player.getHealth()));
        }
        press(buttons, "items/hurt", 5);
        then(20, player -> holdUse = true);
        then(5, player -> holdUse = false);
        then(20, player -> check("hotfix: nothing happens when it is empty", player.getHealth() < 4, "health " + player.getHealth()));
        press(buttons, "items/patch", 20);
        then(5, player -> check("patch: one charge", Hotfix.charges(player) == 1, Hotfix.charges(player) + " charges"));
        press(buttons, "items/update", 30);
        then(5, player -> check("update: version 2 and full", Hotfix.version(player) == 2 && Hotfix.charges(player) == Hotfix.capacity(player),
                "version " + Hotfix.version(player) + ", " + Hotfix.charges(player) + " charges"));
        press(buttons, "kinds/healing", 20);
        press(buttons, "items/hurt", 5);
        // Seen from the front, so the pictures show the drinking as a friend sees it.
        then(27, player -> {
            holdUse = true;
            frontCamera = true;
        });
        then(60, player -> {
            holdUse = false;
            frontCamera = true;
        });
        then(5, player -> {
            frontCamera = false;
            check("backport: healing goes on afterwards", player.getHealth() > 10, "health " + player.getHealth());
        });
        press(buttons, "items/reset", 5);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "player/heal", 5);
    }

    private static void inHand(ServerPlayer player) {
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(ItemModule.HOTFIX.get()));
        check("hotfix: the button puts it on the hotbar", slot >= 0 && slot < 9, "slot " + slot);
        if (slot < 0 || slot > 8) return;
        player.getInventory().selected = slot;
        player.connection.send(new ClientboundSetCarriedItemPacket(slot));
    }
}
