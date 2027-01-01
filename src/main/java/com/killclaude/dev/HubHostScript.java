package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.ai.Directors;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.GateActionPayload;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubHost;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.host.HostEntity;
import com.killclaude.world.hub.gate.GateCall;
import com.killclaude.world.hub.host.HubClaude;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;

/** The Claude who walks about in the hub, at each chore, called to the gate, and showing somebody the way, for {@link PlaygroundSelfTest}. */
final class HubHostScript {
    private HubHostScript() {}

    private static final List<Integer> REACHED = new ArrayList<>();

    /** Every button of the board: he arrives on foot and is at it. */
    static void chores(Map<String, PlacedButton> buttons) {
        boolean first = true;
        for (String chore : new String[] {"building", "fishing", "gardening", "reading", "resting", "tinkering", "feeding", "training", "watching", "mending"}) {
            go(buttons, chore);
            arrive(chore, chore.equals("mending") || first ? 120 : 40);
            first = false;
            for (int i = 0; i < 2; i++) then(60, HubHostScript::lookAtHim);
            then(5, player -> {
                HostEntity he = HubClaude.near(player, 30);
                check(he != null && he.doing().equals(chore), chore + ": " + HubClaude.where(player));
            });
            home();
        }
    }

    /** Clicks, the gate, a run that ended, and the way shown. */
    static void people(Map<String, PlacedButton> buttons) {
        go(buttons, "building");
        arrive("building", 120);
        then(10, HubHostScript::click);
        then(5, player -> says(player, "click"));
        then(80, player -> {});
        then(10, HubHostScript::click);
        then(5, player -> says(player, "gate"));
        then(100, HubHostScript::lookAtHim);
        // Somebody rings the bell while he fishes at the other end of the land.
        home();
        go(buttons, "bell");
        then(120, player -> check(HubClaude.where(player).startsWith("fishing"), "far off before the bell: " + HubClaude.where(player)));
        then(20, player -> {
            BlockPos bell = HubLayout.LAND.world(HubHost.BELL);
            look(player, bell.getCenter());
            player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(bell.getCenter(), Direction.SOUTH, bell, false));
        });
        for (int i = 0; i < 9; i++) then(i == 0 ? 5 : 12, HubHostScript::lookAtHim);
        then(1, player -> {
            HostEntity he = HubClaude.near(player, 60);
            check(he != null && he.doing().equals("sorting") && he.position().distanceTo(gate()) < 3, "at the gate five seconds after the bell: " + HubClaude.where(player));
            check(GateCall.asked(player) || he != null && !he.says().getString().isEmpty(), "he answers the bell: " + (GateCall.asked(player) ? "the start screen" : he == null ? "gone" : key(he)));
            stand(player, gate().add(0, 0, 3));
        });
        then(20, HubHostScript::lookAtHim);
        // Before the first run he may offer his study. After that a click opens the start screen, whose buttons send these.
        for (int i = 0; i < 2; i++) then(30, HubHostScript::click);
        then(20, player -> KcNetwork.onGateAction.accept(new GateActionPayload(GateActionPayload.Action.START), player));
        then(40, player -> check(Hub.gateIsOpen(player.server), "asking him opens the gate"));
        then(20, player -> KcNetwork.onGateAction.accept(new GateActionPayload(GateActionPayload.Action.CALL_OFF), player));
        // The way from the landing to the gate, in two stretches.
        then(1, player -> {
            stand(player, new Vec3(0.5, 115, 80.5));
            HubClaude.lead(player.serverLevel(), new Vec3(0.5, 115, 76.5), List.of(new Vec3(0.5, 121, 30.5), new Vec3(0.5, 121, 4.5)), REACHED::add, () -> true);
        });
        for (int i = 0; i < 40; i++) then(20, player -> {
            HostEntity he = HubClaude.near(player, 60);
            if (he != null && he.distanceTo(player) > 6) stand(player, he.position().add(0, 0.2, 4));
            lookAtHim(player);
        });
        then(5, player -> check(REACHED.equals(List.of(0, 1)), "he led to the stops " + REACHED + ", now " + HubClaude.where(player)));
        // He stays at the last one until he is let go.
        then(1, player -> HubClaude.stopLeading(player.serverLevel()));
        home();
        // As long as the gate is open that comes first, and he meets nobody at the landing.
        PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> closed(player, 150)));
        for (String how : new String[] {"won", "lost"}) {
            go(buttons, how);
            PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> again(player, how, 120)));
            then(50, HubHostScript::lookAtHim);
            home();
        }
    }

    /** Something is typed near him: with our own answers, then with a real one that is only pretended, and from too far off. */
    static void chat(Map<String, PlacedButton> buttons) {
        go(buttons, "fishing");
        arrive("fishing", 120);
        type("Claude, what are you doing?", 5);
        then(40, player -> check(!said(player).isEmpty() && !said(player).contains("pretending"), "our own answer: " + said(player)));
        then(60, player -> Directors.mode(Directors.Mode.PRETEND));
        type("hello?", 5);
        then(40, player -> check(!said(player).contains("pretending"), "the first word isn't sent: " + said(player)));
        then(60, HubHostScript::lookAtHim);
        type("and now?", 5);
        then(60, player -> check(said(player).contains("pretending"), "the pretended answer: " + said(player)));
        then(100, player -> {});
        type("Claude, can you hear me?", 20);
        then(40, player -> check(said(player).isEmpty() || !said(player).contains("pretending"), "too far to hear: " + said(player)));
        then(1, player -> Directors.mode(Directors.Mode.PAGE));
        home();
    }

    private static void type(String text, double away) {
        then(10, player -> {
            HostEntity he = HubClaude.near(player, 60);
            if (he == null) return;
            stand(player, he.position().add(away == 5 ? 0 : away, 0.2, away == 5 ? 3 : 0));
            lookAtHim(player);
        });
        then(10, player -> NeoForge.EVENT_BUS.post(new ServerChatEvent(player, text, Component.literal(text))));
        then(30, HubHostScript::lookAtHim);
    }

    /** What stands over his head now. */
    private static String said(ServerPlayer player) {
        HostEntity he = HubClaude.near(player, 60);
        return he == null || !he.talking() ? "" : he.says().getString();
    }

    private static void go(Map<String, PlacedButton> buttons, String button) {
        then(0, player -> player.setGameMode(GameType.ADVENTURE));
        BlockPos front = buttons.get("host/" + button).buttonPos();
        PlaygroundSelfTest.view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "host/" + button, 20);
    }

    private static void home() {
        then(20, Playground::enter);
    }

    private static void arrive(String chore, int tries) {
        PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> again(player, chore, tries)));
    }

    /** The land may still have to be put down: looks again every second. */
    private static void again(ServerPlayer player, String chore, int tries) {
        HostEntity he = Hub.isHub(player.level()) ? HubClaude.near(player, 40) : null;
        if (he != null) lookAtHim(player);
        String wants = chore.equals("won") ? "after_win" : chore.equals("lost") ? "after_loss" : null;
        if (he != null && (wants == null ? he.doing().equals(chore) : key(he).contains(wants))) check(true, chore + " after " + tries + " more tries, " + HubClaude.where(player));
        else if (tries == 0) check(false, chore + " never began: " + (Hub.isHub(player.level()) ? HubClaude.where(player) : "no hub"));
        else PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> again(p, chore, tries - 1)));
    }

    private static void closed(ServerPlayer player, int tries) {
        if (!Hub.gateIsOpen(player.server)) return;
        if (tries == 0) check(false, "the gate never closed");
        else PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> closed(p, tries - 1)));
    }

    private static Vec3 gate() {
        return HubLayout.LAND.world(HubHost.CHORES.get("sorting").getFirst().at());
    }

    private static void click(ServerPlayer player) {
        HostEntity he = HubClaude.near(player, 60);
        // A click does nothing while a line of his is still being written, such as the greeting.
        if (he != null && he.talking() && he.saysFor() < 25) {
            PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(5, HubHostScript::click));
            return;
        }
        if (he == null) check(false, "nobody to click: " + HubClaude.where(player));
        else he.interact(player, InteractionHand.MAIN_HAND);
        lookAtHim(player);
    }

    private static String key(HostEntity he) {
        return he.says().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : "nothing";
    }

    private static void says(ServerPlayer player, String event) {
        HostEntity he = HubClaude.near(player, 60);
        check(he != null && key(he).contains("." + event + "."), event + ": " + (he == null ? "gone" : key(he)));
    }

    private static void lookAtHim(ServerPlayer player) {
        HostEntity he = Hub.isHub(player.level()) ? HubClaude.near(player, 80) : null;
        if (he != null) look(player, he.position().add(0, 1.3, 0));
    }

    private static void stand(ServerPlayer player, Vec3 at) {
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), player.getYRot(), 0);
    }

    private static void check(boolean ok, String what) {
        PlaygroundSelfTest.check("host", ok, what);
    }
}
