package com.killclaude.combat.arsenal.client;

import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.MeleePayload;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/** Client side of the arsenal: action-item input and the renderers for grenades and spell bolts. */
public final class ArsenalClient {
    private ArsenalClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ArsenalClient::registerRenderers);
        com.killclaude.combat.spell.client.SpellFx.init();
        com.killclaude.combat.melee.kit.client.MeleeFxClient.init();
        modBus.addListener(MeleeHandClient::register);
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(MeleeHandClient.SHIFT));
        modBus.addListener((ModelEvent.RegisterAdditional event) -> com.killclaude.combat.melee.kit.MeleeWeapons.all().stream()
                .filter(com.killclaude.combat.melee.kit.MeleeWeapon::twin).forEach(w -> event.register(MeleeHandClient.off(w.id()))));
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new SecondSwordLayer(renderer));
                    renderer.addLayer(new WeaponAura.Layer(renderer));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(MeleeHandClient::onHand);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ArsenalClient::auras));
        NeoForge.EVENT_BUS.addListener(WeaponAura::onHand);
        com.killclaude.combat.melee.client.StasisClient.init();
        com.killclaude.combat.melee.client.ZeroLatencyClient.init();
        MeleePayload.onClient = MeleeHandClient::onMove;
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> ActionInputClient.onInteractionKey(e));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            ActionInputClient.postTick();
            MeleeHandClient.postTick();
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ActionInputClient.reset();
            MeleeHandClient.reset();
            WeaponAura.reset();
        });
    }

    /** Which weapon shows its magic while it is held, a line each. */
    private static void auras() {
        WeaponAura.add(MeleeModule.ZERO_LATENCY, new WeaponAura.Look(0x075E68, 0x2CF5DE, 0xDFFFFA, 3.6f, WeaponAura.Motes.RISE, 9,
                new Vector3f(8, 0, 8.1f), new Vector3f(8, 10, 9), new Vector3f(8, 20, 11), new Vector3f(8, 33, 13.8f)));
        WeaponAura.add(MeleeModule.BAN_HAMMER, new WeaponAura.Look(0x640A16, 0xD8303A, 0xFFD9D9, 4.2f, WeaponAura.Motes.GATHER, 11, 9,
                new Vector3f(8, 20.5f, 8), new Vector3f(8, 25, 8), new Vector3f(8, 30, 8)));
        WeaponAura.add(MeleeModule.LEGACY_CODE, new WeaponAura.Look(0x2A6B2C, 0x8EDB4F, 0xEFFFC8, 3.6f, WeaponAura.Motes.RISE, 12, 6.5f,
                new Vector3f(8, 9, 8), new Vector3f(8, 20, 8), new Vector3f(8, 31, 8)));
        for (var weapon : com.killclaude.combat.melee.kit.MeleeWeapons.all()) {
            var aura = weapon.aura();
            if (aura == null) continue;
            var c = aura.palette();
            Vector3f[] blade = java.util.Arrays.stream(aura.blade()).map(p -> new Vector3f(p[0], p[1], p[2])).toArray(Vector3f[]::new);
            WeaponAura.add(MeleeModule.byId(weapon.id()), new WeaponAura.Look(c.edge, c.body, c.core, aura.width(), WeaponAura.Motes.valueOf(aura.motes().name()), aura.count(), blade));
        }
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThrownModule.GRENADE_ENTITY.get(), ThrownItemRenderer::new);
        // The companion wolf is a vanilla wolf to look at (teal collar from CompanionWolf).
        event.registerEntityRenderer(com.killclaude.combat.summon.SummonModule.COMPANION_WOLF.get(), WolfRenderer::new);
        // Spell bolts have no renderer: combat.spell.client draws them with the other effects.
        event.registerEntityRenderer(SpellModule.BOLT_ENTITY.get(), NoopRenderer::new);
    }
}
