package com.killclaude.lobby.client;

import com.killclaude.KillClaude;
import com.killclaude.world.Playground;
import link.e4mc.E4mcClient;
import link.e4mc.QuiclimeSession;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Opens the host's world to friends through e4mc, and knows the address. The only class that knows e4mc.
 *
 * <p>e4mc has no API. It starts by itself when a world opens to LAN, and it reports only in chat, so we
 * read its chat messages (through {@code ChatComponentMixin}), watch its session, and restart it with its own command.
 */
public final class InviteLink {
    private InviteLink() {}

    public enum State { CLOSED, OPENING, OPEN, FAILED }

    private static final String E4MC = "e4mc";
    private static final String E4MC_KEYS = "text.e4mc_minecraft.";
    /** e4mc never gives up on a relay that doesn't answer, so we do. A late answer still counts. */
    private static final int TIMEOUT_TICKS = 20 * 20;
    /**
     * Dev only: opens on this fixed port and skips Mojang's login check, so a second dev client without an
     * account can join. e4mc is not waited for.
     */
    private static final int DEV_PORT = FMLEnvironment.production ? 0 : Integer.getInteger("killclaude.dev.lobbyPort", 0);

    private static State state = State.CLOSED;
    private static String address = "";
    private static int waited;

    public static State state() {
        return state;
    }

    /** What friends type in; empty unless OPEN. */
    public static String address() {
        return address;
    }

    /** Only the player whose game hosts the world can invite. */
    public static boolean canHost() {
        return Minecraft.getInstance().hasSingleplayerServer();
    }

    /** Starts inviting, or tries again after a failure. */
    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null || state == State.OPENING || state == State.OPEN) return;
        state = State.OPENING;
        waited = 0;
        if (server.isPublished()) {
            if (hasE4mc()) mc.player.connection.sendCommand("e4mc restart");
            else state = State.FAILED;
            return;
        }
        if (DEV_PORT != 0) server.setUsesAuthentication(false);
        boolean playground = Playground.owns(server);
        // In the playground everybody may use commands.
        boolean opened = server.publishServer(playground ? GameType.CREATIVE : GameType.ADVENTURE, playground, DEV_PORT != 0 ? DEV_PORT : HttpUtil.getAvailablePort());
        if (!opened || !hasE4mc()) state = State.FAILED;
        KillClaude.LOGGER.info("Opening the world to friends: listening {}, e4mc {}", opened, hasE4mc() ? "present" : "missing");
    }

    public static void copyAddress() {
        Minecraft.getInstance().keyboardHandler.setClipboard(address);
    }

    static void tick() {
        if (state == State.OPENING && ++waited > TIMEOUT_TICKS) state = State.FAILED;
        // The relay hanging up is the one thing e4mc says nothing about.
        if (state == State.OPEN && hasE4mc() && Session.stopped()) fail(State.FAILED);
    }

    static void reset() {
        state = State.CLOSED;
        address = "";
    }

    /** Every line that reaches this client's chat. Another player's server can't fool a host: only the host's own game gets here. */
    public static void onChat(Component message) {
        if (!canHost() || !(message.getContents() instanceof TranslatableContents contents)) return;
        switch (contents.getKey()) {
            case E4MC_KEYS + "domainAssigned" -> {
                String found = domain(contents);
                if (found.isEmpty()) return;
                address = found;
                state = State.OPEN;
                // Not from inside addMessage: ours goes under theirs.
                Minecraft mc = Minecraft.getInstance();
                mc.tell(() -> mc.gui.getChat().addMessage(Component.translatable("killclaude.lobby.invite.how")));
            }
            // Once there is an address, an error is about the direct route between players; the relay still works.
            case E4MC_KEYS + "error" -> {
                if (state != State.OPEN) fail(State.FAILED);
            }
            case E4MC_KEYS + "closeServer" -> fail(State.CLOSED);
            default -> {}
        }
    }

    private static void fail(State to) {
        state = to;
        address = "";
    }

    /** The address is what a click on it copies; its text can be hidden by an e4mc setting. */
    private static String domain(TranslatableContents contents) {
        if (contents.getArgs().length == 0 || !(contents.getArgs()[0] instanceof Component shown)) return "";
        ClickEvent click = shown.getStyle().getClickEvent();
        return click != null && click.getAction() == ClickEvent.Action.COPY_TO_CLIPBOARD ? click.getValue() : shown.getString();
    }

    /** Apart, so that e4mc's classes are only looked for when it is there. */
    private static final class Session {
        static boolean stopped() {
            QuiclimeSession session = E4mcClient.session;
            return session == null || session.state == QuiclimeSession.State.STOPPED;
        }
    }

    private static boolean hasE4mc() {
        return ModList.get().isLoaded(E4MC);
    }
}
