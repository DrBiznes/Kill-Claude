package com.killclaude.subagent.client;

import com.killclaude.client.hubscreen.Grid;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Action;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** All of yours on the left, the one you picked in the middle, and on the right who comes along, what it does, wears and is painted with. */
class PetsPage extends BookPage {
    static final int CELL_W = 31, CELL_H = 26, ROWS = 5, MODEL = 96, ROW = 20;
    private static final int SUB_AT = ROW + 3, SUB_HIGH = 12, PAGE_AT = SUB_AT + SUB_HIGH + 4;
    /** Clothes are eight to a row, so that all there are fit. */
    private static final int PIECE = 16, PIECES = 8;
    private static final int SKIN_W = 28, SKIN_H = 18, SKINS = 5;
    private static final ItemStack BUNDLE = new ItemStack(Items.BUNDLE);
    static final List<ItemStack> POTS = List.of(new ItemStack(Blocks.GOLD_BLOCK), new ItemStack(Blocks.ORANGE_WOOL), new ItemStack(Blocks.MAGMA_BLOCK));
    private static final int IDLE_LINES = 5;
    /** In the list, a kind nobody has found yet is this and its id. */
    private static final String UNFOUND = "?";

    private enum Sub { ABILITY, CLOTHES, SKIN }

    private Sub sub = Sub.ABILITY;
    private final Grid grid = new Grid(4, ROWS, CELL_W, CELL_H);
    protected String picked = "";
    private @Nullable RanchPet shown;
    private Button take, tag;
    private final int idle = (int) (Util.getMillis() / 1000 % IDLE_LINES) + 1;

    PetsPage(RanchBookScreen book) {
        super(book);
    }

    /** For the robot. */
    void about(int which) {
        sub = Sub.values()[which];
    }

    void pick(String key) {
        picked = key;
    }

    /** Where the right column begins, and how wide it is. */
    protected final int side() {
        return left() + grid.wide() + 2 * HubScreen.GAP + MODEL + 2;
    }

    protected final int sideWide() {
        return right() - side();
    }

    protected final int modelX() {
        return left() + grid.wide() + HubScreen.GAP + 2;
    }

    protected final Herd.@Nullable One one() {
        Herd.One one = herd().get(picked);
        return one == null || one.isA() == null ? null : one;
    }

    /** The kinds nobody has found yet: a cell each, greyed, so that you know what to look for. */
    private static List<SubagentKind> missing() {
        return Stream.of(SubagentKind.values()).filter(kind -> all().stream().noneMatch(one -> one.isA() == kind)).toList();
    }

    /** The unfound kind that is picked, or null. */
    private @Nullable SubagentKind unfound() {
        SubagentKind kind = picked.startsWith(UNFOUND) ? SubagentKind.byId(picked.substring(1)) : null;
        return kind != null && missing().contains(kind) ? kind : null;
    }

    private void pickFirst() {
        Herd herd = herd();
        List<Herd.One> all = all();
        picked = herd.get(herd.with()) != null ? herd.with() : all.stream().filter(one -> !one.wrapped()).findFirst().or(() -> all.stream().findFirst()).map(Herd.One::key).orElse("");
    }

    static boolean along(Herd.One one) {
        return one.key().equals(herd().with());
    }

    static void send(Action action, Herd.One one, String what) {
        PacketDistributor.sendToServer(new RanchBook.Do(action, one.key(), what));
    }

    @Override
    protected void layout() {
        int half = (sideWide() - HubScreen.GAP) / 2;
        take = book.button(Button.builder(Component.empty(), b -> {
            Herd.One one = one();
            if (one != null) send(along(one) ? Action.HOME : Action.TAKE, one, "");
        }).bounds(side(), top(), half, ROW).build());
        tag = book.button(Button.builder(Component.translatable("killclaude.ranch.book.tag"), b -> {
            Herd.One one = one();
            if (one != null) Minecraft.getInstance().setScreen(new NameScreen(one, book));
        }).bounds(side() + half + HubScreen.GAP, top(), sideWide() - half - HubScreen.GAP, ROW).build());
    }

