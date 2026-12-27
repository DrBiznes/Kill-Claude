package com.killclaude.client.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Paste the address a friend's lobby printed, and go. */
final class JoinFriendScreen extends Screen {
    private static final Component ADDRESS = Component.translatable("killclaude.menu.join.address");
    private final Screen parent;
    private EditBox address;
    private Button join;

    JoinFriendScreen(Screen parent) {
        super(Component.translatable("killclaude.menu.join"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 30;
        String typed = address != null ? address.getValue() : minecraft.options.lastMpIp;
        address = addRenderableWidget(new EditBox(font, x, y, 200, 20, ADDRESS));
        address.setMaxLength(128);
        address.setResponder(text -> updateJoin());
        join = addRenderableWidget(Button.builder(Component.translatable("killclaude.menu.join.go"), b -> connect()).bounds(x, y + 30, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(x + 102, y + 30, 98, 20).build());
        address.setValue(typed);
        updateJoin();
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(address);
    }

    private String typed() {
        return address.getValue().strip();
    }

    private void updateJoin() {
        if (join != null) join.active = !typed().isEmpty() && ServerAddress.isValidAddress(typed());
    }

    private void connect() {
        minecraft.options.lastMpIp = typed();
        minecraft.options.save();
        ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(typed()), new ServerData("Kill Claude", typed(), ServerData.Type.OTHER), false, null);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (getFocused() == address && (key == 257 || key == 335) && join.active) {
            connect();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 70, 0xFFFFFF);
        g.drawString(font, ADDRESS, width / 2 - 100, height / 2 - 43, 0xA0A0A0);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
