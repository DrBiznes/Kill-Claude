package com.killclaude.combat.gun.own.kernelpanic.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.kernelpanic.KernelPanic;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class KernelPanicClient extends OwnGunClient {
    public KernelPanicClient() {
        super(KernelPanic.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, KernelPanic.SHELL, ShellRenderer::new);
    }
}