    @Override
    protected void tick(boolean open) {
        if (one() == null && unfound() == null) pickFirst();
        Herd.One one = one();
        take.visible = tag.visible = open && one != null;
        take.active = tag.active = one != null && !one.wrapped();
        if (one != null) take.setMessage(Component.translatable(along(one) ? "killclaude.ranch.book.home" : "killclaude.ranch.book.take"));
        if (shown != null) shown.tickCount++;
    }

    @Override
    protected Component line() {
        Herd.One one = one();
        if (unfound() != null) return says("unfound");
        if (one != null && one.wrapped()) return says("wrapped");
        int done = MyProfile.get(RanchBook.LESSON);
        for (RanchBook.Step step : RanchBook.shown()) {
            if (!RanchBook.has(done, step) && RanchLessonHud.possible(step)) return says("lesson." + step.name().toLowerCase(Locale.ROOT));
        }
        return one == null ? says("none") : says("idle." + idle);
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY) {
        list(g, mouseX, mouseY);
        model(g, mouseX, mouseY);
        Herd.One one = one();
        SubagentKind unfound = unfound();
        if (one != null) side(g, one, mouseX, mouseY);
        else if (unfound != null) {
            int ty = text(g, unfound.does(), top(), 5, Ui.PLATE);
            ty = text(g, Component.translatable("killclaude.ranch.book.wait", unfound.waitSeconds()), ty + 4, 1, Ui.PLATE);
            text(g, Component.translatable("killclaude.ranch.book.unfound"), ty + 6, 4, Ui.OAT_DARK);
        }
        if (take.visible && take.isHovered()) book.says(says("take"));
        if (tag.visible && tag.isHovered()) book.says(says("tag"));
    }

    protected final int text(GuiGraphics g, Component line, int ty, int rows, int colour) {
        return Parts.text(g, font, line, side(), ty, sideWide(), rows, colour);
    }

    /** All of yours, a face each, and then the kinds that are still missing. */
    private void list(GuiGraphics g, int mouseX, int mouseY) {
        List<Herd.One> all = all();
        List<SubagentKind> missing = missing();
        int now = -1;
        for (int i = 0; i < all.size(); i++) if (all.get(i).key().equals(picked)) now = i;
        for (int i = 0; i < missing.size(); i++) if (picked.equals(UNFOUND + missing.get(i).id())) now = all.size() + i;
        int under = grid.at(left(), top()).draw(g, mouseX, mouseY, all.size() + missing.size(), now, i -> i < all.size() ? Ui.SLATE_3 : Ui.SLATE_2, (graphics, i, cx, cy, over) -> {
            if (i >= all.size()) {
                BookArt.icon(g, missing.get(i - all.size()), cx + (CELL_W - 8) / 2, cy + (CELL_H - 8) / 2);
                g.fill(cx + 1, cy + 1, cx + CELL_W - 1, cy + CELL_H - 1, 0x90000000 | Ui.SLATE & 0xFFFFFF);
                return;
            }
            Herd.One one = all.get(i);
            if (one.wrapped()) g.renderItem(BUNDLE, cx + (CELL_W - 16) / 2, cy + (CELL_H - 16) / 2);
            else BookArt.face(g, one.look(), cx + (CELL_W - 20) / 2, cy + (CELL_H - 14) / 2, 2);
            if (along(one)) Ui.star(g, cx + CELL_W - 9, cy + 2, 3, Ui.CLAY_LIGHT);
        });
        if (under >= all.size()) {
            book.tooltip(List.of(missing.get(under - all.size()).title()));
            book.says(says("unfound"));
        } else if (under >= 0) {
            Herd.One one = all.get(under);
            List<Component> lines = new ArrayList<>();
            lines.add(one.wrapped() ? Component.translatable("killclaude.ranch.book.new") : name(one));
            if (!one.wrapped()) lines.add(gray(Component.translatable("killclaude.ranch.name", one.isA().title(), one.look().title())));
            book.tooltip(lines);
            book.says(says(one.wrapped() ? "wrapped" : along(one) ? "along" : "list"));
        }
    }

