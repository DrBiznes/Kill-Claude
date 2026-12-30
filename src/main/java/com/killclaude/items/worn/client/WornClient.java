package com.killclaude.items.worn.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.items.Passive;
import com.killclaude.items.worn.WornSpec;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.joml.Matrix4f;

/** Loads the {@link WornSpec} files and their models, and puts {@link WornLayer} on both player models. */
public final class WornClient {
    private WornClient() {}

    /** A place and the model that goes there. */
    public record Piece(ModelResourceLocation model, WornSpec.Place place) {}

    record Item(List<Piece> pieces, float nameLift) {
        static final Item NOTHING = new Item(List.of(), 0);
    }

    /** By {@link Passive#ordinal()}. {@link Item#NOTHING} for an item without a file, which is simply not shown. */
    static List<Item> worn = List.of();

    /** Told of every piece as the worn layer draws it, with the pose it is drawn by. */
    @FunctionalInterface
    public interface Drawn {
        void piece(AbstractClientPlayer player, int passive, int piece, Matrix4f pose, float partialTick);
    }

    static Drawn drawn = (player, passive, piece, pose, partialTick) -> {};

    /** For what starts at a worn model: it must be where the model really is, in any pose. */
    public static void watch(Drawn watcher) {
        drawn = watcher;
    }

    /** Where an item is worn and as what, for what comes out of it; empty for one that isn't shown. */
    public static List<Piece> pieces(Passive passive) {
        return passive.ordinal() < worn.size() ? worn.get(passive.ordinal()).pieces() : List.of();
    }

    public static void init(IEventBus modBus) {
        WornNameTag.register();
        modBus.addListener((ModelEvent.RegisterAdditional event) ->
                new FileToIdConverter("models/worn", ".json").listMatchingResources(Minecraft.getInstance().getResourceManager()).keySet()
                        .forEach(file -> event.register(ModelResourceLocation.standalone(
                                file.withPath(path -> path.substring("models/".length(), path.length() - ".json".length()))))));
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(new Specs()));
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new WornLayer(renderer, skin == PlayerSkin.Model.SLIM));
                }
            }
        });
    }

    private static final class Specs extends SimpleJsonResourceReloadListener {
        Specs() {
            super(new Gson(), "worn");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
            List<Item> loaded = new ArrayList<>();
            for (Passive passive : Passive.values()) loaded.add(load(passive, files.get(KcIds.id(passive.id))));
            worn = loaded;
        }

        private static Item load(Passive passive, JsonElement file) {
            if (file == null) return Item.NOTHING;
            return WornSpec.CODEC.parse(JsonOps.INSTANCE, file)
                    .resultOrPartial(error -> KillClaude.LOGGER.error("worn/{}.json: {}", passive.id, error))
                    .map(spec -> new Item(spec.places().stream().map(place -> new Piece(ModelResourceLocation.standalone(spec.model()), place)).toList(),
                            spec.nameLift()))
                    .orElse(Item.NOTHING);
        }
    }
}
