package com.killclaude.meta.unlock;

import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.world.hub.StorageHall;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The item unlocks by hand (docs/UNLOCKS.md). On a copy, as everything the playground keeps. */
@PlaygroundStation
public final class UnlockStation extends BasicStation {
    public UnlockStation() {
        super("unlocks", "ITEM UNLOCKS", District.HUB, 27, Blocks.BARREL);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("hall", "Storage hall", "look at them", StorageHall::visit),
                StationButton.action("ledger", "The ledger", "his screen", player -> {
                    StorageHall.visit(player);
                    Ledger.open(player);
                }),
                StationButton.action("list", "Achievements", "the list", player -> KcNetwork.sendToPlayer(player, new ShowAchievementsPayload())),
                // By doing what it asks for, as in a run.
                StationButton.action("next", "Unlock one", "the next one", player -> locked(player).ifPresent(e -> Unlocked.count(player.getUUID(), e.getValue().deed(), e.getValue().times(), false))),
                StationButton.action("all", "Unlock all", "", player -> Profiles.change(player, Unlocked.PART, old -> old.and(Unlocks.all().keySet()))),
                StationButton.action("clear", "Clear all", "only this copy", Profiles::clearCopy),
                StationButton.toggle("pool", "Runs here give", () -> ItemPool.everything() ? "every item" : "what I have", player -> ItemPool.setEverything(!ItemPool.everything())));
    }

    private static java.util.Optional<Map.Entry<String, Unlocks.Goal>> locked(ServerPlayer player) {
        Unlocked mine = Profiles.get(player, Unlocked.PART);
        return Unlocks.all().entrySet().stream().filter(e -> !mine.has(e.getKey())).findFirst();
    }
}
