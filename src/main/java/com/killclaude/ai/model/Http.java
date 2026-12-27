package com.killclaude.ai.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.net.ssl.SSLHandshakeException;
import org.jetbrains.annotations.Nullable;

/** Sends one piece of JSON and gets one back, on the client's own daemon threads. Never follows a redirect: the key would go along. */
final class Http {
    private Http() {}

    private static final int MOST_BYTES = 1 << 20;
    /** Without a {@code retry-after}. */
    private static final long PAUSE_MS = 700;

    /** @param retryAfter seconds, or -1 */
    record Reply(int status, double retryAfter, String body) {
        /** Null if it is no JSON object. */
        @Nullable JsonObject json() {
            try {
                JsonElement e = JsonParser.parseString(body);
                return e.isJsonObject() ? e.getAsJsonObject() : null;
            } catch (JsonParseException e) {
                return null;
            }
        }

        /** Too many, or a hiccup on their side. */
        boolean worthAnotherTry() {
            return status == 429 || status == 500 || status == 502 || status == 503 || status == 504 || status == 529;
        }
    }

    private static final class Clients {
        static final HttpClient AWAY = client().build();
        /** What is on this machine or in the home network isn't behind a proxy. */
        static final HttpClient HOME = client().proxy(HttpClient.Builder.NO_PROXY).build();

        private static HttpClient.Builder client() {
            return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5));
        }
    }

    static CompletableFuture<Reply> post(Address address, String path, Map<String, String> headers, JsonObject body, Duration within) {
        if (within.toMillis() <= 0) return CompletableFuture.failedFuture(new TimeoutException());
        URI to = address.at(path);
        HttpRequest.Builder request = HttpRequest.newBuilder(to).timeout(within).header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
        headers.forEach(request::header);
        CompletableFuture<HttpResponse<String>> call = (address.atHome() ? Clients.HOME : Clients.AWAY).sendAsync(request.build(), info -> new Capped());
        // The request's own limit ends with the headers. This one also covers a body that never stops.
        return call.copy().orTimeout(within.toMillis(), TimeUnit.MILLISECONDS).whenComplete((ok, e) -> {
            if (e != null) call.cancel(true);
        }).thenApply(r -> new Reply(r.statusCode(), seconds(r.headers().firstValue("retry-after").orElse("")), r.body()));
    }

    /** Sends it, and once more if the server asks for that and there is time left. */
    static CompletableFuture<Reply> postTwice(Address address, String path, Map<String, String> headers, JsonObject body, long until) {
        return post(address, path, headers, body, left(until)).thenCompose(reply -> {
            long wait = reply.retryAfter() < 0 ? PAUSE_MS : (long) (reply.retryAfter() * 1000);
            // Less than two seconds isn't worth asking for.
            if (!reply.worthAnotherTry() || wait + 2000 > left(until).toMillis()) return CompletableFuture.completedFuture(reply);
            Supplier<CompletableFuture<Reply>> again = () -> post(address, path, headers, body, left(until));
            return CompletableFuture.supplyAsync(again, CompletableFuture.delayedExecutor(wait, TimeUnit.MILLISECONDS)).thenCompose(Function.identity());
        });
    }

    static Duration left(long until) {
        return Duration.ofNanos(until - System.nanoTime());
    }

    private static double seconds(String header) {
        try {
            return Math.max(0, Double.parseDouble(header));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** What went wrong before there was an answer. */
    static Model.Answer failure(Throwable e, @Nullable Key key) {
        while (e instanceof CompletionException && e.getCause() != null) e = e.getCause();
        if (e instanceof HttpConnectTimeoutException || e instanceof ConnectException || e instanceof SSLHandshakeException) {
            return Model.Answer.failed(Model.Problem.UNREACHABLE, null, false, e.getClass().getSimpleName());
        }
        // From here on the server may have done the work, so it counts.
        if (e instanceof TimeoutException || e instanceof HttpTimeoutException) return Model.Answer.failed(Model.Problem.SLOW, null, true, "");
        String said = e instanceof IOException ? String.valueOf(e.getMessage()) : e.toString();
        return Model.Answer.failed(Model.Problem.UNREACHABLE, null, true, clean(said, key));
    }

    /** What a server said, short enough for a line and without the key. */
    static String clean(String text, @Nullable Key key) {
        String s = (key == null ? text : key.scrub(text)).replaceAll("[\\p{C}\\s\u00a7]+", " ").strip();
        return s.length() > 200 ? s.substring(0, 200) : s;
    }

    /** The {@code message} of an error, which both kinds of API have in the same place. */
    static String message(Reply reply) {
        JsonObject json = reply.json();
        JsonElement error = json == null ? null : json.get("error");
        if (error != null && error.isJsonObject() && error.getAsJsonObject().get("message") instanceof JsonElement m && m.isJsonPrimitive()) return m.getAsString();
        return error != null && error.isJsonPrimitive() ? error.getAsString() : "";
    }

    static long number(@Nullable JsonObject from, String name) {
        JsonElement e = from == null ? null : from.get(name);
        try {
            return e == null || !e.isJsonPrimitive() ? 0 : Math.max(0, e.getAsLong());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    static String string(@Nullable JsonObject from, String name) {
        JsonElement e = from == null ? null : from.get(name);
        return e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    static @Nullable JsonObject object(@Nullable JsonObject from, String name) {
        return from != null && from.get(name) instanceof JsonObject o ? o : null;
    }

    /** A body as text, given up on when it is longer than any answer of ours. */
    private static final class Capped implements HttpResponse.BodySubscriber<String> {
        private final CompletableFuture<String> done = new CompletableFuture<>();
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private Flow.Subscription from;

        @Override
        public CompletionStage<String> getBody() {
            return done;
        }

        @Override
        public void onSubscribe(Flow.Subscription subscription) {
            from = subscription;
            from.request(Long.MAX_VALUE);
        }

        @Override
        public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer b : buffers) {
                if (bytes.size() + b.remaining() > MOST_BYTES) {
                    from.cancel();
                    done.completeExceptionally(new IOException("the answer is too long"));
                    return;
                }
                byte[] part = new byte[b.remaining()];
                b.get(part);
                bytes.writeBytes(part);
            }
        }

        @Override
        public void onError(Throwable e) {
            done.completeExceptionally(e);
        }

        @Override
        public void onComplete() {
            done.complete(bytes.toString(StandardCharsets.UTF_8));
        }
    }
}
