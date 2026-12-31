package com.killclaude.combat.gun.own.beamsearch.client;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.own.beamsearch.BeamSearch;
import com.killclaude.combat.gun.own.beamsearch.BeamShot;
import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.net.GunFxPayload;
import io.redspace.irons_artifice.item.GunItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

public final class BeamSearchClient extends OwnGunClient {
    /** The lamps on top of the gun. */
    private static final int LAMPS = 4;

    public BeamSearchClient() {
        super(BeamSearch.GUN);
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Item.Pre event) -> {
            if (OwnGuns.of(event.getItemStack()) != BeamSearch.GUN) return;
            ItemStack stack = event.getItemStack();
            // One lamp after another comes on as it uses its slides up.
            float spent = 1 - GunItem.getMagazine(stack).count() / (float) Math.max(1, GunKit.magazineCapacity(stack));
            for (int i = 1; i <= LAMPS; i++) {
                boolean dark = spent * (LAMPS + 0.5f) < i - 0.5f;
                event.getModel().getBone("lamp_" + i).ifPresent(bone -> bone.setHidden(dark));
            }
        });
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, BeamSearch.BEAM, BeamRenderer::new);
    }

    /** A fork: an arc of light from whom the beam hit to one beside them, that thins out. */
    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        if (fx.what() != BeamShot.FORK) return;
        ResourceLocation core = GunDraw.texture(BeamSearch.GUN, "core"), beam = GunDraw.texture(BeamSearch.GUN, "beam");
        Vec3 way = fx.to().subtract(fx.at());
        double lift = 0.25 + way.length() * 0.12;
        GunVisuals.add(fx.at(), 6, (pose, buffers, camera, eye, age) -> {
            float left = Math.max(0, 1 - age / 6);
            int steps = 8;
            Vec3 last = Vec3.ZERO;
            for (int i = 1; i <= steps; i++) {
                double f = i / (double) steps;
                Vec3 at = way.scale(f).add(0, Math.sin(f * Math.PI) * lift, 0);
                GunDraw.ribbon(pose, GunDraw.solid(buffers, beam), last, at, eye, 0.14f * left, 0.6f, -age * 0.4f, (int) (220 * left) << 24 | 0xFFFFFF);
                GunDraw.ribbon(pose, GunDraw.solid(buffers, core), last, at, eye, 0.06f * left, 0.6f, -age * 0.4f, (int) (255 * left) << 24 | 0xFFFFFF);
                last = at;
            }
        });
    }
}
