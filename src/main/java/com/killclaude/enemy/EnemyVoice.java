package com.killclaude.enemy;

import com.killclaude.sound.KcSounds;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** What an enemy sounds like when it is hit and when it breaks: like what it is made of (docs/SOUND.md §4). A new one needs a line in {@link #OF}. */
public enum EnemyVoice {
    CRYSTAL(KcSounds.CRYSTAL_HURT, KcSounds.CRYSTAL_DEATH), SCREEN(KcSounds.SCREEN_HURT, KcSounds.SCREEN_DEATH), METAL(KcSounds.METAL_HURT, KcSounds.METAL_DEATH),
    WOOD(KcSounds.WOOD_HURT, KcSounds.WOOD_DEATH), CLOTH(KcSounds.CLOTH_HURT, KcSounds.CLOTH_DEATH), SAND(KcSounds.SAND_HURT, KcSounds.SAND_DEATH), ICE(KcSounds.ICE_HURT, KcSounds.ICE_DEATH);

    private static final Map<String, EnemyVoice> OF = Map.ofEntries(
            Map.entry("token", CRYSTAL), Map.entry("cursor", CRYSTAL), Map.entry("ping", CRYSTAL), Map.entry("race_condition", CRYSTAL),
            Map.entry("pop_up", SCREEN), Map.entry("captcha", SCREEN), Map.entry("broadcaster", SCREEN),
            Map.entry("spinner", METAL), Map.entry("scraper", METAL), Map.entry("linter", METAL), Map.entry("speculator", METAL), Map.entry("daemon", METAL),
            Map.entry("legacy", METAL), Map.entry("guardrail", METAL), Map.entry("drift", METAL),
            Map.entry("uploader", WOOD), Map.entry("fork", WOOD), Map.entry("fork_half", WOOD), Map.entry("evictor", WOOD), Map.entry("outliner", WOOD), Map.entry("deadlock", WOOD),
            // Claude made it.
            Map.entry("keeper", WOOD), Map.entry("sprout", CLOTH),
            Map.entry("kite", CLOTH), Map.entry("crawler", CLOTH), Map.entry("digger", SAND), Map.entry("bucket", SAND), Map.entry("cold_start", ICE), Map.entry("yeti", CLOTH));

    private final Holder<SoundEvent> hurt, death;

    EnemyVoice(Holder<SoundEvent> hurt, Holder<SoundEvent> death) {
        this.hurt = hurt;
        this.death = death;
    }

    /** @param id the entity's. Bosses are sheet metal, like everything the renovation built */
    public static EnemyVoice of(String id) {
        return OF.getOrDefault(id, METAL);
    }

    public static boolean has(String id) {
        return OF.containsKey(id);
    }

    public SoundEvent hurt() {
        return hurt.value();
    }

    public SoundEvent death() {
        return death.value();
    }
}
