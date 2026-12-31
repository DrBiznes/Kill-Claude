package com.killclaude.ranch.sewing.client;

import com.killclaude.ranch.sewing.Sewing;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the sewing room. */
public final class SewingClient {
    private SewingClient() {}

    public static void init() {
        Sewing.onOpen = spot -> Minecraft.getInstance().setScreen(new SewingScreen(spot));
        Sewing.onUsed = RoomThings::used;
        RoomThings.init(NeoForge.EVENT_BUS);
        GrandLook.init();
    }
}
