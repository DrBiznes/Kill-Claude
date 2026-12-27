package com.killclaude.subagent.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.net.NamePayload;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** What goes on the name tag of the Subagent that is with you. */
final class NameScreen extends Screen {
    private static final int WIDE = 220, HIGH = 88, PAD = 12;

    private final String now;
    private EditBox box;

    NameScreen(Herd.One one) {
        super(Component.translatable("killclaude.ranch.tag.title", one.isA().title()));
        now = one.name();
    }

    @Override
    protected void init() {
        int x = (width - WIDE) / 2 + PAD, y = (height - HIGH) / 2 + PAD + 14, w = WIDE - 2 * PAD;
        String typed = box == null ? now : box.getValue();
        box = new EditBox(font, x, y, w, 18, title);
        box.setMaxLength(Outfit.LETTERS);
        box.setHint(Component.translatable("killclaude.ranch.tag.hint"));
        box.setValue(typed);
        setInitialFocus(addRenderableWidget(box));
        addRenderableWidget(Button.builder(Component.translatable("killclaude.ranch.tag.write"), b -> write()).bounds(x, y + 26, w, 20).build());
    }

    private void write() {
        PacketDistributor.sendToServer(new NamePayload(Outfit.clean(box.getValue())));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            write();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = (width - WIDE) / 2, y = (height - HIGH) / 2;
        Ui.panel(g, x, y, WIDE, HIGH, Ui.EDGE);
        g.drawString(font, title, x + PAD, y + PAD, Ui.CLAY_LIGHT);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
