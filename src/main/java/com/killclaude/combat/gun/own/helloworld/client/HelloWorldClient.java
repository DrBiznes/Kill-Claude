package com.killclaude.combat.gun.own.helloworld.client;

import com.killclaude.combat.gun.own.client.ModelShotRenderer;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.killclaude.combat.gun.own.helloworld.HelloWorld;

public final class HelloWorldClient extends OwnGunClient {
    public HelloWorldClient() {
        super(HelloWorld.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, HelloWorld.TOAST, c -> new ModelShotRenderer<>(c, HelloWorld.GUN, "toast", 2.4f, 26));
    }
}
