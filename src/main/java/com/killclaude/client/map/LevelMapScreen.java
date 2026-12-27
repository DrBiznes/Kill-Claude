package com.killclaude.client.map;

import com.killclaude.client.hud.LocatorBar;
import com.killclaude.client.hud.Ui;
import com.killclaude.net.LocatorPayload;
import com.killclaude.net.MapViewPayload;
import com.killclaude.net.TravelPayload;
import com.killclaude.run.Locator;
import dev.diorama.DioramaClient;
import dev.diorama.MapSession;
import dev.diorama.Projection;
import dev.diorama.render.MapViewport;
import dev.diorama.render.Markers;
import java.util.ArrayList;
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
    /** How near the mouse has to be to a mark to ask for its name. */
    private static final double HOVER = 8;

    private final MapViewport viewport = new MapViewport();
    private double centreU, centreV, zoom;

    /** @param travel the place a click takes you to, or -1 */
    private record Mark(float x, float y, Component name, int colour, int travel, Runnable draw) {}

    /** Where a click takes you to a place: its icon and its name, as they were last drawn, the one on top first. */
    private record Target(Rect box, int place) {}

    private final List<Target> targets = new ArrayList<>();
    /** How far the mouse has moved since the button went down. */
    private double dragged;

    private record Rect(double x0, double y0, double x1, double y1) {
        boolean contains(double x, double y) {
            return x >= x0 && x < x1 && y >= y0 && y < y1;
        }

        boolean touches(Rect o) {
            return x0 < o.x1 && o.x0 < x1 && y0 < o.y1 && o.y0 < y1;
        }
    }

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
        Ui.edge(g, x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4, Ui.EDGE);

        float smooth = minecraft.getTimer().getGameTimeDeltaPartialTick(true);
        marks(g, new ScreenRectangle(x0, y0, x1 - x0, y1 - y0), mouseX, mouseY, smooth);
        Component help = Component.translatable(Minimap.places().isEmpty() ? "killclaude.big_map.help" : "killclaude.big_map.help_hub", DioramaClient.OPEN_MAP.getTranslatedKeyMessage());
        g.drawCenteredString(font, help, width / 2, height - 11, Ui.OAT_DARK);
        g.drawCenteredString(font, title, width / 2, 2, Ui.IVORY);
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
        // The most important last: it is drawn on top, and keeps its name when two are too close for both.
        List<Mark> marks = new ArrayList<>();
        List<MapViewPayload.Place> places = Minimap.places();
        for (int i = places.size() - 1; i >= 0; i--) {
            MapViewPayload.Place place = places.get(i);
            marks.add(mark(place.pos(), place.name(), Ui.PLATE, i, () -> Ui.place(g, new ItemStack(place.icon()), Ui.PLATE)));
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

        // An item icon has depth, so each mark stands clear in front of the one before.
        int depth = 0;
        g.enableScissor(map.left(), map.top(), map.right(), map.bottom());
        for (Mark mark : marks) {
            g.pose().pushPose();
            g.pose().translate(mark.x, mark.y, depth += 100);
            mark.draw.run();
            g.pose().popPose();
        }
        Vec3 you = minecraft.player.getPosition(partialTick);
        g.pose().pushPose();
        g.pose().translate(0, 0, depth += 100);
        Markers.player(g, (float) screenX(Projection.u(you.x, you.z)), (float) screenY(Projection.v(you.x, you.y, you.z)),
                Markers.onMap(minecraft.player.getViewYRot(partialTick)), 6);
        g.disableScissor();

        List<Mark> naming = new ArrayList<>(marks.reversed());
        Mark hovered = naming.stream().min(java.util.Comparator.comparingDouble(m -> Math.hypot(m.x - mouseX, m.y - mouseY)))
                .filter(m -> Math.hypot(m.x - mouseX, m.y - mouseY) < HOVER).orElse(null);
        if (hovered != null) {
            naming.remove(hovered);
            naming.addFirst(hovered);
        }
        int aimed = aimed(mouseX, mouseY);
        targets.clear();
        for (Mark mark : naming) {
            if (mark.travel >= 0 && map.containsPoint((int) mark.x, (int) mark.y)) targets.add(new Target(new Rect(mark.x - 6, mark.y - 6, mark.x + 6, mark.y + 6), mark.travel));
        }
        List<Rect> taken = new ArrayList<>();
        for (Mark mark : naming) {
            if (mark.name == null || !map.containsPoint((int) mark.x, (int) mark.y)) continue;
            int w = font.width(mark.name) + 8;
            double left = Mth.clamp(mark.x - w / 2.0, 2, width - w - 2);
            Rect box = new Rect(left, mark.y + 6, left + w, mark.y + 19);
            if (taken.stream().anyMatch(box::touches)) continue;
            taken.add(box);
            if (mark.travel >= 0) targets.add(new Target(box, mark.travel));
            boolean lit = mark.travel >= 0 && mark.travel == aimed;
            g.pose().pushPose();
            g.pose().translate(Ui.snap(box.x0), Ui.snap(box.y0), 0);
            Ui.panel(g, 0, 0, w, 13, lit ? Ui.EDGE : mark.colour);
            g.drawString(font, mark.name, 4, 3, Ui.IVORY, false);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        dragged = 0;
        return super.mouseClicked(x, y, button);
    }

    /** The place a click here would take you to, or -1. */
    private int aimed(double x, double y) {
        return targets.stream().filter(target -> target.box.contains(x, y)).mapToInt(Target::place).findFirst().orElse(-1);
    }

    /** Where on the screen a place can be clicked, for the robot; null while it can't be. */
    double @Nullable [] clickable(int place) {
        return targets.stream().filter(target -> target.place == place).map(target -> new double[] {(target.box.x0 + target.box.x1) / 2, (target.box.y0 + target.box.y1) / 2})
                .filter(at -> aimed(at[0], at[1]) == place).findFirst().orElse(null);
    }

    /** On letting go, so that dragging the map by one of its places moves the map. */
    @Override
    public boolean mouseReleased(double x, double y, int button) {
        int aimed = aimed(x, y);
        if (button != 0 || dragged > 4 || aimed < 0) return super.mouseReleased(x, y, button);
        PacketDistributor.sendToServer(new TravelPayload(aimed));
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
