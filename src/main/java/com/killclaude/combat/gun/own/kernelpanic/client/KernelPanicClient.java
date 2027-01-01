package com.killclaude.combat.gun.own.kernelpanic.client;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.kernelpanic.KernelPanic;
import io.redspace.irons_artifice.item.GunItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

public final class KernelPanicClient extends OwnGunClient {
    /** The warning lamps on top. */
    private static final int LAMPS = 4;

    public KernelPanicClient() {
        super(KernelPanic.GUN);
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Item.Pre event) -> {
            if (OwnGuns.of(event.getItemStack()) != KernelPanic.GUN) return;
            ItemStack stack = event.getItemStack();
            int left = GunItem.getMagazine(stack).count(), all = Math.max(1, GunKit.magazineCapacity(stack));
            // It gets worse with every shell: a lamp for each one gone, and red screens before the last.
            int lit = Math.round((all - left) * LAMPS / (float) all);
            for (int i = 1; i <= LAMPS; i++) {
                boolean dark = i > lit;
                event.getModel().getBone("warn_" + i).ifPresent(bone -> bone.setHidden(dark));
            }
            event.getModel().getBone("panic").ifPresent(bone -> bone.setHidden(left > 1));
        });
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, KernelPanic.SHELL, ShellRenderer::new);
    }
}
