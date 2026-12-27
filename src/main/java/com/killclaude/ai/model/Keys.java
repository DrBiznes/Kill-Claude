package com.killclaude.ai.model;

import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** The host's keys, one for each server. A key is only ever handed out for the server it was typed in for. */
public final class Keys {
    private Keys() {}

    private static final String FILE = "keys.json", VARIABLE = "ANTHROPIC_API_KEY";

    private static final class Stored {
        Map<String, String> keys = new HashMap<>();
    }

    private static @Nullable Stored stored;

    private static Stored stored() {
        if (stored == null) {
            stored = HomeFiles.read(FILE, Stored.class);
            if (stored == null) stored = new Stored();
            if (stored.keys == null) stored.keys = new HashMap<>();
        }
        return stored;
    }

    public static synchronized @Nullable Key of(Address address) {
        String typed = stored().keys.get(address.server());
        if (typed != null && !typed.isBlank()) return new Key(typed);
        return fromComputer(address) ? new Key(System.getenv(VARIABLE).strip()) : null;
    }

    /** Whether the key in use comes from this machine's environment, not from the page. */
    public static synchronized boolean fromComputer(Address address) {
        String there = System.getenv(VARIABLE);
        return address.equals(Address.ANTHROPIC) && !HomeFiles.testing() && there != null && !there.isBlank() && !stored().keys.containsKey(address.server());
    }

    /** @param typed empty to forget it */
    public static synchronized boolean set(Address address, String typed) {
        // A header can't hold anything else, and a copied key likes to bring a line break along.
        String key = typed.replaceAll("[^\\x21-\\x7e]", "");
        if (key.isEmpty()) stored().keys.remove(address.server());
        else stored().keys.put(address.server(), key);
        return HomeFiles.write(FILE, stored());
    }
}
