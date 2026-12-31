package com.killclaude.client.chat;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.HudLayout;
import com.killclaude.client.hud.HudLayoutScreen;
import com.killclaude.client.hud.Ui;
import com.killclaude.mixin.client.ChatComponentAccess;
import com.killclaude.mixin.client.ChatScreenAccess;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * The chat's lines (HUD_AND_UI §2t), in the small font ({@link Fonts#SMALL}). They stand in {@link HudLayout.Part#CHAT}, bottom left, and can be moved and sized like every
 * part. Nothing is drawn behind a line until the chat is open; then it is one of our dark boxes with the typing row under it
 * ({@link KcChatScreen}). Minecraft's own chat keeps the messages and is never drawn. Client thread only.
 *
 * <p>Everything here is measured in the part's own pixels: x from its left edge, y from its bottom edge and negative upward.
 */
public final class KcChat {
    private KcChat() {}

    /** The layer the lines are drawn in. Whoever hides the HUD and wants to keep the chat lets this one through. */
    public static final ResourceLocation LAYER = KcIds.id("chat");

    static final int LINE = Fonts.SMALL_LINE, PAD = 3;
    /** A line's letters begin this far above where it is drawn, so that its capitals stand one pixel under the top of its row. */
    private static final int RISE = Fonts.SMALL_RISE - 1;
    /** The typing row, and the gap between it and the lines. */
    static final int ROW = 14, GAP = 2;
    /** Ticks a line stays without the chat being open, and the last of them, in which it fades. */
    private static final int STAYS = 200, FADES = 20;
    /** Lines an open chat shows at most. */
    private static final int MOST = 26;
    /** Other players' names. Claude's is clay ({@code Says.chat}). */
    private static final int NAME = Ui.HEALTH;

    private record Line(FormattedCharSequence text, int added) {}

