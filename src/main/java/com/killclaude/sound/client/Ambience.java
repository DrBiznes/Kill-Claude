package com.killclaude.sound.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.sound.Air;
import com.killclaude.sound.MusicPayload.Focus;
import com.killclaude.sound.SoundModule;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The place itself (docs/SOUND.md §4a): waterfalls, streams and shores where they are, and each world's own {@link Air}. All of it
 * steps back when there is something to concentrate on, and comes back slowly. Client thread only.
 */
public final class Ambience {
    private Ambience() {}

    private static final RandomSource RANDOM = RandomSource.create();
    /** How much is left of it in a branch, and in a fight. The air goes further back than the water, see {@link #airLevel}. */
    private static final float INSIDE = 0.5f, FIGHT = 0.12f;
    /** What the level moves in a tick: gone in half a second, back after six. */
    private static final float DOWN = 0.09f, UP = 0.0075f;
    /** Two of these pieces of rain always overlap, so that it never stops. In ticks. */
    private static final int FALL_EVERY = 13, STREAM_EVERY = 22, SHORE_EVERY = 16, WAVE = 130;
    private static final int LOOK_FOR = 10;

    private static final Waters WATERS = new Waters();
    private static final Map<Waters.Kind, List<Waters.Spot>> SPOTS = new EnumMap<>(Waters.Kind.class);
    private static final Map<String, Integer> DUE = new HashMap<>();
    private static float level = 1, sky = 1;
    private static @Nullable Air air, forced;
    private static @Nullable Loop loop;
    private static int ticks;
    private static String said = "";

