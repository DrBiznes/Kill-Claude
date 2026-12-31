package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Errand;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Postcard;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Action;
import com.killclaude.subagent.RanchBook.Step;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Things;
import com.killclaude.subagent.Wanted;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The rancher's book (docs/SUBAGENTS.md §6a): all of yours on the left, the one you picked in the middle, and on the right who comes along and
 * what it wears. Claude's line at the top says what the mouse is on, and what to do next for somebody new. Its look: docs/HUD_AND_UI.md §2m.
 */
public final class RanchBookScreen extends Screen {
    private static final int WIDE = 400, TALL = 212, PAD = 8, GAP = 4, ROW = 20, FACE = 22, TOP = 38;
    private static final int COLUMNS = 4, CELL_W = 31, CELL_H = 26, CELL_GAP = 2, ROWS = 5, LIST = COLUMNS * (CELL_W + CELL_GAP) - CELL_GAP;
    private static final int MODEL = 96, SLOT = 20, SLOT_GAP = 3;
    private static final int GOLD = 0xFFF2B632;
    private static final ResourceLocation SKIN = KcIds.id("textures/entity/claude/rancher.png");
    private static final ItemStack BUNDLE = new ItemStack(Items.BUNDLE);
    private static final List<ItemStack> POTS = List.of(new ItemStack(Blocks.GOLD_BLOCK), new ItemStack(Blocks.ORANGE_WOOL), new ItemStack(Blocks.MAGMA_BLOCK));
    /** What each errand's parcel is on the meadow, in the errands' order. */
    private static final List<ItemStack> PARCELS = List.of(new ItemStack(Items.CHEST), new ItemStack(Items.BRUSH), new ItemStack(Items.PAPER));
    private static final int IDLE_LINES = 5;

    /** The right page's tabs: what it does, how it looks, what can be made for it, and the wanted board, which takes the whole book. */
    private enum Tab { ABILITY, LOOKS, TAILOR, WANTED }

    private static final int WANTED_AT = TOP + 14, WANTED_ROW = 17, WANTED_NAME = 62, WANTED_BUTTON = 46;

    /** In the list, a kind nobody has found yet is this and its id. */
    private static final String UNFOUND = "?";
    private static final int TAB_HIGH = 12, TAKE_AT = TAB_HIGH + 3, PAGE_AT = TAKE_AT + ROW + 5, SET_ROW = 19, SET_SLOT = 18;

    private int x, y;
    private Tab tab;
    private String picked = "";
    private int scroll;
    private @Nullable RanchPet shown;
    private Button take, tag;
    /** What Claude says about what the mouse is on, until the next frame. */
    private @Nullable Component about;
    private List<FormattedCharSequence> tip = List.of();
    private final int idle = (int) (Util.getMillis() / 1000 % IDLE_LINES) + 1;

    RanchBookScreen(boolean tailor) {
        super(Component.translatable("killclaude.ranch.book.title"));
        tab = tailor ? Tab.TAILOR : Tab.ABILITY;
    }

    @Override
    protected void init() {
        x = (width - WIDE) / 2;
        y = Math.max(2, (height - TALL) / 2);
        int rx = rightX(), rw = x + WIDE - PAD - rx, half = (rw - GAP) / 2;
        take = addRenderableWidget(Button.builder(Component.empty(), b -> pressTake()).bounds(rx, y + TOP + TAKE_AT, half, ROW).build());
        tag = addRenderableWidget(Button.builder(Component.translatable("killclaude.ranch.book.tag"), b -> {
            Herd.One one = one();
            if (one != null) minecraft.setScreen(new NameScreen(one, this));
        }).bounds(rx + half + GAP, y + TOP + TAKE_AT, rw - half - GAP, ROW).build());
        if (one() == null && unfound() == null) pickFirst();
    }

    private int rightX() {
        return x + PAD + LIST + GAP + MODEL + GAP + 2;
    }

    private static Herd herd() {
        return MyProfile.get(Herd.PART);
    }

    /** Every one this build knows, in the order they were found. */
    private static List<Herd.One> all() {
        return herd().all().stream().filter(one -> one.isA() != null).toList();
    }

    private Herd.@Nullable One one() {
        Herd.One one = herd().get(picked);
        return one == null || one.isA() == null ? null : one;
    }