    /** Newest first. */
    private static final List<Line> LINES = new ArrayList<>();
    private static int linesOf = -1, linesWide;
    private static @Nullable GuiMessage newest;
    /** Lines scrolled up by, while the chat is open. */
    private static int scroll;

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CHAT, LAYER, KcChat::layer));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (event.getName().equals(VanillaGuiLayers.CHAT)) event.setCanceled(true);
        });
        // Enter and slash stay Minecraft's keys, and whatever else opens its chat gets ours too.
        bus.addListener((ScreenEvent.Opening event) -> {
            if (event.getNewScreen() != null && event.getNewScreen().getClass() == ChatScreen.class) {
                event.setNewScreen(new KcChatScreen(((ChatScreenAccess) event.getNewScreen()).killclaude$initial()));
            }
        });
        bus.addListener((ClientChatReceivedEvent.Player event) -> event.setMessage(named(event.getMessage())));
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> scroll = 0);
    }

    /** "&lt;Name&gt; words" becomes "Name: words" with the name in colour, as Claude's lines are written. */
    static Component named(Component message) {
        if (!(message.getContents() instanceof TranslatableContents text) || !text.getKey().equals("chat.type.text") || text.getArgs().length != 2) return message;
        Object who = text.getArgs()[0];
        MutableComponent name = who instanceof Component c ? c.copy() : Component.literal(String.valueOf(who));
        return Component.translatable("killclaude.chat.says", name.withColor(NAME & 0xFFFFFF), text.getArgs()[1]).withStyle(message.getStyle());
    }

    /** Where the part stands on this screen. */
    record Place(int left, int bottom, int wide, int tall, float size) {
        static Place now(int w, int h) {
            int[] home = HudLayout.Part.CHAT.home(w, h), box = HudLayout.Part.CHAT.box(w, h);
            return new Place(box[0], box[1] + box[3], home[2], home[3], HudLayout.Part.CHAT.size());
        }

        double x(double screenX) {
            return (screenX - left) / size;
        }

        double y(double screenY) {
            return (screenY - bottom) / size;
        }

        /** Lines an open chat has room for, up to the top of the screen. */
        int rows() {
            return Mth.clamp((int) ((bottom - 8) / size - ROW - GAP - 4) / LINE, 1, MOST);
        }
    }

    private static boolean hidden(Minecraft mc) {
        return mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN;
    }

    /** Wraps what Minecraft keeps to our width. Only when a message came or the width changed. */
    private static void read(Minecraft mc, int wide) {
        List<GuiMessage> all = ((ChatComponentAccess) mc.gui.getChat()).killclaude$messages();
        GuiMessage first = all.isEmpty() ? null : all.getFirst();
        if (all.size() == linesOf && first == newest && wide == linesWide) return;
        int before = LINES.size();
        LINES.clear();
        Font font = mc.font;
        for (GuiMessage message : all) {
            List<FormattedCharSequence> wrapped = ComponentRenderUtils.wrapComponents(Fonts.small(message.content()), wide - 2 * PAD, font);
            for (int i = wrapped.size() - 1; i >= 0; i--) LINES.add(new Line(wrapped.get(i), message.addedTime()));
        }
        // Whoever reads further up goes on reading the same lines.
        if (scroll > 0 && wide == linesWide) scroll += Math.max(0, LINES.size() - before);
        linesOf = all.size();
        newest = first;
        linesWide = wide;
    }

    private static void layer(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        // Open, the screen draws it: over everything else.
        if (mc.screen instanceof ChatScreen || hidden(mc)) return;
        // Our inventory and pause screens stand all over the HUD.
        if (mc.screen instanceof InventoryScreen || mc.screen instanceof PauseScreen pause && pause.showsPauseMenu()) return;
        Place place = Place.now(g.guiWidth(), g.guiHeight());
        read(mc, place.wide);
        if (LINES.isEmpty()) return;
        // Whoever moved Minecraft's chat out of their way (the lobby, above its buttons) moves ours.
        int at = g.guiHeight() - 40;
        var moved = NeoForge.EVENT_BUS.post(new CustomizeGuiOverlayEvent.Chat(mc.getWindow(), g, delta, 0, at));
        boolean all = mc.screen instanceof HudLayoutScreen;
        double clear = mc.options.chatOpacity().get() * 0.9 + 0.1, behind = mc.options.textBackgroundOpacity().get();
        int ticks = mc.gui.getGuiTicks();
        g.pose().pushPose();
        HudLayout.Part.CHAT.raise(g);
        g.pose().translate(place.left + moved.getPosX(), place.bottom + moved.getPosY() - at, 0);
        g.pose().scale(place.size, place.size, 1);
        for (int i = 0; i < LINES.size() && (i + 1) * LINE <= place.tall; i++) {
            Line line = LINES.get(i);
            int age = all ? 0 : ticks - line.added;
            if (age >= STAYS) break;
            double shows = age < STAYS - FADES ? 1 : Mth.clamp((STAYS - age - delta.getGameTimeDeltaPartialTick(false)) / FADES, 0, 1);
            int alpha = (int) (255 * shows * clear);
            if (alpha <= 3) continue;
            int y = -(i + 1) * LINE;
            if (behind > 0) g.fill(0, y, place.wide, y + LINE, (int) (255 * shows * behind) << 24 | Ui.SLATE & 0xFFFFFF);
            g.drawString(mc.font, line.text, PAD, y - RISE, alpha << 24 | Ui.IVORY & 0xFFFFFF, true);
        }
        g.pose().popPose();
    }

    /** The open chat: the box with as many lines as it has room for. The typing row under it is the screen's. */
    static void open(GuiGraphics g, Place place) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc)) return;
        read(mc, place.wide);
        int most = place.rows(), rows = Mth.clamp(LINES.size(), Math.min(most, place.tall / LINE), most);
        scroll = Mth.clamp(scroll, 0, Math.max(0, LINES.size() - rows));
        int floor = -ROW - GAP, top = floor - rows * LINE - 4;
        Ui.panel(g, 0, top, place.wide, floor - top, Ui.EDGE);
        for (int i = 0; i < rows && i + scroll < LINES.size(); i++) {
            g.drawString(mc.font, LINES.get(i + scroll).text, PAD, floor - 2 - (i + 1) * LINE - RISE, Ui.IVORY, false);
        }
        if (LINES.size() > rows) {
            // How far up, on the box's right edge.
            int track = rows * LINE, thumb = Math.max(4, track * rows / LINES.size()), down = (track - thumb) * scroll / (LINES.size() - rows);
            g.fill(place.wide - 3, floor - 2 - down - thumb, place.wide - 2, floor - 2 - down, scroll > 0 ? Ui.CLAY : Ui.SLATE_3);
        }
    }

    /** What is written at this point of the open chat: a link, a name, something to hover over. */
    static @Nullable Style styleAt(Place place, double screenX, double screenY) {
        Minecraft mc = Minecraft.getInstance();
        double x = place.x(screenX) - PAD, y = -ROW - GAP - 2 - place.y(screenY);
        if (hidden(mc) || x < 0 || x > place.wide - 2 * PAD || y <= 0) return null;
        int row = (int) (y / LINE), most = place.rows();
        if (row >= most || row + scroll >= LINES.size()) return null;
        return mc.font.getSplitter().componentStyleAtWidth(LINES.get(row + scroll).text, Mth.floor(x));
    }

    static void scroll(int by) {
        scroll = Math.max(0, scroll + by);
    }

    /** A page of the open chat, less one line. */
    static int page(Place place) {
        return Math.max(1, place.rows() - 1);
    }

    static void closed() {
        scroll = 0;
    }
}
