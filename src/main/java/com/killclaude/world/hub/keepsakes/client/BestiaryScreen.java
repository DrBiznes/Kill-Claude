package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.KcIds;
import com.killclaude.client.hubscreen.Grid;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Ui;
import com.killclaude.enemy.Enemy;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubMuseum;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.Curator;
import com.killclaude.world.hub.keepsakes.Keepsakes;
import com.killclaude.world.hub.people.ResidentEntity;
import java.util.List;
import java.util.Objects;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The curator's screen (docs/HUB.md §2b): the bestiary in one place. On the left everybody you have met, in the order you met them, and a
 * cloth for each case that is still free; in the middle the one you picked; on the right Claude's note, how many you beat and where it
 * stands. A second page has the bosses you have beaten, and says nothing of the others. Its build: docs/HUD_AND_UI.md §2q.
 */
public final class BestiaryScreen extends HubScreen {
    private static final String KEY = "killclaude.museum.screen.";
    private static final int COLUMNS = 4, ROWS = 5, CELL_W = 31, CELL_H = 26, TAB = 13, STAGE = 96;
    private static final int IDLE_LINES = 3;
    private static final double LEAVES_AT = 12;
    private static final ItemStack CLOTH = new ItemStack(Blocks.WHITE_WOOL);
    /** Its own figures: these turn their heads, and the ones in the hall must not. */
    static final Figures FIGURES = new Figures();

    private final Grid grid = new Grid(COLUMNS, ROWS, CELL_W, CELL_H);
    private final int idle = (int) (Util.getMillis() / 1000 % IDLE_LINES) + 1;
    private boolean bosses;
    /** The one in the middle, by its id, for each page. */
    private String picked = "", pickedBoss = "";

    BestiaryScreen() {
        super(Component.translatable(KEY + "title"));
    }

    private static Bestiary mine() {
        return MyProfile.get(Bestiary.PART);
    }

    /** Everybody this player has met and this build knows, in the order of meeting. */
    private static List<Enemy<?>> met() {
        return mine().inOrder().stream().<Enemy<?>>map(id -> Keepsakes.exhibits().stream().filter(e -> e.id().equals(KcIds.id(id))).findFirst().orElse(null)).filter(Objects::nonNull).toList();
    }

    private List<Enemy<?>> shown() {
        return bosses ? BossGallery.beaten(mine()) : met();
    }

    /** For the robot too. */
    public void page(boolean ofBosses) {
        bosses = ofBosses;
        grid.top();
    }

    private @Nullable Enemy<?> one(List<Enemy<?>> shown) {
        String id = bosses ? pickedBoss : picked;
        return shown.stream().filter(e -> e.id().getPath().equals(id)).findFirst().orElse(shown.isEmpty() ? null : shown.getFirst());
    }

