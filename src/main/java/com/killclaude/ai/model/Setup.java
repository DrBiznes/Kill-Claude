package com.killclaude.ai.model;

import org.jetbrains.annotations.Nullable;

/** What the host chose on the Claude page. */
public final class Setup {
    public enum Provider { ANTHROPIC, OPENAI_STYLE }

    /** Anthropic's models, by what they cost. The estimates are for one layer (docs/AI_DIRECTOR.md §8) and not measured. */
    public enum Choice {
        CHEAP(Prices.HAIKU, Prices.HAIKU, "0.02"), NORMAL(Prices.SONNET, Prices.HAIKU, "0.21"), BETTER(Prices.OPUS, Prices.HAIKU, "0.41");

        public final String plan, talk, layer;

        Choice(String plan, String talk, String layer) {
            this.plan = plan;
            this.talk = talk;
            this.layer = layer;
        }
    }

    private static final String FILE = "claude.json";

    public boolean on;
    public Provider provider = Provider.ANTHROPIC;
    public Choice choice = Choice.NORMAL;
    /** Only for the other style. */
    public String address = "", planModel = "", talkModel = "";
    /** Dollars per million tokens for a model we have no price for, or null. */
    public @Nullable Double priceIn, priceOut;
    public double capRun = 1, capMonth = 10;
    /** Claude has offered to show the host his study (docs/HUB.md §10), and got an answer. He asks once. */
    public boolean asked;

    private static @Nullable Setup now;

    public static synchronized Setup get() {
        if (now == null) {
            now = HomeFiles.read(FILE, Setup.class);
            if (now == null) now = new Setup();
            // A file somebody has edited.
            if (now.provider == null) now.provider = Provider.ANTHROPIC;
            if (now.choice == null) now.choice = Choice.NORMAL;
            if (now.address == null) now.address = "";
            if (now.planModel == null) now.planModel = "";
            if (now.talkModel == null) now.talkModel = "";
            now.capRun = cap(now.capRun, 1);
            now.capMonth = cap(now.capMonth, 10);
        }
        return now;
    }

    /** For the pretend server: nobody's choices, and never saved. */
    public static Setup pretend(Provider style) {
        Setup out = new Setup();
        out.provider = style;
        out.planModel = "pretend-large";
        out.talkModel = "pretend-small";
        out.priceIn = 1.0;
        out.priceOut = 5.0;
        return out;
    }

    /** A connection to the pretend server, with a key that is none. */
    public static Model pretend(Address address, Provider style) {
        Key key = new Key(PretendServer.KEY);
        return style == Provider.ANTHROPIC ? new ClaudeApi(address, key) : new OpenAiStyleApi(address, key);
    }

    /** As it is now. A run keeps the choices it began with. */
    public synchronized Setup copy() {
        com.google.gson.Gson gson = new com.google.gson.Gson();
        return gson.fromJson(gson.toJson(this), Setup.class);
    }

    private static double cap(double typed, double otherwise) {
        return typed >= 0 && typed <= 10_000 ? typed : otherwise;
    }

    public synchronized boolean save() {
        return HomeFiles.write(FILE, this);
    }

    public String planModel() {
        return provider == Provider.ANTHROPIC ? choice.plan : planModel.strip();
    }

    public String talkModel() {
        if (provider == Provider.ANTHROPIC) return choice.talk;
        return talkModel.isBlank() ? planModel.strip() : talkModel.strip();
    }

    /** Null if what was typed is no use. */
    public @Nullable Address where() {
        return provider == Provider.ANTHROPIC ? Address.ANTHROPIC : Address.of(address);
    }

    /** Whether there is enough here to ask anything. A server on this machine may need no key. */
    public boolean complete() {
        Address where = where();
        return where != null && !planModel().isEmpty() && (Keys.of(where) != null || where.atHome());
    }

    /** The connection these choices lead to. Only if {@link #complete}. */
    public Model connect() {
        Address where = where();
        Key key = Keys.of(where);
        return provider == Provider.ANTHROPIC ? new ClaudeApi(where, key) : new OpenAiStyleApi(where, key);
    }

    public Prices.Price price(String model) {
        Address where = where();
        if (provider == Provider.ANTHROPIC) return Prices.of(model);
        if (where != null && where.thisMachine()) return Prices.FREE;
        return priceIn == null || priceOut == null ? Prices.UNKNOWN : new Prices.Price(priceIn, priceOut, priceIn, priceIn);
    }
}
