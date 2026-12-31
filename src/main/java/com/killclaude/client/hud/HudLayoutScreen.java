package com.killclaude.client.hud;

import com.killclaude.client.map.Minimap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Move, size and stack the parts of the HUD (HUD_AND_UI §2n). Each part is a box: drag it, scroll over it to make it bigger or
 * smaller, right-click it to put it back. A click picks it, and then the buttons in the middle and the arrow keys work on it. In a
 * world the real HUD shows under the boxes and follows at once, and the game goes on. Without friends or items to show, made-up
 * ones stand in. The panel in the middle can be put away (its button, or H).
 */
public final class HudLayoutScreen extends Screen {
    private final @Nullable Screen parent;
    private HudLayout.@Nullable Part held;
    private double carriedX, carriedY;
    /** The one the buttons and the arrow keys work on. */
    private HudLayout.@Nullable Part picked;
    /** The panel is put away, and only the button that brings it back is left. */
    private boolean hidden;
    private @Nullable Button show;
    /** The buttons that need a picked part. */
    private final List<Button> forPicked = new ArrayList<>();

    public HudLayoutScreen(@Nullable Screen parent) {
        super(Component.translatable("killclaude.hud.layout.title"));
        this.parent = parent;
    }

    /** The middle panel: its width, and how far above the screen's middle it starts. */
    private static final int WIDE = 200, UP = 64, TALL = 130;
    /** How far in front of the boxes and the made-up parts the panel and its buttons are drawn. */
    private static final int OVER = 700;

    @Override
    protected void init() {
        int wide = Math.min(WIDE, width - 16), y = height / 2 - UP + 30, x = width / 2 - wide / 2;
        forPicked.clear();
        int step = (wide + 2) / 6, small = step - 2;
        String[] arrows = {"\u2190", "\u2191", "\u2193", "\u2192"};
        int[][] by = {{-1, 0}, {0, -1}, {0, 1}, {1, 0}};
        for (int i = 0; i < arrows.length; i++) {
            int[] way = by[i];
            onPicked(Component.literal(arrows[i]), x + i * step, y, small, part -> nudge(part, way[0], way[1]));
        }
        onPicked(Component.literal("-"), x + 4 * step, y, small, part -> resize(part, -0.1f));
        onPicked(Component.literal("+"), x + 5 * step, y, small, part -> resize(part, 0.1f));
        int third = (wide - 8) / 3;
        onPicked(Component.translatable("killclaude.hud.layout.back"), x, y + 22, third, HudLayout.Part::toBack);
        onPicked(Component.translatable("killclaude.hud.layout.front"), x + third + 4, y + 22, third, HudLayout.Part::toFront);
        onPicked(Component.translatable("killclaude.hud.layout.reset.one"), x + 2 * third + 8, y + 22, wide - 2 * third - 8, HudLayout.Part::reset);
        // Minecraft's own: it sizes everything at once, ours and its.
        addRenderableWidget(minecraft.options.guiScale().createButton(minecraft.options, x, y + 48, wide));
        addRenderableWidget(Button.builder(Component.translatable("killclaude.hud.layout.hide"), b -> hide(true)).bounds(x, y + 70, third, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("killclaude.hud.layout.reset"), b -> {
            for (HudLayout.Part part : HudLayout.Part.values()) part.reset();
            Minimap.laidOut();
        }).bounds(x + third + 4, y + 70, third, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x + 2 * third + 8, y + 70, wide - 2 * third - 8, 20).build());
        // In the middle, where no part stands.
        show = addRenderableWidget(Button.builder(Component.translatable("killclaude.hud.layout.show"), b -> hide(false)).bounds(width / 2 - 45, height / 2 - 30, 90, 20).build());
        pick(picked);
    }

    private void hide(boolean away) {
        hidden = away;
        setFocused(null);
    }

    private void onPicked(Component label, int x, int y, int wide, Consumer<HudLayout.Part> does) {
        forPicked.add(addRenderableWidget(Button.builder(label, b -> {
            if (picked == null) return;
            does.accept(picked);
            changed(picked);
        }).bounds(x, y, wide, 20).build()));
    }

    private void pick(HudLayout.@Nullable Part part) {
        picked = part;
        for (Button button : forPicked) button.active = part != null;
    }

    private void nudge(HudLayout.Part part, int byX, int byY) {
        part.move(byX, byY, width, height);
    }

    private void resize(HudLayout.Part part, float by) {
        part.size(part.size() + by);
        // Still on the screen at its new size.
        part.move(0, 0, width, height);
    }

