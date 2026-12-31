package com.killclaude.rooms.content.parked.ending;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.killclaude.KcIds;
import com.killclaude.rooms.level.LiveSite;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Grok out loud: lines recorded ahead by {@code art/voice/grok.py} from the texts under {@code killclaude.ending.*}. One at a time,
 * and a new one stops the old one. Players turn it down with Minecraft's own slider for voices.
 */
public final class GrokVoice {
    /** Each line's length in ticks, by its key without {@code killclaude.ending.}. */
    private static final Map<String, Integer> TICKS = read();

    private final LiveSite live;
    private final Random random = new Random();
    /** What is left to say of each kind of small talk. */
    private final Map<String, List<String>> left = new HashMap<>();
    private @Nullable String line;
    private long until;

    public GrokVoice(LiveSite live) {
        this.live = live;
    }

    private static Map<String, Integer> read() {
        try (Reader reader = new InputStreamReader(GrokVoice.class.getResourceAsStream("/data/killclaude/voice/grok.json"), StandardCharsets.UTF_8)) {
            return new TreeMap<>(new Gson().fromJson(reader, new TypeToken<Map<String, Integer>>() {}));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** All that is recorded, and how many ticks it takes. */
    public static Map<String, Integer> lines() {
        return Collections.unmodifiableMap(TICKS);
    }

    /** How long a line takes, or 0 if it isn't recorded. */
    public static int ticks(String key) {
        return TICKS.getOrDefault(key, 0);
    }

    /** @param at where it comes from, in the world. @param volume heard for 16 blocks each. */
    public void say(String key, Vec3 at, float volume) {
        stop();
        if (ticks(key) == 0) return;
        line = "voice.grok." + key;
        until = live.level.getGameTime() + ticks(key);
        var packet = new ClientboundSoundPacket(Holder.direct(SoundEvent.createVariableRangeEvent(KcIds.id(line))), SoundSource.VOICE, at.x, at.y, at.z, volume, 1, 0);
        live.run.party().forEach(p -> p.connection.send(packet));
    }

    public void stop() {
        if (talking()) {
            var packet = new ClientboundStopSoundPacket(KcIds.id(line), SoundSource.VOICE);
            live.run.party().forEach(p -> p.connection.send(packet));
            until = live.level.getGameTime();
        }
        line = null;
    }

    public boolean talking() {
        return line != null && live.level.getGameTime() < until;
    }

    /** For how many ticks he has been quiet. */
    public long quiet() {
        return live.level.getGameTime() - until;
    }

    /** One of the lines {@code kind.1}, {@code kind.2} and so on. None comes again before all of them were said. */
    public String next(String kind) {
        List<String> some = left.computeIfAbsent(kind, k -> new ArrayList<>());
        if (some.isEmpty()) {
            TICKS.keySet().stream().filter(key -> key.startsWith(kind + ".")).forEach(some::add);
            Collections.shuffle(some, random);
        }
        return some.removeLast();
    }
}
