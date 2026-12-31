package com.killclaude.lobby.client;

import com.killclaude.KillClaude;
import com.killclaude.world.Playground;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import link.e4all.E4allJoinScreen;
import link.e4all.QuiclimeSession;
import link.e4all.SessionManager;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;

/**
 * Opens the host's world to friends through e4all, knows the invite code, and takes a friend's code to its host. The only class that knows e4all.
 *
 * <p>e4all has no API. It starts by itself when a world opens to LAN. Its session holds the short invite code (ABCD-EFGH), which its
 * invite service gives out a moment after being asked: e4all asks only when somebody clicks a line in the chat, so we ask. The long code (v1_...), which works without that service, is only in the box it writes into the
 * chat, so we read it there (through {@code ChatComponentMixin}). A friend's code goes through e4all's own join screen, which we keep out
 * of sight and speak for ({@link Joining}).
 */
public final class InviteLink {
    private InviteLink() {}

    public enum State { CLOSED, OPENING, OPEN, FAILED }

    private static final String E4ALL = "e4all";
    private static final String E4ALL_KEYS = "text.e4all_minecraft.";
    /** What e4all writes into the chat that our own screens say already. Anything else of its stays: it may be the reason something fails. */
    private static final Set<String> SAID = Set.of("chatbox.hosted", "shortInvite.label", "shortInvite.saved", "shortInvite.sessionOnly", "shortInvite.generating",
            "shortInvite.prompt", "welcome.header", "welcome.hint", "offlineModeDisabled");
    /** A world that doesn't get a code in this time has failed. A late one still counts. */
    private static final int TIMEOUT_TICKS = 20 * 20;
    /** How long the short code is waited for once the long one is there. The invite service may be down, and the long one works without it. */
    private static final int SHORT_TICKS = 6 * 20;
    /**
     * Dev only: opens on this fixed port and skips Mojang's login check, so a second dev client without an
     * account can join. e4all is not waited for.
     */
    private static final int DEV_PORT = FMLEnvironment.production ? 0 : Integer.getInteger("killclaude.dev.lobbyPort", 0);

    /** Dev only, for pictures and robots where nothing can be reached: inviting ends at once, with this as the code. */
    private static final String DEV_LINK = FMLEnvironment.production ? "" : System.getProperty("killclaude.dev.inviteLink", "");
    private static final Pattern SHORT = Pattern.compile("[A-Za-z0-9]{4}-?[A-Za-z0-9]{4}"), LONG = Pattern.compile("v1_[A-Za-z0-9_\\-+/=.~#]+");

