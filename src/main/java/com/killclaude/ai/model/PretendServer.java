package com.killclaude.ai.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.function.UnaryOperator;
import org.jetbrains.annotations.Nullable;

/**
 * Stands in for the real thing on this machine, free, speaking both kinds of API. It answers with something legal, or goes wrong in one of the
 * ways the real ones do (docs/dev/DIRECTOR_HARNESS.md §5).
 */
public final class PretendServer implements AutoCloseable {
    /** Marked, so that a test can look for it where no key belongs. */
    public static final String KEY = "sk-pretend-MARKED-0123456789";

    public enum Manner {
        NORMAL, CHATTY, NO_JSON, NO_USAGE, SLOW, WRONG_KEY, NO_MONEY, LIMIT_ONCE, OVERLOADED, DECLINES, CUT_OFF, WRONG_SHAPE, REDIRECTS, ENDLESS,
        /** Knows neither a schema nor {@code max_completion_tokens}, as older servers of the other style. */
        OLD
    }

    /** Tokens for each letter, from what james's first runs with the real one were billed (docs/AI_DIRECTOR.md §8). */
    private static final double LETTERS = 4;
    /** Shorter beginnings aren't cached by the real one. */
    private static final int CACHED = 1024;

    public volatile Manner manner = Manner.NORMAL;
    /** Reports about as many tokens as the real one would, instead of the same round numbers every time. */
    public volatile boolean counts;
    private final java.util.Set<String> cache = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Bodies it got, newest last. */
    public final List<JsonObject> got = java.util.Collections.synchronizedList(new ArrayList<>());
    private final HttpServer server;
    private final UnaryOperator<String> brain;
    private int calls;

