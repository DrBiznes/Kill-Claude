package com.killclaude.world.hub.bench.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.HudLayoutScreen;
import com.killclaude.client.hud.Ui;
import com.killclaude.run.Temperature;
import com.killclaude.world.hub.bench.Bench;
import com.killclaude.world.hub.bench.Bench.DialBlockEntity;
import com.killclaude.world.hub.bench.Dial;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** Turns and draws what stands on the workbench. These are Minecraft's own options, so its menu shows the same values and keeps them. */
public final class BenchClient {
    private BenchClient() {}

    private static final ModelResourceLocation POINTER = ModelResourceLocation.standalone(KcIds.id("block/dial_pointer")), HANDLE = ModelResourceLocation.standalone(KcIds.id("block/dial_handle"));
    /** How far a dial turns to either side, and a lever, in degrees. */
    private static final float TURN = 135, TILT = 38;

    public static void init(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(POINTER);
            event.register(HANDLE);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(Bench.DIAL_ENTITY.get(), context -> new Renderer(context.getFont())));
        Bench.reading = BenchClient::share;
        // Before the weapons, which would swing or shoot instead.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, BenchClient::onClick);
    }

    // ---- Turning --------------------------------------------------------------------------------

    private static @Nullable Dial aimedAt(Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        return Bench.dial(mc.level.getBlockState(hit.getBlockPos()));
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.player.isSpectator()) return;
        Dial dial = aimedAt(mc);
        if (dial == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        if (dial == Dial.TEMPERATURE) {
            // The world's, so the server turns it.
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, (BlockHitResult) mc.hitResult);
            return;
        }
        if (dial == Dial.HUD) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, 1));
            mc.setScreen(new HudLayoutScreen(null));
            return;
        }
        double before = share(dial);
        turn(mc.options, dial, mc.player.isShiftKeyDown() ? -1 : 1);
        double now = share(dial);
        if (now == before) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOOD_HIT, 0.7f));
            return;
        }
        mc.options.save();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(dial.lever() ? SoundEvents.LEVER_CLICK : SoundEvents.COMPARATOR_CLICK, (float) (0.8 + 0.6 * now)));
    }

    private static void turn(Options options, Dial dial, int way) {
        switch (dial) {
            case VOLUME -> step(options.getSoundSourceOptionInstance(SoundSource.MASTER), way, 10);
            case MUSIC -> step(options.getSoundSourceOptionInstance(SoundSource.MUSIC), way, 10);
            case MOUSE -> step(options.sensitivity(), way, 20);
            case VIEW -> step(options.fov(), way, 5, 30, 110);
            case DISTANCE -> step(options.renderDistance(), way, 2, 2, farthest());
            case TEMPERATURE, HUD -> {}
            case BOBBING, SUBTITLES, FULLSCREEN -> {
                OptionInstance<Boolean> option = lever(options, dial);
                option.set(!option.get());
            }
        }
    }

    /** To the next of {@code steps} marks between 0 and 1. */
    private static void step(OptionInstance<Double> option, int way, int steps) {
        double mark = option.get() * steps, near = Math.round(mark);
        // From between two marks to the one that comes next.
        double next = Math.abs(mark - near) < 0.01 ? near + way : way > 0 ? Math.ceil(mark) : Math.floor(mark);
        option.set(Math.clamp(next / steps, 0, 1));
    }

    private static void step(OptionInstance<Integer> option, int way, int by, int from, int to) {
        int next = way > 0 ? Math.floorDiv(option.get(), by) * by + by : -Math.floorDiv(-option.get(), by) * by - by;
        option.set(Math.clamp(next, from, to));
    }

    private static OptionInstance<Boolean> lever(Options options, Dial dial) {
        return switch (dial) {
            case BOBBING -> options.bobView();
            case SUBTITLES -> options.showSubtitles();
            default -> options.fullscreen();
        };
    }

    /** As in Minecraft's menu: with little memory it stops at 16 chunks. */
    private static int farthest() {
        return Runtime.getRuntime().maxMemory() >= 1_000_000_000L ? 32 : 16;
    }

    // ---- Reading --------------------------------------------------------------------------------

    private static double share(Dial dial) {
        Options options = Minecraft.getInstance().options;
        return switch (dial) {
            case VOLUME -> options.getSoundSourceVolume(SoundSource.MASTER);
            case MUSIC -> options.getSoundSourceVolume(SoundSource.MUSIC);
            case MOUSE -> options.sensitivity().get();
            case VIEW -> Mth.inverseLerp(options.fov().get(), 30.0, 110.0);
            case DISTANCE -> Mth.inverseLerp(options.renderDistance().get(), 2.0, farthest());
            // Up while the layout is open.
            case HUD -> Minecraft.getInstance().screen instanceof HudLayoutScreen ? 1 : 0;
            case TEMPERATURE -> 0;
            default -> lever(options, dial).get() ? 1 : 0;
        };
    }

    private static Component name(Dial dial) {
        return Component.translatable(switch (dial) {
            case VOLUME -> "soundCategory.master";
            case MUSIC -> "soundCategory.music";
            case VIEW -> "options.fov";
            case MOUSE -> "options.sensitivity";
            case DISTANCE -> "options.renderDistance";
            case TEMPERATURE -> "killclaude.temperature.pick";
            case BOBBING -> "options.viewBobbing";
            case SUBTITLES -> "options.showSubtitles";
            case FULLSCREEN -> "options.fullscreen";
            case HUD -> "killclaude.hud.layout.title";
        });
    }

    private static Component value(Dial dial) {
        Options options = Minecraft.getInstance().options;
        return switch (dial) {
            case VOLUME, MUSIC -> percent(share(dial));
            // Minecraft's menu shows twice the number too.
            case MOUSE -> percent(share(dial) * 2);
            case VIEW -> Component.literal(Integer.toString(options.fov().get()));
            case DISTANCE -> Component.translatable("options.chunks", options.renderDistance().get());
            case HUD -> Component.translatable("killclaude.hud.layout.bench");
            default -> CommonComponents.optionStatus(lever(options, dial).get());
        };
    }

    private static Component percent(double share) {
        return Component.translatable("killclaude.bench.percent", Math.round(share * 100));
    }

    // ---- Drawing --------------------------------------------------------------------------------

    private record Renderer(Font font) implements BlockEntityRenderer<DialBlockEntity> {
        /** The sign over the case: its front, and how wide its words may be. */
        private static final double FRONT = (8 - 5.9) / 16;
        private static final float WIDE = 0.82f;

        @Override
        public void render(DialBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = entity.getBlockState();
            Dial dial = Bench.dial(state);
            if (dial == null) return;
            boolean big = dial == Dial.TEMPERATURE;
            Minecraft mc = Minecraft.getInstance();
            boolean aimed = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && (hit.getBlockPos().equals(entity.getBlockPos()) || big && hit.getBlockPos().equals(entity.getBlockPos().above()));
            Temperature set = entity.temperature();
            float turned = big ? set.ordinal() / (Temperature.values().length - 1f) : (float) share(dial);
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            // From here on the front looks north, as the models do.
            pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
            pose.pushPose();
            pose.translate(0, (big ? 11 : 6.5) / 16, -4 / 16.0);
            pose.mulPose(dial.lever() ? Axis.XP.rotationDegrees(Mth.lerp(turned, -TILT, TILT)) : Axis.ZN.rotationDegrees(Mth.lerp(turned, TURN, -TURN)));
            if (big) pose.scale(1.75f, 1.75f, 1);
            pose.translate(-0.5, -0.5, -0.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                    mc.getModelManager().getModel(dial.lever() ? HANDLE : POINTER), 1, 1, 1, LevelRenderer.getLightColor(entity.getLevel(), entity.getBlockPos()), overlay);
            pose.popPose();
            pose.mulPose(Axis.YP.rotationDegrees(180));
            double y = big ? 9 / 16.0 : 0;
            line(name(dial), y + 1.275, 0.075f, Ui.OAT, pose, buffers);
            if (big) line(Component.translatable("killclaude.temperature.button", set.degrees, set.displayName()), y + 1.15, 0.15f, set.colour(), pose, buffers);
            else line(value(dial), 1.15, 0.15f, aimed ? Ui.CLAY_LIGHT : Ui.IVORY, pose, buffers);
            if (aimed) line(Component.translatable(dial.lever() ? "killclaude.bench.lever" : "killclaude.bench.dial"), y + 1.0, 0.055f, Ui.CLAY_LIGHT, pose, buffers);
            pose.popPose();
        }

        /** The sign stands over the block. */
        @Override
        public AABB getRenderBoundingBox(DialBlockEntity entity) {
            return new AABB(entity.getBlockPos()).inflate(0.3, 0, 0.3).expandTowards(0, 1, 0);
        }

        /** @param y the middle of the line, {@code tall} its height; it gets smaller if it is too long */
        private void line(Component text, double y, float tall, int colour, PoseStack pose, MultiBufferSource buffers) {
            float s = Math.min(tall / 8, WIDE / Math.max(1, font.width(text)));
            pose.pushPose();
            pose.translate(0, y + s * 4, FRONT);
            pose.scale(s, -s, s);
            font.drawInBatch(text, -font.width(text) / 2f, 0, colour, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
