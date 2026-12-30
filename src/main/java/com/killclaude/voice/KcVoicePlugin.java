package com.killclaude.voice;

import com.killclaude.KillClaude;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientVoicechatConnectionEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import org.jetbrains.annotations.Nullable;

/**
 * What Simple Voice Chat loads of ours, and only when it is installed: nothing else may name this class. On each client it keeps the way
 * to ask who is talking. Voices stay as the mod has them: by distance, so a friend who is too far away is not heard (james, 2026-12-30).
 * We make no group.
 */
@ForgeVoicechatPlugin
public final class KcVoicePlugin implements VoicechatPlugin {
    /** This client's voice chat, once it has connected for the first time. */
    public static volatile @Nullable VoicechatClientApi client;
    public static volatile boolean connected;

    @Override
    public String getPluginId() {
        return KillClaude.MODID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(ClientVoicechatConnectionEvent.class, event -> {
            client = event.getVoicechat();
            connected = event.isConnected();
        });
    }
}
