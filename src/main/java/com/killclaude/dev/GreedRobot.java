package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.cut;
import static com.killclaude.dev.RunSelfTest.friend;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.combat.loot.WeaponShrine;
import com.killclaude.director.Economy;
import com.killclaude.items.Tokens;
import com.killclaude.items.swap.Swaps;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestUsePayload;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.RunModifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code gradlew runRunSelfTest -Pguest=greed} with {@code runRunGuest}: two real clients in a run with the Greed modifier
 * (docs/MODIFIERS.md §3). They take turns at the chests of the main area: whoever is first has it, the other pays nothing and gets
 * nothing, and that is still so after a lost connection.
 */
final class GreedRobot {
    private GreedRobot() {}

    private static final int CHESTS = 4;

    static void shares() {
        act(() -> RunModifier.choose(RunSelfTest.server, RunModifier.GREED, true));
        try {
            play();
        } finally {
            act(() -> RunModifier.choose(RunSelfTest.server, RunModifier.GREED, false));
        }
    }

    private static void play() {
        RunSelfTest.packFriend();
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me(), friend()), Levels.mainAreas().get(0), 100L, null));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 8000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(20);
        Run run = RunManager.current();
        check(on(() -> run.has(RunModifier.GREED) && run.party().size() == 2), "the run began without Greed or without the friend: " + run.modifiers() + ", " + run.party().size());
        // Switched off for the next one: this run keeps its own.
        act(() -> RunModifier.choose(RunSelfTest.server, RunModifier.GREED, false));
        waitTicks(5);
        check(on(() -> run.has(RunModifier.GREED)), "the run lost Greed when the next one's choice changed");
        check(on(() -> WeaponShrine.step()) == Economy.REROLL_STEP_GREED, "two with Greed gamble at a step of " + WeaponShrine.step());
        act(() -> run.party().forEach(p -> Tokens.add(p, 2000)));

        Chests chests = run.hub().loot().chests();
        List<Map.Entry<Site.ChestSpot, ChestKind>> dealt = new ArrayList<>(run.hub().loot().dealt().entrySet());
        List<Site.ChestSpot> mine = new ArrayList<>(), theirs = new ArrayList<>();
        for (int i = 0; i < Math.min(CHESTS, dealt.size()); i++) {
            Site.ChestSpot chest = dealt.get(i).getKey();
            boolean host = i % 2 == 0;
            act(() -> RunSelfTest.stand(run.hub(), chest.pos().above()));
            // The friend stands where the robot stands.
            waitTicks(10);
            int price = Economy.chestPrice(dealt.get(i).getValue(), run.layer());
            act(() -> {
                ServerPlayer first = host ? me() : friend(), second = host ? friend() : me();
                BlockPos at = run.hub().site.world(chest.pos());
                Chests.Spot spot = chests.spot(chest.id());
                int had = Tokens.balance(first), others = Tokens.balance(second);
                run.hub().use(first, at);
                check(had - Tokens.balance(first) == price && chests.left(spot, first.getUUID()).size() >= 2, "chest " + chest.id() + " took " + (had - Tokens.balance(first)) + " and gave " + chests.left(spot, first.getUUID()));
                // Twice, as somebody would who can't believe it.
                for (int again = 0; again < 2; again++) run.hub().use(second, at);
                check(Tokens.balance(second) == others, "chest " + chest.id() + " took " + (others - Tokens.balance(second)) + " Tokens from the one who came second");
                check(chests.gone(spot, second.getUUID()) && !chests.gone(spot, first.getUUID()), "chest " + chest.id() + " is not gone for the second, or is for the first");
                check(!run.hub().loot().opened(chest, second) && chests.left(spot, second.getUUID()).isEmpty(), "the second has something in chest " + chest.id());
                check(!chests.note(chest.id(), second, Component.literal("For you."), null, true), "a note went on a chest that is gone");
                chests.take(second, spot, ChestUsePayload.ALL);
                chests.take(first, spot, ChestUsePayload.ALL);
                Swaps.leave(first);
            });
            (host ? mine : theirs).add(chest);
            if (i == 1) RunSelfTest.shot("greed_taken_by_friend");
        }
        log("  greed: the host took {}, the friend {}", mine.stream().map(Site.ChestSpot::id).toList(), theirs.stream().map(Site.ChestSpot::id).toList());
        check(!mine.isEmpty() && !theirs.isEmpty(), "too few chests to take turns at");

        // A lost connection changes nothing about whose they were.
        cut();
        until("the friend to come back", 80 * 90, () -> friend() != null && run.has(friend()));
        waitTicks(40);
        act(() -> {
            for (Site.ChestSpot chest : mine) check(chests.gone(chests.spot(chest.id()), friend().getUUID()), "after coming back the host's chest " + chest.id() + " is the friend's to open");
            for (Site.ChestSpot chest : theirs) {
                check(run.hub().loot().opened(chest, friend()) && !chests.gone(chests.spot(chest.id()), friend().getUUID()), "after coming back the friend's chest " + chest.id() + " isn't theirs");
                check(chests.gone(chests.spot(chest.id()), me().getUUID()), "after the friend came back their chest " + chest.id() + " is the host's to open");
            }
        });
        act(RunManager::quit);
        until("the way home", 400, () -> RunManager.current() == null);
        waitTicks(40);
        log("greed: done");
    }
}
