package com.killclaude.ranch.life;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/** What they say, numbered from 1 in the language files, so that another line is only another line there. */
final class Lines {
    private Lines() {}

    static @Nullable Component any(String base, RandomSource random) {
        int n = 0;
        while (Language.getInstance().has(base + (n + 1))) n++;
        return n == 0 ? null : Component.translatable(base + (1 + random.nextInt(n)));
    }
}
