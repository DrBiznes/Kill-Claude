package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.bladeKeys;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.filming;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.viewNow;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import com.killclaude.run.kits.StartingSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StairBlock;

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

    static void film(Map<String, PlacedButton> buttons) {
        double x = 28.5, z = -7.5;
        then(60, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
            player.teleportTo(player.serverLevel(), x, Playground.STAND_Y, z, 0, 5);
        });
        then(20, player -> {
            var level = player.serverLevel();
            BlockPos at = BlockPos.containing(x, Playground.STAND_Y, z);
            for (int i = 0; i < 3; i++) {
                BlockPos up = at.offset(0, i, 8 + i), down = at.offset(0, i, 13 - i);
                level.setBlockAndUpdate(up, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                level.setBlockAndUpdate(down, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            }
            level.setBlockAndUpdate(at.offset(-1, 0, 2), Blocks.STONE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(at.offset(-1, 1, 2), Blocks.STONE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(at.offset(-1, 1, 1), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACING, Direction.NORTH));
        });
        then(3, player -> walk = "v");
        then(12, player -> walk = "");
        then(1, player -> filming = true);
        then(40, player -> {});
        // The lever: looked at, then pulled twice.
        then(10, player -> player.teleportTo(player.serverLevel(), x - 0.6, Playground.STAND_Y, z + 0.1, 12, 15));
        for (String keys : new String[] {"k", "", "k", ""}) then(12, player -> walk = keys);
        then(10, player -> player.teleportTo(player.serverLevel(), x, Playground.STAND_Y, z, 0, 5));
        // Over the stairs and on, sideways, and back in a crouch.
        for (String keys : new String[] {"w", "w", "w", "w", "wj", "", "a", "d", "s", "c", "cs", ""}) then(16, player -> walk = keys);
        then(6, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KitRegistry.BLADE.get()));
            player.teleportTo(player.serverLevel(), x, Playground.STAND_Y, z + 16, 0, 5);
        });
        then(20, player -> {});
        then(45, player -> bladeKeys = "w");
        then(10, player -> bladeKeys = null);
        for (String button : new String[] {"glide", "plane", "stop"}) press(buttons, "motion/" + button, 30);
        // A gun: carried, walked with and fired.
        then(25, player -> player.setItemInHand(InteractionHand.MAIN_HAND, StartingSet.byId("revolver").startingItems().getFirst().copy()));
        for (String keys : new String[] {"w", "a", "f", "", "f", ""}) then(14, player -> walk = keys);
        // Face to face.
        then(2, player -> {
            filming = false;
            walk = "v";
            player.teleportTo(player.serverLevel(), x, Playground.STAND_Y, z, 0, 0);
        });
        then(10, player -> {
            walk = "";
            frontCamera = true;
        });
        then(30, player -> filming = true);
        for (String keys : new String[] {"f", "", "w", "s", "j", ""}) then(14, player -> walk = keys);
        then(14, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KitRegistry.BLADE.get())));
        then(45, player -> bladeKeys = "");
        then(10, player -> bladeKeys = null);
        for (String button : new String[] {"glide", "plane", "stop"}) press(buttons, "motion/" + button, 30);
        then(5, player -> {
            filming = false;
            frontCamera = false;
        });
    }
}
