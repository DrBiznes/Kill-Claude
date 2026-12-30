package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Errand;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Postcard;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Action;
import com.killclaude.subagent.RanchBook.Step;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Things;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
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

    private int x, y;
    private String picked = "";
    private int scroll;
    private @Nullable RanchPet shown;
    private Button take, tag;
    /** What Claude says about what the mouse is on, until the next frame. */
    private @Nullable Component about;
    private List<FormattedCharSequence> tip = List.of();
    private final int idle = (int) (Util.getMillis() / 1000 % IDLE_LINES) + 1;

    RanchBookScreen() {
        super(Component.translatable("killclaude.ranch.book.title"));
    }

    @Override
    protected void init() {
        x = (width - WIDE) / 2;
        y = Math.max(2, (height - TALL) / 2);
        int rx = rightX(), rw = x + WIDE - PAD - rx, half = (rw - GAP) / 2;
        take = addRenderableWidget(Button.builder(Component.empty(), b -> pressTake()).bounds(rx, y + TOP + 24, half, ROW).build());
        tag = addRenderableWidget(Button.builder(Component.translatable("killclaude.ranch.book.tag"), b -> {
            Herd.One one = one();
            if (one != null) minecraft.setScreen(new NameScreen(one, this));
        }).bounds(rx + half + GAP, y + TOP + 24, rw - half - GAP, ROW).build());
        if (one() == null) pickFirst();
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
        if (one == null) pickFirst();
        one = one();
        boolean can = one != null && !one.wrapped();
        take.visible = tag.visible = one != null;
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
        list(g, mouseX, mouseY);
        model(g, one, mouseX, mouseY);
        if (one != null) card(g, one, mouseX, mouseY);
        foot(g);
        if (take.visible && take.isHovered()) about = says(one != null && herd().things().from(one.key()) != null && !along(one) ? "parcel" : "take");
        if (tag.visible && tag.isHovered()) about = says("tag");
        says(g, one);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    private static Component says(String what) {
        return Component.translatable("killclaude.ranch.book.says." + what);
    }

    /** His face and one line: about what the mouse is on, or what to do next. */
    private void says(GuiGraphics g, Herd.@Nullable One one) {
        int fx = x + PAD, fy = y + PAD, tx = fx + FACE + 6;
        g.blit(SKIN, fx, fy, FACE, FACE, 8, 8, 8, 8, 64, 64);
        g.blit(SKIN, fx, fy, FACE, FACE, 40, 8, 8, 8, 64, 64);
        List<FormattedCharSequence> lines = font.split(Fonts.voice(about != null ? about : line(one)), WIDE - 2 * PAD - FACE - 6);
        int ty = fy + (lines.size() == 1 ? 7 : 2);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), tx, ty + i * 10, Ui.IVORY, false);
        g.fill(x + PAD, y + TOP - 5, x + WIDE - PAD, y + TOP - 4, Ui.SLATE_3);
    }

    private Component line(Herd.@Nullable One one) {
        int done = MyProfile.get(RanchBook.LESSON);
        if (one == null) return says("none");
        if (one.wrapped()) return says("wrapped");
        if (!RanchBook.has(done, Step.TAKE)) return says("lesson.take");
        if (!RanchBook.has(done, Step.NAME)) return says("lesson.name");
        if (!herd().things().news().isEmpty()) return says("news");
        return says("idle." + idle);
    }

    /** All of yours, a face each. */
    private void list(GuiGraphics g, int mouseX, int mouseY) {
        List<Herd.One> all = all();
        int lx = x + PAD, ly = y + TOP;
        int rows = Math.max(ROWS, (all.size() + COLUMNS - 1) / COLUMNS);
        scroll = Math.clamp(scroll, 0, rows - ROWS);
        for (int i = scroll * COLUMNS; i < (scroll + ROWS) * COLUMNS; i++) {
            int cx = lx + i % COLUMNS * (CELL_W + CELL_GAP), cy = ly + (i / COLUMNS - scroll) * (CELL_H + CELL_GAP);
            boolean over = in(mouseX, mouseY, cx, cy, CELL_W, CELL_H);
            if (i >= all.size()) {
                Ui.edge(g, cx, cy, CELL_W, CELL_H, Ui.SLATE_2);
                continue;
            }
            Herd.One one = all.get(i);
            SubagentKind kind = one.isA();
            g.fill(cx + 1, cy + 1, cx + CELL_W - 1, cy + CELL_H - 1, Ui.SLATE_2);
            Ui.edge(g, cx, cy, CELL_W, CELL_H, one.key().equals(picked) ? Ui.IVORY : over ? Ui.CLAY : kind.rare() && !one.wrapped() ? GOLD : Ui.SLATE_3);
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

    /** The face on a skin's texture: ten by seven (art/scripts/subagents.py). */
    private static void face(GuiGraphics g, SubagentSkin skin, int fx, int fy, int size) {
        g.blit(SubagentRenderer.texture(skin), fx, fy, 10 * size, 7 * size, 79, 7, 10, 7, 128, 64);
    }

    private static Component name(Herd.One one) {
        Component name = one.name().isEmpty() ? one.isA().title() : Component.literal(one.name());
        return one.isA().rare() ? name.copy().withStyle(s -> s.withColor(GOLD & 0xFFFFFF)) : name;
    }

    /** The one you picked, as it stands on the meadow. */
    private void model(GuiGraphics g, Herd.@Nullable One one, int mouseX, int mouseY) {
        int mx = x + PAD + LIST + GAP + 2, my = y + TOP, high = ROWS * (CELL_H + CELL_GAP) - CELL_GAP;
        g.fill(mx + 1, my + 1, mx + MODEL - 1, my + high - 1, Ui.SLATE_2);
        Ui.edge(g, mx, my, MODEL, high, Ui.SLATE_3);
        if (one == null) {
            g.drawCenteredString(font, "?", mx + MODEL / 2, my + high / 2 - 12, Ui.SLATE_3);
            return;
        }
        if (shown == null || !shown.key().equals(one.key())) shown = new RanchPet(minecraft.level, one, minecraft.player == null ? Vec3.ZERO : minecraft.player.position());
        shown.wear(one);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, mx + 2, my + 2, mx + MODEL - 2, my + high - 26, 58, 0.0625f, mouseX, mouseY, shown);
        Component name = one.wrapped() ? Component.translatable("killclaude.ranch.book.new") : name(one);
        Ui.fitted(g, font, Fonts.display(name), mx + MODEL / 2, my + high - 23, MODEL - 8, 1, one.isA().rare() && !one.wrapped() ? GOLD : Ui.IVORY, true);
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

    /** What it does, whether it comes along, and its hat, scarf and paint. */
    private void card(GuiGraphics g, Herd.One one, int mouseX, int mouseY) {
        int rx = rightX(), rw = x + WIDE - PAD - rx, ry = y + TOP;
        if (one.wrapped()) {
            int ty = ry + 2;
            for (FormattedCharSequence line : font.split(says("wrapped"), rw)) {
                g.drawString(font, line, rx, ty, Ui.OAT, false);
                ty += 10;
            }
            return;
        }
        List<FormattedCharSequence> does = font.split(Component.translatable("killclaude.subagent." + one.kind() + ".does"), rw);
        for (int i = 0; i < Math.min(2, does.size()); i++) g.drawString(font, does.get(i), rx, ry + 2 + i * 10, Ui.OAT, false);
        Things things = herd().things();
        int sy = ry + 24 + ROW + 7;
        for (boolean hats : new boolean[] {true, false}) {
            g.drawString(font, Fonts.small(Component.translatable(hats ? "killclaude.ranch.book.hats" : "killclaude.ranch.book.scarves")), rx, sy - 1, Ui.OAT_DARK, false);
            Clothes[] pieces = Clothes.all(hats);
            for (int i = 0; i < pieces.length; i++) {
                Clothes piece = pieces[i];
                int sx = rx + i * (SLOT + SLOT_GAP);
                boolean has = things.has(piece), on = piece.id().equals(hats ? one.hat() : one.scarf()), over = in(mouseX, mouseY, sx, sy + 10, SLOT, SLOT);
                slot(g, sx, sy + 10, has, on, over);
                if (has) piece(g, piece, sx, sy + 10);
                if (!over) continue;
                tip = List.of(piece.title().getVisualOrderText());
                about = says(has ? on ? "off" : "wear" : hats ? "no_hat" : "no_scarf");
            }
            sy += 10 + SLOT + 5;
        }
        g.drawString(font, Fonts.small(Component.translatable("killclaude.ranch.book.paint")), rx, sy - 1, Ui.OAT_DARK, false);
        for (int i = 0; i < Ranch.PAINTS.size(); i++) {
            SubagentSkin paint = Ranch.PAINTS.get(i);
            int sx = rx + i * (SLOT + SLOT_GAP);
            boolean has = herd().hasPaint(paint), on = one.paint().equals(paint.id()), over = in(mouseX, mouseY, sx, sy + 10, SLOT, SLOT);
            slot(g, sx, sy + 10, has, on, over);
            if (has) g.renderItem(POTS.get(i), sx + 2, sy + 12);
            if (!over) continue;
            tip = List.of(paint.title().getVisualOrderText());
            about = has ? says(on ? "wash" : "paint") : Component.translatable("killclaude.ranch.paint.none." + paint.id());
        }
        int ex = errandsX();
        g.drawString(font, Fonts.small(Component.translatable("killclaude.ranch.book.errand")), ex, sy - 1, Ui.OAT_DARK, false);
        for (Errand errand : Errand.values()) {
            int sx = ex + errand.ordinal() * (SLOT + SLOT_GAP);
            boolean open = things.open(errand), on = errand == one.sent(), over = in(mouseX, mouseY, sx, sy + 10, SLOT, SLOT);
            slot(g, sx, sy + 10, true, on, over);
            g.renderItem(PARCELS.get(errand.ordinal()), sx + 2, sy + 12);
            if (!open) g.fill(sx + 1, sy + 11, sx + SLOT - 1, sy + 10 + SLOT - 1, 0xA0000000 | Ui.SLATE & 0xFFFFFF);
            if (!over) continue;
            tip = List.of(Component.translatable("killclaude.errand." + errand.id()).getVisualOrderText(),
                    Component.translatable("killclaude.ranch.book.errand.brought", things.brought(errand), errand.brings().size()).withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF)).getVisualOrderText());
            about = says(!open ? "errand.done" : on ? "errand.off" : "errand." + errand.id());
        }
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
        long clothes = Stream.of(Clothes.values()).filter(herd.things()::has).count(), cards = Stream.of(Postcard.values()).filter(herd.things()::has).count();
        Component line = Component.translatable("killclaude.ranch.book.foot", album, SubagentKind.values().length * skins, clothes, Clothes.values().length, cards, Postcard.values().length);
        Ui.fitted(g, font, Fonts.small(line), x + PAD, y + TALL - PAD - 9, WIDE - 2 * PAD, 1, Ui.PLATE, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;
        List<Herd.One> all = all();
        for (int i = scroll * COLUMNS; i < Math.min(all.size(), (scroll + ROWS) * COLUMNS); i++) {
            if (!in(mx, my, x + PAD + i % COLUMNS * (CELL_W + CELL_GAP), y + TOP + (i / COLUMNS - scroll) * (CELL_H + CELL_GAP), CELL_W, CELL_H)) continue;
            picked = all.get(i).key();
            click();
            return true;
        }
        Herd.One one = one();
        // A click on the one in the middle, and it shows what it can.
        if (shown != null && one != null && in(mx, my, x + PAD + LIST + GAP + 2, y + TOP, MODEL, ROWS * (CELL_H + CELL_GAP) - CELL_GAP)) {
            shown.showOff();
            return true;
        }
        if (one != null && !one.wrapped()) {
            int rx = rightX(), sy = y + TOP + 24 + ROW + 7;
            for (boolean hats : new boolean[] {true, false}) {
                Clothes[] pieces = Clothes.all(hats);
                for (int i = 0; i < pieces.length; i++) {
                    if (!in(mx, my, rx + i * (SLOT + SLOT_GAP), sy + 10, SLOT, SLOT) || !herd().things().has(pieces[i])) continue;
                    send(Action.WEAR, one, pieces[i].id());
                    click();
                    return true;
                }
                sy += 10 + SLOT + 5;
            }
            for (int i = 0; i < Ranch.PAINTS.size(); i++) {
                if (!in(mx, my, rx + i * (SLOT + SLOT_GAP), sy + 10, SLOT, SLOT) || !herd().hasPaint(Ranch.PAINTS.get(i))) continue;
                send(Action.PAINT, one, Ranch.PAINTS.get(i).id());
                click();
                return true;
            }
            for (Errand errand : Errand.values()) {
                if (!in(mx, my, errandsX() + errand.ordinal() * (SLOT + SLOT_GAP), sy + 10, SLOT, SLOT)) continue;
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
        if (in((int) mouseX, (int) mouseY, x + PAD, y + TOP, LIST + 4, ROWS * (CELL_H + CELL_GAP))) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean in(int mouseX, int mouseY, int ax, int ay, int wide, int tall) {
        return mouseX >= ax && mouseX < ax + wide && mouseY >= ay && mouseY < ay + tall;
    }
}
