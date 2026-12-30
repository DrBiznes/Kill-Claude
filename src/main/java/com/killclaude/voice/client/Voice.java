package com.killclaude.voice.client;

import com.killclaude.KillClaude;
import com.killclaude.voice.KcVoicePlugin;
import de.maxhenkel.voicechat.VoicechatClient;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.config.ClientConfig;
import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;
import de.maxhenkel.voicechat.voice.client.KeyEvents;
import de.maxhenkel.voicechat.voice.client.MicrophoneActivationType;
import de.maxhenkel.voicechat.voice.client.SoundManager;
import de.maxhenkel.voicechat.voice.client.microphone.Microphone;
import de.maxhenkel.voicechat.voice.client.microphone.MicrophoneManager;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Everything the game asks of Simple Voice Chat, in one place, and safe to ask when it is not installed: then nobody talks and nothing can
 * be set. Who talks comes through its API; what our voice menu sets (docs/VOICE.md §3) has no API, so {@link Svc} reaches into its client
 * classes. Re-test the menu whenever {@code voicechat_version} changes.
 */
public final class Voice {
    private Voice() {}

    public static final String MOD = "voicechat";

    public static boolean installed() {
        return ModList.get().isLoaded(MOD);
    }

    /** Whether voices can pass right now: installed, and in a game whose host has it too. */
    public static boolean connected() {
        return installed() && Svc.connected();
    }

    /** Whether this player's voice is going out at this moment. Works for yourself too. */
    public static boolean talking(UUID player) {
        return connected() && Svc.talking(player);
    }

    /** Whether this player can't be talked with: no voice chat, or theirs is switched off. */
    public static boolean deaf(UUID player) {
        return connected() && Svc.deaf(player);
    }

    /** Whether this client has voice chat switched off altogether: hears nobody, says nothing. */
    public static boolean off() {
        return installed() && Svc.flag(0);
    }

    public static void off(boolean off) {
        if (!installed()) return;
        Svc.off(off);
    }

    public static boolean muted() {
        return installed() && Svc.flag(1);
    }

    public static void muted(boolean muted) {
        if (!installed()) return;
        Svc.muted(muted);
    }

    /** Whether the microphone is open whenever you speak; otherwise only while the talk key is held. */
    public static boolean openMic() {
        return installed() && Svc.flag(2);
    }

    public static void openMic(boolean open) {
        if (!installed()) return;
        Svc.openMic(open);
    }

    /** How loud everybody's voice is, 0 to {@link #volumeMax}; 1 is as it comes. */
    public static double volume() {
        return installed() ? Svc.volume() : 1;
    }

    public static double volumeMax() {
        return installed() ? Svc.volumeMax() : 2;
    }

    public static void volume(double volume) {
        if (installed()) Svc.volume(volume);
    }

    /** How loud one friend is, 0 to 2. Kept by their id, so it holds in the next game. */
    public static double volume(UUID player) {
        return installed() ? Svc.volume(player) : 1;
    }

    public static void volume(UUID player, double volume) {
        if (installed()) Svc.volume(player, volume);
    }

    /** The first is "" and means the computer's own choice. */
    public static List<String> microphones() {
        return installed() ? Svc.devices(true) : List.of("");
    }

    public static List<String> speakers() {
        return installed() ? Svc.devices(false) : List.of("");
    }

    public static String microphone() {
        return installed() ? Svc.device(true) : "";
    }

    public static String speaker() {
        return installed() ? Svc.device(false) : "";
    }

    public static void microphone(String device) {
        if (!installed()) return;
        Svc.device(true, device);
    }

    public static void speaker(String device) {
        if (!installed()) return;
        Svc.device(false, device);
    }

    /** Listens to the chosen microphone until closed, only to show how loud it hears; nothing is sent. Null without the mod. */
    public static @Nullable MicMeter listen() {
        return installed() ? Svc.listen() : null;
    }

    /** A device's name without what the sound system puts before it. */
    public static String shortName(String device) {
        return installed() ? Svc.shortName(device) : device;
    }

    /** The key that is held to talk, or null without the mod. */
    public static @Nullable KeyMapping talkKey() {
        return installed() ? Svc.talkKey() : null;
    }

    /** The key that opens the voice menu. */
    public static @Nullable KeyMapping menuKey() {
        return installed() ? Svc.menuKey() : null;
    }

    public static @Nullable KeyMapping muteKey() {
        return installed() ? Svc.muteKey() : null;
    }

    /** Its own first-time screens never come: ours have asked (client/setup). */
    static void introduced() {
        if (installed()) Svc.introduced();
    }

    public static boolean wasIntroduced() {
        return installed() && Svc.flag(3);
    }

    /** Its own marks on the screen stay away: the party frames show who talks. Not saved, so its settings are as they were without us. */
    static void noMarks() {
        if (installed()) Svc.noMarks();
    }

    /** Apart, so that Simple Voice Chat's classes are only looked for when it is there. */
    private static final class Svc {
        static ClientConfig config() {
            return VoicechatClient.CLIENT_CONFIG;
        }

        /** 0 off, 1 muted, 2 open microphone, 3 its first-time screens are done. */
        static boolean flag(int which) {
            return switch (which) {
                case 0 -> config().disabled.get();
                case 1 -> config().muted.get();
                case 2 -> config().microphoneActivationType.get() == MicrophoneActivationType.VOICE;
                default -> config().onboardingFinished.get();
            };
        }

