package com.killclaude.client.map;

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
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The minimap (HUD_AND_UI §3): Diorama draws the ground, we decide when and how it looks at it, and put our frame and
 * our marks on top. Its world map, waypoints, radar and keys are off. This package and {@code mixin/client/map} are the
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

    private static final MapFeed.View[] VIEWS = MapFeed.View.values();
    private static MapFeed.View view = MapFeed.View.NONE;
    private static int run = -1;
    private static boolean settled;

    public static void init(IEventBus modBus) {
        KcNetwork.onMapView = Minimap::accept;
        // After Diorama has read its own settings.
        modBus.addListener(EventPriority.LOWEST, FMLClientSetupEvent.class, event -> event.enqueueWork(Minimap::settle));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Pre.class, event -> tick());
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> view = MapFeed.View.NONE);
        bus.addListener(RenderGuiLayerEvent.Post.class, event -> {
            if (event.getName().equals(Diorama.id("minimap"))) renderOver(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        });
    }

    /** Whether the map cuts the level off above the player's head, for {@code MapSessionMixin}. */
    public static boolean inside() {
        return view == MapFeed.View.INSIDE;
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
    }

    /** What we need of Diorama's settings. Quality and drawing on the graphics card stay the player's choice. */
    private static void settle() {
        for (KeyMapping key : new KeyMapping[] {DioramaClient.OPEN_MAP, DioramaClient.NEW_WAYPOINT, DioramaClient.WAYPOINT_LIST, DioramaClient.ZOOM_IN, DioramaClient.ZOOM_OUT}) {
            key.setKey(InputConstants.UNKNOWN);
        }
        KeyMapping.resetMapping();

        Settings s = Settings.get();
        s.minimapCorner = Settings.Corner.TOP_RIGHT;
        s.minimapCentered = false;
        s.minimapOffsetX = s.minimapOffsetY = MARGIN + FRAME;
        s.minimapSize = SIZE;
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

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!settled) return;
        boolean zone = CombatZones.isCombatZone(mc.level);
        if (!zone) view = MapFeed.View.NONE;
        Settings s = Settings.get();
        s.minimap = view != MapFeed.View.NONE;
        s.minimapPixelsPerBlock = inside() ? ZOOM_INSIDE : ZOOM_OPEN;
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
        for (LocatorPayload.Entry entry : LocatorBar.entries()) {
            Locator.Kind kind = LocatorBar.kind(entry);
            Vec3 target = new Vec3(entry.x(), entry.y(), entry.z());
            boolean teammate = kind == Locator.Kind.TEAMMATE;
            if (teammate && entry.profile() != null && mc.level.getPlayerByUUID(entry.profile()) instanceof Player p) target = p.getPosition(partialTick);
            double dx = (Projection.u(target.x, target.z) - Projection.u(centre.x, centre.z)) * zoom;
            double dy = (Projection.v(target.x, target.y, target.z) - Projection.v(centre.x, centre.y, centre.z)) * zoom;
            // You are there: it would only hide your own arrow.
            if (!teammate && Math.hypot(dx, dy) < PIN) continue;
            // Off the map: held at its edge, in the right direction.
            double reach = size / 2.0 - PIN, over = Math.max(Math.abs(dx), Math.abs(dy)) / reach;
            if (over > 1) {
                dx /= over;
                dy /= over;
            }
            int px = (int) Math.round(x + size / 2.0 + dx), py = (int) Math.round(y + size / 2.0 + dy);
            if (teammate) {
                boolean blink = entry.downed() && Util.getMillis() / BLINK_MS % 2 == 0;
                dot(g, px, py, !entry.downed() ? Ui.HEALTH : blink ? Ui.RED : 0xFF701818);
            } else {
                LocatorBar.icon(g, kind, entry.colour(), px - 4, py - 4, 1, 1);
            }
        }
    }

    private static void dot(GuiGraphics g, int x, int y, int colour) {
        g.fill(x - 2, y - 2, x + 3, y + 3, Ui.SLATE);
        g.fill(x - 1, y - 1, x + 2, y + 2, colour);
    }
}