    /** The kinds nobody has found yet: a page each, greyed, so that you know what to look for. */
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

    private static boolean along(Herd.One one) {
        return one.key().equals(herd().with());
    }

    private void pressTake() {
        Herd.One one = one();
        if (one == null) return;
        send(along(one) ? Action.HOME : Action.TAKE, one, "");
    }

    private static void send(Action action, Herd.One one, String what) {
        PacketDistributor.sendToServer(new RanchBook.Do(action, one.key(), what));
    }

    @Override
    public void tick() {
        // Whoever walks off while it is open is not at his desk any more.
        if (minecraft.player == null || !Ranch.at(minecraft.player)) {
            onClose();
            return;
        }
        Herd.One one = one();
        if (one == null && unfound() == null) pickFirst();
        one = one();
        boolean can = one != null && !one.wrapped();
        take.visible = tag.visible = one != null && tab != Tab.WANTED;
        take.active = can && (along(one) || herd().things().from(one.key()) == null);
        tag.active = can;
        if (one != null) take.setMessage(Component.translatable(along(one) ? "killclaude.ranch.book.home" : "killclaude.ranch.book.take"));
        if (shown != null) shown.tickCount++;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** The ranch goes on behind it. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- Drawing --------------------------------------------------------------------------------

    /** No blur: the meadow stays in sight around it. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(x + 1, y + 1, x + WIDE - 1, y + TALL - 1, 0xD0000000 | Ui.SLATE & 0xFFFFFF);
        Ui.panel(g, x, y, WIDE, TALL, Ui.EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        about = null;
        tip = List.of();
        Herd.One one = one();
        tabs(g, mouseX, mouseY);
        if (tab == Tab.WANTED) {
            wanted(g, mouseX, mouseY);
        } else {
            list(g, mouseX, mouseY);
            model(g, one, mouseX, mouseY);
            if (tab == Tab.TAILOR) tailor(g, one, mouseX, mouseY);
            else if (one != null) card(g, one, mouseX, mouseY);
            else if (unfound() != null) unfoundPage(g, unfound());
            foot(g);
        }
        if (take.visible && take.isHovered()) about = says(one != null && herd().things().from(one.key()) != null && !along(one) ? "parcel" : "take");
        if (tag.visible && tag.isHovered()) about = says("tag");
        says(g, one);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    private static Component says(String what) {
        return Component.translatable("killclaude.ranch.book.says." + what, Component.keybind("key.use"), Component.keybind("key.sneak"));
    }

    /** His face and one line: about what the mouse is on, or what to do next. */
    private void says(GuiGraphics g, Herd.@Nullable One one) {
        int fx = x + PAD, fy = y + PAD, tx = fx + FACE + 6;
        Ui.claudeFace(g, SKIN, fx, fy, FACE);
        List<FormattedCharSequence> lines = font.split(Fonts.voice(about != null ? about : line(one)), WIDE - 2 * PAD - FACE - 6);
        int ty = fy + (lines.size() == 1 ? 7 : 2);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), tx, ty + i * 10, Ui.IVORY, false);
        g.fill(x + PAD, y + TOP - 5, x + WIDE - PAD, y + TOP - 4, Ui.SLATE_3);
    }

    private Component line(Herd.@Nullable One one) {
        int done = MyProfile.get(RanchBook.LESSON);
        if (tab == Tab.TAILOR) return says("tailor");
        if (tab == Tab.WANTED) return says("wanted");
        if (unfound() != null) return says("unfound");
        if (one == null) return says("none");
        if (one.wrapped()) return says("wrapped");
        if (!RanchBook.has(done, Step.TAKE)) return says("lesson.take");
        if (!RanchBook.has(done, Step.NAME)) return says("lesson.name");
        if (!RanchBook.has(done, Step.DUMMY)) return says("lesson.dummy");
        if (!herd().things().news().isEmpty()) return says("news");
        return says("idle." + idle);
    }

    /** All of yours, a face each. */
    private void list(GuiGraphics g, int mouseX, int mouseY) {
        List<Herd.One> all = all();
        int lx = x + PAD, ly = y + TOP;
        List<SubagentKind> missing = missing();
        int rows = Math.max(ROWS, (all.size() + missing.size() + COLUMNS - 1) / COLUMNS);
        scroll = Math.clamp(scroll, 0, rows - ROWS);
        for (int i = scroll * COLUMNS; i < (scroll + ROWS) * COLUMNS; i++) {
            int cx = lx + i % COLUMNS * (CELL_W + CELL_GAP), cy = ly + (i / COLUMNS - scroll) * (CELL_H + CELL_GAP);
            boolean over = in(mouseX, mouseY, cx, cy, CELL_W, CELL_H);
            if (i >= all.size() + missing.size()) {
                Ui.edge(g, cx, cy, CELL_W, CELL_H, Ui.SLATE_2);
                continue;
            }
            if (i >= all.size()) {
                SubagentKind kind = missing.get(i - all.size());
                Ui.edge(g, cx, cy, CELL_W, CELL_H, picked.equals(UNFOUND + kind.id()) ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_2);
                icon(g, kind, cx + (CELL_W - 8) / 2, cy + (CELL_H - 8) / 2);
                g.fill(cx + 1, cy + 1, cx + CELL_W - 1, cy + CELL_H - 1, 0x90000000 | Ui.SLATE & 0xFFFFFF);
                if (over) {
                    tip = List.of(kind.title().getVisualOrderText());
                    about = says("unfound");
                }
                continue;
            }
            Herd.One one = all.get(i);
            SubagentKind kind = one.isA();
            g.fill(cx + 1, cy + 1, cx + CELL_W - 1, cy + CELL_H - 1, Ui.SLATE_2);
            Ui.edge(g, cx, cy, CELL_W, CELL_H, one.key().equals(picked) ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            if (one.wrapped()) g.renderItem(BUNDLE, cx + (CELL_W - 16) / 2, cy + (CELL_H - 16) / 2);
            else face(g, one.look(), cx + (CELL_W - 20) / 2, cy + (CELL_H - 14) / 2, 2);
            if (along(one)) Ui.star(g, cx + CELL_W - 9, cy + 2, 3, Ui.CLAY_LIGHT);
            if (herd().things().from(one.key()) != null) Ui.thinking(g, cx + 2, cy + 2, Ui.HEALTH);
            if (!over) continue;
            List<Component> lines = new ArrayList<>();
            lines.add(one.wrapped() ? Component.translatable("killclaude.ranch.book.new") : name(one));
            if (!one.wrapped()) lines.add(Component.translatable("killclaude.ranch.name", kind.title(), one.look().title()).withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF)));
            tip = lines.stream().map(Component::getVisualOrderText).toList();
            about = says(one.wrapped() ? "wrapped" : along(one) ? "along" : herd().things().from(one.key()) != null ? "parcel" : "list");
        }
        if (rows > ROWS) {
            int bar = ROWS * (CELL_H + CELL_GAP) - CELL_GAP, knob = bar * ROWS / rows;
            g.fill(lx + LIST + 1, ly + (bar - knob) * scroll / (rows - ROWS), lx + LIST + 2, ly + (bar - knob) * scroll / (rows - ROWS) + knob, Ui.SLATE_3);
        }
    }

    /** The small sign of a kind, as beside the hotbar. */
    private static void icon(GuiGraphics g, SubagentKind kind, int ix, int iy) {
        g.blit(KcIds.id("textures/gui/subagent/" + kind.id() + ".png"), ix, iy, 0, 0, 8, 8, 8, 8);
    }

    /** The face on a skin's texture: ten by seven (art/scripts/subagents.py). */
    private static void face(GuiGraphics g, SubagentSkin skin, int fx, int fy, int size) {
        g.blit(SubagentRenderer.texture(skin), fx, fy, 10 * size, 7 * size, 79, 7, 10, 7, 128, 256);
    }

    private static Component name(Herd.One one) {
        Component name = one.name().isEmpty() ? one.isA().title() : Component.literal(one.name());
        return one.found() == SubagentSkin.STARRY ? name.copy().withStyle(s -> s.withColor(GOLD & 0xFFFFFF)) : name;
    }

    /** The one you picked, as it stands on the meadow. */
    private void model(GuiGraphics g, Herd.@Nullable One one, int mouseX, int mouseY) {
        int mx = x + PAD + LIST + GAP + 2, my = y + TOP, high = ROWS * (CELL_H + CELL_GAP) - CELL_GAP;
        g.fill(mx + 1, my + 1, mx + MODEL - 1, my + high - 1, Ui.SLATE_2);
        Ui.edge(g, mx, my, MODEL, high, Ui.SLATE_3);
        if (one == null) {
            g.drawCenteredString(font, "?", mx + MODEL / 2, my + high / 2 - 12, Ui.SLATE_3);
            if (unfound() != null) Ui.fitted(g, font, Fonts.display(unfound().title()), mx + MODEL / 2, my + high - 23, MODEL - 8, 1, Ui.OAT_DARK, true);
            return;
        }
        if (shown == null || !shown.key().equals(one.key())) shown = new RanchPet(minecraft.level, one, minecraft.player == null ? Vec3.ZERO : minecraft.player.position());
        shown.wear(one);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, mx + 2, my + 2, mx + MODEL - 2, my + high - 26, 58, 0.0625f, mouseX, mouseY, shown);
        Component name = one.wrapped() ? Component.translatable("killclaude.ranch.book.new") : name(one);
        Ui.fitted(g, font, Fonts.display(name), mx + MODEL / 2, my + high - 23, MODEL - 8, 1, one.found() == SubagentSkin.STARRY && !one.wrapped() ? GOLD : Ui.IVORY, true);
        if (!one.wrapped()) {
            // Without a name tag its kind stands above already.
            String what = (one.name().isEmpty() ? one.look().title() : Component.translatable("killclaude.ranch.name", one.isA().title(), one.look().title())).getString();
            Ui.fitted(g, font, Fonts.small(what), mx + MODEL / 2, my + high - 13, MODEL - 8, 1, Ui.OAT_DARK, true);
        }
        if (along(one)) Ui.star(g, mx + MODEL - 11, my + 4, 3, Ui.CLAY_LIGHT);
        if (!one.wrapped() && in(mouseX, mouseY, mx, my, MODEL, high)) {
            tip = List.of(Component.translatable("killclaude.ranch.book.record.runs", one.runs(), one.wins()).getVisualOrderText(), Component.translatable("killclaude.ranch.book.record.errands", one.errands()).getVisualOrderText(),
                    Component.translatable("killclaude.ranch.book.record.trick." + (one.trick() == null ? "none" : one.trick())).withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF)).getVisualOrderText());
            about = says("record");
        }
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        int rx = rightX(), rw = x + WIDE - PAD - rx, each = (rw - 4) / Tab.values().length;
        for (Tab one : Tab.values()) {
            int tx = rx + one.ordinal() * (each + 2);
            boolean on = one == tab, over = in(mouseX, mouseY, tx, y + TOP, each, TAB_HIGH);
            g.fill(tx + 1, y + TOP + 1, tx + each - 1, y + TOP + TAB_HIGH - 1, on ? Ui.SLATE_2 : Ui.SLATE);
            Ui.edge(g, tx, y + TOP, each, TAB_HIGH, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            Component title = Component.translatable("killclaude.ranch.book.tab." + one.name().toLowerCase(Locale.ROOT));
            Ui.fitted(g, font, Fonts.small(title), tx + each / 2, y + TOP + 3, each - 4, 1, on ? Ui.IVORY : Ui.OAT_DARK, true);
        }
    }

    /** Every kind that has to be earned: where it lives, how, and a button to go after it. */
    private static List<SubagentKind> earned() {
        return Stream.of(SubagentKind.values()).filter(kind -> kind != SubagentKind.FORK).toList();
    }

    private void wanted(GuiGraphics g, int mouseX, int mouseY) {
        String after = MyProfile.get(Wanted.PART).kind();
        List<SubagentKind> kinds = earned();
        int left = x + PAD, words = left + 12 + WANTED_NAME, button = x + WIDE - PAD - WANTED_BUTTON;
        for (int i = 0; i < kinds.size(); i++) {
            SubagentKind kind = kinds.get(i);
            int ry = y + WANTED_AT + i * WANTED_ROW;
            boolean on = kind.id().equals(after), over = in(mouseX, mouseY, button, ry, WANTED_BUTTON, WANTED_ROW - 2);
            boolean owned = all().stream().anyMatch(one -> one.isA() == kind);
            icon(g, kind, left, ry + 3);
            Ui.fitted(g, font, Fonts.small(kind.title()), left + 12, ry + 4, WANTED_NAME - 4, 1, owned ? Ui.OAT_DARK : Ui.IVORY, false);
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.wanted.where." + kind.id())), words, ry, button - words - 4, 1, on ? GOLD : Ui.IVORY, false);
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.wanted.how." + kind.id())), words, ry + 8, button - words - 4, 1, Ui.OAT_DARK, false);
            g.fill(button + 1, ry + 1, button + WANTED_BUTTON - 1, ry + WANTED_ROW - 3, on ? Ui.SLATE_2 : Ui.SLATE);
            Ui.edge(g, button, ry, WANTED_BUTTON, WANTED_ROW - 2, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            Component label = Component.translatable("killclaude.ranch.book.wanted." + (on ? "on" : "button"));
            Ui.fitted(g, font, Fonts.small(label), button + WANTED_BUTTON / 2, ry + 4, WANTED_BUTTON - 4, 1, on ? GOLD : Ui.OAT, true);
        }
    }

    private int text(GuiGraphics g, Component line, int ty, int colour) {
        int rx = rightX();
        for (FormattedCharSequence part : font.split(line, x + WIDE - PAD - rx)) {
            g.drawString(font, part, rx, ty, colour, false);
            ty += 10;
        }
        return ty;
    }

    /** A kind nobody has found. */
    private void unfoundPage(GuiGraphics g, SubagentKind kind) {
        int ty = text(g, Component.translatable("killclaude.subagent." + kind.id() + ".does"), y + TOP + TAKE_AT, Ui.PLATE);
        ty = text(g, Component.translatable("killclaude.ranch.book.wait", kind.waitSeconds()), ty + 4, Ui.PLATE);
        text(g, Component.translatable("killclaude.ranch.book.unfound"), ty + 6, Ui.OAT_DARK);
    }

    /** What it does, or what it wears. */
    private void card(GuiGraphics g, Herd.One one, int mouseX, int mouseY) {
        int rx = rightX(), ry = y + TOP + PAGE_AT;
        if (one.wrapped()) {
            text(g, says("wrapped"), ry, Ui.OAT);
            return;
        }
        if (tab == Tab.ABILITY) {
            int ty = text(g, Component.translatable("killclaude.subagent." + one.kind() + ".does"), ry, Ui.IVORY);
            ty = text(g, Component.translatable("killclaude.subagent." + one.kind() + ".how"), ty + 3, Ui.OAT);
            ty = text(g, Component.translatable("killclaude.ranch.book.wait", one.isA().waitSeconds()), ty + 3, Ui.OAT_DARK);
            text(g, Component.translatable("killclaude.ranch.book.record.calls", one.calls()), ty, Ui.OAT_DARK);
            return;
        }
        Things things = herd().things();
        int sy = ry;
        for (boolean hats : new boolean[] {true, false}) {
            g.drawString(font, Fonts.small(Component.translatable(hats ? "killclaude.ranch.book.hats" : "killclaude.ranch.book.scarves")), rx, sy - 1, Ui.OAT_DARK, false);
            Clothes[] pieces = Clothes.all(hats);
            for (int i = 0; i < pieces.length; i++) {
                Clothes piece = pieces[i];
                int sx = rx + i * (SLOT + SLOT_GAP);
                boolean has = things.has(piece), on = piece.id().equals(hats ? one.hat() : one.scarf()), over = in(mouseX, mouseY, sx, sy + 8, SLOT, SLOT);
                slot(g, sx, sy + 8, has, on, over);
                if (has) piece(g, piece, sx, sy + 8);
                if (!over) continue;
                tip = List.of(piece.title().getVisualOrderText());
                about = says(has ? on ? "off" : "wear" : hats ? "no_hat" : "no_scarf");
            }
            sy += 8 + SLOT + 4;
        }
        g.drawString(font, Fonts.small(Component.translatable("killclaude.ranch.book.paint")), rx, sy - 1, Ui.OAT_DARK, false);
        for (int i = 0; i < Ranch.PAINTS.size(); i++) {
            SubagentSkin paint = Ranch.PAINTS.get(i);
            int sx = rx + i * (SLOT + SLOT_GAP);
            boolean has = herd().hasPaint(paint), on = one.paint().equals(paint.id()), over = in(mouseX, mouseY, sx, sy + 8, SLOT, SLOT);
            slot(g, sx, sy + 8, has, on, over);
            if (has) g.renderItem(POTS.get(i), sx + 2, sy + 10);
            if (!over) continue;
            tip = List.of(paint.title().getVisualOrderText());
            about = has ? says(on ? "wash" : "paint") : Component.translatable("killclaude.ranch.paint.none." + paint.id());
        }
        int ex = errandsX();
        g.drawString(font, Fonts.small(Component.translatable("killclaude.ranch.book.errand")), ex, sy - 1, Ui.OAT_DARK, false);
        for (Errand errand : Errand.values()) {
            int sx = ex + errand.ordinal() * (SLOT + SLOT_GAP);
            boolean open = things.open(errand), on = errand == one.sent(), over = in(mouseX, mouseY, sx, sy + 8, SLOT, SLOT);
            slot(g, sx, sy + 8, true, on, over);
            g.renderItem(PARCELS.get(errand.ordinal()), sx + 2, sy + 10);
            if (!open) g.fill(sx + 1, sy + 11, sx + SLOT - 1, sy + 8 + SLOT - 1, 0xA0000000 | Ui.SLATE & 0xFFFFFF);
            if (!over) continue;
            tip = List.of(Component.translatable("killclaude.errand." + errand.id()).getVisualOrderText(),
                    Component.translatable("killclaude.ranch.book.errand.brought", things.brought(errand), errand.brings().size()).withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF)).getVisualOrderText());
            about = says(!open ? "errand.done" : on ? "errand.off" : "errand." + errand.id());
        }
    }

    /** A row for each outfit: what you have carved for it, and its hat, scarf and back. */
    private void tailor(GuiGraphics g, Herd.@Nullable One one, int mouseX, int mouseY) {
        int rx = rightX(), ry = y + TOP + PAGE_AT;
        Gear gear = MyProfile.get(Gear.PART);
        for (GearSet set : GearSet.values()) {
            int sy = ry + set.ordinal() * SET_ROW, slots = x + WIDE - PAD - 3 * (SET_SLOT + 2) + 2;
            boolean whole = set.pieces().stream().allMatch(gear::has);
            Ui.fitted(g, font, Fonts.small(set.title()), rx, sy + 2, slots - rx - 4, 1, whole ? GOLD : Ui.IVORY, false);
            g.drawString(font, Fonts.small(Component.translatable("killclaude.gear.count", gear.scraps(set), gear.crests(set))), rx, sy + 11, Ui.OAT_DARK, false);
            List<Clothes> pieces = set.pieces();
            for (int i = 0; i < pieces.size(); i++) {
                Clothes piece = pieces.get(i);
                int sx = slots + i * (SET_SLOT + 2);
                boolean has = gear.has(piece), on = one != null && worn(one, piece), can = gear.canMake(piece), over = in(mouseX, mouseY, sx, sy, SET_SLOT, SET_SLOT);
                g.fill(sx + 1, sy + 1, sx + SET_SLOT - 1, sy + SET_SLOT - 1, has ? Ui.SLATE_2 : Ui.SLATE);
                Ui.edge(g, sx, sy, SET_SLOT, SET_SLOT, on ? Ui.IVORY : can ? Ui.HEALTH : over ? Ui.CLAY : Ui.SLATE_3);
                piece(g, piece, sx - 1, sy - 1);
                if (!has) g.fill(sx + 1, sy + 1, sx + SET_SLOT - 1, sy + SET_SLOT - 1, (can ? 0x50000000 : 0xB0000000) | Ui.SLATE & 0xFFFFFF);
                if (on) Ui.star(g, sx + SET_SLOT - 7, sy + 1, 3, Ui.CLAY_LIGHT);
                if (!over) continue;
                List<Component> lines = new ArrayList<>();
                lines.add(piece.title());
                if (!has) lines.add(Component.translatable("killclaude.gear.cost", GearSet.scraps(piece), set.scrap()).withStyle(s -> s.withColor((gear.scraps(set) >= GearSet.scraps(piece) ? Ui.HEALTH : Ui.OAT_DARK) & 0xFFFFFF)));
                if (!has && GearSet.crests(piece) > 0) lines.add(Component.translatable("killclaude.gear.cost", GearSet.crests(piece), set.crest()).withStyle(s -> s.withColor((gear.crests(set) >= GearSet.crests(piece) ? Ui.HEALTH : Ui.OAT_DARK) & 0xFFFFFF)));
                tip = lines.stream().map(Component::getVisualOrderText).toList();
                about = says(has ? on ? "off" : "wear" : can ? "make" : "carve");
            }
        }
    }

    private static boolean worn(Herd.One one, Clothes piece) {
        return piece.id().equals(switch (piece.slot()) {
            case HAT -> one.hat();
            case SCARF -> one.scarf();
            case BACK -> one.back();
        });
    }

    private int errandsX() {
        return rightX() + Ranch.PAINTS.size() * (SLOT + SLOT_GAP) + 9;
    }

    private void slot(GuiGraphics g, int sx, int sy, boolean has, boolean on, boolean over) {
        g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, has ? Ui.SLATE_2 : Ui.SLATE);
        Ui.edge(g, sx, sy, SLOT, SLOT, on ? Ui.IVORY : over && has ? Ui.CLAY : Ui.SLATE_3);
        if (!has) g.drawCenteredString(font, "?", sx + SLOT / 2, sy + 6, Ui.SLATE_3);
        if (on) Ui.star(g, sx + SLOT - 8, sy + 1, 3, Ui.CLAY_LIGHT);
    }

    /** A hat or a scarf as it is in the world, small. They are made of blocks, so there is no picture of one. */
    private void piece(GuiGraphics g, Clothes piece, int sx, int sy) {
        if (piece.slot() == Clothes.Slot.BACK) {
            g.flush();
            Lighting.setupForEntityInInventory();
            g.pose().pushPose();
            g.pose().translate(sx + SLOT / 2f, sy + SLOT - 3, 150);
            g.pose().scale(14, -14, 14);
            g.pose().mulPose(Axis.XP.rotationDegrees(18));
            g.pose().mulPose(Axis.YP.rotationDegrees(24));
            ClothesArt.back(g.pose(), g.bufferSource(), piece, LightTexture.FULL_BRIGHT);
            g.pose().popPose();
            g.flush();
            Lighting.setupFor3DItems();
            return;
        }
        g.flush();
        Lighting.setupForEntityInInventory();
        g.pose().pushPose();
        g.pose().translate(sx + SLOT / 2f, sy + (piece.hat() ? SLOT - 5 : 4), 150);
        float size = piece.hat() ? 19 : 17;
        g.pose().scale(size, -size, size);
        g.pose().mulPose(Axis.XP.rotationDegrees(18));
        // A hat's front is at -z, and a scarf hangs in front of its hook at +z.
        g.pose().mulPose(Axis.YP.rotationDegrees(piece.hat() ? 180 + 28 : 28));
        if (piece.hat()) ClothesArt.hat(g.pose(), g.bufferSource(), piece, Util.getMillis() / 50f, LightTexture.FULL_BRIGHT);
        else ClothesArt.hanging(g.pose(), g.bufferSource(), piece, LightTexture.FULL_BRIGHT);
        g.pose().popPose();
        g.flush();
        Lighting.setupFor3DItems();
    }

    /** How much of everything there is to collect. */
    private void foot(GuiGraphics g) {
        Herd herd = herd();
        long skins = Stream.of(SubagentSkin.values()).filter(skin -> !skin.earned()).count();
        long album = Stream.of(SubagentKind.values()).mapToLong(kind -> Stream.of(SubagentSkin.values()).filter(skin -> !skin.earned() && herd.knows(kind, skin)).count()).sum();
        long clothes = Stream.of(Clothes.shop()).filter(herd.things()::has).count(), cards = Stream.of(Postcard.values()).filter(herd.things()::has).count();
        Component line = Component.translatable("killclaude.ranch.book.foot", album, SubagentKind.values().length * skins, clothes, Clothes.shop().length, cards, Postcard.values().length);
        Ui.fitted(g, font, Fonts.small(line), x + PAD, y + TALL - PAD - 9, WIDE - 2 * PAD, 1, Ui.PLATE, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;
        List<Herd.One> all = all();
        List<SubagentKind> missing = missing();
        if (tab == Tab.WANTED) {
            List<SubagentKind> kinds = earned();
            for (int i = 0; i < kinds.size(); i++) {
                if (!in(mx, my, x + WIDE - PAD - WANTED_BUTTON, y + WANTED_AT + i * WANTED_ROW, WANTED_BUTTON, WANTED_ROW - 2)) continue;
                PacketDistributor.sendToServer(new RanchBook.Do(Action.WANT, "", kinds.get(i).id()));
                click();
                return true;
            }
        }
        for (int i = scroll * COLUMNS; tab != Tab.WANTED && i < Math.min(all.size() + missing.size(), (scroll + ROWS) * COLUMNS); i++) {
            if (!in(mx, my, x + PAD + i % COLUMNS * (CELL_W + CELL_GAP), y + TOP + (i / COLUMNS - scroll) * (CELL_H + CELL_GAP), CELL_W, CELL_H)) continue;
            picked = i < all.size() ? all.get(i).key() : UNFOUND + missing.get(i - all.size()).id();
            click();
            return true;
        }
        int each = (x + WIDE - PAD - rightX() - 4) / Tab.values().length;
        for (Tab to : Tab.values()) {
            if (!in(mx, my, rightX() + to.ordinal() * (each + 2), y + TOP, each, TAB_HIGH)) continue;
            tab = to;
            click();
            return true;
        }
        Herd.One one = one();
        // A click on the one in the middle, and it shows what it can.
        if (shown != null && one != null && tab != Tab.WANTED && in(mx, my, x + PAD + LIST + GAP + 2, y + TOP, MODEL, ROWS * (CELL_H + CELL_GAP) - CELL_GAP)) {
            // On the ability's page it acts out what it does; elsewhere its trick.
            if (tab == Tab.ABILITY) shown.perform();
            else shown.showOff();
            return true;
        }
        if (tab == Tab.TAILOR) {
            Gear gear = MyProfile.get(Gear.PART);
            for (GearSet set : GearSet.values()) {
                for (int i = 0; i < set.pieces().size(); i++) {
                    Clothes piece = set.pieces().get(i);
                    if (!in(mx, my, x + WIDE - PAD - 3 * (SET_SLOT + 2) + 2 + i * (SET_SLOT + 2), y + TOP + PAGE_AT + set.ordinal() * SET_ROW, SET_SLOT, SET_SLOT)) continue;
                    if (gear.has(piece) && one != null && !one.wrapped()) send(Action.WEAR, one, piece.id());
                    else if (gear.canMake(piece)) PacketDistributor.sendToServer(new RanchBook.Do(Action.CRAFT, one == null ? "" : one.key(), piece.id()));
                    else return true;
                    click();
                    return true;
                }
            }
        } else if (tab == Tab.LOOKS && one != null && !one.wrapped()) {
            int rx = rightX(), sy = y + TOP + PAGE_AT;
            for (boolean hats : new boolean[] {true, false}) {
                Clothes[] pieces = Clothes.all(hats);
                for (int i = 0; i < pieces.length; i++) {
                    if (!in(mx, my, rx + i * (SLOT + SLOT_GAP), sy + 8, SLOT, SLOT) || !herd().things().has(pieces[i])) continue;
                    send(Action.WEAR, one, pieces[i].id());
                    click();
                    return true;
                }
                sy += 8 + SLOT + 4;
            }
            for (int i = 0; i < Ranch.PAINTS.size(); i++) {
                if (!in(mx, my, rx + i * (SLOT + SLOT_GAP), sy + 8, SLOT, SLOT) || !herd().hasPaint(Ranch.PAINTS.get(i))) continue;
                send(Action.PAINT, one, Ranch.PAINTS.get(i).id());
                click();
                return true;
            }
            for (Errand errand : Errand.values()) {
                if (!in(mx, my, errandsX() + errand.ordinal() * (SLOT + SLOT_GAP), sy + 8, SLOT, SLOT)) continue;
                send(Action.PLAN, one, errand.id());
                click();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab != Tab.WANTED && in((int) mouseX, (int) mouseY, x + PAD, y + TOP, LIST + 4, ROWS * (CELL_H + CELL_GAP))) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean in(int mouseX, int mouseY, int ax, int ay, int wide, int tall) {
        return mouseX >= ax && mouseX < ax + wide && mouseY >= ay && mouseY < ay + tall;
    }
}
