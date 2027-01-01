package com.killclaude.mixin.client;

import com.killclaude.KillClaude;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A join that fails always says so. The target is the thread {@code ConnectScreen} connects on: if anything gets out of it, the screen
 * stays on "Connecting to the server" for good.
 */
@Mixin(targets = "net.minecraft.client.gui.screens.ConnectScreen$1")
public abstract class ConnectFailMixin {
    /**
     * Minecraft shows the message of the failure's cause. e4all says what happened in the failure itself, and its cause often has no
     * message at all, which crashed the thread (ConnectScreen.java:173). So a cause that says nothing is passed over.
     */
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Exception;getCause()Ljava/lang/Throwable;"))
    private Throwable killclaude$onlyACauseThatSpeaks(Exception failure, Operation<Throwable> original) {
        Throwable cause = original.call(failure);
        return cause == null || cause.getMessage() == null ? null : cause;
    }

    /** For whatever else gets out, such as an error of a native library: the same screen Minecraft shows for a failure. */
    @WrapMethod(method = "run")
    private void killclaude$neverHang(Operation<Void> original) {
        try {
            original.call();
        } catch (Throwable e) {
            KillClaude.LOGGER.error("Connecting broke off", e);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                if (!(mc.screen instanceof ConnectScreen screen)) return;
                mc.setScreen(new DisconnectedScreen(((ConnectScreenParent) screen).killclaude$parent(), CommonComponents.CONNECT_FAILED,
                        Component.translatable("killclaude.join.broke")));
            });
        }
    }
}