    private HudLayout.@Nullable Part at(double mouseX, double mouseY) {
        HudLayout.Part found = null;
        int area = Integer.MAX_VALUE;
        for (HudLayout.Part part : HudLayout.Part.values()) {
            int[] box = part.box(width, height);
            // The one on top, and among equals the smallest: a small part on a big one can still be taken.
            boolean over = mouseX >= box[0] - 2 && mouseY >= box[1] - 2 && mouseX < box[0] + box[2] + 2 && mouseY < box[1] + box[3] + 2;
            if (over && (found == null || part.layer() > found.layer() || part.layer() == found.layer() && box[2] * box[3] < area)) {
                found = part;
                area = box[2] * box[3];
            }
        }
        return found;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        HudLayout.Part part = at(mouseX, mouseY);
        if (part == null) return false;
        setFocused(null);
        pick(part);
        if (button == 1) {
            part.reset();
            changed(part);
        } else if (button == 0) {
            held = part;
            carriedX = carriedY = 0;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (held == null || button != 0) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        // Whole pixels only; what is left over is carried to the next move.
        carriedX += dragX;
        carriedY += dragY;
        int byX = (int) carriedX, byY = (int) carriedY;
        carriedX -= byX;
        carriedY -= byY;
        held.move(byX, byY, width, height);
        changed(held);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        held = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        HudLayout.Part part = held != null ? held : at(mouseX, mouseY);
        if (part == null || scrollY == 0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        pick(part);
        resize(part, scrollY > 0 ? 0.1f : -0.1f);
        changed(part);
        return true;
    }

    /** Arrows move the picked part by a pixel, or ten with Shift. H puts the panel away and back. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int byX = key == GLFW.GLFW_KEY_LEFT ? -1 : key == GLFW.GLFW_KEY_RIGHT ? 1 : 0, byY = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        if (key == GLFW.GLFW_KEY_H) {
            hide(!hidden);
            return true;
        }
        if (picked == null || byX == 0 && byY == 0) return super.keyPressed(key, scan, modifiers);
        int far = hasShiftDown() ? 10 : 1;
        nudge(picked, byX * far, byY * far);
        changed(picked);
        return true;
    }

    private static void changed(HudLayout.Part part) {
        if (part == HudLayout.Part.MAP) Minimap.laidOut();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Out of the way while something is carried, so that it can be seen where it goes.
        for (var child : children()) if (child instanceof AbstractWidget widget) widget.visible = held == null && hidden == (widget == show);
        g.pose().pushPose();
        g.pose().translate(0, 0, OVER);
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
    }

    /** All but the buttons is drawn here: {@link #render} calls this first. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.pose().pushPose();
        g.pose().translate(0, 0, -OVER);
        // Without a world there is nothing to see through to.
        if (minecraft.level == null) g.fill(0, 0, width, height, Ui.SLATE);
        samples(g);
        boxes(g, mouseX, mouseY);
        g.pose().popPose();
        if (held != null || hidden) return;
        int wide = Math.min(WIDE, width - 16), x = width / 2 - wide / 2, y = height / 2 - UP;
        Ui.panel(g, x - 8, y - 6, wide + 16, TALL, Ui.EDGE);
        Component what = picked == null ? Component.translatable("killclaude.hud.layout.help.1")
                : Component.translatable("killclaude.hud.layout.picked", Component.translatable("killclaude.hud.layout.part." + picked.id()), Math.round(picked.size() * 100));
        Ui.fitted(g, font, Fonts.display(title), width / 2, y, wide, 1, Ui.CLAY_LIGHT, true);
        Ui.fitted(g, font, what, width / 2, y + 15, wide, 1, Ui.IVORY, true);
    }

    /** What would not be there to see by itself: in a menu all of it, in a run alone the friends, and items that haven't gone off. */
    private void samples(GuiGraphics g) {
        // The map and Claude's box are only drawn in a fight's world, and so are these by the HUD itself.
        boolean live = minecraft.level != null && minecraft.player != null && CombatHud.active(minecraft);
        if (!live || !PartyHud.company(minecraft)) {
            HudLayout.Part.PARTY.begin(g);
            PartyHud.sample(g, minecraft);
            HudLayout.Part.PARTY.end(g);
        }
        if (!live) {
            HudLayout.Part.VOICE.begin(g);
            PartyHud.voice(g, minecraft, HudLayout.VOICE_TOP);
            HudLayout.Part.VOICE.end(g);
        }
        com.killclaude.subagent.client.AbilityHud.sample(g);
        if (!live || ProcHud.empty()) {
            HudLayout.Part.ITEMS.begin(g);
            ProcHud.sample(g, HudLayout.ITEMS_TOP);
            HudLayout.Part.ITEMS.end(g);
        }
    }

    private void boxes(GuiGraphics g, int mouseX, int mouseY) {
        HudLayout.Part over = held != null ? held : at(mouseX, mouseY);
        List<HudLayout.Part> parts = new ArrayList<>(List.of(HudLayout.Part.values()));
        // The ones on top last.
        parts.sort(Comparator.comparingInt(HudLayout.Part::layer));
        g.pose().pushPose();
        // Over the samples, items and all.
        g.pose().translate(0, 0, 400);
        for (HudLayout.Part part : parts) {
            int[] box = part.box(width, height);
            boolean on = part == over || part == picked;
            g.fill(box[0], box[1], box[0] + box[2], box[1] + box[3], on ? 0x66D97757 : 0x22FAF9F5);
            g.renderOutline(box[0] - 1, box[1] - 1, box[2] + 2, box[3] + 2, on ? Ui.CLAY : part.changed() || part.layer() != 0 ? Ui.IVORY : Ui.OAT_DARK);
            String name = Component.translatable("killclaude.hud.layout.part." + part.id()).getString();
            String label = Ui.fit(font, name, Math.max(box[2] - 4, 24));
            int ty = box[3] >= 20 ? box[1] + 3 : box[1] + (box[3] - 8) / 2;
            g.fill(box[0] + 1, ty - 1, box[0] + 5 + font.width(label), ty + 9, 0xCC1F1E1D);
            g.drawString(font, label, box[0] + 3, ty, Ui.IVORY, false);
        }
        g.pose().popPose();
    }

    @Override
    public void onClose() {
        HudLayout.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        HudLayout.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