    private static State state = State.CLOSED;
    private static String address = "";
    /** The long code, from the chat, until the short one comes or its time is up. */
    private static String longCode = "";
    private static int waited, waitedShort;
    /** Whether e4all has taken our asking for a short code. */
    private static boolean asked;
    /** When the code last went to the clipboard, in {@code Util.getMillis}; 0 if this one never did. */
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
        waited = waitedShort = 0;
        longCode = "";
        asked = false;
        if (server.isPublished()) {
            if (!DEV_LINK.isEmpty()) found(DEV_LINK);
            else if (!hasE4all() || !Session.restart()) state = State.FAILED;
            return;
        }
        if (DEV_PORT != 0) server.setUsesAuthentication(false);
        boolean playground = Playground.owns(server);
        // In the playground everybody may use commands.
        boolean opened = server.publishServer(playground ? GameType.CREATIVE : GameType.ADVENTURE, playground, DEV_PORT != 0 ? DEV_PORT : HttpUtil.getAvailablePort());
        if (opened && !DEV_LINK.isEmpty()) found(DEV_LINK);
        else if (!opened || !hasE4all()) state = State.FAILED;
        KillClaude.LOGGER.info("Opening the world to friends: listening {}, e4all {}", opened, hasE4all() ? "present" : "missing");
    }

    public static void copyAddress() {
        if (address.isEmpty()) return;
        Minecraft.getInstance().keyboardHandler.setClipboard(address);
        copiedAt = Util.getMillis();
    }

    /** Whether the code went to the clipboard within the last so many milliseconds. */
    public static boolean copiedWithin(long millis) {
        return copiedAt != 0 && Util.getMillis() - copiedAt < millis;
    }

    /**
     * What somebody pasted, as a code or an address: without the spaces, quotes and brackets a chat program puts round it, and without a
     * web address's beginning and end.
     */
    public static String clean(String pasted) {
        String text = pasted.strip();
        // Only the first line: a chat message may have been copied whole.
        int end = text.indexOf('\n');
        if (end >= 0) text = text.substring(0, end).strip();
        text = text.replaceAll("^[\\s\"'`<(\\[]+|[\\s\"'`>)\\].,!]+$", "");
        if (isCode(text)) return text;
        text = text.replaceFirst("^(?i)[a-z]+://", "");
        int slash = text.indexOf('/');
        return slash >= 0 ? text.substring(0, slash) : text;
    }

    /** Whether this is an invite code of e4all's, short or long, and not an address. So that the join screen may take it from the clipboard unasked. */
    public static boolean isCode(String cleaned) {
        return SHORT.matcher(cleaned).matches() || LONG.matcher(cleaned).matches();
    }

    /** A short code as its host shows it: capitals, with the dash. Anything else as it is. */
    public static String tidy(String cleaned) {
        if (!SHORT.matcher(cleaned).matches()) return cleaned;
        String letters = cleaned.replace("-", "").toUpperCase(Locale.ROOT);
        return letters.substring(0, 4) + "-" + letters.substring(4);
    }

    static void tick() {
        if (state == State.CLOSED || state == State.FAILED || !hasE4all() || !DEV_LINK.isEmpty()) return;
        String code = Session.shortCode();
        if (code.isEmpty() && !asked && DEV_PORT == 0) asked = Session.askForShortCode();
        // The short one is the one to pass on, whenever it comes: also after the long one went out.
        if (!code.isEmpty() && !code.equals(address)) found(code);
        if (state == State.OPENING) {
            if (!longCode.isEmpty() && ++waitedShort > SHORT_TICKS) found(longCode);
            else if (++waited > TIMEOUT_TICKS || Session.failed()) state = State.FAILED;
        } else if (state == State.OPEN && Session.stopped() && DEV_PORT == 0) fail(State.FAILED);
    }

    static void reset() {
        state = State.CLOSED;
        address = longCode = "";
        copiedAt = 0;
    }

    /**
     * Every line that reaches this client's chat. Another player's server can't fool a host: only the host's own game gets here.
     *
     * @return whether the chat should leave it out, because a screen of ours says it
     */
    public static boolean onChat(Component message) {
        if (!canHost() || !hasE4all()) return false;
        Set<String> keys = new HashSet<>();
        String[] copies = {""};
        message.visit((style, text) -> {
            ClickEvent click = style.getClickEvent();
            if (click != null && click.getAction() == ClickEvent.Action.COPY_TO_CLIPBOARD && LONG.matcher(click.getValue()).matches()) copies[0] = click.getValue();
            return Optional.empty();
        }, Style.EMPTY);
        keys(message, keys);
        if (keys.isEmpty()) return false;
        if (!copies[0].isEmpty()) longCode = copies[0];
        if (keys.contains("closeServer")) fail(State.CLOSED);
        // Once there is a code, an error is about one friend's route or about voices; the world is still open.
        else if ((keys.contains("error") || keys.contains("hostFailed") || keys.contains("direct.hostFailed") || keys.contains("maxReconnectFailed")) && state != State.OPEN) fail(State.FAILED);
        return SAID.stream().anyMatch(keys::contains);
    }

    /** The translation keys of e4all's in a message, without their beginning. */
    private static void keys(Component part, Set<String> into) {
        if (part.getContents() instanceof TranslatableContents contents) {
            if (contents.getKey().startsWith(E4ALL_KEYS)) into.add(contents.getKey().substring(E4ALL_KEYS.length()));
            for (Object arg : contents.getArgs()) if (arg instanceof Component inner) keys(inner, into);
        }
        for (Component sibling : part.getSiblings()) keys(sibling, into);
    }

    /**
     * There is a code. It goes to the clipboard by itself (asked by james, 2026-12-29), so that all the host has to do is paste it to a
     * friend, and the chat and the line over the hotbar say so wherever the lobby's own card is not on screen.
     */
    private static void found(String code) {
        address = code;
        state = State.OPEN;
        copyAddress();
        KillClaude.LOGGER.info("Friends can join: a {} invite code", SHORT.matcher(code).matches() ? "short" : "long");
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
        address = longCode = "";
        copiedAt = 0;
    }

    /** Apart, so that e4all's classes are only looked for when it is there. */
    private static final class Session {
        static String shortCode() {
            QuiclimeSession session = SessionManager.current();
            String code = session == null ? null : session.getShortInviteCode();
            return code == null ? "" : code;
        }

        /** @return false while e4all is not ready to be asked */
        static boolean askForShortCode() {
            QuiclimeSession session = SessionManager.current();
            if (session == null) return false;
            var answer = session.requestShortInviteAsync();
            KillClaude.LOGGER.debug("Asked e4all for a short invite code: {}", answer);
            return answer != QuiclimeSession.ShortInviteRequestResult.NOT_READY;
        }

        static boolean stopped() {
            QuiclimeSession session = SessionManager.current();
            return session == null || session.state == QuiclimeSession.State.STOPPED;
        }

        static boolean failed() {
            QuiclimeSession session = SessionManager.current();
            return session != null && session.failureCause != null;
        }

        static boolean restart() {
            try {
                return SessionManager.restartCurrent();
            } catch (RuntimeException | LinkageError e) {
                KillClaude.LOGGER.warn("e4all would not start again", e);
                return false;
            }
        }
    }

    public static boolean hasE4all() {
        return ModList.get().isLoaded(E4ALL);
    }

    /**
     * A friend's code on its way to their game. e4all looks the short code up, finds a route to the host and asks for a password if the
     * host set one, all inside its own join screen. That screen is never shown: we put the code into it, press its button and say what it says.
     * If it has changed so that we can't, it is shown after all.
     */
    public static final class Joining {
        private final Screen theirs;
        private final Field message, colour, busy;

        private Joining(Screen theirs) throws ReflectiveOperationException {
            this.theirs = theirs;
            message = field("statusMessage");
            colour = field("statusColor");
            busy = field("isBusy");
        }

        private static Field field(String name) throws ReflectiveOperationException {
            Field field = E4allJoinScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }

        /**
         * Starts joining by this code. @param back the screen to come back to if it fails @return what goes on, or null if their own
         * screen had to be opened
         */
        public static @Nullable Joining start(Screen back, String code) {
            Minecraft mc = Minecraft.getInstance();
            Screen theirs = new E4allJoinScreen(back, E4allJoinScreen.Mode.DIRECT_CONNECT);
            try {
                Joining joining = new Joining(theirs);
                theirs.init(mc, back.width, back.height);
                ((EditBox) field("codeInput").get(theirs)).setValue(code);
                Method start = E4allJoinScreen.class.getDeclaredMethod("startAction");
                start.setAccessible(true);
                start.invoke(theirs);
                return joining;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                KillClaude.LOGGER.warn("e4all's join screen is not as we know it, so it is shown as it is", e);
                mc.setScreen(theirs);
                return null;
            }
        }

        public void tick() {
            theirs.tick();
        }

        /** What e4all says about it right now, in its own words and the player's language. */
        public String says() {
            try {
                return String.valueOf(message.get(theirs));
            } catch (ReflectiveOperationException e) {
                return "";
            }
        }

        /** Still on its way. Once this is false and the game has not changed screens, {@link #says} is why it failed. */
        public boolean busy() {
            try {
                return busy.getBoolean(theirs);
            } catch (ReflectiveOperationException e) {
                return false;
            }
        }

        /** e4all's own colour for what it says, as 0xRRGGBB. */
        public int colour() {
            try {
                return colour.getInt(theirs);
            } catch (ReflectiveOperationException e) {
                return 0xFFFFFF;
            }
        }

        /** Gives up, as leaving their screen would. */
        public void stop() {
            theirs.onClose();
            theirs.removed();
        }
    }
}