    private static Component name(Herd.One one) {
        Component name = one.name().isEmpty() ? one.isA().title() : Component.literal(one.name());
        return one.found() == SubagentSkin.STARRY ? name.copy().withStyle(s -> s.withColor(GOLD & 0xFFFFFF)) : name;
    }

    /** The one you picked, as it stands on the meadow. */
    private void model(GuiGraphics g, int mouseX, int mouseY) {
        Herd.One one = one();
        SubagentKind unfound = unfound();
        int mx = modelX(), my = top(), high = grid.tall();
        Parts.stage(g, font, mx, my, MODEL, high, one == null);
        if (one == null) {
            if (unfound != null) Ui.fitted(g, font, Fonts.display(unfound.title()), mx + MODEL / 2, my + high - 23, MODEL - 8, 1, Ui.OAT_DARK, true);
            return;
        }
        Minecraft game = Minecraft.getInstance();
        if (shown == null || !shown.key().equals(one.key())) shown = new RanchPet(game.level, one, game.player == null ? Vec3.ZERO : game.player.position());
        shown.wear(one);
        Parts.figure(g, mx, my, MODEL, high, shown, 58, mouseX, mouseY);
        Component name = one.wrapped() ? Component.translatable("killclaude.ranch.book.new") : name(one);
        Ui.fitted(g, font, Fonts.display(name), mx + MODEL / 2, my + high - 23, MODEL - 8, 1, one.found() == SubagentSkin.STARRY && !one.wrapped() ? GOLD : Ui.IVORY, true);
        if (one.wrapped()) return;
        // Without a name tag its kind stands above already.
        String what = (one.name().isEmpty() ? one.look().title() : Component.translatable("killclaude.ranch.name", one.isA().title(), one.look().title())).getString();
        Ui.fitted(g, font, Fonts.small(what), mx + MODEL / 2, my + high - 13, MODEL - 8, 1, Ui.OAT_DARK, true);
        if (along(one)) Ui.star(g, mx + MODEL - 11, my + 4, 3, Ui.CLAY_LIGHT);
        if (in(mouseX, mouseY, mx, my, MODEL, high)) {
            book.tooltip(List.of(Component.translatable("killclaude.ranch.book.record.runs", one.runs(), one.wins()), gray(Component.translatable("killclaude.ranch.book.record.trick." + (one.trick() == null ? "none" : one.trick())))));
            book.says(says("record"));
        }
    }

    // ---- The right column ----------------------------------------------------------------------------------

    /** Under the two buttons: what it does, what it wears, or its skin. */
    protected void side(GuiGraphics g, Herd.One one, int mouseX, int mouseY) {
        if (one.wrapped()) {
            text(g, says("wrapped"), top() + PAGE_AT, 8, Ui.OAT);
            return;
        }
        int each = subWide();
        for (Sub each1 : Sub.values()) {
            int tx = side() + each1.ordinal() * (each + 2);
            press(g, Component.translatable("killclaude.ranch.book.sub." + each1.name().toLowerCase(Locale.ROOT)), tx, top() + SUB_AT, each, SUB_HIGH, each1 == sub, in(mouseX, mouseY, tx, top() + SUB_AT, each, SUB_HIGH), each1 == sub ? Ui.IVORY : Ui.OAT_DARK);
        }
        switch (sub) {
            case ABILITY -> {
                int ty = text(g, one.isA().does(), top() + PAGE_AT, 4, Ui.IVORY);
                ty = text(g, Component.translatable("killclaude.subagent." + one.kind() + ".how"), ty + 3, 4, Ui.OAT);
                ty = text(g, Component.translatable("killclaude.ranch.book.wait", one.isA().waitSeconds()), ty + 3, 1, Ui.OAT_DARK);
                text(g, Component.translatable("killclaude.ranch.book.record.calls", one.calls()), ty, 1, Ui.OAT_DARK);
            }
            case CLOTHES -> clothes(g, one, mouseX, mouseY);
            case SKIN -> skin(g, one, mouseX, mouseY);
        }
    }

    private int subWide() {
        return (sideWide() - 4) / Sub.values().length;
    }

