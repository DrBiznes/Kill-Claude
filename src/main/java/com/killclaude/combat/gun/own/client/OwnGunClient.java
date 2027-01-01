package com.killclaude.combat.gun.own.client;

import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.net.GunFxPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The looks of one gun of ours. Its class stands in the gun's {@code client} folder and in {@link OwnGunClients#ALL}, whether it does anything yet or not. */
public abstract class OwnGunClient {
    public final OwnGun gun;

    protected OwnGunClient(OwnGun gun) {
        this.gun = gun;
    }

    /** What draws its shots: one {@link #draw} for each kind. */
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {}

    protected static <T extends OwnShot> void draw(EntityRenderersEvent.RegisterRenderers event, ShotKind<T> kind, EntityRendererProvider<T> renderer) {
        event.registerEntityRenderer(kind.get(), renderer);
    }

    /** The server told of an effect ({@code GunFx.tell}). Add a {@link GunVisuals}, particles, a sound. */
    protected void show(ClientLevel level, GunFxPayload fx) {}
}
