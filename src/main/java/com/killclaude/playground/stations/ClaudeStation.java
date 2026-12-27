package com.killclaude.playground.stations;

import com.killclaude.ai.Act;
import com.killclaude.ai.Ask;
import com.killclaude.ai.Brain;
import com.killclaude.ai.Chaos;
import com.killclaude.ai.Director;
import com.killclaude.ai.Directors;
import com.killclaude.ai.Facts;
import com.killclaude.ai.Referee;
import com.killclaude.ai.Situation;
import com.killclaude.ai.StandIn;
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
                StationButton.toggle("brain", "Who thinks", () -> Directors.mode().label(), player -> {
                    Directors.Mode[] all = Directors.Mode.values();
                    Directors.mode(all[(Directors.mode().ordinal() + 1) % all.length]);
                }),
                StationButton.toggle("layer", "How hacked", () -> "as on layer " + Directors.layer(), player -> Directors.nextLayer()),
                StationButton.action("run", "Run with him", "cards: preview", ClaudeStation::run),
                StationButton.action("page", "What he saw", "last run", ClaudeStation::lastPage),
                StationButton.action("sample", "Ask him", "a made-up run", player -> sample(player, new StandIn())),
                StationButton.action("nonsense", "Bad answers", "what is dropped", player -> sample(player, new Chaos(new Random().nextLong()))),
                StationButton.action("facts", "What he knows", "cards, items", player -> show(player, Facts.page())));
    }

    private static void run(ServerPlayer player) {
        if (Directors.mode() == Directors.Mode.OFF) Directors.mode(Directors.Mode.STAND_IN);
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), "terraces", null, null);
        if (problem != null) player.sendSystemMessage(problem);
    }

    private static void lastPage(ServerPlayer player) {
        Director last = Directors.last();
        if (last == null) player.sendSystemMessage(Component.literal("There has been no run yet."));
        // Nobody asked him anything: show what he would have read at the end.
        else show(player, last.lastPage().isEmpty() ? last.situation().lines(Ask.PLAN) : last.lastPage());
    }

    private static void sample(ServerPlayer player, Brain brain) {
        Random random = new Random();
        Act.Voice voice = Act.of(Directors.layer()).voice(random.nextInt(2));
        Situation example = Directors.example(random.nextInt(1_000_000), Directors.layer(), voice);
        show(player, List.of("WHO " + Act.of(Directors.layer()).persona(voice)));
        show(player, example.lines(Ask.PLAN));
        // Asked for its words only: chaos may also throw or never answer, and that is for the tests.
        var raw = brain instanceof Chaos chaos ? chaos.nonsense(example, Ask.PLAN) : brain.decide(example, Ask.PLAN).join();
        show(player, Director.describe(Referee.check(raw, example, Ask.PLAN)));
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
