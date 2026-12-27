package com.killclaude.ai;

import java.util.concurrent.CompletableFuture;

/** Whoever makes the choices. The only part that differs between Claude, the stand-in and the test brains. */
public interface Brain {
    String name();

    /** Called on the server thread and must return at once. The answer may come on any thread, late, or never. */
    CompletableFuture<Decision> decide(Situation situation, Ask ask);
}
