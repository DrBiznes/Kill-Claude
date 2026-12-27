package com.killclaude.ai.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.Nullable;

/** Anthropic's Messages API. No sampling parameters: it refuses them. */
public final class ClaudeApi implements Model {
    private static final String VERSION = "2026-10-21";

    private final Address address;
    private final @Nullable Key key;

    ClaudeApi(Address address, @Nullable Key key) {
        this.address = address;
        this.key = key;
    }

    @Override
    public CompletableFuture<Answer> send(Request r) {
        long until = System.nanoTime() + r.within().toNanos();
        Map<String, String> headers = new HashMap<>(Map.of("anthropic-version", VERSION));
        if (key != null) headers.put("x-api-key", key.secret());
        return Http.postTwice(address, "/v1/messages", headers, body(r), until).thenApply(this::read).exceptionally(e -> Http.failure(e, key));
    }

    private static JsonObject body(Request r) {
        JsonObject body = new JsonObject();
        body.addProperty("model", r.model());
        body.addProperty("max_tokens", r.most());
        JsonArray system = new JsonArray();
        JsonObject fixed = text(r.fixed());
        // Plans can be more than five minutes apart, so the longer of the two lives.
        JsonObject cache = new JsonObject();
        cache.addProperty("type", "ephemeral");
        cache.addProperty("ttl", "1h");
        fixed.add("cache_control", cache);
        system.add(fixed);
        // After the cached part, because it changes from answer to answer on layer 3.
        if (!r.persona().isEmpty()) system.add(text(r.persona()));
        body.add("system", system);
        JsonObject turn = new JsonObject();
        turn.addProperty("role", "user");
        turn.addProperty("content", r.fresh());
        JsonArray messages = new JsonArray();
        messages.add(turn);
        body.add("messages", messages);
        JsonObject format = new JsonObject();
        format.addProperty("type", "json_schema");
        format.add("schema", r.schema());
        JsonObject output = new JsonObject();
        output.addProperty("effort", "low");
        output.add("format", format);
        body.add("output_config", output);
        // The larger models always think and refuse to be told not to.
        if (r.quick() && r.model().startsWith("claude-haiku-")) {
            JsonObject thinking = new JsonObject();
            thinking.addProperty("type", "disabled");
            body.add("thinking", thinking);
        }
        return body;
    }

    private static JsonObject text(String text) {
        JsonObject block = new JsonObject();
        block.addProperty("type", "text");
        block.addProperty("text", text);
        return block;
    }

    private Answer read(Http.Reply reply) {
        String said = Http.clean(Http.message(reply), key);
        if (reply.status() != 200) return Answer.failed(problem(reply, said), null, false, reply.status() + " " + said);
        JsonObject json = reply.json();
        if (json == null) return Answer.failed(Problem.NONSENSE, null, true, "no JSON");
        JsonObject u = Http.object(json, "usage");
        Usage usage = u == null ? null : new Usage(Http.number(u, "input_tokens"), Http.number(u, "cache_read_input_tokens"), Http.number(u, "cache_creation_input_tokens"),
                Http.number(u, "output_tokens"));
        // These arrive as a success.
        String stop = Http.string(json, "stop_reason");
        switch (stop) {
            case "refusal" -> {
                return Answer.failed(Problem.DECLINED, usage, true, stop);
            }
            case "max_tokens", "schema_enforcement_failed", "model_context_window_exceeded" -> {
                return Answer.failed(Problem.CUT_OFF, usage, true, stop);
            }
            default -> {}
        }
        // A thinking block can come first.
        String text = null;
        if (json.get("content") instanceof JsonArray blocks) {
            for (JsonElement e : blocks) if (e instanceof JsonObject block && Http.string(block, "type").equals("text")) text = Http.string(block, "text");
        }
        return text == null || text.isBlank() ? Answer.failed(Problem.NONSENSE, usage, true, "no text") : Answer.of(text, usage);
    }

    private static Problem problem(Http.Reply reply, String said) {
        String words = said.toLowerCase(Locale.ROOT);
        return switch (reply.status()) {
            case 401, 403 -> Problem.KEY;
            case 402 -> Problem.BILL;
            case 429 -> Problem.LIMIT;
            // An empty account and the owner's own limit both come as a plain 400.
            case 400 -> words.contains("credit balance") || words.contains("usage limit") || words.contains("spend") ? Problem.BILL : Problem.REFUSED;
            default -> reply.status() >= 500 ? Problem.OVERLOADED : Problem.REFUSED;
        };
    }

    @Override
    public String toString() {
        return "ClaudeApi(" + address + ")";
    }
}
