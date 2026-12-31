package com.killclaude.combat.gun.own.fullstop.client;

import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.fullstop.FullStop;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

/** The carriage of Full Stop steps to the left with every letter, and with the last one the ink waits in the muzzle. */
public final class FullStopClient extends OwnGunClient {
    /** Model pixels a letter. */
    private static final float STEP = 0.6f;

    public FullStopClient() {
        super(FullStop.GUN);
        NeoForge.EVENT_BUS.addListener(FullStopClient::pose);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, FullStop.PERIOD, PeriodRenderer::new);
    }

    private static void pose(GeoRenderEvent.Item.Pre event) {
        if (OwnGuns.of(event.getItemStack()) != FullStop.GUN) return;
        int typed = Charge.get(event.getItemStack());
        boolean ready = typed == FullStop.GUN.charge() - 1;
        event.getModel().getBone("carriage").ifPresent(bone -> bone.setPosX(STEP * (1 - typed)));
        event.getModel().getBone("ready").ifPresent(bone -> {
            bone.setHidden(!ready);
            float beat = 1 + 0.07f * Mth.sin(Util.getMillis() / 90f);
            bone.setScaleX(beat);
            bone.setScaleY(beat);
        });
    }
}