    /** What the player has for that place on a pet: from the shop, and sewn. */
    private static List<Clothes> owned(Clothes.Slot slot) {
        Herd herd = herd();
        Gear gear = MyProfile.get(Gear.PART);
        return Stream.of(Clothes.values()).filter(piece -> piece.slot() == slot && Ranch.owns(herd, gear, piece)).toList();
    }

    static boolean worn(Herd.One one, Clothes piece) {
        return piece.id().equals(switch (piece.slot()) {
            case HAT -> one.hat();
            case SCARF -> one.scarf();
            case BACK -> one.back();
        });
    }

    /** One place for a piece, on the screen. */
    private record Peg(Clothes piece, int x, int y) {}

    /** Every piece the player has, with a heading over each kind. */
    private List<Peg> pegs(@Nullable GuiGraphics g) {
        List<Peg> pegs = new ArrayList<>();
        int py = top() + PAGE_AT;
        for (Clothes.Slot slot : Clothes.Slot.values()) {
            List<Clothes> own = owned(slot);
            if (own.isEmpty()) continue;
            if (g != null) Parts.heading(g, font, Component.translatable("killclaude.ranch.book." + slot.name().toLowerCase(Locale.ROOT)), side(), py + 1);
            for (int i = 0; i < own.size(); i++) pegs.add(new Peg(own.get(i), side() + i % PIECES * (PIECE + 2), py + 9 + i / PIECES * (PIECE + 1)));
            py += 10 + (own.size() + PIECES - 1) / PIECES * (PIECE + 1);
        }
        return pegs;
    }