    /** @param brain turns a page into the text of an answer */
    public PretendServer(UnaryOperator<String> brain) throws IOException {
        this.brain = brain;
        // Not getLoopbackAddress(): NeoForge lets the system pick, and where that is ::1, nobody would answer at 127.0.0.1.
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 0);
        server.setExecutor(Executors.newCachedThreadPool(work -> {
            Thread thread = new Thread(work, "pretend claude");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/", this::handle);
        server.start();
    }

    public Address address() {
        return new Address(URI.create("http://127.0.0.1:" + server.getAddress().getPort()));
    }

    private void handle(HttpExchange x) throws IOException {
        try (x) {
            boolean anthropic = x.getRequestURI().getPath().equals("/v1/messages");
            JsonObject body = JsonParser.parseString(new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            got.add(body);
            calls++;
            String key = anthropic ? x.getRequestHeaders().getFirst("x-api-key") : String.valueOf(x.getRequestHeaders().getFirst("authorization")).replace("Bearer ", "");
            // A server that is careless enough to repeat the key.
            if (!KEY.equals(key) || manner == Manner.WRONG_KEY) {
                error(x, 401, "authentication_error", "invalid key: " + key);
                return;
            }
            String complaint = anthropic ? wrong(body) : null;
            if (complaint != null) {
                error(x, 400, "invalid_request_error", complaint);
                return;
            }
            switch (manner) {
                case NO_MONEY -> error(x, 400, "invalid_request_error", "Your credit balance is too low to access the API.");
                case OVERLOADED -> error(x, 529, "overloaded_error", "Overloaded");
                case REDIRECTS -> {
                    x.getResponseHeaders().set("location", "/elsewhere");
                    send(x, 307, "");
                }
                case SLOW -> {
                    try {
                        Thread.sleep(30_000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    send(x, 200, "{}");
                }
                case ENDLESS -> {
                    x.sendResponseHeaders(200, 0);
                    byte[] spaces = " ".repeat(8192).getBytes(StandardCharsets.UTF_8);
                    for (int i = 0; i < 1000; i++) x.getResponseBody().write(spaces);
                }
                case LIMIT_ONCE -> {
                    if (calls % 2 == 1) {
                        x.getResponseHeaders().set("retry-after", "1");
                        error(x, 429, "rate_limit_error", "Slow down");
                    } else answer(x, anthropic, body);
                }
                case OLD -> {
                    if (body.has("max_completion_tokens")) error(x, 400, "invalid_request_error", "Unknown parameter: max_completion_tokens");
                    else if (body.has("response_format")) error(x, 400, "invalid_request_error", "Bad request");
                    else answer(x, anthropic, body);
                }
                default -> answer(x, anthropic, body);
            }
        }
    }

    /** What the real API would have refused. */
    private static @Nullable String wrong(JsonObject body) {
        for (String no : new String[] {"temperature", "top_p", "top_k"}) if (body.has(no)) return no + " is not supported";
        if (!body.has("model") || !body.has("max_tokens") || !body.has("messages")) return "a field is missing";
        if (body.has("thinking") && !body.get("model").getAsString().startsWith("claude-haiku-")) return "thinking can't be disabled on this model";
        return null;
    }

    private void answer(HttpExchange x, boolean anthropic, JsonObject body) throws IOException {
        String page = body.getAsJsonArray("messages").get(body.getAsJsonArray("messages").size() - 1).getAsJsonObject().get("content").getAsString();
        String text = switch (manner) {
            case CHATTY -> "<think>Maybe {\"line\": \"no\"}?</think>Sure! Here you go:\n```json\n" + brain.apply(page) + "\n```\nHope that helps {really}.";
            case NO_JSON -> "I would rather talk about {sheep}.";
            default -> brain.apply(page);
        };
        String stop = switch (manner) {
            case DECLINES -> anthropic ? "refusal" : "content_filter";
            case CUT_OFF -> anthropic ? "max_tokens" : "length";
            case WRONG_SHAPE -> anthropic ? "schema_enforcement_failed" : "content_filter";
            default -> anthropic ? "end_turn" : "stop";
        };
        JsonObject out = new JsonObject(), usage = new JsonObject();
        long in = 1000, read = 5000, write = 0, wrote = 100;
        if (counts) {
            String start = anthropic ? body.getAsJsonArray("system").get(0).getAsJsonObject().get("text").getAsString() : "";
            long all = tokens(body.toString()), fixed = tokens(start);
            boolean kept = fixed >= CACHED, first = kept && cache.add(body.get("model") + start);
            in = kept ? all - fixed : all;
            read = kept && !first ? fixed : 0;
            write = first ? fixed : 0;
            // The larger models think first.
            wrote = tokens(text) + (body.has("thinking") ? 0 : 150);
        }
        usage.addProperty(anthropic ? "input_tokens" : "prompt_tokens", in);
        usage.addProperty(anthropic ? "output_tokens" : "completion_tokens", wrote);
        if (anthropic) {
            usage.addProperty("cache_read_input_tokens", read);
            usage.addProperty("cache_creation_input_tokens", write);
            JsonArray content = new JsonArray();
            JsonObject thinking = new JsonObject(), block = new JsonObject();
            thinking.addProperty("type", "thinking");
            thinking.addProperty("thinking", "");
            content.add(thinking);
            block.addProperty("type", "text");
            block.addProperty("text", text);
            content.add(block);
            out.add("content", content);
            out.addProperty("stop_reason", stop);
        } else {
            JsonObject message = new JsonObject(), choice = new JsonObject();
            message.addProperty("role", "assistant");
            message.addProperty("content", text);
            choice.add("message", message);
            choice.addProperty("finish_reason", stop);
            JsonArray choices = new JsonArray();
            choices.add(choice);
            out.add("choices", choices);
        }
        if (manner != Manner.NO_USAGE) out.add("usage", usage);
        send(x, 200, out.toString());
    }

    private static long tokens(String text) {
        return Math.round(text.length() / LETTERS);
    }

    private static void error(HttpExchange x, int status, String type, String message) throws IOException {
        JsonObject error = new JsonObject(), out = new JsonObject();
        error.addProperty("type", type);
        error.addProperty("message", message);
        out.addProperty("type", "error");
        out.add("error", error);
        send(x, status, out.toString());
    }

    private static void send(HttpExchange x, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("content-type", "application/json");
        x.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) x.getResponseBody().write(bytes);
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
