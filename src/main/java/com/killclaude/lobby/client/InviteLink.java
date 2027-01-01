package com.killclaude.lobby.client;

import com.killclaude.KillClaude;
import com.killclaude.world.Playground;
import java.util.Locale;
import link.e4mc.E4mcClient;
import link.e4mc.QuiclimeSession;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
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

    /** Dev only, for pictures and robots where no relay can be reached: inviting ends at once, with this as the link. */
    private static final String DEV_LINK = FMLEnvironment.production ? "" : System.getProperty("killclaude.dev.inviteLink", "");
    /** Every link e4mc's own relays give out ends like this. Another relay's links are still taken, only not guessed at. */
    private static final String RELAY = ".e4mc.link";

    private static State state = State.CLOSED;
    private static String address = "";
    private static int waited;
    /** When the link last went to the clipboard, in {@code Util.getMillis}; 0 if this one never did. */
    private static long copiedAt;

    public static State state() {
        return state;
    }

    /** What friends paste in; empty unless OPEN. */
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
        if (opened && !DEV_LINK.isEmpty()) found(DEV_LINK);
        else if (!opened || !hasE4mc()) state = State.FAILED;
        KillClaude.LOGGER.info("Opening the world to friends: listening {}, e4mc {}", opened, hasE4mc() ? "present" : "missing");
    }

    public static void copyAddress() {
        if (address.isEmpty()) return;
        Minecraft.getInstance().keyboardHandler.setClipboard(address);
        copiedAt = Util.getMillis();
    }

    /** Whether the link went to the clipboard within the last so many milliseconds. */
    public static boolean copiedWithin(long millis) {
        return copiedAt != 0 && Util.getMillis() - copiedAt < millis;
    }

    /**
     * What somebody pasted, as an address: without the spaces, quotes and brackets a chat program puts round it, and without a
     * web address's beginning and end.
     */
    public static String clean(String pasted) {
        String text = pasted.strip();
        // Only the first line: a chat message may have been copied whole.
        int end = text.indexOf('\n');
        if (end >= 0) text = text.substring(0, end).strip();
        text = text.replaceAll("^[\\s\"'`<(\\[]+|[\\s\"'`>)\\].,!]+$", "");
        text = text.replaceFirst("^(?i)[a-z]+://", "");
        int slash = text.indexOf('/');
        return slash >= 0 ? text.substring(0, slash) : text;
    }

    /** Whether this is surely an invite, so that the join screen may take it from the clipboard unasked. */
    public static boolean isLink(String cleaned) {
        String host = cleaned.toLowerCase(Locale.ROOT);
        int port = host.lastIndexOf(':');
        if (port >= 0) host = host.substring(0, port);
        return host.length() > RELAY.length() && host.endsWith(RELAY) && ServerAddress.isValidAddress(cleaned);
    }

    static void tick() {
        if (state == State.OPENING && ++waited > TIMEOUT_TICKS) state = State.FAILED;
        // The relay hanging up is the one thing e4mc says nothing about.
        if (state == State.OPEN && hasE4mc() && Session.stopped()) fail(State.FAILED);
    }

    static void reset() {
        state = State.CLOSED;
        address = "";
        copiedAt = 0;
    }

    /**
     * Every line that reaches this client's chat. Another player's server can't fool a host: only the host's own game gets here.
     *
     * @return whether the chat should leave it out: the line with the address, which our screens offer to copy instead
     */
    public static boolean onChat(Component message) {
        if (!canHost() || !(message.getContents() instanceof TranslatableContents contents)) return false;
        switch (contents.getKey()) {
            case E4MC_KEYS + "domainAssigned" -> {
                String found = domain(contents);
                if (!found.isEmpty()) {
                    found(found);
                    return true;
                }
            }
            // Once there is an address, an error is about the direct route between players; the relay still works.
            case E4MC_KEYS + "error" -> {
                if (state != State.OPEN) fail(State.FAILED);
            }
            case E4MC_KEYS + "closeServer" -> fail(State.CLOSED);
            default -> {}
        }
        return false;
    }

    /**
     * There is a link. It goes to the clipboard by itself (asked by james, 2026-12-29), so that all the host has to do is paste it to a
     * friend, and the chat and the line over the hotbar say so wherever the lobby's own card is not on screen.
     */
    private static void found(String link) {
        address = link;
        state = State.OPEN;
        copyAddress();
        // Not from inside addMessage: ours goes under theirs.
        Minecraft mc = Minecraft.getInstance();
        mc.tell(() -> {
            // The lobby's card says it already, and the chat would lie over the row.
            if (LobbyClient.waiting()) return;
            mc.gui.getChat().addMessage(Component.translatable("killclaude.lobby.invite.how"));
            mc.gui.setOverlayMessage(Component.translatable("killclaude.lobby.invite.copied.title"), false);
        });
    }

    private static void fail(State to) {
        state = to;
        address = "";
        copiedAt = 0;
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
