package com.killclaude.playground.menu.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.playground.menu.MenuPayload;
import com.killclaude.playground.menu.PlacePayload;
import com.killclaude.playground.menu.PlaygroundMenu;
import com.killclaude.playground.menu.PressPayload;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** The key that opens the menu, and the line on the screen that says what it opens here. */
public final class MenuClient {
    private MenuClient() {}

    private static final PlacePayload NOWHERE = new PlacePayload(false, "");
    /** How long the name of a new place stays, in milliseconds. */
    private static final long SHOWN = 3500;

    private static PlacePayload place = NOWHERE;
    private static long since;

    public static void init(IEventBus modBus) {
        PlaygroundMenu.onPlace = payload -> {
            place = payload;
            since = Util.getMillis();
        };
        PlaygroundMenu.onMenu = MenuClient::open;
        PlaygroundMenu.onPressed = payload -> {
            if (Minecraft.getInstance().screen instanceof MenuScreen menu) menu.pressed(payload);
        };
        PlaygroundMenu.onStates = payload -> {
            if (Minecraft.getInstance().screen instanceof MenuScreen menu) menu.states(payload.states());
        };
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelow(VanillaGuiLayers.CHAT, KcIds.id("playground_menu"), (g, delta) -> hint(g)));
        // Before Minecraft reads its keys, which would drop what is in your hand.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ClientTickEvent.Pre event) -> keys(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            place = NOWHERE;
            MenuScreen.forget();
        });
    }

    /** The key for dropping things, Q: with Ctrl it still drops. */
    static KeyMapping key() {
        return Minecraft.getInstance().options.keyDrop;
    }

    /** Whether there is a menu here. For the pause screen, like {@link #ask}. */
    public static boolean works() {
        return place.on();
    }

    /** Whether this is the playground's menu: a window a button of it opens may take its place. */
    public static boolean isMenu(Screen screen) {
        return screen instanceof MenuScreen;
    }

    /** Opens it instead of the screen that is open. */
    public static void ask() {
        Minecraft.getInstance().setScreen(null);
        send(PressPayload.OPEN);
    }

    private static void keys(Minecraft mc) {
        if (!place.on() || mc.player == null || mc.screen != null || Screen.hasControlDown()) return;
        boolean asked = false;
        while (key().consumeClick()) asked = true;
        if (asked) send(PressPayload.OPEN);
    }

    static void send(String key) {
        PacketDistributor.sendToServer(new PressPayload(key));
    }

    private static void open(MenuPayload menu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) mc.setScreen(new MenuScreen(CreativePages.add(menu)));
    }

    private static void hint(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!place.on() || mc.options.hideGui || mc.screen != null) return;
        Font font = mc.font;
        Component key = KeyCaps.of(key());
        // The name of a place when you come to it, then only the key.
        boolean fresh = !place.title().isEmpty() && Util.getMillis() - since < SHOWN;
        String text = fresh ? place.title() : Component.translatable("killclaude.playground.menu").getString();
        int cap = font.width(key), w = cap + font.width(text) + 13, x = 4, y = g.guiHeight() - 36;
        Ui.panel(g, x, y, w, 14, fresh ? Ui.CLAY : Ui.SLATE_3);
        // A key that has no cap is a bare name.
        g.drawString(font, key, x + 4, y + 3, Ui.IVORY, false);
        g.drawString(font, text, x + cap + 8, y + 3, Ui.IVORY, false);
    }
}