        /** In a game it tells the others too. */
        static void off(boolean off) {
            if (Minecraft.getInstance().level != null) ClientManager.getPlayerStateManager().setDisabled(off);
            else config().disabled.set(off).save();
        }

        static void muted(boolean muted) {
            if (Minecraft.getInstance().level != null) ClientManager.getPlayerStateManager().setMuted(muted);
            else config().muted.set(muted).save();
        }

        static void openMic(boolean open) {
            config().microphoneActivationType.set(open ? MicrophoneActivationType.VOICE : MicrophoneActivationType.PTT).save();
            reload();
        }

        static double volume() {
            return config().voiceChatVolume.get();
        }

        static double volumeMax() {
            return Math.min(2, config().voiceChatVolume.getMax());
        }

        static void volume(double volume) {
            config().voiceChatVolume.set(volume).save();
        }

        static double volume(UUID player) {
            return VoicechatClient.PLAYER_VOLUME_CONFIG.getVolume(player, 1);
        }

        static void volume(UUID player, double volume) {
            VoicechatClient.PLAYER_VOLUME_CONFIG.setVolume(player, volume);
            VoicechatClient.PLAYER_VOLUME_CONFIG.save();
        }

        static String device(boolean microphone) {
            return microphone ? config().microphone.get() : config().speaker.get();
        }

        static void device(boolean microphone, String device) {
            (microphone ? config().microphone : config().speaker).set(device).save();
            reload();
        }

        static void introduced() {
            if (!config().onboardingFinished.get()) config().onboardingFinished.set(true).save();
        }

        static void noMarks() {
            config().showHudIcons.set(false);
            config().showGroupHud.set(false);
        }

        static boolean connected() {
            return KcVoicePlugin.client != null && KcVoicePlugin.connected && Minecraft.getInstance().level != null;
        }

        static boolean talking(UUID player) {
            VoicechatClientApi api = KcVoicePlugin.client;
            Minecraft mc = Minecraft.getInstance();
            if (api == null) return false;
            return mc.player != null && mc.player.getUUID().equals(player) ? api.isTalking() && !api.isMuted() && !api.isDisabled() : api.isTalking(player);
        }

        static boolean deaf(UUID player) {
            VoicechatClientApi api = KcVoicePlugin.client;
            return api != null && (api.isDisabled(player) || api.isDisconnected(player));
        }

        static List<String> devices(boolean microphones) {
            List<String> names = new java.util.ArrayList<>();
            names.add("");
            try {
                names.addAll(microphones ? MicrophoneManager.deviceNames() : SoundManager.getAllSpeakers());
            } catch (RuntimeException | LinkageError e) {
                // No sound system: only the computer's own choice is offered.
            }
            return names;
        }

        static MicMeter listen() {
            Listening listening = new Listening();
            listening.setDaemon(true);
            listening.start();
            return listening;
        }

        static String shortName(String device) {
            return SoundManager.cleanDeviceName(device);
        }

        /** A new device or way of talking takes hold when its sound is started again. */
        static void reload() {
            ClientVoicechat client = ClientManager.getClient();
            if (client != null) client.reloadAudio();
        }

        static KeyMapping talkKey() {
            return KeyEvents.KEY_PTT;
        }

        static KeyMapping menuKey() {
            return KeyEvents.KEY_VOICE_CHAT;
        }

        static KeyMapping muteKey() {
            return KeyEvents.KEY_MUTE;
        }

        static KeyMapping[] unused() {
            return new KeyMapping[] {KeyEvents.KEY_GROUP, KeyEvents.KEY_HIDE_ICONS, KeyEvents.KEY_DISABLE};
        }
    }

    /** Reads the microphone on a thread of its own, as the mod's microphone test does: opening one can take a moment. */
    private static final class Listening extends Thread implements MicMeter {
        private static final int FRAME = 960;
        /** What is quieter than this many decibels shows as nothing. */
        private static final double FLOOR = -55;

        private volatile boolean closed, failed;
        private volatile double level;

        private Listening() {
            super("Kill Claude microphone meter");
        }

        @Override
        public void run() {
            try {
                Microphone mic = MicrophoneManager.createMicrophone();
                try {
                    mic.start();
                    while (!closed) {
                        if (mic.available() < FRAME) {
                            Thread.sleep(5);
                            continue;
                        }
                        int peak = 0;
                        for (short sample : mic.read()) peak = Math.max(peak, Math.abs(sample));
                        double decibels = 20 * Math.log10(Math.max(1, peak) / (double) Short.MAX_VALUE);
                        // Up at once, down gently, or the bar only flickers.
                        level = Math.max(Math.clamp(1 - decibels / FLOOR, 0, 1), level * 0.85);
                    }
                } finally {
                    mic.close();
                }
            } catch (Exception | LinkageError e) {
                failed = true;
                KillClaude.LOGGER.warn("Can't listen to the microphone", e);
            }
        }

        @Override
        public double level() {
            return level;
        }

        @Override
        public boolean failed() {
            return failed;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    /** The keys that this game has no use for, or that sit on a key of ours. */
    static KeyMapping[] unusedKeys() {
        return installed() ? Svc.unused() : new KeyMapping[0];
    }
}
