package com.killclaude.motion.client;

import com.killclaude.KillClaude;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Turns on Fresh Animations and its Player Extension, which do the everyday moves of the body (docs/MOTION.md §4), Just Expressions,
 * which moves the eyes (§4a), and the pack with
 * the newer Minecraft songs (docs/SOUND.md §3d). We may not carry them
 * in our jar, so the modpack puts them into the resourcepacks folder, where Minecraft would leave them off. A dev client gets them from Gradle.
 */
final class PlayerPacks {
    private PlayerPacks() {}

    /** How a pack's file begins: as its authors name it, and as Gradle does. */
    private record Named(String file, String gradle, String without, boolean songsOnly) {
        boolean is(Path path) {
            String name = path.getFileName().toString();
            return name.startsWith(file) || name.startsWith(gradle);
        }
    }

    /** The lower one first. */
    private static final Named[] PACKS = {
            // Just Expressions lies under the Player Extension: that one's body is the one to draw, and it asks for this one's face.
            new Named("JustExpressions_", "just-expressions-", "nobody's eyes blink or look about", false),
            new Named("FreshAnimations_", "fresh-animations-", "the player's body moves as in plain Minecraft", false),
            new Named("FA+Player-", "fa-player-extension-", "the player's body moves as in plain Minecraft", false),
            // Newer Minecraft songs (docs/SOUND.md §3d). Only its song files are taken: it also carries a newer Minecraft's whole list of
            // sounds, which would be added to every sound of ours and name hundreds of files that 1.21.1 doesn't have.
            new Named("Music Backported", "music-backported-", "other songs stand in for the newer ones", true)};

    static void init(IEventBus modBus) {
        modBus.addListener((AddPackFindersEvent event) -> {
            if (event.getPackType() == PackType.CLIENT_RESOURCES) event.addRepositorySource(PlayerPacks::load);
        });
    }

    private static void load(Consumer<Pack> found) {
        List<Path> files = files();
        for (int i = 0; i < PACKS.length; i++) {
            Named named = PACKS[i];
            Path file = files.stream().filter(named::is).findFirst().orElse(null);
            if (file == null) {
                KillClaude.LOGGER.warn("No resource pack {}*.zip: {}", named.file, named.without);
                continue;
            }
            // Packs that are always on go on top of each other in the order of their ids.
            PackLocationInfo info = new PackLocationInfo("killclaude_player_" + i, Component.literal(file.getFileName().toString()), PackSource.BUILT_IN, Optional.empty());
            Pack pack = Pack.readMetaAndCreate(info, named.songsOnly ? new SongsOnly(file) : new FilePackResources.FileResourcesSupplier(file), PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
            if (pack != null) found.accept(pack);
        }
    }

    /** A pack of which only the sound files count. */
    private record SongsOnly(Path file) implements Pack.ResourcesSupplier {
        @Override
        public PackResources openPrimary(PackLocationInfo location) {
            return new Songs(new FilePackResources.FileResourcesSupplier(file).openPrimary(location));
        }

        @Override
        public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
            return openPrimary(location);
        }
    }

    private record Songs(PackResources all) implements PackResources {
        private static boolean song(ResourceLocation at) {
            return at.getPath().startsWith("sounds/") && at.getPath().endsWith(".ogg");
        }

        @Override
        public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
            return all.getRootResource(path);
        }

        @Override
        public @Nullable IoSupplier<InputStream> getResource(PackType type, ResourceLocation at) {
            return song(at) ? all.getResource(type, at) : null;
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput out) {
            all.listResources(type, namespace, path, (at, stream) -> {
                if (song(at)) out.accept(at, stream);
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return all.getNamespaces(type);
        }

        @Override
        public <T> @Nullable T getMetadataSection(MetadataSectionSerializer<T> serializer) throws IOException {
            return all.getMetadataSection(serializer);
        }

        @Override
        public PackLocationInfo location() {
            return all.location();
        }

        @Override
        public void close() {
            all.close();
        }
    }

    private static List<Path> files() {
        String dev = System.getProperty("killclaude.dev.playerPacks", "");
        if (!dev.isEmpty()) return Stream.of(dev.split(File.pathSeparator)).map(Path::of).toList();
        Path folder = FMLPaths.GAMEDIR.get().resolve("resourcepacks");
        if (!Files.isDirectory(folder)) return List.of();
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(path -> path.toString().endsWith(".zip")).sorted(Comparator.reverseOrder()).toList();
        } catch (IOException e) {
            KillClaude.LOGGER.error("Can't read {}", folder, e);
            return List.of();
        }
    }
}