    static void init() {
        SoundModule.onAir = payload -> forced = payload.air().isEmpty() ? null : Air.valueOf(payload.air());
        SoundModule.ambient = Ambience::describe;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) forget();
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> forget());
    }

    private static void forget() {
        WATERS.clear();
        SPOTS.clear();
        DUE.clear();
        air = forced = null;
        if (loop != null) loop.end();
        loop = null;
        level = 1;
    }

    /** For the robots: what sounds, and how much of it there is room for. */
    private static String describe() {
        return "falls=" + spots(Waters.Kind.FALL).size() + " streams=" + spots(Waters.Kind.STREAM).size() + " shores=" + spots(Waters.Kind.SHORE).size()
                + " air=" + (air == null ? "" : air.name()) + " room=" + Math.round(level * 100);
    }

    private static List<Waters.Spot> spots(Waters.Kind kind) {
        return SPOTS.getOrDefault(kind, List.of());
    }

    private static float airLevel() {
        return level * level * (air != null && air.sky ? 0.2f + 0.8f * sky : 1);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (mc.level == null || mc.player == null || MenuMusic.on() || !mc.level.dimension().location().getNamespace().equals(KcIds.id("x").getNamespace())) {
            if (loop != null || !SPOTS.isEmpty()) forget();
            return;
        }
        ticks++;
        Focus focus = GameMusic.focus();
        float wants = focus == Focus.FIGHT ? FIGHT : focus == Focus.INSIDE ? INSIDE : 1;
        level = wants < level ? Math.max(wants, level - DOWN) : Math.min(wants, level + UP);
        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        WATERS.look(mc.level, ear);
        if (ticks % LOOK_FOR == 0) {
            SPOTS.put(Waters.Kind.FALL, WATERS.near(Waters.Kind.FALL, ear, 40, 3));
            SPOTS.put(Waters.Kind.STREAM, WATERS.near(Waters.Kind.STREAM, ear, 14, 2));
            SPOTS.put(Waters.Kind.SHORE, WATERS.near(Waters.Kind.SHORE, ear, 16, 1));
            place(mc.level, ear);
            String now = describe().replaceAll(" room=.*", "");
            if (!now.equals(said)) KillClaude.LOGGER.debug("[ambience] {} {}", said = now, focus);
        }
        sky = Mth.lerp(0.05f, sky, mc.level.getBrightness(LightLayer.SKY, BlockPos.containing(ear)) / 15f);
        water();
        air(ear);
    }

    // ---- Water ----------------------------------------------------------------------------------

    private static boolean due(String what, int every) {
        int left = DUE.getOrDefault(what, 0) - 1;
        DUE.put(what, left <= 0 ? every : left);
        return left <= 0;
    }

    private static void water() {
        List<Waters.Spot> falls = spots(Waters.Kind.FALL), streams = spots(Waters.Kind.STREAM), shores = spots(Waters.Kind.SHORE);
        for (int i = 0; i < falls.size(); i++) {
            if (!due("fall" + i, FALL_EVERY)) continue;
            Waters.Spot fall = falls.get(i);
            // A big one is louder and deeper.
            float big = Mth.clamp((fall.size() - 6) / 90f, 0, 1);
            play("water.fall", fall.at(), 0.4f + 0.6f * big, 0.95f - 0.35f * big + RANDOM.nextFloat() * 0.06f);
        }
        for (int i = 0; i < streams.size(); i++) {
            if (!due("stream" + i, STREAM_EVERY)) continue;
            play("water.stream", streams.get(i).at(), 1, 0.9f + RANDOM.nextFloat() * 0.35f);
            play("water.trickle", streams.get(i).at(), 1, 1.5f + RANDOM.nextFloat() * 0.3f);
        }
        if (!shores.isEmpty() && due("shore", SHORE_EVERY)) {
            // It comes and goes like a wave.
            float wave = (float) Math.pow(0.5 + 0.5 * Math.sin(ticks * Math.PI * 2 / WAVE), 2);
            play("water.shore", shores.getFirst().at(), 0.15f + 0.85f * wave, 0.55f + RANDOM.nextFloat() * 0.05f);
        }
    }

    private static void play(String sound, Vec3 at, float volume, float pitch) {
        if (volume * level > 0.02f) Minecraft.getInstance().getSoundManager().play(new Voice(sound, at, volume, pitch, false));
    }

    /** Something short in the place. It gets quieter while it sounds if a fight begins. */
    private static final class Voice extends AbstractTickableSoundInstance {
        private final float full;
        private final boolean ofAir;

        /** @param at null for everywhere */
        Voice(String sound, @Nullable Vec3 at, float volume, float pitch, boolean ofAir) {
            super(SoundEvent.createVariableRangeEvent(KcIds.id(sound)), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.full = volume;
            this.ofAir = ofAir;
            this.pitch = pitch;
            if (at == null) {
                relative = true;
                attenuation = Attenuation.NONE;
            } else {
                x = at.x;
                y = at.y;
                z = at.z;
            }
            tick();
        }

        @Override
        public void tick() {
            volume = full * (ofAir ? airLevel() : level);
        }
    }

    // ---- Air ------------------------------------------------------------------------------------

    private static void place(ClientLevel level, Vec3 ear) {
        // Its biome is only known once it has arrived.
        if (!level.hasChunkAt(BlockPos.containing(ear))) return;
        Air now = forced != null ? forced : Air.of(level, level.getBiome(BlockPos.containing(ear)).unwrapKey().map(key -> key.location().getPath()).orElse(""));
        if (now == air) return;
        air = now;
        if (loop != null) loop.end();
        loop = null;
        if (now != null) for (Air.Now sound : now.nows) DUE.put(sound.sound(), wait(sound));
    }

    private static int wait(Air.Now sound) {
        return sound.from() + RANDOM.nextInt(sound.to() - sound.from() + 1);
    }

    private static void air(Vec3 ear) {
        if (air == null) return;
        // Turned down to nothing, Minecraft drops it.
        if (loop == null || loop.isStopped() || ticks % 40 == 0 && !Minecraft.getInstance().getSoundManager().isActive(loop)) {
            loop = new Loop(air.loop);
            Minecraft.getInstance().getSoundManager().play(loop);
        }
        for (Air.Now sound : air.nows) {
            if (!due(sound.sound(), wait(sound)) || airLevel() < 0.1f) continue;
            Vec3 at = null;
            if (sound.far() > 0) {
                double angle = RANDOM.nextDouble() * Mth.TWO_PI, far = sound.far() * (0.5 + 0.5 * RANDOM.nextDouble());
                at = ear.add(Math.cos(angle) * far, 2 + RANDOM.nextDouble() * 5, Math.sin(angle) * far);
            }
            Minecraft.getInstance().getSoundManager().play(new Voice(sound.sound(), at, sound.volume(), Mth.lerp(RANDOM.nextFloat(), sound.low(), sound.high()), true));
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final float full;
        private float share;
        private boolean ending;

        Loop(Air.Loop of) {
            super(SoundEvent.createVariableRangeEvent(KcIds.id(of.sound())), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            full = of.volume();
            pitch = of.pitch();
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0;
        }

        void end() {
            ending = true;
        }

        @Override
        public void tick() {
            share = Mth.clamp(share + (ending ? -0.025f : 0.0125f), 0, 1);
            volume = full * share * airLevel();
            if (ending && share <= 0) stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
