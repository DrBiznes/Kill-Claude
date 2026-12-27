package com.killclaude.rooms.content.sandbox;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.content.onboarding.Onboarding;
import java.util.List;

/**
 * The Sandbox as far as it goes, for tries in the playground: its doors lead to The Terraces' branches, and there is no monument to
 * bring a wool to, so such a run is left through the menu. Goes when the layer has its own ({@link com.killclaude.layout.Layers#ALL}).
 */
public final class SandboxDraft {
    private SandboxDraft() {}

    public static final Layer LAYER = new Layer("sandbox", List.of(), (map, buildings) -> Sandbox.build(), Onboarding.LAYER.branches(), Onboarding.LAYER.finals());
}
