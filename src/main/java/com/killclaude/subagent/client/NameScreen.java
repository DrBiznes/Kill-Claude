package com.killclaude.subagent.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.net.NamePayload;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.RanchBook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** What goes on the name tag of the Subagent that is with you. */
final class NameScreen extends Screen {
    private static final int WIDE = 220, HIGH = 88, PAD = 12;

    private final String now, key;
    /** The book it was opened from, or null at the wardrobe's desk, which writes for the one that is along. */
    private final @Nullable Screen back;
    private EditBox box;

    NameScreen(Herd.One one, @Nullable Screen back) {
        super(Component.translatable("killclaude.ranch.tag.title", one.isA().title()));
        now = one.name();
        key = one.key();
        this.back = back;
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
        String name = Outfit.clean(box.getValue());
        if (back == null) PacketDistributor.sendToServer(new NamePayload(name));
        else PacketDistributor.sendToServer(new RanchBook.Do(RanchBook.Action.NAME, key, name));
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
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
        Ui.fitted(g, font, Fonts.display(title), x + PAD, y + PAD, WIDE - 2 * PAD, 1, Ui.CLAY_LIGHT, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