    @Override
    protected ResourceLocation face() {
        if (minecraft.level != null) for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof ResidentEntity resident && resident.skin().startsWith(Curator.ID)) return HubClient.skin(resident.skin());
        }
        return HubClient.skin(Curator.ID);
    }

    @Override
    protected Component line() {
        if (bosses && BossGallery.beaten(mine()).isEmpty()) return Component.translatable(KEY + "no_bosses");
        if (!bosses && met().isEmpty()) return Component.translatable(KEY + "nobody");
        return Component.translatable(KEY + "idle." + idle);
    }

    @Override
    protected boolean here() {
        return HubLayout.of(minecraft.level) == HubLayout.LAND && Vec3.atCenterOf(HubLayout.LAND.world(HubMuseum.DESK)).closerThan(minecraft.player.position(), LEAVES_AT);
    }

    @Override
    protected Component foot() {
        Bestiary mine = mine();
        return Component.translatable(KEY + "foot", met().size(), Keepsakes.exhibits().size(), BossGallery.beaten(mine).size());
    }

    @Override
    protected void layout() {
        grid.at(x + PAD, bodyY() + TAB + GAP);
    }

    private int tabWide() {
        return (grid.wide() - GAP) / 2;
    }

    /** 0 and 1 are the pages, -1 is neither. */
    private int tabAt(double mouseX, double mouseY) {
        for (int i = 0; i < 2; i++) if (in(mouseX, mouseY, x + PAD + i * (tabWide() + GAP), bodyY(), tabWide(), TAB)) return i;
        return -1;
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        List<Enemy<?>> shown = shown();
        Bestiary mine = mine();
        int over = tabAt(mouseX, mouseY);
        for (int i = 0; i < 2; i++) {
            int tx = x + PAD + i * (tabWide() + GAP);
            boolean on = bosses == (i == 1);
            g.fill(tx + 1, bodyY() + 1, tx + tabWide() - 1, bodyY() + TAB - 1, on ? Ui.SLATE_3 : Ui.SLATE_2);
            Ui.edge(g, tx, bodyY(), tabWide(), TAB, on ? Ui.IVORY : over == i ? Ui.CLAY : Ui.SLATE_3);
            g.drawCenteredString(font, Component.translatable(KEY + (i == 0 ? "enemies" : "bosses")), tx + tabWide() / 2, bodyY() + 3, on ? Ui.IVORY : Ui.OAT_DARK);
        }
        if (over >= 0) about(Component.translatable(KEY + (over == 0 ? "enemies" : "bosses") + ".about"));

        // A cloth for every case that is still free. Of the bosses only the beaten ones are here at all.
        int cells = bosses ? shown.size() : Math.max(shown.size(), Keepsakes.exhibits().size());
        Enemy<?> one = one(shown);
        int under = grid.draw(g, mouseX, mouseY, cells, one == null ? -1 : shown.indexOf(one), null, (gg, i, cx, cy, hover) -> {
            if (i >= shown.size()) {
                gg.renderItem(CLOTH, cx + (CELL_W - 16) / 2, cy + (CELL_H - 16) / 2);
                return;
            }
            Enemy<?> enemy = shown.get(i);
            Mob figure = FIGURES.of("cell_" + enemy.id().getPath(), enemy);
            if (figure == null) return;
            // It looks a little past you, and at you when the mouse is on it.
            int lx = hover ? mouseX : cx + CELL_W / 2 - 30, ly = hover ? mouseY : cy + 4;
            InventoryScreen.renderEntityInInventoryFollowsMouse(gg, cx + 1, cy + 1, cx + CELL_W - 1, cy + CELL_H - 1, size(enemy, CELL_W - 8, CELL_H - 6), 0.0625f, lx, ly, figure);
        });
        if (under >= shown.size()) about(Component.translatable(KEY + "covered"));
        else if (under >= 0) about(Component.translatable(KEY + "look", shown.get(under).get().getDescription()));

        int sx = x + PAD + grid.wide() + GAP + 2, sy = bodyY(), tall = bodyTall();
        Parts.stage(g, font, sx, sy, STAGE, tall, one == null);
        int rx = sx + STAGE + GAP + 2, rw = x + WIDE - PAD - rx;
        if (one == null) {
            Parts.text(g, font, Component.translatable(KEY + (bosses ? "no_bosses.side" : "nobody.side")), rx, sy + 2, rw, 8, Ui.OAT_DARK);
            return;
        }
        String id = one.id().getPath();
        int beaten = mine.beaten(id), place = shown.indexOf(one);
        Mob figure = FIGURES.of(id, one);
        if (figure != null) Parts.figure(g, sx, sy, STAGE, tall, figure, size(one, STAGE - 16, tall - 44), mouseX, mouseY);
        Component count = beaten == 0 ? Component.translatable("killclaude.museum.never") : Component.translatable("killclaude.museum.beaten", beaten);
        Parts.captions(g, font, sx, sy, STAGE, tall, one.get().getDescription(), Ui.IVORY, count);

        Parts.heading(g, font, Component.translatable(KEY + "note"), rx, sy + 2);
        int y = Parts.text(g, font, Component.translatable((bosses ? "killclaude.trophy.boss." : "killclaude.museum.") + id), rx, sy + 14, rw, 8, Ui.IVORY);
        Parts.heading(g, font, Component.translatable(KEY + "where"), rx, y + 8);
        Component where = bosses ? Component.translatable(KEY + "where.gallery")
                : place < HubMuseum.HALL ? Component.translatable(KEY + "where.hall", place + 1)
                : place < HubMuseum.CASES.size() ? Component.translatable(KEY + "where.outside") : Component.translatable(KEY + "where.nowhere");
        y = Parts.text(g, font, where, rx, y + 20, rw, 3, Ui.OAT);
        Parts.heading(g, font, Component.translatable(KEY + "met"), rx, y + 8);
        Parts.text(g, font, Component.translatable(KEY + (bosses ? "met.boss" : "met.nth"), mine.inOrder().indexOf(id) + 1), rx, y + 20, rw, 2, Ui.OAT);
    }

    /** Pixels for a block, so that it fills a box. */
    private static int size(Enemy<?> enemy, int wide, int tall) {
        var size = enemy.get().getDimensions();
        return Math.max(4, (int) Math.min(wide / size.width(), tall / size.height()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0) {
            if (bosses != (tab == 1)) page(tab == 1);
            click();
            return true;
        }
        List<Enemy<?>> shown = shown();
        int at = grid.at(mouseX, mouseY, shown.size());
        if (at >= 0) {
            if (bosses) pickedBoss = shown.get(at).id().getPath();
            else picked = shown.get(at).id().getPath();
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return grid.scrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
