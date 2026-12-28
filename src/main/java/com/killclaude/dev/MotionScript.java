package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.bladeKeys;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.viewNow;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The player's own moves (docs/MOTION.md), over the shoulder: steps to every side, the Blade's hits, each button, a tube. For {@link PlaygroundSelfTest}. */
final class MotionScript {
    private MotionScript() {}

    static void motion(Map<String, PlacedButton> buttons) {
        then(40, player -> {
            player.setGameMode(GameType.ADVENTURE);
            // Not with the board's button: its chunk may only wake later, and then it takes the Blade away again.
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KitRegistry.BLADE.get()));
            player.teleportTo(player.serverLevel(), 28.5, Playground.STAND_Y, -7.5, 0, 5);
            closeUp = true;
        });
        then(3, player -> walk = "v");
        then(12, player -> walk = "");
        then(1, player -> check("over the shoulder", viewNow.equals("shoulder"), viewNow));
        for (String keys : new String[] {"w", "d", "a", "wd", "wa", "s", "sd", ""}) then(14, player -> walk = keys);
        then(45, player -> bladeKeys = "");
        then(12, player -> bladeKeys = null);
        for (String button : new String[] {"chain", "tube", "glide", "plane", "stop"}) press(buttons, "motion/" + button, button.equals("chain") ? 55 : 30);
        // Close to the board of the tubes first, so that its chunks are there.
        var board = buttons.get("tubes/ride").buttonPos();
        then(40, player -> player.teleportTo(player.serverLevel(), board.getX() + 0.5, Playground.STAND_Y, board.getZ() + 0.5, 0, 0));
        press(buttons, "tubes/ride", 190);
        then(3, player -> walk = "v");
        then(5, player -> walk = "");
        then(5, player -> closeUp = false);
    }
}
