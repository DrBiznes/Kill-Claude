package com.killclaude.ranch.sewing.client;

import com.killclaude.ranch.sewing.Sewing;
import net.minecraft.client.Minecraft;

/** Client side of the sewing room. */
public final class SewingClient {
    private SewingClient() {}

    public static void init() {
        Sewing.onOpen = spot -> Minecraft.getInstance().setScreen(new SewingScreen(spot));
        GrandLook.init();
    }
}
