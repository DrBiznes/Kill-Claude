package com.killclaude.ranch.sewing.client;

import com.killclaude.KcIds;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.sewing.SewingSpot;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.SubagentSkin;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The sewing room's screen (docs/RANCH.md §5, docs/HUD_AND_UI.md §2m), built like the rancher's book: a tab for each of the four things in the
 * room, and on the left one of yours, wearing whatever the mouse is on. So a piece is seen on them before it is paid for.
 */
public final class SewingScreen extends HubScreen {
    private static final ResourceLocation SKIN = KcIds.id("textures/entity/claude/rancher.png");
    private static final int TAB_HIGH = 12, TAB_GAP = 2, STAGE = 108, ARROW = 13;

    /** The one that was picked last, for as long as the game runs. */
    private static String picked = "";

    private final Map<SewingSpot, SewingPage> pages = new EnumMap<>(SewingSpot.class);
    private SewingSpot open;
    private @Nullable Mannequin shown;
    private UnaryOperator<Outfit> trying = UnaryOperator.identity();
    private @Nullable SubagentSkin painted;
    private boolean paints;
    /** For the robot: where the mouse is, in the panel. */
    private int @Nullable [] mouse;

    public SewingScreen(SewingSpot page) {
        super(Component.translatable("killclaude.ranch.building.sewing_room"));
        pages.put(SewingSpot.MACHINE, new OutfitsPage(this));
        pages.put(SewingSpot.LOOM, new PlainPage(this));
        pages.put(SewingSpot.POT, new DyePage(this));
        pages.put(SewingSpot.MIRROR, new WardrobePage(this));
        open = page;
    }

    /** For the robot: that page, as if the mouse were there, counted from the panel's corner. */
    public void turn(SewingSpot page, int mouseX, int mouseY) {
        open = page;
        mouse = new int[] {mouseX, mouseY};
    }

    // ---- For the pages ------------------------------------------------------------------------------------

    int side() {
        return x + PAD + STAGE + 6;
    }

    int sideEnd() {
        return x + WIDE - PAD;
    }

    int pageTop() {
        return y + TOP + TAB_HIGH + 3;
    }

    void says(Component what) {
        about(Fonts.voice(what));
    }

    void tooltip(List<Component> rows) {
        tip(rows);
    }

    /** The one on the left wears this until the next frame. */
    void tryOn(UnaryOperator<Outfit> what) {
        UnaryOperator<Outfit> before = trying;
        trying = outfit -> what.apply(before.apply(outfit));
    }

    /** And so with a paint, null for none. */
    void tryPaint(@Nullable SubagentSkin paint) {
        paints = true;
        painted = paint;
    }

    /** Those that can be dressed: here, and out of their bundle. */
    private static List<Herd.One> all() {
        return MyProfile.get(Herd.PART).all().stream().filter(one -> one.isA() != null && !one.wrapped()).toList();
    }

    /** The one that is dressed, or null for whoever has none. */
    Herd.@Nullable One one() {
        List<Herd.One> all = all();
        for (Herd.One one : all) if (one.key().equals(picked)) return one;
        Herd herd = MyProfile.get(Herd.PART);
        Herd.One with = herd.get(herd.with());
        Herd.One first = with != null && all.contains(with) ? with : all.isEmpty() ? null : all.getFirst();
        picked = first == null ? "" : first.key();
        return first;
    }

    String key() {
        Herd.One one = one();
        return one == null ? "" : one.key();
    }

    // ---- The frame ----------------------------------------------------------------------------------------

    @Override
    protected ResourceLocation face() {
        return SKIN;
    }

    @Override
    protected Component line() {
        return Fonts.voice(pages.get(open).line());
    }

    @Override
    protected boolean here() {
        return Ranch.at(minecraft.player);
    }

    /** What the room can do, and what a bigger one could. */
    @Override
    protected Component foot() {
        int level = SewingPage.room();
        return level >= Building.TOP ? Component.translatable("killclaude.sewing.foot.top")
                : Component.translatable("killclaude.sewing.foot", level, level + 1, Building.SEWING_ROOM.does(level + 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (shown != null) shown.tickCount++;
    }

    private int tabWide() {
        return (inner() - (SewingSpot.values().length - 1) * TAB_GAP) / SewingSpot.values().length;
    }

    private int tabX(SewingSpot spot) {
        return x + PAD + spot.ordinal() * (tabWide() + TAB_GAP);
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (mouse != null) {
            mouseX = x + mouse[0];
            mouseY = y + mouse[1];
        }
        for (SewingSpot spot : SewingSpot.values()) {
            boolean on = spot == open, over = in(mouseX, mouseY, tabX(spot), y + TOP, tabWide(), TAB_HIGH);
            SewingPage.cell(g, tabX(spot), y + TOP, tabWide(), TAB_HIGH, on ? Ui.SLATE_2 : Ui.SLATE, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            Ui.fitted(g, font, Fonts.small(spot.title()), tabX(spot) + tabWide() / 2, y + TOP + 3, tabWide() - 4, 1, on ? Ui.IVORY : Ui.OAT_DARK, true);
        }
        trying = UnaryOperator.identity();
        paints = false;
        pages.get(open).draw(g, mouseX, mouseY);
        stage(g, mouseX, mouseY);
    }

    private int stageTall() {
        return y + TALL - PAD - 12 - pageTop();
    }

    private void stage(GuiGraphics g, int mouseX, int mouseY) {
        int sx = x + PAD, sy = pageTop(), tall = stageTall();
        Herd.One one = one();
        Parts.stage(g, font, sx, sy, STAGE, tall, one == null);
        if (one == null) return;
        if (shown == null || !shown.key.equals(one.key())) shown = new Mannequin(minecraft.level, one);
        Outfit has = MyProfile.get(Gear.PART).outfit(one);
        shown.show(one, trying.apply(has));
        if (paints) shown.painted(painted != null ? painted : one.found());
        // It turns slowly, so that the back is seen as well.
        Spin.draw(g, sx, sy, STAGE, tall, shown, 46);
        List<Herd.One> all = all();
        Component name = one.name().isEmpty() ? one.isA().title() : Component.literal(one.name());
        Parts.captions(g, font, sx, sy, STAGE, tall, name, Ui.IVORY, Component.translatable("killclaude.sewing.which", all.indexOf(one) + 1, all.size()));
        if (all.size() < 2) return;
        for (int way = 0; way < 2; way++) {
            boolean over = overArrow(mouseX, mouseY, way);
            g.drawCenteredString(font, way == 0 ? "<" : ">", way == 0 ? sx + 8 : sx + STAGE - 8, sy + tall - 19, over ? Ui.IVORY : Ui.CLAY);
            if (over) says(SewingPage.says("other"));
        }
    }

    private boolean overArrow(int mouseX, int mouseY, int way) {
        return in(mouseX, mouseY, way == 0 ? x + PAD + 2 : x + PAD + STAGE - 2 - ARROW, pageTop() + stageTall() - 26, ARROW, 22);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (SewingSpot spot : SewingSpot.values()) {
            if (!in(mouseX, mouseY, tabX(spot), y + TOP, tabWide(), TAB_HIGH)) continue;
            open = spot;
            click();
            return true;
        }
        List<Herd.One> all = all();
        for (int way = 0; way < 2; way++) if (all.size() > 1 && overArrow((int) mouseX, (int) mouseY, way)) {
            picked = all.get(Math.floorMod(all.indexOf(one()) + (way == 0 ? -1 : 1), all.size())).key();
            click();
            return true;
        }
        if (pages.get(open).click((int) mouseX, (int) mouseY)) {
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
