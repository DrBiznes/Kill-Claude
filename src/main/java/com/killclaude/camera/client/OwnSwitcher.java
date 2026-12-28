package com.killclaude.camera.client;

import com.killclaude.KcIds;
import io.github.leawind.perspectiveapi.api.Perspective;
import io.github.leawind.perspectiveapi.api.PerspectiveSwitcherBehavior;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Takes the place of Perspective API's own switchers, which would take over F5. It always answers {@link VanillaView}, so F5 stays Minecraft's.
 * Perspective API finds it through {@code META-INF/services}.
 */
public final class OwnSwitcher implements PerspectiveSwitcherBehavior {
    static final String ID = KcIds.id("switcher").toString();

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Component name() {
        return Component.translatable("killclaude.camera.title");
    }

    @Override
    public void onSwitchablePerspectivesUpdated(List<Perspective> perspectives) {}

    @Override
    public void onActivated(Perspective current) {}

    @Override
    public void onDeactivated() {}

    @Override
    public String getSelectedPerspectiveId() {
        return VanillaView.ID;
    }
}