    private void clothes(GuiGraphics g, Herd.One one, int mouseX, int mouseY) {
        List<Peg> pegs = pegs(g);
        if (pegs.isEmpty()) text(g, Component.translatable("killclaude.ranch.book.no_clothes"), top() + PAGE_AT, 8, Ui.OAT_DARK);
        for (Peg peg : pegs) {
            boolean on = worn(one, peg.piece()), over = in(mouseX, mouseY, peg.x(), peg.y(), PIECE, PIECE);
            g.fill(peg.x() + 1, peg.y() + 1, peg.x() + PIECE - 1, peg.y() + PIECE - 1, Ui.SLATE_2);
            Ui.edge(g, peg.x(), peg.y(), PIECE, PIECE, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            BookArt.piece(g, peg.piece(), peg.x(), peg.y(), PIECE);
            if (on) Ui.star(g, peg.x() + PIECE - 7, peg.y() + 1, 3, Ui.CLAY_LIGHT);
            if (!over) continue;
            book.tooltip(List.of(peg.piece().title()));
            book.says(says(on ? "off" : "wear"));
        }
    }

    /** The skins this kind can be found in, and the paints that go over any of them. */
    private void skin(GuiGraphics g, Herd.One one, int mouseX, int mouseY) {
        Parts.heading(g, font, Component.translatable("killclaude.ranch.book.skins", one.isA().title()), side(), top() + PAGE_AT + 1);
        List<SubagentSkin> skins = SkinsPage.found();
        for (int i = 0; i < skins.size(); i++) {
            SubagentSkin skin = skins.get(i);
            int sx = skinX(i), sy = skinY(i);
            boolean has = herd().knows(one.isA(), skin), on = one.found() == skin, over = in(mouseX, mouseY, sx, sy, SKIN_W, SKIN_H);
            g.fill(sx + 1, sy + 1, sx + SKIN_W - 1, sy + SKIN_H - 1, has ? Ui.SLATE_2 : Ui.SLATE);
            Ui.edge(g, sx, sy, SKIN_W, SKIN_H, on ? Ui.IVORY : over && has ? Ui.CLAY : Ui.SLATE_3);
            if (has) BookArt.face(g, skin, sx + 4, sy + 2, 2);
            else g.drawCenteredString(font, "?", sx + SKIN_W / 2, sy + 5, Ui.SLATE_3);
            if (!over) continue;
            book.tooltip(List.of(skin.title()));
            book.says(says(on ? "skin.this" : has ? "skin.other" : "skin.none"));
        }
        int py = paintY();
        Parts.heading(g, font, Component.translatable("killclaude.ranch.book.paint"), side(), py - 8);
        for (int i = 0; i < Ranch.PAINTS.size(); i++) paint(g, book, font, i, side() + i * (Parts.SLOT + Parts.SLOT_GAP), py, one, mouseX, mouseY);
    }

    /** One paint. @param one the pet it would go on, or null if it is only shown */
    static void paint(GuiGraphics g, RanchBookScreen book, net.minecraft.client.gui.Font font, int i, int sx, int sy, Herd.@Nullable One one, int mouseX, int mouseY) {
        SubagentSkin paint = Ranch.PAINTS.get(i);
        boolean has = herd().hasPaint(paint), on = one != null && one.paint().equals(paint.id()), over = in(mouseX, mouseY, sx, sy, Parts.SLOT, Parts.SLOT);
        Parts.slot(g, font, sx, sy, has, on, over);
        if (has) g.renderItem(POTS.get(i), sx + 2, sy + 2);
        if (!over) return;
        book.tooltip(List.of(paint.title()));
        book.says(!has ? Component.translatable("killclaude.ranch.paint.none." + paint.id()) : says(one == null ? "paint.have" : on ? "wash" : "paint"));
    }

    private int skinX(int i) {
        return side() + i % SKINS * (SKIN_W + 2);
    }

    private int skinY(int i) {
        return top() + PAGE_AT + 9 + i / SKINS * (SKIN_H + 2);
    }

    private int paintY() {
        return skinY(SkinsPage.found().size() - 1) + SKIN_H + 14;
    }

    // ---- The mouse -----------------------------------------------------------------------------------------

    @Override
    protected boolean click(int mouseX, int mouseY) {
        List<Herd.One> all = all();
        List<SubagentKind> missing = missing();
        int at = grid.at(left(), top()).at(mouseX, mouseY, all.size() + missing.size());
        if (at >= 0) {
            picked = at < all.size() ? all.get(at).key() : UNFOUND + missing.get(at - all.size()).id();
            tick(true);
            return true;
        }
        Herd.One one = one();
        if (one == null) return false;
        // A click on the one in the middle, and it shows what it can: on the ability's page what it does, elsewhere its trick.
        if (shown != null && in(mouseX, mouseY, modelX(), top(), MODEL, grid.tall())) {
            if (sub == Sub.ABILITY && getClass() == PetsPage.class) shown.perform();
            else shown.showOff();
            return true;
        }
        return clickSide(one, mouseX, mouseY);
    }

    protected boolean clickSide(Herd.One one, int mouseX, int mouseY) {
        if (one.wrapped()) return false;
        for (Sub to : Sub.values()) {
            if (!in(mouseX, mouseY, side() + to.ordinal() * (subWide() + 2), top() + SUB_AT, subWide(), SUB_HIGH)) continue;
            sub = to;
            return true;
        }
        if (sub == Sub.CLOTHES) for (Peg peg : pegs(null)) {
            if (!in(mouseX, mouseY, peg.x(), peg.y(), PIECE, PIECE)) continue;
            send(Action.WEAR, one, peg.piece().id());
            return true;
        }
        if (sub != Sub.SKIN) return false;
        List<SubagentSkin> skins = SkinsPage.found();
        for (int i = 0; i < skins.size(); i++) {
            if (!in(mouseX, mouseY, skinX(i), skinY(i), SKIN_W, SKIN_H) || !herd().knows(one.isA(), skins.get(i))) continue;
            picked = new Herd.One(one.isA(), skins.get(i)).key();
            return true;
        }
        for (int i = 0; i < Ranch.PAINTS.size(); i++) {
            if (!in(mouseX, mouseY, side() + i * (Parts.SLOT + Parts.SLOT_GAP), paintY(), Parts.SLOT, Parts.SLOT) || !herd().hasPaint(Ranch.PAINTS.get(i))) continue;
            send(Action.PAINT, one, Ranch.PAINTS.get(i).id());
            return true;
        }
        return false;
    }

    @Override
    protected boolean scroll(int mouseX, int mouseY, double by) {
        return grid.scrolled(mouseX, mouseY, by);
    }
}
