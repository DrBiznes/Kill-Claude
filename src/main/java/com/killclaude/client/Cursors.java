package com.killclaude.client;

import com.killclaude.KcIds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Our mouse cursors (docs/HUD_AND_UI.md §6b): a resource pack that is always on. The mod Minecraft Cursor reads it and shows them.
 * It is a pack and not part of our assets, because which of two mods' assets wins isn't ours to say. A pack goes on top of both.
 */
final class Cursors {
    private Cursors() {}

    static void init(IEventBus modBus) {
        modBus.addListener((AddPackFindersEvent event) -> event.addPackFinders(KcIds.id("resourcepacks/cursors"), PackType.CLIENT_RESOURCES,
                Component.translatable("pack.killclaude.cursors"), PackSource.BUILT_IN, true, Pack.Position.TOP));
    }
}
