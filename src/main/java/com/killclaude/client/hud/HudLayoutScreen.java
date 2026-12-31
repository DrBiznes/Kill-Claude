package com.killclaude.client.hud;

import com.killclaude.client.map.Minimap;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Move and size the parts of the HUD (HUD_AND_UI §2n). Each part is a box: drag it, scroll over it to make it bigger or smaller,
 * right-click it to put it back. In a world the real HUD shows under the boxes and follows at once, and the game goes on.
 */
public final class HudLayoutScreen extends Screen {
    private final @Nullable Screen parent;
    private HudLayout.@Nullable Part held;
    private double carriedX, carriedY;

    public HudLayoutScreen(@Nullable Screen parent) {
        super(Component.translatable("killclaude.hud.layout.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int wide = Math.min(200, width - 16), y = height / 2 + 24, x = width / 2 - wide / 2, half = (wide - 4) / 2;
        // Minecraft's own: it sizes everything at once, ours and its.
        addRenderableWidget(minecraft.options.guiScale().createButton(minecraft.options, x, y, wide));
        addRenderableWidget(Button.builder(Component.translatable("killclaude.hud.layout.reset"), b -> {
            for (HudLayout.Part part : HudLayout.Part.values()) part.reset();
            Minimap.laidOut();
        }).bounds(x, y + 24, half, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x + wide - half, y + 24, half, 20).build());
    }

    private HudLayout.@Nullable Part at(double mouseX, double mouseY) {
        HudLayout.Part found = null;
        int area = Integer.MAX_VALUE;
        for (HudLayout.Part part : HudLayout.Part.values()) {
            int[] box = part.box(width, height);
            // The smallest one under the mouse: a small part on a big one can still be taken.
            if (mouseX >= box[0] - 2 && mouseY >= box[1] - 2 && mouseX < box[0] + box[2] + 2 && mouseY < box[1] + box[3] + 2 && box[2] * box[3] < area) {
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
        part.size(part.size() + (scrollY > 0 ? 0.1f : -0.1f));
        // Still on the screen at its new size.
        part.move(0, 0, width, height);
        changed(part);
        return true;
    }

    private static void changed(HudLayout.Part part) {
        if (part == HudLayout.Part.MAP) Minimap.laidOut();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Without a world there is nothing to see through to.
        if (minecraft.level == null) g.fill(0, 0, width, height, Ui.SLATE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        HudLayout.Part over = held != null ? held : at(mouseX, mouseY);
        for (HudLayout.Part part : HudLayout.Part.values()) {
            int[] box = part.box(width, height);
            boolean on = part == over;
            g.fill(box[0], box[1], box[0] + box[2], box[1] + box[3], on ? 0x66D97757 : 0x44FAF9F5);
            g.renderOutline(box[0] - 1, box[1] - 1, box[2] + 2, box[3] + 2, on ? Ui.CLAY : part.changed() ? Ui.IVORY : Ui.OAT_DARK);
            String name = Component.translatable("killclaude.hud.layout.part." + part.id()).getString();
            String label = Ui.fit(font, name, Math.max(box[2] - 4, 24));
            int ty = box[3] >= 20 ? box[1] + 3 : box[1] + (box[3] - 8) / 2;
            g.fill(box[0] + 1, ty - 1, box[0] + 5 + font.width(label), ty + 9, 0xCC1F1E1D);
            g.drawString(font, label, box[0] + 3, ty, Ui.IVORY, false);
            if (on || part.changed()) {
                String size = Math.round(part.size() * 100) + "%";
                g.drawString(font, size, box[3] >= 20 ? box[0] + 3 : box[0] + box[2] - font.width(size) - 3, box[3] >= 20 ? ty + 10 : ty, Ui.CLAY_LIGHT, true);
            }
        }
        int y = height / 2 - 22;
        Component[] help = {Fonts.display(title), Component.translatable("killclaude.hud.layout.help.1"), Component.translatable("killclaude.hud.layout.help.2", KeyCaps.of(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT)))};
        int wide = 0;
        for (Component line : help) wide = Math.max(wide, font.width(line));
        wide = Math.min(wide, width - 28);
        Ui.panel(g, width / 2 - wide / 2 - 8, y - 6, wide + 16, 44, Ui.EDGE);
        for (int i = 0; i < help.length; i++) Ui.fitted(g, font, help[i], width / 2, y + i * 12, wide, 1, i == 0 ? Ui.CLAY_LIGHT : Ui.IVORY, true);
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
