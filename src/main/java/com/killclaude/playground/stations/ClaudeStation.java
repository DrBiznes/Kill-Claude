package com.killclaude.playground.stations;

import com.killclaude.ai.Act;
import com.killclaude.ai.Ask;
import com.killclaude.ai.Brain;
import com.killclaude.ai.Card;
import com.killclaude.ai.Chaos;
import com.killclaude.ai.Director;
import com.killclaude.ai.Directors;
import com.killclaude.ai.Facts;
import com.killclaude.ai.ModelBrain;
import com.killclaude.ai.Pretend;
import com.killclaude.ai.Referee;
import com.killclaude.ai.Situation;
import com.killclaude.ai.StandIn;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Paid;
import com.killclaude.ai.model.Setup;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunManager;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The live director (docs/AI_DIRECTOR.md): who thinks for him, and what he sees. */
@PlaygroundStation
public final class ClaudeStation extends BasicStation {
    public ClaudeStation() {
        super("claude", "CLAUDE", District.PLOTS, 10, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.toggle("paid", "Real API calls", () -> Paid.allowed() ? "ON, costs money" : "OFF, free", ClaudeStation::paid),
                StationButton.toggle("brain", "Who thinks", () -> Directors.mode().label(), player -> {
                    Directors.Mode[] all = Directors.Mode.values();
                    Directors.mode(all[(Directors.mode().ordinal() + 1) % all.length]);
                }),
                StationButton.toggle("layer", "How hacked", () -> Directors.layer() == 0 ? "as the layer" : "as on layer " + Directors.layer(), player -> Directors.nextLayer()),
                StationButton.toggle("pretend", "How it goes", () -> Pretend.manner().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '), player -> Pretend.nextManner()),
                StationButton.toggle("style", "Pretend to be", () -> Pretend.style() == Setup.Provider.ANTHROPIC ? "Anthropic" : "another firm", player -> Pretend.nextStyle()),
                StationButton.action("ask", "Say hello", "who thinks", ClaudeStation::hello),
                StationButton.action("run", "Run with him", "a whole run", ClaudeStation::run),
                StationButton.action("dare", "Try: a bet", "starts a run", player -> tryOut(player, Card.DARE)),
                StationButton.action("swap", "Try: a trade", "starts a run", player -> tryOut(player, Card.SWAP)),
                StationButton.action("delivery", "Try: a crate", "starts a run", player -> tryOut(player, Card.DELIVERY)),
                StationButton.action("rival", "Try: a rival", "starts a run", player -> tryOut(player, Card.RIVAL)),
                StationButton.action("house", "Try: his rules", "starts a run", player -> tryOut(player, Card.HOUSE_RULE)),
                StationButton.action("page", "What he saw", "last run", ClaudeStation::lastPage),
                StationButton.action("sample", "Ask him", "a made-up run", player -> sample(player, new StandIn())),
                StationButton.action("nonsense", "Bad answers", "what is dropped", player -> sample(player, new Chaos(new Random().nextLong()))),
                StationButton.action("facts", "What he knows", "cards, items", player -> show(player, Facts.page())));
    }

    /** Off at every start. Only the host, because it is their money. */
    private static void paid(ServerPlayer player) {
        if (!player.server.isSingleplayerOwner(player.getGameProfile())) {
            player.sendSystemMessage(Component.translatable("killclaude.study.host_only"));
            return;
        }
        Paid.allow(!Paid.allowed());
        if (!Paid.allowed()) {
            player.sendSystemMessage(Component.literal("Real API calls are off. Nothing in the playground costs money."));
            return;
        }
        Directors.mode(Directors.Mode.PAGE);
        player.sendSystemMessage(Component.literal(Directors.real() ? "Real API calls are ON until you switch them off or leave this world. He thinks for real from the next run on."
                : "Real API calls are allowed until you leave this world, but he is still off or has no key: Options > Claude."));
    }

    /** One question to whoever is chosen, with a real or a pretend connection. A real one costs a little. */
    private static void hello(ServerPlayer player) {
        ModelBrain brain = switch (Directors.mode()) {
            case PRETEND -> Pretend.brain();
            case PAGE -> Directors.real() ? ModelBrain.host() : null;
            default -> null;
        };
        if (brain == null) {
            player.sendSystemMessage(Component.literal("Who thinks: choose the pretend Claude, or switch on Real API calls here and the real one, with a key, under Options > Claude."));
            return;
        }
        long start = System.nanoTime();
        brain.test().whenCompleteAsync((line, e) -> {
            String took = String.format(java.util.Locale.ROOT, " (%.1f s, %s)", (System.nanoTime() - start) / 1e9, Money.text(brain.money.run()));
            Component said = e == null ? Component.literal("Claude: " + line) : Component.literal("No answer: ").append(Component.translatable(ModelBrain.problem(e).key())).withStyle(ChatFormatting.RED);
            player.sendSystemMessage(said.copy().append(Component.literal(took).withStyle(ChatFormatting.GRAY)));
        }, player.server);
    }

    private static void run(ServerPlayer player) {
        if (Directors.mode() == Directors.Mode.OFF) Directors.mode(Directors.Mode.STAND_IN);
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), "terraces", null, null);
        if (problem != null) player.sendSystemMessage(problem);
    }

    /** A run in which he plays one card as often as he can. */
    private static void tryOut(ServerPlayer player, Card card) {
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), "terraces", null, null);
        if (problem != null) player.sendSystemMessage(problem);
        else Directors.rehearse(card);
    }

    private static void lastPage(ServerPlayer player) {
        Director last = Directors.last();
        if (last == null) player.sendSystemMessage(Component.literal("There has been no run yet."));
        // Nobody asked him anything: show what he would have read at the end.
        else show(player, last.lastPage().isEmpty() ? last.situation().lines(Ask.PLAN) : last.lastPage());
    }

    /** All three things he is asked for, about a made-up moment. */
    private static void sample(ServerPlayer player, Brain brain) {
        Random random = new Random();
        int layer = Math.max(1, Directors.layer());
        Act.Voice voice = Act.of(layer).voice(random.nextInt(2));
        Situation example = Directors.example(random.nextInt(1_000_000), layer, voice);
        show(player, List.of("WHO " + Act.of(layer).persona(voice)));
        for (Ask ask : List.of(Ask.PLAN, Directors.exampleMoment(), new Ask("P1", "claude, what does the Air Gap do?"))) {
            show(player, example.lines(ask));
            // Asked for its words only: chaos may also throw or never answer, and that is for the tests.
            var raw = brain instanceof Chaos chaos ? chaos.nonsense(example, ask) : brain.decide(example, ask).join();
            show(player, Director.describe(Referee.check(raw, example, ask)));
        }
    }

    /** The first word of a line that starts a part stands out. */
    private static void show(ServerPlayer player, List<String> lines) {
        for (String line : lines) {
            int space = line.indexOf(' ');
            boolean part = !line.startsWith(" ");
            String head = !part ? "" : space < 0 ? line : line.substring(0, space);
            MutableComponent out = Component.literal(head).withStyle(ChatFormatting.GOLD);
            boolean dropped = line.startsWith("  DROPPED");
            player.sendSystemMessage(out.append(Component.literal(line.substring(head.length())).withStyle(dropped ? ChatFormatting.RED : part ? ChatFormatting.WHITE : ChatFormatting.GRAY)));
        }
    }
}
