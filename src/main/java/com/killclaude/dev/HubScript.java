package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.core.BlockPos;

/** The buttons of the hub's board, for {@link PlaygroundSelfTest}. */
final class HubScript {
    private HubScript() {}

    /** Each button of the hub's board: the right version, and the green button home. */
    static void hub(Map<String, PlacedButton> buttons) {
        for (String key : new String[] {"before", "after", "win"}) {
            BlockPos front = buttons.get("hub/" + key).buttonPos();
            view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, "hub/" + key, 100);
            if (key.equals("win")) {
                inHub(KcIds.HUB_BEFORE, key);
                then(80, player -> {});
            }
            inHub(key.equals("before") ? KcIds.HUB_BEFORE : KcIds.HUB, key);
            then(60, player -> {
                BlockPos back = com.killclaude.rooms.content.hub.HubPlan.DEV_RETURN;
                player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(back.getCenter(), net.minecraft.core.Direction.UP, back, false));
            });
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} back from the hub to {}", Playground.isPlayground(player.level()) ? "ok" : "FAIL",
                    player.level().dimension().location()));
        }
    }

    static void inHub(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> which, String key) {
        then(5, player -> KillClaude.LOGGER.info("[selftest] {} hub button {} leads to {}", player.level().dimension() == which ? "ok" : "FAIL",
                key, player.level().dimension().location()));
    }
}
