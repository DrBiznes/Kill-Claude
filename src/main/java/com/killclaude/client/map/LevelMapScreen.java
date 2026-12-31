package com.killclaude.client.map;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.LocatorBar;
import com.killclaude.client.hud.Ui;
import com.killclaude.net.LocatorPayload;
import com.killclaude.net.MapViewPayload;
import com.killclaude.net.TravelPayload;
import com.killclaude.run.Locator;
import com.killclaude.world.tube.TubeNet;
import dev.diorama.DioramaClient;
import dev.diorama.MapSession;
import dev.diorama.Projection;
import dev.diorama.render.MapViewport;
import dev.diorama.render.Markers;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The big map (HUD_AND_UI §3): the level you are in and nothing beyond it, as far as you have seen it. Diorama draws the
 * ground; its own full map has too much we would have to take away. Drag to move, scroll to zoom, click one of the hub's places to go there. The game goes on behind it.
 */
final class LevelMapScreen extends Screen {
    private static final double ZOOM_MAX = 6, ZOOM_STEP = 1.25;
    /** Between the map and the edge of the screen. */
    private static final int MARGIN = 14;
    /** Room round the outermost marks when it opens, and the fewest blocks it opens on, across. */
    private static final int ROOM = 50;
    private static final double OPENS_ON = 160;
    /** How near the mouse has to be to a mark to see its name, and to click it. */
    private static final double HOVER = 8;

    private final MapViewport viewport = new MapViewport();
    private double centreU, centreV, zoom;

    /** @param travel the place a click takes you to, or -1 */
    private record Mark(float x, float y, Component name, int colour, int travel, Runnable draw) {}

    /** The marks as they were last drawn, the one on top first. */
    private List<Mark> shown = List.of();
    /** How far the mouse has moved since the button went down. */
    private double dragged;

    private record Rect(double x0, double y0, double x1, double y1) {}

    LevelMapScreen() {
        super(Component.translatable("killclaude.big_map.title"));
    }

    /** The level on Diorama's slanted plane: x is east, y is south and down. Null while there is no level to show. */
    private static Rect zone() {
        AABB zone = Minimap.zone();
        return zone == null ? null : new Rect(Projection.u(zone.minX, zone.minZ), Projection.v(zone.minX, zone.maxY, zone.minZ),
                Projection.u(zone.maxX, zone.maxZ), Projection.v(zone.maxX, zone.minY, zone.maxZ));
    }

    @Override
    protected void init() {
        if (zoom != 0) return;
        // Opens on you and everything that is marked.
        List<Vec3> all = new ArrayList<>(List.of(minecraft.player.position()));
        Minimap.places().forEach(place -> all.add(place.pos()));
        LocatorBar.entries().forEach(entry -> all.add(new Vec3(entry.x(), entry.y(), entry.z())));
        var across = all.stream().mapToDouble(at -> Projection.u(at.x, at.z)).summaryStatistics();
        var down = all.stream().mapToDouble(at -> Projection.v(at.x, at.y, at.z)).summaryStatistics();
        centreU = (across.getMin() + across.getMax()) / 2;
        centreV = (down.getMin() + down.getMax()) / 2;
        double fits = Math.min((width - 2 * ROOM) / Math.max(1, across.getMax() - across.getMin()), (height - 2 * ROOM) / Math.max(1, down.getMax() - down.getMin()));
        zoom = Mth.clamp(Math.min(fits, width / OPENS_ON), MapViewport.DETAILED_ZOOM, ZOOM_MAX);
    }

