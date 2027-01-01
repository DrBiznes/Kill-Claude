package com.killclaude.combat.gun.own.garbagecollector.client;

import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.garbagecollector.GarbageCollector;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

/** Its cubes, and the lamps on its lid: as many as the number of the cube that comes next. All of them: a bale. */
public final class GarbageCollectorClient extends OwnGunClient {
    public GarbageCollectorClient() {
        super(GarbageCollector.GUN);
        NeoForge.EVENT_BUS.addListener(GarbageCollectorClient::pose);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, GarbageCollector.CUBE, CubeRenderer::new);
        draw(event, GarbageCollector.BALE, CubeRenderer::new);
    }

    private static void pose(GeoRenderEvent.Item.Pre event) {
        if (OwnGuns.of(event.getItemStack()) != GarbageCollector.GUN) return;
        int next = Charge.get(event.getItemStack()) + 1;
        for (int i = 1; i <= GarbageCollector.GUN.charge(); i++) {
            boolean dark = i > next;
            event.getModel().getBone("lamp_" + i).ifPresent(bone -> bone.setHidden(dark));
        }
    }
}
