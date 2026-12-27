package com.killclaude.ai;

import com.google.gson.JsonObject;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Model;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Prices;
import com.killclaude.ai.model.Setup;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

/** A real model thinks for him. The only {@link Brain} that costs money. A failed answer carries a {@link Model.Failed}. */
public final class ModelBrain implements Brain {
    /** A little less than {@link Director} waits, so that a slow answer is still counted. */
    private static final Duration PLAN = Duration.ofSeconds(19), TALK = Duration.ofMillis(7500);
    /** About twice what a good answer needs: the larger models think first, and that counts. */
    private static final int PLAN_MOST = 4000, TALK_MOST = 1200;

    private final Model model;
    private final String planModel, talkModel;
    private final Function<String, Prices.Price> prices;
    private final Setup setup;
    public final Money money;

    private ModelBrain(Model model, Setup setup, Money money) {
        this.model = model;
        this.planModel = setup.planModel();
        this.talkModel = setup.talkModel();
        this.prices = setup::price;
        this.setup = setup;
        this.money = money;
    }

    /** With the host's own choices, key and money. Only if they are {@link Setup#complete}. */
    public static ModelBrain host() {
        Setup setup = Setup.get().copy();
        return new ModelBrain(setup.connect(), setup, Money.host());
    }

    /** With a server that only pretends, and play money. */
    public static ModelBrain pretend(Address address, Setup.Provider style, Money money) {
        Setup setup = Setup.pretend(style);
        return new ModelBrain(Setup.pretend(address, style), setup, money);
    }

    /** Whom the pages go to, in words for the players. */
    public String provider() {
        return setup.provider == Setup.Provider.ANTHROPIC ? "Anthropic" : setup.address.strip();
    }

    @Override
    public String name() {
        return planModel.equals(talkModel) ? planModel : planModel + " and " + talkModel;
    }

    @Override
    public CompletableFuture<Decision> decide(Situation situation, Ask ask) {
        boolean plan = ask.isPlan();
        String persona = "WHO YOU ARE\n" + Act.of(situation.layer()).persona(situation.voice());
        return send(new Model.Request(plan ? planModel : talkModel, Instructions.fixed(plan), persona, situation.page(ask), plan ? Instructions.PLAN_SCHEMA : Instructions.TALK_SCHEMA,
                plan ? PLAN_MOST : TALK_MOST, !plan, plan ? PLAN : TALK)).thenApply(answer -> {
            if (answer.problem() != null) throw new CompletionException(new Model.Failed(answer.problem(), answer.detail()));
            Decision decision = Answers.read(answer.text(), ask);
            if (decision == null) throw new CompletionException(new Model.Failed(Model.Problem.NONSENSE, "no answer in it"));
            return decision;
        });
    }

    private CompletableFuture<Model.Answer> send(Model.Request request) {
        return money.ask(model, request, prices.apply(request.model()), setup.capRun, setup.capMonth);
    }

    /**
     * For the Test button: he answers a made-up player, and if another model makes the plans, that one says a word too.
     * Usually costs less than a cent with Anthropic's models.
     */
    public CompletableFuture<String> test() {
        Situation example = Directors.example(1, 1, Act.Voice.CLAUDE);
        Ask ask = new Ask("P1", "Claude, are you there?");
        CompletableFuture<String> line = decide(example, ask).thenApply(raw -> {
            Referee.Checked checked = Referee.check(raw, example, ask);
            if (checked.decision().reply() == null) throw new CompletionException(new Model.Failed(Model.Problem.NONSENSE, String.join(", ", checked.dropped())));
            return example.named(checked.decision().reply().text());
        });
        if (planModel.equals(talkModel)) return line;
        JsonObject schema = Instructions.TALK_SCHEMA;
        return line.thenCompose(said -> send(new Model.Request(planModel, "Answer with one JSON object. Put the word ready in line and leave the rest empty.", "", "Are you there?",
                schema, 1000, false, PLAN)).thenApply(answer -> {
            if (answer.problem() != null) throw new CompletionException(new Model.Failed(answer.problem(), planModel + ": " + answer.detail()));
            return said;
        }));
    }

    /** The reason behind a failed answer. */
    public static Model.Problem problem(Throwable e) {
        while (e instanceof CompletionException && e.getCause() != null) e = e.getCause();
        return e instanceof Model.Failed failed ? failed.problem : Model.Problem.NONSENSE;
    }
}