    /** The middle of the view on one axis: never past the level's edge, and the level in the middle when all of it fits. */
    private static double hold(double centre, double from, double to, double half) {
        return to - from <= 2 * half ? (from + to) / 2 : Mth.clamp(centre, from + half, to - half);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MapSession session = MapSession.get();
        Rect zone = zone();
        if (session == null || zone == null || minecraft.player == null) {
            onClose();
            return;
        }
        g.fill(0, 0, width, height, Ui.SLATE);
        double halfWidth = (width / 2.0 - MARGIN) / zoom, halfHeight = (height / 2.0 - MARGIN) / zoom;
        centreU = hold(centreU, zone.x0, zone.x1, halfWidth);
        centreV = hold(centreV, zone.y0, zone.y1, halfHeight);

        // Only as much of the screen as the level covers: what stands next to it in the world is another level.
        int x0 = Math.max(MARGIN, Mth.ceil(screenX(zone.x0))), x1 = Math.min(width - MARGIN, Mth.floor(screenX(zone.x1)));
        int y0 = Math.max(MARGIN, Mth.ceil(screenY(zone.y0))), y1 = Math.min(height - MARGIN, Mth.floor(screenY(zone.y1)));
        if (x1 <= x0 || y1 <= y0) return;
        viewport.draw(g, session.map(), new MapViewport.View(x0, y0, x1 - x0, y1 - y0, centreU + ((x0 + x1) / 2.0 - width / 2.0) / zoom,
                centreV + ((y0 + y1) / 2.0 - height / 2.0) / zoom, zoom, session.autoLayer(minecraft.player)));
        g.enableScissor(x0, y0, x1, y1);
        MapTubes.draw(g, minecraft.level, width / 2.0 - centreU * zoom, height / 2.0 - centreV * zoom, zoom, x0, y0, x1, y1);
        g.disableScissor();
        Ui.edge(g, x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4, Ui.EDGE);

        float smooth = minecraft.getTimer().getGameTimeDeltaPartialTick(true);
        marks(g, new ScreenRectangle(x0, y0, x1 - x0, y1 - y0), mouseX, mouseY, smooth);
        Component help = Component.translatable(Minimap.places().isEmpty() ? "killclaude.big_map.help" : "killclaude.big_map.help_hub", KeyCaps.of(DioramaClient.OPEN_MAP));
        g.drawCenteredString(font, Fonts.small(help), width / 2, height - 12, Ui.OAT_DARK);
        g.drawCenteredString(font, Fonts.display(title), width / 2, 2, Ui.IVORY);
    }

    private double screenX(double u) {
        return width / 2.0 + (u - centreU) * zoom;
    }

    private double screenY(double v) {
        return height / 2.0 + (v - centreV) * zoom;
    }

    private Mark mark(Vec3 at, Component name, int colour, int travel, Runnable draw) {
        return new Mark(Ui.snap(screenX(Projection.u(at.x, at.z))), Ui.snap(screenY(Projection.v(at.x, at.y, at.z))), name, colour, travel, draw);
    }

