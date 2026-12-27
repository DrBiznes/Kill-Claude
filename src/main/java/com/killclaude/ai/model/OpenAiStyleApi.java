package com.killclaude.ai.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /chat/completions}, which many companies and local servers speak, each a little differently. Asks for the most first, and asks
 * for less when the server won't have it.
 */
public final class OpenAiStyleApi implements Model {
    private enum Format { SCHEMA, JSON, PLAIN }

    /** @param newer whether the limit is called {@code max_completion_tokens}, as OpenAI's newer models insist, or {@code max_tokens} */
    private record Manners(Format format, boolean newer) {}

    /** What a server and model turned out to accept, until the game is closed. */
    private static final Map<String, Manners> KNOWN = new ConcurrentHashMap<>();
    private static final int TRIES = 5;

    private final Address address;
    private final @Nullable Key key;

    OpenAiStyleApi(Address address, @Nullable Key key) {
        this.address = address;
        this.key = key;
    }

    @Override
    public CompletableFuture<Answer> send(Request r) {
        long until = System.nanoTime() + r.within().toNanos();
        Manners first = KNOWN.getOrDefault(address + " " + r.model(), new Manners(Format.SCHEMA, true));
        return attempt(r, first, until, 1).exceptionally(e -> Http.failure(e, key));
    }

    private CompletableFuture<Answer> attempt(Request r, Manners manners, long until, int n) {
        Map<String, String> headers = new HashMap<>();
        if (key != null) headers.put("authorization", "Bearer " + key.secret());
        return Http.postTwice(address, "/chat/completions", headers, body(r, manners), until).thenCompose(reply -> {
            if ((reply.status() == 400 || reply.status() == 422) && n < TRIES) {
                Manners less = less(manners, Http.message(reply).isEmpty() ? reply.body() : Http.message(reply));
                if (less != null) return attempt(r, less, until, n + 1);
            }
            if (reply.status() == 200) KNOWN.put(address + " " + r.model(), manners);
            return CompletableFuture.completedFuture(read(reply));
        });
    }

    /** What to try next, or null if it isn't about our manners. */
    private static @Nullable Manners less(Manners m, String said) {
        String words = said.toLowerCase(Locale.ROOT);
        if (m.newer() && words.contains("max_completion_tokens")) return new Manners(m.format(), false);
        if (words.contains("context length") || words.contains("credit") || words.contains("api key") || words.contains("model_not_found")) return null;
        return switch (m.format()) {
            case SCHEMA -> new Manners(Format.JSON, m.newer());
            case JSON -> new Manners(Format.PLAIN, m.newer());
            // Some only say "bad request": the name of the limit is the last thing left.
            case PLAIN -> m.newer() ? new Manners(Format.PLAIN, false) : null;
        };
    }

    private static JsonObject body(Request r, Manners manners) {
        JsonObject body = new JsonObject();
        body.addProperty("model", r.model());
        body.addProperty(manners.newer() ? "max_completion_tokens" : "max_tokens", r.most());
        JsonArray messages = new JsonArray();
        // Nobody but the first server promises a shape, so it is always written down as well.
        messages.add(message("system", r.fixed() + "\n\nAnswer with one JSON object and nothing else. It must fit this JSON schema:\n" + r.schema() + "\n\n" + r.persona()));
        messages.add(message("user", r.fresh()));
        body.add("messages", messages);
        if (manners.format() != Format.PLAIN) {
            JsonObject format = new JsonObject();
            if (manners.format() == Format.SCHEMA) {
                JsonObject schema = new JsonObject();
                schema.addProperty("name", "answer");
                schema.addProperty("strict", true);
                schema.add("schema", r.schema());
                format.addProperty("type", "json_schema");
                format.add("json_schema", schema);
            } else {
                format.addProperty("type", "json_object");
            }
            body.add("response_format", format);
        }
        return body;
    }

    private static JsonObject message(String role, String text) {
        JsonObject out = new JsonObject();
        out.addProperty("role", role);
        out.addProperty("content", text);
        return out;
    }

    private Answer read(Http.Reply reply) {
        String said = Http.clean(Http.message(reply), key);
        if (reply.status() != 200) return Answer.failed(problem(reply, said), null, false, reply.status() + " " + said);
        JsonObject json = reply.json();
        if (json == null) return Answer.failed(Problem.NONSENSE, null, true, "no JSON");
        JsonObject u = Http.object(json, "usage");
        long in = Http.number(u, "prompt_tokens"), out = Http.number(u, "completion_tokens");
        // All at the full price: what their caches cost differs from place to place.
        Usage usage = in + out == 0 ? null : new Usage(in, 0, 0, out);
        JsonObject choice = json.get("choices") instanceof JsonArray choices && !choices.isEmpty() && choices.get(0) instanceof JsonObject c ? c : null;
        String stop = Http.string(choice, "finish_reason");
        if (stop.equals("length")) return Answer.failed(Problem.CUT_OFF, usage, true, stop);
        JsonObject message = Http.object(choice, "message");
        if (stop.equals("content_filter") || !Http.string(message, "refusal").isEmpty()) return Answer.failed(Problem.DECLINED, usage, true, stop);
        String text = Http.string(message, "content");
        return text.isBlank() ? Answer.failed(Problem.NONSENSE, usage, true, "no text") : Answer.of(text, usage);
    }

    private static Problem problem(Http.Reply reply, String said) {
        String words = said.toLowerCase(Locale.ROOT);
        return switch (reply.status()) {
            case 401, 403 -> Problem.KEY;
            case 402 -> Problem.BILL;
            // OpenAI says "too many requests" to an account without money too.
            case 429 -> words.contains("quota") || words.contains("billing") ? Problem.BILL : Problem.LIMIT;
            case 400 -> words.contains("credit") || words.contains("billing") ? Problem.BILL : Problem.REFUSED;
            default -> reply.status() >= 500 ? Problem.OVERLOADED : Problem.REFUSED;
        };
    }

    @Override
    public String toString() {
        return "OpenAiStyleApi(" + address + ")";
    }
}
