package com.killclaude.client.map;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.HudLayout;
import com.killclaude.client.hud.LocatorBar;
import com.killclaude.client.hud.Ui;
import com.killclaude.combat.CombatZones;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LocatorPayload;
import com.killclaude.net.MapViewPayload;
import com.killclaude.run.Locator;
import com.killclaude.run.MapFeed;
import com.mojang.blaze3d.platform.InputConstants;
import dev.diorama.Diorama;
import dev.diorama.DioramaClient;
import dev.diorama.MapSession;
import dev.diorama.MinimapHud;
import dev.diorama.Projection;
import dev.diorama.Settings;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * The minimap (HUD_AND_UI §3): Diorama draws the ground, we decide when and how it looks at it, and put our frame and
 * our marks on top. Its waypoints and radar are off, and of its keys only the one that opens
 * the map is left, which opens ours ({@link LevelMapScreen}). This package and {@code mixin/client/map} are the
 * only places that touch Diorama. Client thread only.
 */
public final class Minimap {
    private Minimap() {}

    /** The ground, without the frame; one of Diorama's sizes, which go in steps of 8. With the frame it is as wide as the difficulty box. */
    private static final int SIZE = 72;
    /** A clay line around a dark one. */
    private static final int FRAME = 2;
    private static final int MARGIN = 6;
    /** GUI pixels for a block. Diorama only knows some steps ({@link Settings#ZOOMS}). */
    private static final double ZOOM_OPEN = 1, ZOOM_INSIDE = 1.5;
    /** How far from the edge a goal beyond it is held. */
    private static final int PIN = 6;
    private static final long BLINK_MS = 400;
    /** The face of somebody in another part of the layer. */
    static final float AWAY_SHADE = 0.6f;

    private static final MapFeed.View[] VIEWS = MapFeed.View.values();
    private static MapFeed.View view = MapFeed.View.NONE;
    private static int run = -1;
    private static @Nullable AABB zone;
    private static List<MapViewPayload.Place> places = List.of();
    /** The world all of this was said about. */
    private static @Nullable ClientLevel level;
    private static boolean settled;

