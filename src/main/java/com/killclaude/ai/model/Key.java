package com.killclaude.ai.model;

/** A secret. Only a connection may read it; everybody else gets its last four characters. */
public final class Key {
    private final String secret;

    Key(String secret) {
        this.secret = secret;
    }

    /** For the header of a request, and nothing else. */
    String secret() {
        return secret;
    }

    public String lastFour() {
        return secret.length() < 12 ? "****" : "…" + secret.substring(secret.length() - 4);
    }

    /** Takes it out of something a server said. */
    String scrub(String text) {
        return secret.isEmpty() ? text : text.replace(secret, "(key)");
    }

    @Override
    public String toString() {
        return "Key(hidden)";
    }
}
