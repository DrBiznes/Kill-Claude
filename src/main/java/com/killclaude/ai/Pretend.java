package com.killclaude.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.PretendServer;
import com.killclaude.ai.model.Setup;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** The whole way to a model and back, with a server on this machine at the other end that costs nothing. For the playground, the robot and the tests. */
public final class Pretend {
    private Pretend() {}

    private static PretendServer server;
    private static PretendServer.Manner manner = PretendServer.Manner.NORMAL;
    private static Setup.Provider style = Setup.Provider.ANTHROPIC;

    /** Whoever asks for him gets a purse of play money. */
    public static ModelBrain brain() {
        return ModelBrain.pretend(address(), style(), Money.pretend());
    }

    /** Starts it if need be. */
    public static synchronized Address address() {
        try {
            if (server == null) {
                server = new PretendServer(Pretend::answer);
                server.counts = true;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.manner = manner;
        return server.address();
    }

    public static synchronized PretendServer.Manner manner() {
        return manner;
    }

    /** Counts at once. */
    public static synchronized void nextManner() {
        manner = PretendServer.Manner.values()[(manner.ordinal() + 1) % PretendServer.Manner.values().length];
        if (server != null) server.manner = manner;
    }

    public static synchronized Setup.Provider style() {
        return style;
    }

    public static synchronized void nextStyle() {
        style = style == Setup.Provider.ANTHROPIC ? Setup.Provider.OPENAI_STYLE : Setup.Provider.ANTHROPIC;
    }

    /** What it says: the first card on the list that fits, and lines that show what they are about. */
    static String answer(String page) {
        String[] lines = page.split("\n");
        boolean legal = false;
        String asker = "", moment = "";
        List<String[]> now = new ArrayList<>();
        for (String line : lines) {
            if (line.startsWith("SAID by ")) asker = line.substring("SAID by ".length()).split(",")[0];
            if (line.startsWith("NOW ")) moment = line.substring("NOW ".length());
            if (!line.startsWith("  ")) legal = line.equals("LEGAL");
            else if (legal && !line.contains("(not yet)")) now.add(line.strip().split(":")[0].split(" "));
        }
        JsonObject out = new JsonObject();
        if (!asker.isEmpty() || !moment.isEmpty()) {
            out.addProperty("line", moment.isEmpty() ? "I am only pretending, " + asker + ". But I heard you." : "Pretend I noticed: " + moment + ".");
            out.addProperty("face", "smug");
            out.addProperty("gesture", moment.contains("scratch") ? "cheer" : "");
            if (moment.isEmpty()) for (String field : new String[] {"card", "option", "who"}) out.addProperty(field, "");
            return out.toString();
        }
        out.addProperty("note", "Pretend to remember this.");
        JsonArray plays = new JsonArray();
        for (String[] choice : now) {
            Card card = Card.byId(choice[0]);
            if (card == null || choice.length < 3 || plays.size() >= Referee.PLAYS) continue;
            JsonObject play = new JsonObject();
            play.addProperty("opening", card.openings.stream().filter(o -> o != Opening.NOW).findFirst().orElseThrow().id());
            play.addProperty("card", choice[0]);
            play.addProperty("option", choice[1]);
            play.addProperty("who", choice[2]);
            play.addProperty("line", "A pretend card, for " + (choice[2].equals(Legal.ALL) ? "everybody" : choice[2]) + ".");
            plays.add(play);
        }
        out.add("plays", plays);
        return out.toString();
    }
}
