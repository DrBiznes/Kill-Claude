package com.killclaude.ai.model;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

/** Where a model is. A key goes over {@code https}, or stays on this machine or in the home network. */
public record Address(URI uri) {
    public static final Address ANTHROPIC = new Address(URI.create("https://api.anthropic.com"));
    private static final Pattern BYTES = Pattern.compile("(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})");

    /** @return null if this is no address we would send a key to */
    public static @Nullable Address of(String typed) {
        String s = typed.strip();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.endsWith("/chat/completions")) s = s.substring(0, s.length() - "/chat/completions".length());
        try {
            URI uri = new URI(s);
            if (uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) return null;
            Address address = new Address(uri);
            String scheme = String.valueOf(uri.getScheme()).toLowerCase(Locale.ROOT);
            return scheme.equals("https") || scheme.equals("http") && address.atHome() ? address : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private String host() {
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return host.startsWith("[") ? host.substring(1, host.length() - 1) : host;
    }

    public boolean thisMachine() {
        String host = host();
        return host.equals("localhost") || host.equals("::1") || host.startsWith("127.") && BYTES.matcher(host).matches();
    }

    /** This machine or the home network. Only by number: a name could lead anywhere. */
    public boolean atHome() {
        if (thisMachine()) return true;
        var m = BYTES.matcher(host());
        if (!m.matches()) return false;
        int a = Integer.parseInt(m.group(1)), b = Integer.parseInt(m.group(2));
        return a == 10 || a == 192 && b == 168 || a == 172 && b >= 16 && b <= 31;
    }

    /** What its key is kept under: the server, whatever the path. */
    String server() {
        return uri.getScheme().toLowerCase(Locale.ROOT) + "://" + uri.getHost().toLowerCase(Locale.ROOT) + (uri.getPort() < 0 ? "" : ":" + uri.getPort());
    }

    URI at(String path) {
        return URI.create(uri + path);
    }

    @Override
    public String toString() {
        return uri.toString();
    }
}
