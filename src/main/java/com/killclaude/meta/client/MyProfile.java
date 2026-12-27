package com.killclaude.meta.client;

import com.killclaude.meta.MetaModule;
import com.killclaude.meta.OwnProfile;
import com.killclaude.meta.ProfileFile;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.ProfileSeenPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** What the player at this computer keeps between runs, for screens and for what only they see. Also in the main menu. Client thread only. */
public final class MyProfile {
    private MyProfile() {}

    private static @Nullable OwnProfile own;

    public static void init() {
        MetaModule.onPart = payload -> {
            ProfileSeenPayload answer = own().receive(payload);
            if (answer != null) PacketDistributor.sendToServer(answer);
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> own().offer(PacketDistributor::sendToServer));
        // Out of the playground, the copy is forgotten.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            if (own != null) own.reload();
        });
        NeoForge.EVENT_BUS.addListener((GameShuttingDownEvent event) -> {
            if (own != null) own.flush();
        });
    }

    private static OwnProfile own() {
        if (own == null) own = new OwnProfile(ProfileFile.of(Minecraft.getInstance().getUser().getProfileId()));
        return own;
    }

    public static <T> T get(ProfilePart<T> part) {
        return own().get(part);
    }
}
