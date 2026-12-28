package com.killclaude.camera.client;

import com.killclaude.KcIds;
import io.github.leawind.perspectiveapi.api.PerspectiveBehavior;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * Minecraft's own camera, whichever way F5 has it. It changes nothing; it only remembers that while a view of ours is on, because Perspective API
 * sets the camera type whenever the view changes.
 */
final class VanillaView implements PerspectiveBehavior {
    static final String ID = KcIds.id("vanilla").toString();
    static final VanillaView INSTANCE = new VanillaView();

    private CameraType type = CameraType.FIRST_PERSON;
    private boolean active;

    /** What F5 is on, also behind a view of ours. */
    CameraType type() {
        return active ? Minecraft.getInstance().options.getCameraType() : type;
    }

    void set(CameraType to) {
        type = to;
        if (active) Minecraft.getInstance().options.setCameraType(to);
    }

    @Override
    public void onActivate() {
        active = true;
        Minecraft.getInstance().options.setCameraType(type);
    }

    @Override
    public void onDeactivate() {
        type = Minecraft.getInstance().options.getCameraType();
        active = false;
    }
}
