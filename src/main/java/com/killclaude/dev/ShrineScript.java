package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.Yards;
import com.killclaude.rooms.shrine.ShrineStation;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The gong, the mountain and the weapon shrine, each at work, for {@link PlaygroundSelfTest}. */
final class ShrineScript {
    private ShrineScript() {}

    static void shrines(Map<String, PlacedButton> buttons) {
        then(5, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        });
        press(buttons, "shrines/go", 80);
        for (boolean combat : new boolean[] {true, false}) {
            press(buttons, combat ? "shrines/ring" : "shrines/raise", 5);
            then(1, player -> PlaygroundSelfTest.closeUp = true);
            then(90, player -> look(player, Vec3.atBottomCenterOf(ShrineStation.where(combat)).add(0, 1.6, 0)));
            then(20, player -> PlaygroundSelfTest.closeUp = false);
        }
        BlockPos box = Yards.SHRINE_SPOT;
        view(60, box.getX() + 2.5, Playground.STAND_Y, box.getZ() - 5.5, 18, 5, false);
        press(buttons, "weapon_shrine/layer3", 5);
        press(buttons, "weapon_shrine/blade", 40);
        then(20, player -> look(player, Vec3.atBottomCenterOf(Yards.SHRINE_UPDATE).add(0, 0.6, 0)));
        // With the real key, on a cell beside the one the machine stands in or on its own.
        use();
        then(1, player -> PlaygroundSelfTest.closeUp = true);
        then(45, player -> {});
        then(5, player -> {
            boolean ok = WeaponVersions.of(player.getMainHandItem()) == 3;
            KillClaude.LOGGER.info("[selftest] {} shrines: the update gave {}", ok ? "ok" : "FAIL", player.getMainHandItem());
        });
        then(10, player -> look(player, Vec3.atBottomCenterOf(box).add(-0.7, 0.8, 0)));
        use();
        then(5, player -> look(player, Vec3.atBottomCenterOf(box).add(0, 1.6, 0)));
        then(45, player -> KillClaude.LOGGER.info("[selftest] {} shrines: the box has it", player.getMainHandItem().isEmpty() ? "ok" : "FAIL"));
        then(50, player -> {});
        then(20, player -> {
            PlaygroundSelfTest.closeUp = false;
            KillClaude.LOGGER.info("[selftest] {} shrines: the gamble gave {}", player.getMainHandItem().isEmpty() ? "FAIL" : "ok", player.getMainHandItem());
        });
    }

    private static void use() {
        then(3, player -> PlaygroundSelfTest.holdUse = true);
        then(1, player -> PlaygroundSelfTest.holdUse = false);
    }
}
