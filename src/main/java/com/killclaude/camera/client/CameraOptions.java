package com.killclaude.camera.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** What each player likes, in {@code config/killclaude-client.toml}. {@link CameraScreen} changes it. */
final class CameraOptions {
    private CameraOptions() {}

    static final int MOST = 200;

    static final ModConfigSpec.IntValue MOVEMENT, SHAKE;
    static final ModConfigSpec.BooleanValue BOSSES, LEFT;
    private static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder().push("camera");
        MOVEMENT = builder.comment("How much the view leans and dips with your steps, in percent").defineInRange("movement", 100, 0, MOST);
        SHAKE = builder.comment("How much heavy hits shake it, in percent").defineInRange("shake", 100, 0, MOST);
        BOSSES = builder.comment("Whether a boss is shown when it comes in").define("bossIntros", true);
        LEFT = builder.comment("Whether the view from behind looks over the left shoulder").define("leftShoulder", false);
        SPEC = builder.pop().build();
    }

    static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
    }

    static double movement() {
        return MOVEMENT.get() / 100.0;
    }

    static double shake() {
        return SHAKE.get() / 100.0;
    }

    static boolean bosses() {
        return BOSSES.get();
    }

    static boolean left() {
        return LEFT.get();
    }

    static void save() {
        SPEC.save();
    }
}
