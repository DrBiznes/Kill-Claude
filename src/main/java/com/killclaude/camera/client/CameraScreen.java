package com.killclaude.camera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The few things about the camera that a player may want otherwise. Behind a button in Minecraft's options. */
public final class CameraScreen extends Screen {
    private static final int WIDE = 210;
    private final Screen parent;

    public CameraScreen(Screen parent) {
        super(Component.translatable("killclaude.camera.title"));
        this.parent = parent;
    }

    static void onOptions(ScreenEvent.Init.Post event) {
        if (event.getScreen().getClass() != OptionsScreen.class) return;
        event.addListener(Button.builder(Component.translatable("killclaude.camera.open"), b -> Minecraft.getInstance().setScreen(new CameraScreen(event.getScreen()))).bounds(6, 6, 78, 20).build());
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("killclaude.camera." + key, with);
    }

    @Override
    protected void init() {
        int x = (width - WIDE) / 2, y = Math.max(36, height / 2 - 70);
        addRenderableWidget(new Percent(x, y, "movement", CameraOptions.MOVEMENT));
        addRenderableWidget(new Percent(x, y + 24, "shake", CameraOptions.SHAKE));
        addRenderableWidget(CycleButton.onOffBuilder(CameraOptions.bosses()).withTooltip(on -> Tooltip.create(text("bosses.tip"))).create(x, y + 48, WIDE, 20, text("bosses"), (b, on) -> CameraOptions.BOSSES.set(on)));
        addRenderableWidget(CycleButton.booleanBuilder(text("side.left"), text("side.right")).withInitialValue(CameraOptions.left())
                .withTooltip(left -> Tooltip.create(text("side.tip", CameraClient.VIEW.getTranslatedKeyMessage()))).create(x, y + 72, WIDE, 20, text("side"), (b, left) -> CameraOptions.LEFT.set(left)));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x, y + 108, WIDE, 20).build());
    }

    @Override
    public void render(net.minecraft.client.gui.GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, Math.max(36, height / 2 - 70) - 20, 0xFFFFFF);
    }

    @Override
    public void removed() {
        CameraOptions.save();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** In steps of ten. */
    private static final class Percent extends AbstractSliderButton {
        private final String key;
        private final ModConfigSpec.IntValue option;

        Percent(int x, int y, String key, ModConfigSpec.IntValue option) {
            super(x, y, WIDE, 20, Component.empty(), (double) option.get() / CameraOptions.MOST);
            this.key = key;
            this.option = option;
            setTooltip(Tooltip.create(text(key + ".tip")));
            updateMessage();
        }

        private int percent() {
            return Mth.clamp((int) Math.round(value * CameraOptions.MOST / 10) * 10, 0, CameraOptions.MOST);
        }

        @Override
        protected void updateMessage() {
            setMessage(CommonComponents.optionNameValue(text(key), percent() == 0 ? CommonComponents.OPTION_OFF : text("percent", percent())));
        }

        @Override
        protected void applyValue() {
            option.set(percent());
        }
    }
}
