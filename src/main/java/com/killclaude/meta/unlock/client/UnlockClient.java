package com.killclaude.meta.unlock.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.UnlockModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;

public final class UnlockClient {
    private UnlockClient() {}

    public static void init() {
        UnlockModule.onUnlocked = payload -> {
            Catalogue.Shown shown = Catalogue.byId(payload.item());
            if (shown != null) Minecraft.getInstance().getToasts().addToast(new Earned(shown, shown.stack().get()));
        };
        NeoForge.EVENT_BUS.addListener(Collection::render);
    }

    /** What it is and what it is called, now that they may know. */
    private record Earned(Catalogue.Shown shown, ItemStack stack) implements Toast {
        private static final int LASTS = 6000;

        @Override
        public Visibility render(GuiGraphics g, ToastComponent toasts, long age) {
            Ui.panel(g, 0, 0, width(), height(), 0xFF000000 | shown.tier().color);
            var font = toasts.getMinecraft().font;
            g.drawString(font, Component.translatable("killclaude.unlock.new"), 30, 7, Ui.OAT_DARK, false);
            g.drawString(font, shown.name(), 30, 18, Ui.IVORY, false);
            g.renderFakeItem(stack, 8, 8);
            if (age == 0) toasts.getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.3f, 0.5f));
            return age >= LASTS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
        }
    }
}
