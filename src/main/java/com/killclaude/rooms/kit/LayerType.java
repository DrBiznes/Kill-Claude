package com.killclaude.rooms.kit;

import java.util.Locale;
import java.util.function.Supplier;

/** The layer types that have a kit. A room lists the ones it may be skinned for. */
public enum LayerType {
    ONBOARDING(OnboardingKit::new);

    private final Supplier<LayerKit> kit;

    LayerType(Supplier<LayerKit> kit) {
        this.kit = kit;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public LayerKit kit() {
        return kit.get();
    }

    public static LayerType byId(String id) {
        for (LayerType type : values()) {
            if (type.id().equals(id)) return type;
        }
        throw new IllegalArgumentException("Unknown layer type '" + id + "'");
    }
}