    private void marks(GuiGraphics g, ScreenRectangle map, int mouseX, int mouseY, float partialTick) {
        // The most important last: it is drawn on top.
        List<Mark> marks = new ArrayList<>();
        List<MapViewPayload.Place> places = Minimap.places();
        for (int i = places.size() - 1; i >= 0; i--) {
            MapViewPayload.Place place = places.get(i);
            marks.add(mark(place.pos(), place.name(), Ui.PLATE, i, () -> Ui.place(g, new ItemStack(place.icon()), Ui.PLATE)));
        }
        // A station's name, for whoever points at the ball over it. Under everything else: most stand at a place that has a name.
        for (TubeNet.Stop stop : MapTubes.stops(minecraft.level)) {
            marks.add(0, mark(stop.junction(), Component.translatable("killclaude.big_map.tube", Component.translatable("killclaude.tube.to." + stop.id() + ".1")), MapTubes.ORANGE, -1, () -> {}));
        }
        List<Mark> friends = new ArrayList<>();
        for (LocatorPayload.Entry entry : LocatorBar.entries()) {
            Vec3 at = new Vec3(entry.x(), entry.y(), entry.z());
            Locator.Kind kind = LocatorBar.kind(entry);
            if (kind != Locator.Kind.TEAMMATE) {
                marks.add(mark(at, entry.label(), entry.colour() == 0xFFFFFF ? Ui.EDGE : 0xFF000000 | entry.colour(), -1, () -> {
                    g.pose().translate(-4.5f, -4.5f, 0);
                    LocatorBar.icon(g, kind, entry.colour(), 0, 0, 1, 1);
                }));
            } else if (entry.profile() != null) {
                if (!entry.away() && minecraft.level.getPlayerByUUID(entry.profile()) instanceof Player player) at = player.getPosition(partialTick);
                PlayerInfo info = minecraft.player.connection.getPlayerInfo(entry.profile());
                int colour = entry.downed() ? Ui.RED : Ui.HEALTH;
                Component name = info == null ? null : Component.literal(info.getProfile().getName());
                if (name != null && entry.away()) name = Component.translatable("killclaude.big_map.away", name, entry.label());
                int beside = LocatorBar.beside(entry);
                Mark friend = mark(at, name, colour, -1, () -> Ui.friend(g, entry.profile(), colour, entry.away() ? Minimap.AWAY_SHADE : 1));
                friends.add(new Mark(friend.x + beside, friend.y, name, colour, -1, friend.draw));
            }
        }
        marks.addAll(friends);

        shown = marks.reversed().stream().filter(mark -> map.containsPoint((int) mark.x, (int) mark.y)).toList();
        Mark pointed = pointed(mouseX, mouseY);

        // An item icon has depth, so each mark stands clear in front of the one before.
        int depth = 0;
        g.enableScissor(map.left(), map.top(), map.right(), map.bottom());
        for (Mark mark : marks) {
            g.pose().pushPose();
            g.pose().translate(mark.x, mark.y, depth += 100);
            if (mark == pointed && mark.travel >= 0) g.renderOutline(-6, -6, 12, 12, Ui.IVORY);
            mark.draw.run();
            g.pose().popPose();
        }
        Vec3 you = minecraft.player.getPosition(partialTick);
        g.pose().pushPose();
        g.pose().translate(0, 0, depth += 100);
        Markers.player(g, (float) screenX(Projection.u(you.x, you.z)), (float) screenY(Projection.v(you.x, you.y, you.z)),
                Markers.onMap(minecraft.player.getViewYRot(partialTick)), 6);
        g.disableScissor();

        // Only the one you point at has its name: all of them at once hide the map.
        if (pointed != null && pointed.name != null) {
            int w = font.width(pointed.name) + 8;
            g.pose().translate(Ui.snap(Mth.clamp(pointed.x - w / 2.0, 2, width - w - 2)), Ui.snap(pointed.y + (pointed.y + 21 > map.bottom() ? -21 : 8)), 0);
            Ui.panel(g, 0, 0, w, 13, pointed.travel >= 0 ? Ui.EDGE : pointed.colour);
            g.drawString(font, pointed.name, 4, 3, Ui.IVORY, false);
        }
        g.pose().popPose();
    }

    /** The mark under the mouse, or null. */
    private @Nullable Mark pointed(double x, double y) {
        return shown.stream().filter(mark -> Math.hypot(mark.x - x, mark.y - y) < HOVER)
                .min(Comparator.comparingDouble(mark -> Math.hypot(mark.x - x, mark.y - y))).orElse(null);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        dragged = 0;
        return super.mouseClicked(x, y, button);
    }

    /** Where on the screen a place can be clicked, for the robot; null while it can't be. */
    double @Nullable [] clickable(int place) {
        return shown.stream().filter(mark -> mark.travel == place && pointed(mark.x, mark.y) == mark).map(mark -> new double[] {mark.x, mark.y}).findFirst().orElse(null);
    }

    /** On letting go, so that dragging the map by one of its places moves the map. */
    @Override
    public boolean mouseReleased(double x, double y, int button) {
        Mark pointed = pointed(x, y);
        if (button != 0 || dragged > 4 || pointed == null || pointed.travel < 0) return super.mouseReleased(x, y, button);
        PacketDistributor.sendToServer(new TravelPayload(pointed.travel));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        onClose();
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        dragged += Math.hypot(dx, dy);
        centreU -= dx / zoom;
        centreV -= dy / zoom;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        double next = Mth.clamp(zoom * Math.pow(ZOOM_STEP, scrollY), MapViewport.DETAILED_ZOOM, ZOOM_MAX);
        // What is under the mouse stays there.
        centreU += (x - width / 2.0) * (1 / zoom - 1 / next);
        centreV += (y - height / 2.0) * (1 / zoom - 1 / next);
        zoom = next;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (!DioramaClient.OPEN_MAP.matches(key, scancode)) return super.keyPressed(key, scancode, modifiers);
        onClose();
        return true;
    }

    @Override
    public void removed() {
        viewport.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
