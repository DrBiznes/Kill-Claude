package com.killclaude;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Which build of the game this is. */
public final class Build {
    private Build() {}

    /** Version and commit, as Gradle's {@code buildName} wrote them: another one for every build that is handed out. */
    public static final String NAME = read();

    private static String read() {
        try (InputStream in = Build.class.getResourceAsStream("/killclaude_build.txt")) {
            String text = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
            return text.isEmpty() ? "unknown" : text;
        } catch (IOException e) {
            return "unknown";
        }
    }
}