    public static void init(IEventBus modBus) {
        KcNetwork.onMapView = Minimap::accept;
        // After Diorama has read its own settings.
        modBus.addListener(EventPriority.LOWEST, FMLClientSetupEvent.class, event -> event.enqueueWork(Minimap::settle));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Pre.class, event -> tick());
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> forget());
        bus.addListener(RenderGuiLayerEvent.Post.class, event -> {
            if (event.getName().equals(Diorama.id("minimap"))) renderOver(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(true));
        });
    }

    /** Whether the map cuts the level off above the player's head, for {@code MapSessionMixin}. */
    public static boolean inside() {
        return view == MapFeed.View.INSIDE;
    }

    /** The level the player is in, in world coordinates; null when there is none to show. */
    static @Nullable AABB zone() {
        return zone;
    }

    /** What the level wants to be found again. On the locator bar and the big map, not on the minimap: they are too many for it. */
    public static List<MapViewPayload.Place> places() {
        return places;
    }

    public static boolean canOpen() {
        return zone != null;
    }

    /** The big map, as its key opens it. */
    public static void open() {
        if (canOpen()) Minecraft.getInstance().setScreen(new LevelMapScreen());
    }

    /** Clicks a place on the open big map, as a player would, for the robot. @return false while it can't be clicked */
    public static boolean click(int place) {
        if (!(Minecraft.getInstance().screen instanceof LevelMapScreen map)) return false;
        double[] at = map.clickable(place);
        return at != null && (map.mouseClicked(at[0], at[1], 0) | map.mouseReleased(at[0], at[1], 0));
    }

    /** Puts the mouse on a place on the open big map, for the robot's pictures. */
    public static void point(int place) {
        Minecraft mc = Minecraft.getInstance();
        double[] at = mc.screen instanceof LevelMapScreen map ? map.clickable(place) : null;
        double scale = mc.getWindow().getGuiScale();
        if (at == null) return;
        try {
            // As if the system had said so: a window without the focus can't move the real one.
            var move = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            move.setAccessible(true);
            move.invoke(mc.mouseHandler, mc.getWindow().getWindow(), at[0] * scale, at[1] * scale);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void forget() {
        view = MapFeed.View.NONE;
        zone = null;
        places = List.of();
    }

    /** The first free row under the map, or {@code otherwise} while it isn't there. The map is drawn after the HUD, so this is where it was a frame ago. */
    public static int bottom(int otherwise) {
        int[] at = MinimapHud.shown();
        return at == null ? otherwise : at[1] + at[2] + FRAME + 2;
    }

    private static void accept(MapViewPayload payload) {
        // The same ground, but nobody has been there in this run.
        if (run != payload.run() && run >= 0) MapSession.close(false);
        run = payload.run();
        view = VIEWS[Mth.clamp(payload.view(), 0, VIEWS.length - 1)];
        zone = payload.zone();
        places = payload.places();
        level = Minecraft.getInstance().level;
    }

    /** What we need of Diorama's settings. Quality and drawing on the graphics card stay the player's choice. */
    private static void settle() {
        for (KeyMapping key : new KeyMapping[] {DioramaClient.NEW_WAYPOINT, DioramaClient.WAYPOINT_LIST, DioramaClient.ZOOM_IN, DioramaClient.ZOOM_OUT}) {
            key.setKey(InputConstants.UNKNOWN);
        }
        KeyMapping.resetMapping();

        Settings s = Settings.get();
        s.minimapCorner = Settings.Corner.TOP_RIGHT;
        s.minimapCentered = false;
        place(s);
        s.minimapShape = Settings.Shape.SQUARE;
        s.minimapFrame = Settings.Frame.NONE;
        s.minimapLockNorth = true;
        s.compass = s.coordinates = s.biome = false;
        s.gameTime = Settings.GameTime.OFF;
        // Our levels stand at one time of day.
        s.dayNight = Settings.DayNight.DAY;
        s.radarOnMinimap = false;
        s.waypointsOnMap = s.waypointsInWorld = s.deathMarkers = s.bedMarkers = s.portalMarkers = false;
        s.drawings = Settings.DrawingsShown.OFF;
        s.claims = Settings.ClaimsShown.OFF;
        s.worldBorder = Settings.WorldBorderShown.OFF;
        s.spawnSpots = Settings.SpawnSpots.OFF;
        s.chunkGrid = s.slimeChunks = false;
        s.webMap = Settings.WebMap.OFF;
        // Which view is the level's choice (MapSessionMixin), so none of its own guesses.
        s.autoCaves = true;
        s.preferSurface = false;
        s.legibleCaves = false;
        s.alwaysFogOfWar = true;
        // Would show the whole level from the save.
        s.mapSavedChunks = false;
        s.apply();
        settled = true;
    }

    /** Where the player put it and how big ({@code HudLayout}). Diorama counts from the top right corner, and its sizes go in steps of 8. */
    private static void place(Settings s) {
        Minecraft mc = Minecraft.getInstance();
        HudLayout.Part part = HudLayout.Part.MAP;
        int size = Math.max(40, Math.round(SIZE * part.size() / 8) * 8);
        s.minimapSize = size;
        s.minimapOffsetX = Math.max(FRAME, MARGIN + FRAME - part.dx(mc.getWindow().getGuiScaledWidth()));
        s.minimapOffsetY = Math.max(FRAME, MARGIN + FRAME + part.dy(mc.getWindow().getGuiScaledHeight()));
    }

    /** The layout changed. */
    public static void laidOut() {
        if (!settled) return;
        place(Settings.get());
        Settings.get().apply();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!settled) return;
        if (mc.level != level || !CombatZones.isCombatZone(mc.level)) {
            level = mc.level;
            forget();
        }
        // Before Diorama looks at it.
        while (DioramaClient.OPEN_MAP.consumeClick()) {
            if (mc.screen == null && zone != null) mc.setScreen(new LevelMapScreen());
        }
        Settings s = Settings.get();
        // Seen from the side the place itself is the map, and its way out may be in this corner (docs/CAMERA.md §3b).
        s.minimap = view != MapFeed.View.NONE && !com.killclaude.camera.client.CameraClient.side();
        s.minimapPixelsPerBlock = inside() ? ZOOM_INSIDE : ZOOM_OPEN;
        // The window or the GUI scale may have changed, and the offsets are shares of the screen.
        place(s);
    }

    // ---- What we draw over it --------------------------------------------------------------------

    private static void renderOver(GuiGraphics g, float partialTick) {
        int[] at = MinimapHud.shown();
        Minecraft mc = Minecraft.getInstance();
        if (at == null || mc.player == null) return;
        int x = at[0], y = at[1], size = at[2];
        g.renderOutline(x - 1, y - 1, size + 2, size + 2, Ui.SLATE);
        Ui.edge(g, x - FRAME, y - FRAME, size + 2 * FRAME, size + 2 * FRAME, Ui.EDGE);

        Vec3 centre = mc.player.getPosition(partialTick);
        double zoom = Settings.get().zoom();
        // Not under a roof: there the map shows one floor, and the pipes hang over the house.
        if (!inside()) {
            g.enableScissor(x, y, x + size, y + size);
            MapTubes.draw(g, mc.level, x + size / 2.0 - Projection.u(centre.x, centre.z) * zoom, y + size / 2.0 - Projection.v(centre.x, centre.y, centre.z) * zoom, zoom, x, y, x + size, y + size);
            g.disableScissor();
        }

        if (!places.isEmpty() && !DioramaClient.OPEN_MAP.isUnbound()) {
            // Where there is time to learn it: in the hub.
            Component key = Fonts.small(DioramaClient.OPEN_MAP.getTranslatedKeyMessage());
            int w = mc.font.width(key) + 7;
            Ui.panel(g, x + size - w, y + size - 13, w, 13, Ui.PLATE);
            g.drawString(mc.font, key, x + size - w + 4, y + size - 11, Ui.IVORY, false);
        }

        for (LocatorPayload.Entry entry : LocatorBar.entries()) {
            Locator.Kind kind = LocatorBar.kind(entry);
            Vec3 target = new Vec3(entry.x(), entry.y(), entry.z());
            boolean teammate = kind == Locator.Kind.TEAMMATE;
            if (teammate && !entry.away() && entry.profile() != null && mc.level.getPlayerByUUID(entry.profile()) instanceof Player p) target = p.getPosition(partialTick);
            double dx = (Projection.u(target.x, target.z) - Projection.u(centre.x, centre.z)) * zoom;
            double dy = (Projection.v(target.x, target.y, target.z) - Projection.v(centre.x, centre.y, centre.z)) * zoom;
            // You are there: it would only hide your own arrow.
            if (!teammate && Math.hypot(dx, dy) < PIN) continue;
            // Off the map: held at its edge, in the right direction.
            double reach = size / 2.0 - PIN, over = Math.max(Math.abs(dx), Math.abs(dy)) / reach;
            // A shop or a chest is no goal: it shows once it is on the map.
            if (over > 1 && (entry.mapOnly() || entry.find())) continue;
            if (over > 1) {
                dx /= over;
                dy /= over;
            }
            int beside = teammate ? LocatorBar.beside(entry) : 0;
            dx += dx + beside > reach ? -beside : beside;
            g.pose().pushPose();
            g.pose().translate(Ui.snap(x + size / 2.0 + dx), Ui.snap(y + size / 2.0 + dy), 0);
            if (teammate) {
                boolean blink = entry.downed() && Util.getMillis() / BLINK_MS % 2 == 0;
                if (entry.profile() == null) dot(g, Ui.HEALTH);
                else Ui.friend(g, entry.profile(), !entry.downed() ? Ui.HEALTH : blink ? Ui.RED : 0xFF701818, entry.away() ? AWAY_SHADE : 1);
            } else {
                g.pose().translate(-4.5f, -4.5f, 0);
                LocatorBar.icon(g, kind, entry.colour(), 0, 0, 1, 1);
            }
            g.pose().popPose();
        }
    }

    private static void dot(GuiGraphics g, int colour) {
        g.fill(-2, -2, 3, 3, Ui.SLATE);
        g.fill(-1, -1, 2, 2, colour);
    }
}
